package com.zen.calma.domain

object NotificationFilterPolicy {

  val SYSTEM_NOTIFICATION_EXEMPTIONS: Set<String> = setOf(
    "android",
    "com.android.systemui",
    "com.android.phone",
    "com.android.server.telecom",
    "com.android.incallui",
    "com.google.android.dialer",
    "com.samsung.android.dialer",
    "com.samsung.android.incallui",
    "com.android.dialer",
    "com.android.deskclock",
    "com.google.android.deskclock",
    "com.sec.android.app.clockpackage",
    "com.android.settings",
    "com.android.emergency",
    "com.android.cellbroadcastreceiver",
    "com.google.android.cellbroadcastreceiver",
    "com.motorola.ccc.ota",
    "com.android.providers.downloads"
  )

  fun shouldCancelNotification(
    packageName: String?,
    category: String?,
    isOngoing: Boolean,
    isMediaPlayback: Boolean = false,
    allowMediaNotifications: Boolean = true,
    blockerEnabled: Boolean,
    allowedPackages: Set<String>,
    selfPackageName: String
  ): Boolean {
    if (!blockerEnabled) return false
    if (packageName.isNullOrBlank()) return false
    if (packageName == selfPackageName) return false
    if (packageName in SYSTEM_NOTIFICATION_EXEMPTIONS) return false
    if (packageName in allowedPackages) return false

    // Jamás cancelamos llamadas ni alarmas del sistema
    if (category == "call" || category == "alarm") return false

    // Respetar el reproductor multimedia (Spotify, Podcasts, YouTube Music, etc.) cuando está activado
    if (isMediaPlayback || category == "transport") {
      return !allowMediaNotifications
    }

    return !isOngoing ||
      category == null ||
      category == "social" ||
      category == "msg" ||
      category == "promo" ||
      category == "recommendation" ||
      category == "email" ||
      category == "event"
  }

  /**
   * Detecta con seguridad si el evento de accesibilidad corresponde a abrir la cortina
   * de notificaciones (sin afectar nunca pantalla de bloqueo, volumen ni menú de apagado).
   */
  fun isNotificationShadeEvent(
    packageName: String?,
    className: String?,
    windowTexts: List<String>
  ): Boolean {
    if (packageName != "com.android.systemui") return false
    val cls = className?.lowercase().orEmpty()
    val forbiddenSafetyClasses = listOf(
      "keyguard", "lock", "volume", "power", "globalactions", "biometric", "screenshot", "dialog"
    )
    if (forbiddenSafetyClasses.any { cls.contains(it) }) return false

    val joinedText = windowTexts.joinToString(" ").lowercase()
    if (joinedText.contains("volumen") || joinedText.contains("volume") || joinedText.contains("apagar")) {
      return false
    }

    val isShadeText = joinedText.contains("notific") ||
      joinedText.contains("ajustes rápidos") ||
      joinedText.contains("quick settings") ||
      joinedText.contains("shade")

    val isShadeClass = cls.contains("notificationshade") ||
      cls.contains("statusbarwindow") ||
      cls.contains("shadewindow")

    return isShadeText || isShadeClass
  }
}
