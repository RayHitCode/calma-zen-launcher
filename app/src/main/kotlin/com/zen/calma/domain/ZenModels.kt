package com.zen.calma.domain

enum class ZenThemeMode {
  DARK_ZEN,
  PAPER_ZEN,
  SYSTEM
}

enum class ZenBackgroundMotion {
  WATER_RIPPLES,
  SOFT_MIST,
  GENTLE_RAIN,
  STILL
}

enum class ZenAmbientSound {
  OFF,
  SOFT_RAIN,
  ZEN_BREEZE,
  SOFT_BOWL
}

data class InstalledApp(
  val packageName: String,
  val label: String
)

data class ZenSettings(
  val allowedPackages: Set<String> = emptySet(),
  val notificationAllowedPackages: Set<String> = emptySet(),
  val hasCustomNotificationApps: Boolean = false,
  val allowMediaNotifications: Boolean = true,
  val appBlockerEnabled: Boolean = true,
  val notificationBlockerEnabled: Boolean = true,
  val blockNotificationShade: Boolean = false,
  val zenDndEnabled: Boolean = false,
  val hideAllInDndLockscreen: Boolean = false,
  val dynamicLockscreenWallpaper: Boolean = false,
  val lockscreenQuoteCardEnabled: Boolean = false,
  val callFilterEnabled: Boolean = true,
  val hideBlockedFromCallLog: Boolean = false,
  val holdToOpenSettings: Boolean = true,
  val calmIntention: String = "Respira. Solo lo esencial.",
  val showQuietStats: Boolean = true,
  val themeMode: ZenThemeMode = ZenThemeMode.DARK_ZEN,
  val backgroundMotion: ZenBackgroundMotion = ZenBackgroundMotion.WATER_RIPPLES,
  val calmTouchSoundsEnabled: Boolean = true,
  val ambientSound: ZenAmbientSound = ZenAmbientSound.OFF,
  val ambientVolume: Float = 0.30f,
  val blockedAppsToday: Int = 0,
  val blockedNotificationsToday: Int = 0,
  val blockedCallsToday: Int = 0,
  val hasCompletedInitialSeed: Boolean = false,
  val hasCompletedOnboarding: Boolean = false
) {
  /**
   * Si el usuario eligió una lista específica para notificaciones/bloqueo la usa;
   * si no, hereda automáticamente las apps visibles de su pantalla de inicio.
   */
  val effectiveNotificationAllowedPackages: Set<String>
    get() = if (hasCustomNotificationApps) notificationAllowedPackages else allowedPackages
}

data class ProtectionStatus(
  val isDefaultLauncher: Boolean = false,
  val isAccessibilityEnabled: Boolean = false,
  val isNotificationListenerEnabled: Boolean = false,
  val hasDndAccess: Boolean = false,
  val isCallScreeningActive: Boolean = false,
  val hasContactsPermission: Boolean = false
) {
  val isCallProtectionReady: Boolean
    get() = isCallScreeningActive && hasContactsPermission

  val completedStepsCount: Int
    get() = listOf(
      isDefaultLauncher,
      isAccessibilityEnabled,
      isNotificationListenerEnabled,
      isCallProtectionReady
    ).count { it }

  val allProtectionsReady: Boolean
    get() = completedStepsCount == 4
}
