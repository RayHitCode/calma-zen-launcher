package com.zen.calma.ui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zen.calma.BuildConfig
import com.zen.calma.data.AppUpdateManager
import com.zen.calma.data.FocusTrackerPreferences
import com.zen.calma.data.InstalledAppsRepository
import com.zen.calma.data.ProtectionStatusHelper
import com.zen.calma.data.UpdateCheckOutcome
import com.zen.calma.data.ZenDndHelper
import com.zen.calma.data.ZenLockscreenQuoteNotifier
import com.zen.calma.data.ZenMediaController
import com.zen.calma.data.ZenMediaState
import com.zen.calma.data.ZenPreferences
import com.zen.calma.data.ZenWallpaperHelper
import com.zen.calma.domain.AvailableRelease
import com.zen.calma.domain.FocusTrackerState
import com.zen.calma.domain.HabitTemplate
import com.zen.calma.domain.HabitType
import com.zen.calma.domain.InstalledApp
import com.zen.calma.domain.ProtectionStatus
import com.zen.calma.domain.ZenAmbientSound
import com.zen.calma.domain.ZenBackgroundMotion
import com.zen.calma.domain.ZenSettings
import com.zen.calma.domain.ZenThemeMode
import com.zen.calma.service.ZenNotificationBlockerService
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class FocusTimerUiState(
  val selectedMinutes: Int = 45,
  val totalSeconds: Int = 45 * 60,
  val remainingSeconds: Int = 45 * 60,
  val isRunning: Boolean = false,
  val justCompleted: Boolean = false,
  val completionEventsCount: Int = 0
)

data class UpdateUiState(
  val currentVersion: String = BuildConfig.VERSION_NAME,
  val isChecking: Boolean = false,
  val availableRelease: AvailableRelease? = null,
  val isDownloading: Boolean = false,
  val downloadProgress: Float = 0f,
  val downloadedApkPath: String? = null,
  val statusMessage: String? = null
)

data class CalmaUiState(
  val settings: ZenSettings = ZenSettings(),
  val tracker: FocusTrackerState = FocusTrackerState(),
  val timer: FocusTimerUiState = FocusTimerUiState(),
  val update: UpdateUiState = UpdateUiState(),
  val media: ZenMediaState = ZenMediaState(),
  val installedApps: List<InstalledApp> = emptyList(),
  val allowedApps: List<InstalledApp> = emptyList(),
  val prohibitedCount: Int = 0,
  val protectionStatus: ProtectionStatus = ProtectionStatus(),
  val isLoadingApps: Boolean = true
)

class CalmaViewModel(application: Application) : AndroidViewModel(application) {

  private val preferences = ZenPreferences.getInstance(application)
  private val trackerPrefs = FocusTrackerPreferences.getInstance(application)
  private val appsRepository = InstalledAppsRepository(application)
  private val updateManager = AppUpdateManager(application)
  private val mediaController = ZenMediaController(application)

  private val installedAppsFlow = MutableStateFlow<List<InstalledApp>>(emptyList())
  private val isLoadingFlow = MutableStateFlow(true)
  private val protectionStatusFlow = MutableStateFlow(ProtectionStatusHelper.getStatus(application))
  private val timerFlow = MutableStateFlow(FocusTimerUiState())
  private val updateFlow = MutableStateFlow(UpdateUiState())

  private var timerJob: Job? = null
  private var timerEndElapsedMs: Long = 0L
  private var lockscreenSyncJob: Job? = null

  private data class CoreBundle(
    val settings: ZenSettings,
    val tracker: FocusTrackerState,
    val timer: FocusTimerUiState,
    val update: UpdateUiState,
    val media: ZenMediaState
  )

  private val coreDataFlow = combine(
    preferences.settings,
    trackerPrefs.state,
    timerFlow,
    updateFlow,
    mediaController.mediaState
  ) { settings, tracker, timer, update, media ->
    CoreBundle(settings, tracker, timer, update, media)
  }

  val uiState: StateFlow<CalmaUiState> = combine(
    coreDataFlow,
    installedAppsFlow,
    protectionStatusFlow,
    isLoadingFlow
  ) { core, installed, protection, loading ->
    val allowed = installed.filter { it.packageName in core.settings.allowedPackages }
    val prohibited = (installed.size - allowed.size).coerceAtLeast(0)
    CalmaUiState(
      settings = core.settings,
      tracker = core.tracker,
      timer = core.timer,
      update = core.update,
      media = core.media,
      installedApps = installed,
      allowedApps = allowed,
      prohibitedCount = prohibited,
      protectionStatus = protection,
      isLoadingApps = loading
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = CalmaUiState(
      settings = preferences.currentSettings(),
      tracker = trackerPrefs.refreshForToday(),
      protectionStatus = ProtectionStatusHelper.getStatus(application)
    )
  )

  init {
    refreshApps()
    ZenLockscreenQuoteNotifier.sync(getApplication())
    if (updateManager.shouldRunSilentAutoCheck()) {
      checkForUpdates(manual = false)
    }
  }

  override fun onCleared() {
    mediaController.stop()
    super.onCleared()
  }

  fun startMediaObserver() {
    mediaController.start()
  }

  fun stopMediaObserver() {
    mediaController.stop()
  }

  fun mediaTogglePlayPause() = mediaController.togglePlayPause()

  fun mediaSkipNext() = mediaController.skipNext()

  fun mediaSkipPrevious() = mediaController.skipPrevious()

  fun refreshProtectionStatus() {
    protectionStatusFlow.value = ProtectionStatusHelper.getStatus(getApplication())
    val settings = preferences.currentSettings()
    trackerPrefs.refreshForToday()
    mediaController.refreshActiveSession()
    ZenLockscreenQuoteNotifier.sync(getApplication())
    if (settings.zenDndEnabled && ZenDndHelper.hasDndAccess(getApplication())) {
      ZenDndHelper.applyZenSilence(
        context = getApplication(),
        enabled = true,
        hideAllOnLockscreen = settings.hideAllInDndLockscreen
      )
    }
  }

  fun refreshForToday() {
    preferences.currentSettings()
    trackerPrefs.refreshForToday()
    ZenLockscreenQuoteNotifier.sync(getApplication())
    scheduleDynamicLockscreenRefresh()
  }

  fun refreshApps() {
    viewModelScope.launch {
      val apps = withContext(Dispatchers.IO) {
        appsRepository.getLaunchableApps()
      }
      if (!preferences.currentSettings().hasCompletedInitialSeed && apps.isNotEmpty()) {
        val defaults = withContext(Dispatchers.IO) {
          appsRepository.getDefaultEssentialPackages(apps)
        }
        preferences.seedInitialAllowedIfNeeded(defaults)
      }
      installedAppsFlow.value = apps
      isLoadingFlow.value = false
    }
  }

  fun launchApp(packageName: String) {
    appsRepository.launchApp(packageName)
  }

  fun toggleAllowedApp(packageName: String) {
    preferences.toggleAllowedPackage(packageName)
  }

  fun toggleNotificationAllowedApp(packageName: String) {
    preferences.toggleNotificationAllowedPackage(packageName)
    ZenNotificationBlockerService.triggerImmediateSweep()
  }

  fun setAllowMediaNotifications(allow: Boolean) {
    preferences.setAllowMediaNotifications(allow)
  }

  fun setAppBlockerEnabled(enabled: Boolean) {
    preferences.setAppBlockerEnabled(enabled)
  }

  fun setNotificationBlockerEnabled(enabled: Boolean) {
    preferences.setNotificationBlockerEnabled(enabled)
    if (enabled) {
      ZenNotificationBlockerService.triggerImmediateSweep()
    }
  }

  fun setBlockNotificationShade(enabled: Boolean) {
    preferences.setBlockNotificationShade(enabled)
  }

  fun sweepNotificationsNow(): Int {
    return ZenNotificationBlockerService.triggerImmediateSweep()
  }

  fun setZenDndEnabled(enabled: Boolean) {
    preferences.setZenDndEnabled(enabled)
    ZenDndHelper.applyZenSilence(
      context = getApplication(),
      enabled = enabled,
      hideAllOnLockscreen = preferences.currentSettings().hideAllInDndLockscreen
    )
  }

  fun setHideAllInDndLockscreen(hide: Boolean) {
    preferences.setHideAllInDndLockscreen(hide)
    val cur = preferences.currentSettings()
    if (cur.zenDndEnabled) {
      ZenDndHelper.applyZenSilence(
        context = getApplication(),
        enabled = true,
        hideAllOnLockscreen = hide
      )
    }
  }

  fun setDynamicLockscreenWallpaper(enabled: Boolean) {
    preferences.setDynamicLockscreenWallpaper(enabled)
    if (enabled) {
      scheduleDynamicLockscreenRefresh(immediate = true)
    }
  }

  fun setLockscreenQuoteCardEnabled(enabled: Boolean) {
    preferences.setLockscreenQuoteCardEnabled(enabled)
    ZenLockscreenQuoteNotifier.sync(getApplication())
  }

  fun applyZenWallpaper(onDone: (Boolean) -> Unit) {
    val settings = preferences.currentSettings()
    val tracker = trackerPrefs.refreshForToday()
    viewModelScope.launch {
      val ok = withContext(Dispatchers.IO) {
        ZenWallpaperHelper.applyZenWallpaper(
          context = getApplication(),
          themeMode = settings.themeMode,
          tracker = tracker,
          lockScreenOnly = false
        )
      }
      onDone(ok)
    }
  }

  private fun scheduleDynamicLockscreenRefresh(immediate: Boolean = false) {
    val settings = preferences.currentSettings()
    if (!settings.dynamicLockscreenWallpaper) return

    lockscreenSyncJob?.cancel()
    lockscreenSyncJob = viewModelScope.launch(Dispatchers.IO) {
      if (!immediate) delay(900L)
      val latestSettings = preferences.currentSettings()
      if (!latestSettings.dynamicLockscreenWallpaper) return@launch
      ZenWallpaperHelper.applyZenWallpaper(
        context = getApplication(),
        themeMode = latestSettings.themeMode,
        tracker = trackerPrefs.refreshForToday(),
        lockScreenOnly = true
      )
    }
  }

  fun setCallFilterEnabled(enabled: Boolean) {
    preferences.setCallFilterEnabled(enabled)
  }

  fun setHideBlockedFromCallLog(hide: Boolean) {
    preferences.setHideBlockedFromCallLog(hide)
  }

  fun setHoldToOpenSettings(enabled: Boolean) {
    preferences.setHoldToOpenSettings(enabled)
  }

  fun setCalmIntention(text: String) {
    preferences.setCalmIntention(text)
    ZenLockscreenQuoteNotifier.sync(getApplication())
  }

  fun setShowQuietStats(show: Boolean) {
    preferences.setShowQuietStats(show)
  }

  fun setThemeMode(mode: ZenThemeMode) {
    preferences.setThemeMode(mode)
    scheduleDynamicLockscreenRefresh()
  }

  fun setOnboardingCompleted(completed: Boolean) {
    preferences.setOnboardingCompleted(completed)
  }

  fun setBackgroundMotion(motion: ZenBackgroundMotion) {
    preferences.setBackgroundMotion(motion)
  }

  fun setCalmTouchSoundsEnabled(enabled: Boolean) {
    preferences.setCalmTouchSoundsEnabled(enabled)
  }

  fun setAmbientSound(sound: ZenAmbientSound) {
    preferences.setAmbientSound(sound)
  }

  fun setAmbientVolume(volume: Float) {
    preferences.setAmbientVolume(volume)
  }

  fun cycleAmbientSound() {
    val entries = ZenAmbientSound.entries
    val current = preferences.currentSettings().ambientSound
    val next = entries[(entries.indexOf(current) + 1) % entries.size]
    preferences.setAmbientSound(next)
  }

  // --- Hábitos dinámicos, Lo Único y Frases de Ganador ---

  fun tapHabit(habitId: String): Boolean {
    val reached = trackerPrefs.tapHabit(habitId)
    scheduleDynamicLockscreenRefresh()
    return reached
  }

  fun decrementHabit(habitId: String) {
    trackerPrefs.decrementHabit(habitId)
    scheduleDynamicLockscreenRefresh()
  }

  fun addHabit(
    name: String,
    shortLabel: String = "",
    type: HabitType = HabitType.CHECK,
    dailyGoal: Int = 1,
    unitLabel: String = "",
    weeklyTarget: Int = 0
  ) {
    trackerPrefs.addHabit(name, shortLabel, type, dailyGoal, unitLabel, weeklyTarget)
    scheduleDynamicLockscreenRefresh()
  }

  fun toggleHabitTemplate(template: HabitTemplate) {
    trackerPrefs.toggleHabitTemplate(template)
    scheduleDynamicLockscreenRefresh()
  }

  fun updateHabit(
    habitId: String,
    name: String,
    shortLabel: String,
    dailyGoal: Int,
    unitLabel: String,
    weeklyTarget: Int
  ) {
    trackerPrefs.updateHabit(habitId, name, shortLabel, dailyGoal, unitLabel, weeklyTarget)
    scheduleDynamicLockscreenRefresh()
  }

  fun removeHabit(habitId: String) {
    trackerPrefs.removeHabit(habitId)
    scheduleDynamicLockscreenRefresh()
  }

  fun setBigOneThing(text: String) = trackerPrefs.setBigOneThing(text)

  fun setDailyOneThing(text: String) {
    trackerPrefs.setDailyOneThing(text)
    ZenLockscreenQuoteNotifier.sync(getApplication())
    scheduleDynamicLockscreenRefresh()
  }

  fun toggleDailyOneThingDone(): Boolean {
    val done = trackerPrefs.toggleDailyOneThingDone()
    ZenLockscreenQuoteNotifier.sync(getApplication())
    scheduleDynamicLockscreenRefresh()
    return done
  }

  fun markDailyOneThingDoneIfPending() {
    if (!trackerPrefs.refreshForToday().dailyOneThingDone) {
      trackerPrefs.toggleDailyOneThingDone()
      ZenLockscreenQuoteNotifier.sync(getApplication())
      scheduleDynamicLockscreenRefresh()
    }
  }

  fun toggleWeeklyMilestone(id: String): Boolean = trackerPrefs.toggleWeeklyMilestone(id)

  fun updateWeeklyMilestoneTitle(id: String, title: String) =
    trackerPrefs.updateWeeklyMilestoneTitle(id, title)

  fun addWeeklyMilestone() = trackerPrefs.addWeeklyMilestone()

  fun removeWeeklyMilestone(id: String) = trackerPrefs.removeWeeklyMilestone(id)

  fun startFreshWeek() = trackerPrefs.startFreshWeek()

  fun nextWinnerQuote() {
    trackerPrefs.nextWinnerQuote()
    ZenLockscreenQuoteNotifier.sync(getApplication())
    scheduleDynamicLockscreenRefresh()
  }

  fun setShowDailyWinnerQuotes(enabled: Boolean) {
    trackerPrefs.setShowDailyWinnerQuotes(enabled)
    ZenLockscreenQuoteNotifier.sync(getApplication())
    scheduleDynamicLockscreenRefresh()
  }

  // --- Bloque de Enfoque (Temporizador Gary Keller sin deriva) ---

  fun selectFocusDuration(minutes: Int) {
    val safeMins = minutes.coerceIn(5, 180)
    timerJob?.cancel()
    val secs = safeMins * 60
    timerFlow.value = timerFlow.value.copy(
      selectedMinutes = safeMins,
      totalSeconds = secs,
      remainingSeconds = secs,
      isRunning = false,
      justCompleted = false
    )
  }

  fun toggleFocusTimer() {
    val cur = timerFlow.value
    if (cur.isRunning) {
      pauseFocusTimer()
    } else {
      startFocusTimer()
    }
  }

  fun resetFocusTimer() {
    timerJob?.cancel()
    val secs = timerFlow.value.selectedMinutes * 60
    timerFlow.value = timerFlow.value.copy(
      totalSeconds = secs,
      remainingSeconds = secs,
      isRunning = false,
      justCompleted = false
    )
  }

  fun dismissTimerCompletion() {
    resetFocusTimer()
  }

  private fun startFocusTimer() {
    val cur = timerFlow.value
    val startRemaining = if (cur.remainingSeconds <= 0) cur.totalSeconds else cur.remainingSeconds
    timerEndElapsedMs = SystemClock.elapsedRealtime() + startRemaining * 1000L
    timerFlow.value = cur.copy(
      remainingSeconds = startRemaining,
      isRunning = true,
      justCompleted = false
    )

    timerJob?.cancel()
    timerJob = viewModelScope.launch {
      while (isActive) {
        val msLeft = timerEndElapsedMs - SystemClock.elapsedRealtime()
        val secsLeft = ((msLeft + 999L) / 1000L).toInt().coerceAtLeast(0)
        if (secsLeft <= 0) {
          trackerPrefs.addFocusedMinutes(timerFlow.value.selectedMinutes)
          timerFlow.value = timerFlow.value.copy(
            remainingSeconds = 0,
            isRunning = false,
            justCompleted = true,
            completionEventsCount = timerFlow.value.completionEventsCount + 1
          )
          break
        } else if (secsLeft != timerFlow.value.remainingSeconds) {
          timerFlow.value = timerFlow.value.copy(remainingSeconds = secsLeft)
        }
        delay(250L)
      }
    }
  }

  private fun pauseFocusTimer() {
    timerJob?.cancel()
    val msLeft = (timerEndElapsedMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
    val secsLeft = ((msLeft + 999L) / 1000L).toInt().coerceAtMost(timerFlow.value.totalSeconds)
    timerFlow.value = timerFlow.value.copy(
      remainingSeconds = secsLeft,
      isRunning = false
    )
  }

  // --- Actualizador OTA vía GitHub Releases ---

  fun checkForUpdates(manual: Boolean) {
    if (updateFlow.value.isChecking || updateFlow.value.isDownloading) return
    updateFlow.value = updateFlow.value.copy(
      isChecking = true,
      statusMessage = if (manual) "Buscando actualizaciones en GitHub…" else updateFlow.value.statusMessage
    )

    viewModelScope.launch {
      val outcome = withContext(Dispatchers.IO) {
        updateManager.checkLatestRelease()
      }
      updateFlow.value = when (outcome) {
        is UpdateCheckOutcome.UpdateFound -> updateFlow.value.copy(
          isChecking = false,
          availableRelease = outcome.release,
          statusMessage = "Nueva versión ${outcome.release.versionLabel} disponible"
        )

        UpdateCheckOutcome.UpToDate -> updateFlow.value.copy(
          isChecking = false,
          availableRelease = null,
          statusMessage = if (manual) "Calma está al día (v${BuildConfig.VERSION_NAME})" else null
        )

        is UpdateCheckOutcome.Error -> updateFlow.value.copy(
          isChecking = false,
          statusMessage = if (manual) outcome.message else null
        )
      }
    }
  }

  fun downloadUpdate(onReadyToInstall: (File) -> Unit) {
    val release = updateFlow.value.availableRelease ?: return
    if (updateFlow.value.isDownloading) return

    val existingPath = updateFlow.value.downloadedApkPath
    if (existingPath != null) {
      val existing = File(existingPath)
      if (existing.exists() && existing.length() > 100_000L) {
        onReadyToInstall(existing)
        return
      }
    }

    updateFlow.value = updateFlow.value.copy(
      isDownloading = true,
      downloadProgress = 0f,
      statusMessage = "Descargando ${release.versionLabel}…"
    )

    viewModelScope.launch {
      val result = withContext(Dispatchers.IO) {
        updateManager.downloadApk(release) { progress ->
          updateFlow.value = updateFlow.value.copy(downloadProgress = progress)
        }
      }
      result.onSuccess { apkFile ->
        updateFlow.value = updateFlow.value.copy(
          isDownloading = false,
          downloadProgress = 1f,
          downloadedApkPath = apkFile.absolutePath,
          statusMessage = "Descarga lista para instalar"
        )
        onReadyToInstall(apkFile)
      }.onFailure { err ->
        updateFlow.value = updateFlow.value.copy(
          isDownloading = false,
          downloadProgress = 0f,
          statusMessage = err.message ?: "No se pudo descargar la actualización."
        )
      }
    }
  }
}
