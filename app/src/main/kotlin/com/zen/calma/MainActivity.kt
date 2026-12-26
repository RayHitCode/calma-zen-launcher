package com.zen.calma

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.zen.calma.audio.ZenAmbientAudioPlayer
import com.zen.calma.audio.ZenSoundEngine
import com.zen.calma.data.AppUpdateManager
import com.zen.calma.data.ContactsLookupHelper
import com.zen.calma.data.ProtectionStatusHelper
import com.zen.calma.data.ZenDndHelper
import com.zen.calma.data.ZenLockscreenQuoteNotifier
import com.zen.calma.domain.HabitType
import com.zen.calma.service.ZenAppBlockerService
import com.zen.calma.shield.ZenShieldActivity
import com.zen.calma.ui.CalmaViewModel
import com.zen.calma.ui.focus.ZenFocusHubScreen
import com.zen.calma.ui.focus.ZenFocusTimerScreen
import com.zen.calma.ui.home.ZenHomeScreen
import com.zen.calma.ui.onboarding.ZenOnboardingScreen
import com.zen.calma.ui.settings.ZenSettingsScreen
import com.zen.calma.ui.theme.CalmaTheme
import java.io.File

private enum class CalmaDestination {
  ONBOARDING,
  HOME,
  FOCUS_HUB,
  FOCUS_TIMER,
  SETTINGS
}

class MainActivity : ComponentActivity() {

  private val viewModel: CalmaViewModel by viewModels()

  private lateinit var soundEngine: ZenSoundEngine
  private lateinit var updateManager: AppUpdateManager
  private val ambientPlayer = ZenAmbientAudioPlayer()
  private var pendingInstallApk: File? = null
  private var pendingEnableLockscreenQuoteCard: Boolean = false

  private var destination by mutableStateOf(CalmaDestination.HOME)
  private var initializedStartDestination by mutableStateOf(false)
  private var settingsInitialTab by mutableIntStateOf(0)
  private var focusInitialTab by mutableIntStateOf(0)
  private var isActivityResumed by mutableStateOf(false)

  private val roleRequestLauncher = registerForActivityResult(
    ActivityResultContracts.StartActivityForResult()
  ) {
    viewModel.refreshProtectionStatus()
  }

  private val contactsPermissionLauncher = registerForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) {
    viewModel.refreshProtectionStatus()
    launchCallScreeningRoleIfNeeded()
  }

  private val postNotificationsPermissionLauncher = registerForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) {
      pendingEnableLockscreenQuoteCard = false
      viewModel.setLockscreenQuoteCardEnabled(true)
    } else {
      val permanentlyDenied = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
      if (permanentlyDenied) {
        pendingEnableLockscreenQuoteCard = true
        openAppNotificationSettings()
      } else {
        pendingEnableLockscreenQuoteCard = false
        viewModel.setLockscreenQuoteCardEnabled(false)
      }
    }
  }

  private val packageChangeReceiver = object : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
      viewModel.refreshApps()
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    soundEngine = ZenSoundEngine.getInstance(applicationContext)
    updateManager = AppUpdateManager(applicationContext)
    registerPackageReceiver()

    setContent {
      val uiState by viewModel.uiState.collectAsState()
      val settings = uiState.settings

      // Mostrar el asistente inicial de 30 s solo a usuarios completamente nuevos
      LaunchedEffect(settings.hasCompletedOnboarding, initializedStartDestination) {
        if (!initializedStartDestination) {
          initializedStartDestination = true
          if (!settings.hasCompletedOnboarding) {
            destination = CalmaDestination.ONBOARDING
          }
        }
      }

      LaunchedEffect(destination) {
        ZenAppBlockerService.isInCalmaSettings =
          destination == CalmaDestination.SETTINGS || destination == CalmaDestination.ONBOARDING
      }

      LaunchedEffect(settings.ambientSound, settings.ambientVolume, isActivityResumed) {
        ambientPlayer.updateState(
          sound = settings.ambientSound,
          volume = settings.ambientVolume,
          foreground = isActivityResumed
        )
      }

      LaunchedEffect(uiState.timer.completionEventsCount) {
        if (uiState.timer.completionEventsCount > 0) {
          soundEngine.playZenChime(settings.calmTouchSoundsEnabled)
        }
      }

      CalmaTheme(themeMode = settings.themeMode) {
        BackHandler {
          if (destination != CalmaDestination.HOME && destination != CalmaDestination.ONBOARDING) {
            soundEngine.playBambooTap(settings.calmTouchSoundsEnabled)
            destination = CalmaDestination.HOME
          }
        }

        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background
        ) {
          Crossfade(
            targetState = destination,
            animationSpec = tween(durationMillis = 320),
            label = "calma_screen_transition"
          ) { screen ->
            when (screen) {
              CalmaDestination.ONBOARDING -> ZenOnboardingScreen(
                uiState = uiState,
                onToggleAllowedApp = { pkg -> viewModel.toggleAllowedApp(pkg) },
                onToggleHabitTemplate = { template -> viewModel.toggleHabitTemplate(template) },
                onUpdateWeeklyMilestone = { id, title -> viewModel.updateWeeklyMilestoneTitle(id, title) },
                onRequestDefaultLauncher = { requestDefaultLauncher() },
                onOpenHomeSettingsDirect = { openHomeSettingsDirect() },
                onOpenAccessibilitySettings = { openAccessibilitySettings() },
                onOpenNotificationListenerSettings = { openNotificationListenerSettings() },
                onRequestCallProtection = { requestCallProtection() },
                onOpenAppDetailsSettings = { openAppDetailsSettings() },
                onFinishOnboarding = {
                  soundEngine.playHarmonyBloom(settings.calmTouchSoundsEnabled)
                  viewModel.setOnboardingCompleted(true)
                  destination = CalmaDestination.HOME
                },
                onPlayBambooTap = { soundEngine.playBambooTap(settings.calmTouchSoundsEnabled) }
              )

              CalmaDestination.HOME -> ZenHomeScreen(
                uiState = uiState,
                onLaunchApp = { pkg ->
                  soundEngine.playWaterDrop(settings.calmTouchSoundsEnabled)
                  viewModel.launchApp(pkg)
                },
                onOpenSettings = { tab ->
                  soundEngine.playBambooTap(settings.calmTouchSoundsEnabled)
                  settingsInitialTab = tab
                  destination = CalmaDestination.SETTINGS
                },
                onRequestDefaultLauncher = {
                  soundEngine.playWaterDrop(settings.calmTouchSoundsEnabled)
                  requestDefaultLauncher()
                },
                onOpenFocusHub = { tab ->
                  soundEngine.playBambooTap(settings.calmTouchSoundsEnabled)
                  focusInitialTab = tab
                  destination = CalmaDestination.FOCUS_HUB
                },
                onOpenFocusTimer = {
                  soundEngine.playBambooTap(settings.calmTouchSoundsEnabled)
                  destination = CalmaDestination.FOCUS_TIMER
                },
                onTapHabitQuick = { habit ->
                  val reachedGoal = viewModel.tapHabit(habit.id)
                  if (habit.type == HabitType.COUNTER) {
                    if (reachedGoal) {
                      soundEngine.playHarmonyBloom(settings.calmTouchSoundsEnabled)
                    } else {
                      soundEngine.playWaterDrop(settings.calmTouchSoundsEnabled)
                    }
                  } else if (reachedGoal) {
                    soundEngine.playHarmonyBloom(settings.calmTouchSoundsEnabled)
                  } else {
                    soundEngine.playBambooTap(settings.calmTouchSoundsEnabled)
                  }
                },
                onDecrementHabitQuick = { habit ->
                  soundEngine.playBambooTap(settings.calmTouchSoundsEnabled)
                  viewModel.decrementHabit(habit.id)
                },
                onToggleDailyOneThing = {
                  val done = viewModel.toggleDailyOneThingDone()
                  if (done) {
                    soundEngine.playHarmonyBloom(settings.calmTouchSoundsEnabled)
                  } else {
                    soundEngine.playBambooTap(settings.calmTouchSoundsEnabled)
                  }
                },
                onNextQuote = {
                  soundEngine.playBambooTap(settings.calmTouchSoundsEnabled)
                  viewModel.nextWinnerQuote()
                },
                onMediaTogglePlayPause = {
                  soundEngine.playBambooTap(settings.calmTouchSoundsEnabled)
                  viewModel.mediaTogglePlayPause()
                },
                onMediaSkipNext = {
                  soundEngine.playBambooTap(settings.calmTouchSoundsEnabled)
                  viewModel.mediaSkipNext()
                },
                onMediaSkipPrevious = {
                  soundEngine.playBambooTap(settings.calmTouchSoundsEnabled)
                  viewModel.mediaSkipPrevious()
                },
                onWaterTouch = {
                  soundEngine.playWaterDrop(settings.calmTouchSoundsEnabled, volume = 0.40f)
                },
                onCycleAmbientSound = {
                  soundEngine.playBambooTap(settings.calmTouchSoundsEnabled)
                  viewModel.cycleAmbientSound()
                },
                onHoldUnlockedSound = {
                  soundEngine.playHarmonyBloom(settings.calmTouchSoundsEnabled)
                },
                onRefreshDate = {
                  viewModel.refreshForToday()
                }
              )

              CalmaDestination.FOCUS_HUB -> ZenFocusHubScreen(
                uiState = uiState,
                initialTab = focusInitialTab,
                onBack = { destination = CalmaDestination.HOME },
                onTapHabit = { habit ->
                  val reachedGoal = viewModel.tapHabit(habit.id)
                  if (habit.type == HabitType.COUNTER) {
                    if (reachedGoal) {
                      soundEngine.playHarmonyBloom(settings.calmTouchSoundsEnabled)
                    } else {
                      soundEngine.playWaterDrop(settings.calmTouchSoundsEnabled)
                    }
                  } else if (reachedGoal) {
                    soundEngine.playHarmonyBloom(settings.calmTouchSoundsEnabled)
                  } else {
                    soundEngine.playBambooTap(settings.calmTouchSoundsEnabled)
                  }
                },
                onDecrementHabit = { habit ->
                  soundEngine.playBambooTap(settings.calmTouchSoundsEnabled)
                  viewModel.decrementHabit(habit.id)
                },
                onAddCustomHabit = { name, type, dailyGoal, unit, weeklyTarget ->
                  soundEngine.playHarmonyBloom(settings.calmTouchSoundsEnabled)
                  viewModel.addHabit(
                    name = name,
                    type = type,
                    dailyGoal = dailyGoal,
                    unitLabel = unit,
                    weeklyTarget = weeklyTarget
                  )
                },
                onToggleHabitTemplate = { template -> viewModel.toggleHabitTemplate(template) },
                onUpdateHabitGoal = { habit, newGoal ->
                  soundEngine.playBambooTap(settings.calmTouchSoundsEnabled)
                  viewModel.updateHabit(
                    habitId = habit.id,
                    name = habit.name,
                    shortLabel = habit.shortLabel,
                    dailyGoal = newGoal,
                    unitLabel = habit.unitLabel,
                    weeklyTarget = habit.weeklyTarget
                  )
                },
                onRemoveHabit = { id -> viewModel.removeHabit(id) },
                onChangeBigOneThing = { text -> viewModel.setBigOneThing(text) },
                onChangeDailyOneThing = { text -> viewModel.setDailyOneThing(text) },
                onToggleDailyOneThingDone = {
                  val done = viewModel.toggleDailyOneThingDone()
                  if (done) {
                    soundEngine.playHarmonyBloom(settings.calmTouchSoundsEnabled)
                  } else {
                    soundEngine.playBambooTap(settings.calmTouchSoundsEnabled)
                  }
                },
                onToggleWeeklyMilestone = { id ->
                  val done = viewModel.toggleWeeklyMilestone(id)
                  if (done) {
                    soundEngine.playHarmonyBloom(settings.calmTouchSoundsEnabled)
                  } else {
                    soundEngine.playBambooTap(settings.calmTouchSoundsEnabled)
                  }
                },
                onUpdateWeeklyMilestoneTitle = { id, title ->
                  viewModel.updateWeeklyMilestoneTitle(id, title)
                },
                onAddWeeklyMilestone = { viewModel.addWeeklyMilestone() },
                onRemoveWeeklyMilestone = { id -> viewModel.removeWeeklyMilestone(id) },
                onStartFreshWeek = { viewModel.startFreshWeek() },
                onNextQuote = {
                  soundEngine.playBambooTap(settings.calmTouchSoundsEnabled)
                  viewModel.nextWinnerQuote()
                },
                onOpenFocusTimer = {
                  soundEngine.playBambooTap(settings.calmTouchSoundsEnabled)
                  destination = CalmaDestination.FOCUS_TIMER
                },
                onPlayBambooTap = { soundEngine.playBambooTap(settings.calmTouchSoundsEnabled) }
              )

              CalmaDestination.FOCUS_TIMER -> ZenFocusTimerScreen(
                uiState = uiState,
                onBack = {
                  soundEngine.playBambooTap(settings.calmTouchSoundsEnabled)
                  destination = CalmaDestination.HOME
                },
                onSelectDuration = { mins ->
                  soundEngine.playBambooTap(settings.calmTouchSoundsEnabled)
                  viewModel.selectFocusDuration(mins)
                },
                onSelectQuickDomino = { text ->
                  soundEngine.playBambooTap(settings.calmTouchSoundsEnabled)
                  viewModel.setDailyOneThing(text)
                },
                onStartOrPause = {
                  soundEngine.playWaterDrop(settings.calmTouchSoundsEnabled)
                  viewModel.toggleFocusTimer()
                },
                onReset = {
                  soundEngine.playBambooTap(settings.calmTouchSoundsEnabled)
                  viewModel.resetFocusTimer()
                },
                onCompleteDominoAndClose = {
                  soundEngine.playHarmonyBloom(settings.calmTouchSoundsEnabled)
                  viewModel.markDailyOneThingDoneIfPending()
                  viewModel.dismissTimerCompletion()
                  destination = CalmaDestination.HOME
                },
                onDismissCompletion = {
                  soundEngine.playBambooTap(settings.calmTouchSoundsEnabled)
                  viewModel.dismissTimerCompletion()
                },
                onCycleAmbientSound = {
                  soundEngine.playBambooTap(settings.calmTouchSoundsEnabled)
                  viewModel.cycleAmbientSound()
                }
              )

              CalmaDestination.SETTINGS -> ZenSettingsScreen(
                uiState = uiState,
                initialTab = settingsInitialTab,
                onBack = { destination = CalmaDestination.HOME },
                onToggleAllowedApp = { pkg -> viewModel.toggleAllowedApp(pkg) },
                onToggleNotificationAllowedApp = { pkg -> viewModel.toggleNotificationAllowedApp(pkg) },
                onToggleAllowMediaNotifications = { allow -> viewModel.setAllowMediaNotifications(allow) },
                onToggleAppBlocker = { enabled -> viewModel.setAppBlockerEnabled(enabled) },
                onToggleNotificationBlocker = { enabled -> viewModel.setNotificationBlockerEnabled(enabled) },
                onToggleBlockNotificationShade = { enabled -> viewModel.setBlockNotificationShade(enabled) },
                onSweepNotificationsNow = { viewModel.sweepNotificationsNow() },
                onToggleZenDnd = { enabled -> viewModel.setZenDndEnabled(enabled) },
                onToggleHideAllInDndLockscreen = { hide -> viewModel.setHideAllInDndLockscreen(hide) },
                onToggleDynamicLockscreenWallpaper = { enabled -> viewModel.setDynamicLockscreenWallpaper(enabled) },
                onToggleLockscreenQuoteCard = { enabled -> handleToggleLockscreenQuoteCard(enabled) },
                onToggleCallFilter = { enabled -> viewModel.setCallFilterEnabled(enabled) },
                onToggleHideBlockedCallLog = { hide -> viewModel.setHideBlockedFromCallLog(hide) },
                onToggleHoldToOpenSettings = { enabled -> viewModel.setHoldToOpenSettings(enabled) },
                onChangeIntention = { text -> viewModel.setCalmIntention(text) },
                onToggleDailyWinnerQuotes = { enabled -> viewModel.setShowDailyWinnerQuotes(enabled) },
                onToggleQuietStats = { show -> viewModel.setShowQuietStats(show) },
                onChangeTheme = { mode -> viewModel.setThemeMode(mode) },
                onChangeBackgroundMotion = { motion -> viewModel.setBackgroundMotion(motion) },
                onToggleCalmTouchSounds = { enabled -> viewModel.setCalmTouchSoundsEnabled(enabled) },
                onChangeAmbientSound = { sound -> viewModel.setAmbientSound(sound) },
                onChangeAmbientVolume = { volume -> viewModel.setAmbientVolume(volume) },
                onPlayBambooTap = { soundEngine.playBambooTap(settings.calmTouchSoundsEnabled) },
                onPlayWaterDrop = { soundEngine.playWaterDrop(settings.calmTouchSoundsEnabled) },
                onRequestDefaultLauncher = { requestDefaultLauncher() },
                onOpenHomeSettingsDirect = { openHomeSettingsDirect() },
                onOpenAccessibilitySettings = { openAccessibilitySettings() },
                onOpenNotificationListenerSettings = { openNotificationListenerSettings() },
                onOpenDndAccessSettings = { openDndAccessSettings() },
                onOpenAppDetailsSettings = { openAppDetailsSettings() },
                onRequestCallProtection = { requestCallProtection() },
                onCheckForUpdates = {
                  soundEngine.playBambooTap(settings.calmTouchSoundsEnabled)
                  viewModel.checkForUpdates(manual = true)
                },
                onDownloadAndInstallUpdate = {
                  soundEngine.playWaterDrop(settings.calmTouchSoundsEnabled)
                  viewModel.downloadUpdate { apkFile ->
                    installDownloadedApk(apkFile)
                  }
                },
                onOpenOnboardingWizard = {
                  soundEngine.playBambooTap(settings.calmTouchSoundsEnabled)
                  destination = CalmaDestination.ONBOARDING
                },
                onApplyZenWallpaper = { onDone ->
                  soundEngine.playWaterDrop(settings.calmTouchSoundsEnabled)
                  viewModel.applyZenWallpaper(onDone)
                },
                onPreviewZenShield = { openZenShieldPreview() }
              )
            }
          }
        }
      }
    }
  }

  override fun onResume() {
    super.onResume()
    isActivityResumed = true
    if (pendingEnableLockscreenQuoteCard && ZenLockscreenQuoteNotifier.hasPostNotificationsPermission(this)) {
      pendingEnableLockscreenQuoteCard = false
      viewModel.setLockscreenQuoteCardEnabled(true)
    }
    viewModel.refreshProtectionStatus()
    viewModel.startMediaObserver()
    val pending = pendingInstallApk
    if (pending != null && pending.exists() && updateManager.canInstallPackages()) {
      pendingInstallApk = null
      runCatching { startActivity(updateManager.createInstallApkIntent(pending)) }
    }
  }

  override fun onPause() {
    isActivityResumed = false
    ZenAppBlockerService.isInCalmaSettings = false
    viewModel.stopMediaObserver()
    ambientPlayer.stopPlayback()
    super.onPause()
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    if (intent.hasCategory(Intent.CATEGORY_HOME) && destination != CalmaDestination.ONBOARDING) {
      destination = CalmaDestination.HOME
    }
  }

  override fun onDestroy() {
    ambientPlayer.stopPlayback()
    runCatching { unregisterReceiver(packageChangeReceiver) }
    super.onDestroy()
  }

  private fun registerPackageReceiver() {
    val filter = IntentFilter().apply {
      addAction(Intent.ACTION_PACKAGE_ADDED)
      addAction(Intent.ACTION_PACKAGE_REMOVED)
      addAction(Intent.ACTION_PACKAGE_CHANGED)
      addDataScheme("package")
    }
    ContextCompat.registerReceiver(
      this,
      packageChangeReceiver,
      filter,
      ContextCompat.RECEIVER_NOT_EXPORTED
    )
  }

  private fun requestDefaultLauncher() {
    val intent = ProtectionStatusHelper.createHomeRoleIntent(this)
    runCatching { roleRequestLauncher.launch(intent) }
      .onFailure {
        openHomeSettingsDirect()
      }
  }

  private fun openHomeSettingsDirect() {
    runCatching {
      startActivity(ProtectionStatusHelper.createHomeSettingsDirectIntent())
    }
  }

  private fun openAccessibilitySettings() {
    runCatching {
      startActivity(ProtectionStatusHelper.createAccessibilitySettingsIntent())
    }
  }

  private fun openNotificationListenerSettings() {
    runCatching {
      startActivity(ProtectionStatusHelper.createNotificationListenerSettingsIntent())
    }
  }

  private fun openDndAccessSettings() {
    runCatching {
      startActivity(ZenDndHelper.createDndAccessSettingsIntent())
    }
  }

  private fun openAppDetailsSettings() {
    runCatching {
      startActivity(ProtectionStatusHelper.createAppDetailsSettingsIntent(this))
    }
  }

  private fun openAppNotificationSettings() {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
      putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
    }
    runCatching { startActivity(intent) }
      .onFailure { openAppDetailsSettings() }
  }

  private fun handleToggleLockscreenQuoteCard(enabled: Boolean) {
    if (!enabled) {
      pendingEnableLockscreenQuoteCard = false
      viewModel.setLockscreenQuoteCardEnabled(false)
      return
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      !ZenLockscreenQuoteNotifier.hasPostNotificationsPermission(this)
    ) {
      postNotificationsPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    } else {
      viewModel.setLockscreenQuoteCardEnabled(true)
    }
  }

  private fun requestCallProtection() {
    if (!ContactsLookupHelper.hasReadContactsPermission(this)) {
      contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
    } else {
      launchCallScreeningRoleIfNeeded()
    }
  }

  private fun launchCallScreeningRoleIfNeeded() {
    if (ProtectionStatusHelper.isCallScreeningRoleHeld(this)) {
      viewModel.refreshProtectionStatus()
      return
    }
    val intent = ProtectionStatusHelper.createCallScreeningRoleIntent(this) ?: return
    runCatching { roleRequestLauncher.launch(intent) }
  }

  private fun openZenShieldPreview() {
    val intent = Intent(this, ZenShieldActivity::class.java).apply {
      putExtra(ZenShieldActivity.EXTRA_BLOCKED_APP_NAME, "Instagram")
      putExtra(ZenShieldActivity.EXTRA_IS_PREVIEW, true)
    }
    startActivity(intent)
  }

  private fun installDownloadedApk(apkFile: File) {
    if (!updateManager.canInstallPackages()) {
      pendingInstallApk = apkFile
      runCatching { startActivity(updateManager.createInstallPermissionIntent()) }
      return
    }
    runCatching { startActivity(updateManager.createInstallApkIntent(apkFile)) }
  }
}
