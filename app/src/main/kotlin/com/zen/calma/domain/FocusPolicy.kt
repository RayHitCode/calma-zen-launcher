package com.zen.calma.domain

object FocusPolicy {

  /**
   * Paquetes críticos del sistema que jamás deben bloquearse para evitar
   * dejar al usuario sin llamadas de emergencia, pantalla de bloqueo o ajustes.
   */
  val CORE_SYSTEM_EXEMPTIONS: Set<String> = setOf(
    "android",
    "com.android.systemui",
    "com.android.settings",
    "com.android.phone",
    "com.android.server.telecom",
    "com.android.incallui",
    "com.android.emergency",
    "com.android.permissioncontroller",
    "com.google.android.permissioncontroller",
    "com.android.packageinstaller",
    "com.google.android.packageinstaller",
    "com.google.android.dialer",
    "com.samsung.android.dialer",
    "com.samsung.android.incallui",
    "com.android.dialer"
  )

  fun shouldBlockPackage(
    packageName: String?,
    blockerEnabled: Boolean,
    allowedPackages: Set<String>,
    launchablePackages: Set<String>,
    dynamicExemptPackages: Set<String>,
    selfPackageName: String
  ): Boolean {
    if (!blockerEnabled) return false
    if (packageName.isNullOrBlank()) return false
    if (packageName == selfPackageName) return false
    if (packageName in CORE_SYSTEM_EXEMPTIONS) return false
    if (packageName in dynamicExemptPackages) return false
    if (packageName in allowedPackages) return false

    // Solo bloqueamos apps lanzables reales (evita interferir con diálogos internos de Android)
    return packageName in launchablePackages
  }
}
