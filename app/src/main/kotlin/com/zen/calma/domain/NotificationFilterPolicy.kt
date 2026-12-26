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
    "com.google.android.cellbroadcastreceiver"
  )

  fun shouldCancelNotification(
    packageName: String?,
    category: String?,
    isOngoing: Boolean,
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

    // Para notificaciones normales (descartables) de cualquier app prohibida -> cancelar siempre.
    // Para notificaciones persistentes (ongoing) solo cancelamos categorías sociales/mensajes/promos.
    return !isOngoing ||
      category == "social" ||
      category == "msg" ||
      category == "promo" ||
      category == "recommendation"
  }
}
