package com.zen.calma.data

import android.content.Context
import android.content.SharedPreferences
import com.zen.calma.domain.ZenAmbientSound
import com.zen.calma.domain.ZenBackgroundMotion
import com.zen.calma.domain.ZenSettings
import com.zen.calma.domain.ZenThemeMode
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ZenPreferences private constructor(context: Context) {

  private val prefs: SharedPreferences =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private val _settings = MutableStateFlow(loadSettings())
  val settings: StateFlow<ZenSettings> = _settings.asStateFlow()

  private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
    _settings.value = loadSettings()
  }

  init {
    prefs.registerOnSharedPreferenceChangeListener(prefsListener)
  }

  fun currentSettings(): ZenSettings {
    val latest = loadSettings()
    if (latest != _settings.value) {
      _settings.value = latest
    }
    return latest
  }

  fun seedInitialAllowedIfNeeded(defaultPackages: Set<String>) {
    if (prefs.getBoolean(KEY_INITIAL_SEEDED, false)) return
    prefs.edit()
      .putStringSet(KEY_ALLOWED_PACKAGES, defaultPackages.toSet())
      .putBoolean(KEY_INITIAL_SEEDED, true)
      .apply()
    _settings.value = loadSettings()
  }

  fun toggleAllowedPackage(packageName: String) {
    val current = currentSettings().allowedPackages.toMutableSet()
    if (packageName in current) {
      current.remove(packageName)
    } else {
      current.add(packageName)
    }
    prefs.edit()
      .putStringSet(KEY_ALLOWED_PACKAGES, current)
      .putBoolean(KEY_INITIAL_SEEDED, true)
      .apply()
    _settings.value = loadSettings()
  }

  fun toggleNotificationAllowedPackage(packageName: String) {
    val snap = currentSettings()
    val current = snap.effectiveNotificationAllowedPackages.toMutableSet()
    if (packageName in current) {
      current.remove(packageName)
    } else {
      current.add(packageName)
    }
    prefs.edit()
      .putStringSet(KEY_NOTIFICATION_ALLOWED_PACKAGES, current)
      .putBoolean(KEY_HAS_CUSTOM_NOTIF_APPS, true)
      .apply()
    _settings.value = loadSettings()
  }

  fun setAllowMediaNotifications(allow: Boolean) {
    prefs.edit().putBoolean(KEY_ALLOW_MEDIA_NOTIFICATIONS, allow).apply()
    _settings.value = loadSettings()
  }

  fun setHideAllInDndLockscreen(hide: Boolean) {
    prefs.edit().putBoolean(KEY_HIDE_ALL_IN_DND_LOCKSCREEN, hide).apply()
    _settings.value = loadSettings()
  }

  fun setDynamicLockscreenWallpaper(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_DYNAMIC_LOCKSCREEN_WALLPAPER, enabled).apply()
    _settings.value = loadSettings()
  }

  fun setLockscreenQuoteCardEnabled(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_LOCKSCREEN_QUOTE_CARD, enabled).apply()
    _settings.value = loadSettings()
  }

  fun setAppBlockerEnabled(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_APP_BLOCKER_ENABLED, enabled).apply()
    _settings.value = loadSettings()
  }

  fun setNotificationBlockerEnabled(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_NOTIFICATION_BLOCKER_ENABLED, enabled).apply()
    _settings.value = loadSettings()
  }

  fun setBlockNotificationShade(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_BLOCK_NOTIFICATION_SHADE, enabled).apply()
    _settings.value = loadSettings()
  }

  fun setZenDndEnabled(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_ZEN_DND_ENABLED, enabled).apply()
    _settings.value = loadSettings()
  }

  fun setCallFilterEnabled(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_CALL_FILTER_ENABLED, enabled).apply()
    _settings.value = loadSettings()
  }

  fun setHideBlockedFromCallLog(hide: Boolean) {
    prefs.edit().putBoolean(KEY_HIDE_BLOCKED_CALL_LOG, hide).apply()
    _settings.value = loadSettings()
  }

  fun setHoldToOpenSettings(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_HOLD_TO_OPEN_SETTINGS, enabled).apply()
    _settings.value = loadSettings()
  }

  fun setCalmIntention(text: String) {
    val sanitized = text.take(80)
    prefs.edit().putString(KEY_CALM_INTENTION, sanitized).apply()
    _settings.value = loadSettings()
  }

  fun setShowQuietStats(show: Boolean) {
    prefs.edit().putBoolean(KEY_SHOW_QUIET_STATS, show).apply()
    _settings.value = loadSettings()
  }

  fun setThemeMode(mode: ZenThemeMode) {
    prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    _settings.value = loadSettings()
  }

  fun setOnboardingCompleted(completed: Boolean) {
    prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, completed).apply()
    _settings.value = loadSettings()
  }

  fun setBackgroundMotion(motion: ZenBackgroundMotion) {
    prefs.edit().putString(KEY_BACKGROUND_MOTION, motion.name).apply()
    _settings.value = loadSettings()
  }

  fun setCalmTouchSoundsEnabled(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_CALM_TOUCH_SOUNDS, enabled).apply()
    _settings.value = loadSettings()
  }

  fun setAmbientSound(sound: ZenAmbientSound) {
    prefs.edit().putString(KEY_AMBIENT_SOUND, sound.name).apply()
    _settings.value = loadSettings()
  }

  fun setAmbientVolume(volume: Float) {
    prefs.edit().putFloat(KEY_AMBIENT_VOLUME, volume.coerceIn(0.05f, 0.85f)).apply()
    _settings.value = loadSettings()
  }

  fun incrementBlockedAppsToday() {
    ensureTodayDate()
    val updated = prefs.getInt(KEY_BLOCKED_APPS_TODAY, 0) + 1
    prefs.edit().putInt(KEY_BLOCKED_APPS_TODAY, updated).apply()
    _settings.value = loadSettings()
  }

  fun incrementBlockedNotificationsToday() {
    ensureTodayDate()
    val updated = prefs.getInt(KEY_BLOCKED_NOTIFICATIONS_TODAY, 0) + 1
    prefs.edit().putInt(KEY_BLOCKED_NOTIFICATIONS_TODAY, updated).apply()
    _settings.value = loadSettings()
  }

  fun incrementBlockedCallsToday() {
    ensureTodayDate()
    val updated = prefs.getInt(KEY_BLOCKED_CALLS_TODAY, 0) + 1
    prefs.edit().putInt(KEY_BLOCKED_CALLS_TODAY, updated).apply()
    _settings.value = loadSettings()
  }

  private fun ensureTodayDate() {
    val today = LocalDate.now().toString()
    val storedDate = prefs.getString(KEY_COUNTER_DATE, null)
    if (storedDate != today) {
      prefs.edit()
        .putString(KEY_COUNTER_DATE, today)
        .putInt(KEY_BLOCKED_APPS_TODAY, 0)
        .putInt(KEY_BLOCKED_NOTIFICATIONS_TODAY, 0)
        .putInt(KEY_BLOCKED_CALLS_TODAY, 0)
        .apply()
    }
  }

  private fun loadSettings(): ZenSettings {
    val today = LocalDate.now().toString()
    val storedDate = prefs.getString(KEY_COUNTER_DATE, null)
    val sameDay = storedDate == today

    val themeName = prefs.getString(KEY_THEME_MODE, ZenThemeMode.DARK_ZEN.name)
    val themeMode = ZenThemeMode.entries.firstOrNull { it.name == themeName }
      ?: ZenThemeMode.DARK_ZEN

    val motionName = prefs.getString(KEY_BACKGROUND_MOTION, ZenBackgroundMotion.WATER_RIPPLES.name)
    val backgroundMotion = ZenBackgroundMotion.entries.firstOrNull { it.name == motionName }
      ?: ZenBackgroundMotion.WATER_RIPPLES

    val ambientName = prefs.getString(KEY_AMBIENT_SOUND, ZenAmbientSound.OFF.name)
    val ambientSound = ZenAmbientSound.entries.firstOrNull { it.name == ambientName }
      ?: ZenAmbientSound.OFF

    return ZenSettings(
      allowedPackages = prefs.getStringSet(KEY_ALLOWED_PACKAGES, emptySet())?.toSet() ?: emptySet(),
      notificationAllowedPackages = prefs.getStringSet(KEY_NOTIFICATION_ALLOWED_PACKAGES, emptySet())?.toSet() ?: emptySet(),
      hasCustomNotificationApps = prefs.getBoolean(KEY_HAS_CUSTOM_NOTIF_APPS, false),
      allowMediaNotifications = prefs.getBoolean(KEY_ALLOW_MEDIA_NOTIFICATIONS, true),
      appBlockerEnabled = prefs.getBoolean(KEY_APP_BLOCKER_ENABLED, true),
      notificationBlockerEnabled = prefs.getBoolean(KEY_NOTIFICATION_BLOCKER_ENABLED, true),
      blockNotificationShade = prefs.getBoolean(KEY_BLOCK_NOTIFICATION_SHADE, false),
      zenDndEnabled = prefs.getBoolean(KEY_ZEN_DND_ENABLED, false),
      hideAllInDndLockscreen = prefs.getBoolean(KEY_HIDE_ALL_IN_DND_LOCKSCREEN, false),
      dynamicLockscreenWallpaper = prefs.getBoolean(KEY_DYNAMIC_LOCKSCREEN_WALLPAPER, false),
      lockscreenQuoteCardEnabled = prefs.getBoolean(KEY_LOCKSCREEN_QUOTE_CARD, false),
      callFilterEnabled = prefs.getBoolean(KEY_CALL_FILTER_ENABLED, true),
      hideBlockedFromCallLog = prefs.getBoolean(KEY_HIDE_BLOCKED_CALL_LOG, false),
      holdToOpenSettings = prefs.getBoolean(KEY_HOLD_TO_OPEN_SETTINGS, true),
      calmIntention = prefs.getString(KEY_CALM_INTENTION, DEFAULT_INTENTION) ?: DEFAULT_INTENTION,
      showQuietStats = prefs.getBoolean(KEY_SHOW_QUIET_STATS, true),
      themeMode = themeMode,
      backgroundMotion = backgroundMotion,
      calmTouchSoundsEnabled = prefs.getBoolean(KEY_CALM_TOUCH_SOUNDS, true),
      ambientSound = ambientSound,
      ambientVolume = prefs.getFloat(KEY_AMBIENT_VOLUME, 0.30f),
      blockedAppsToday = if (sameDay) prefs.getInt(KEY_BLOCKED_APPS_TODAY, 0) else 0,
      blockedNotificationsToday = if (sameDay) prefs.getInt(KEY_BLOCKED_NOTIFICATIONS_TODAY, 0) else 0,
      blockedCallsToday = if (sameDay) prefs.getInt(KEY_BLOCKED_CALLS_TODAY, 0) else 0,
      hasCompletedInitialSeed = prefs.getBoolean(KEY_INITIAL_SEEDED, false),
      // Usuarios que ya venían de v1.0.0 entran directo al inicio sin interrupciones
      hasCompletedOnboarding = prefs.getBoolean(
        KEY_ONBOARDING_COMPLETED,
        prefs.getBoolean(KEY_INITIAL_SEEDED, false)
      )
    )
  }

  companion object {
    private const val PREFS_NAME = "calma_zen_prefs"
    private const val KEY_ALLOWED_PACKAGES = "allowed_packages"
    private const val KEY_NOTIFICATION_ALLOWED_PACKAGES = "notification_allowed_packages"
    private const val KEY_HAS_CUSTOM_NOTIF_APPS = "has_custom_notif_apps"
    private const val KEY_ALLOW_MEDIA_NOTIFICATIONS = "allow_media_notifications"
    private const val KEY_APP_BLOCKER_ENABLED = "app_blocker_enabled"
    private const val KEY_NOTIFICATION_BLOCKER_ENABLED = "notification_blocker_enabled"
    private const val KEY_BLOCK_NOTIFICATION_SHADE = "block_notification_shade"
    private const val KEY_ZEN_DND_ENABLED = "zen_dnd_enabled"
    private const val KEY_HIDE_ALL_IN_DND_LOCKSCREEN = "hide_all_in_dnd_lockscreen"
    private const val KEY_DYNAMIC_LOCKSCREEN_WALLPAPER = "dynamic_lockscreen_wallpaper"
    private const val KEY_LOCKSCREEN_QUOTE_CARD = "lockscreen_quote_card"
    private const val KEY_CALL_FILTER_ENABLED = "call_filter_enabled"
    private const val KEY_HIDE_BLOCKED_CALL_LOG = "hide_blocked_call_log"
    private const val KEY_HOLD_TO_OPEN_SETTINGS = "hold_to_open_settings"
    private const val KEY_CALM_INTENTION = "calm_intention"
    private const val KEY_SHOW_QUIET_STATS = "show_quiet_stats"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_BACKGROUND_MOTION = "background_motion"
    private const val KEY_CALM_TOUCH_SOUNDS = "calm_touch_sounds"
    private const val KEY_AMBIENT_SOUND = "ambient_sound"
    private const val KEY_AMBIENT_VOLUME = "ambient_volume"
    private const val KEY_COUNTER_DATE = "counter_date"
    private const val KEY_BLOCKED_APPS_TODAY = "blocked_apps_today"
    private const val KEY_BLOCKED_NOTIFICATIONS_TODAY = "blocked_notifications_today"
    private const val KEY_BLOCKED_CALLS_TODAY = "blocked_calls_today"
    private const val KEY_INITIAL_SEEDED = "initial_seeded"
    private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
    private const val DEFAULT_INTENTION = "Respira. Solo lo esencial."

    @Volatile
    private var INSTANCE: ZenPreferences? = null

    fun getInstance(context: Context): ZenPreferences {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: ZenPreferences(context).also { INSTANCE = it }
      }
    }
  }
}
