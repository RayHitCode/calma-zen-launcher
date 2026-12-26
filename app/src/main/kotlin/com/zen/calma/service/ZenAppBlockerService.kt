package com.zen.calma.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import com.zen.calma.data.InstalledAppsRepository
import com.zen.calma.data.ZenPreferences
import com.zen.calma.domain.FocusPolicy
import com.zen.calma.domain.NotificationFilterPolicy
import com.zen.calma.shield.ZenShieldActivity

class ZenAppBlockerService : AccessibilityService() {

  private lateinit var preferences: ZenPreferences
  private lateinit var appsRepository: InstalledAppsRepository

  @Volatile
  private var launchablePackages: Set<String> = emptySet()

  @Volatile
  private var dynamicExemptPackages: Set<String> = emptySet()

  private var lastCacheRefreshMs: Long = 0L
  private var lastBlockedPackage: String? = null
  private var lastBlockedElapsedMs: Long = 0L
  private var lastShadeDismissMs: Long = 0L

  override fun onServiceConnected() {
    super.onServiceConnected()
    preferences = ZenPreferences.getInstance(applicationContext)
    appsRepository = InstalledAppsRepository(applicationContext)
    refreshPackageCache(force = true)
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
    val targetPackage = event.packageName?.toString() ?: return

    if (!::preferences.isInitialized) {
      preferences = ZenPreferences.getInstance(applicationContext)
    }
    if (!::appsRepository.isInitialized) {
      appsRepository = InstalledAppsRepository(applicationContext)
    }

    val settings = preferences.currentSettings()

    // Modo estricto opcional: cerrar la cortina de notificaciones al bajarla (Android 12+)
    // Se pausa automáticamente mientras estés dentro de Ajustes de Calma para que nunca te quedes atrapado.
    if (settings.blockNotificationShade &&
      !isInCalmaSettings &&
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    ) {
      val texts = event.text?.map { it.toString() }.orEmpty()
      val isShade = NotificationFilterPolicy.isNotificationShadeEvent(
        packageName = targetPackage,
        className = event.className?.toString(),
        windowTexts = texts
      )
      if (isShade) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastShadeDismissMs > SHADE_DEBOUNCE_MS) {
          lastShadeDismissMs = now
          ZenNotificationBlockerService.triggerImmediateSweep()
          runCatching { performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE) }
        }
        return
      }
    }

    // Si baja la cortina en modo normal, aprovechamos para barrer cualquier notificación prohibida al instante
    if (targetPackage == "com.android.systemui" && settings.notificationBlockerEnabled) {
      ZenNotificationBlockerService.triggerImmediateSweep()
    }

    refreshPackageCache(force = false)

    if (targetPackage == packageName || targetPackage in settings.allowedPackages) {
      lastBlockedPackage = null
      return
    }

    var currentLaunchable = launchablePackages
    if (targetPackage !in currentLaunchable &&
      targetPackage !in FocusPolicy.CORE_SYSTEM_EXEMPTIONS &&
      targetPackage !in dynamicExemptPackages &&
      appsRepository.isPackageLaunchable(targetPackage)
    ) {
      currentLaunchable = currentLaunchable + targetPackage
      launchablePackages = currentLaunchable
    }

    val shouldBlock = FocusPolicy.shouldBlockPackage(
      packageName = targetPackage,
      blockerEnabled = settings.appBlockerEnabled,
      allowedPackages = settings.allowedPackages,
      launchablePackages = currentLaunchable,
      dynamicExemptPackages = dynamicExemptPackages,
      selfPackageName = packageName
    )

    if (!shouldBlock) return

    val now = SystemClock.elapsedRealtime()
    if (targetPackage == lastBlockedPackage && (now - lastBlockedElapsedMs) < BLOCK_DEBOUNCE_MS) {
      return
    }
    lastBlockedPackage = targetPackage
    lastBlockedElapsedMs = now

    preferences.incrementBlockedAppsToday()

    runCatching { performGlobalAction(GLOBAL_ACTION_HOME) }

    val appLabel = appsRepository.getAppLabel(targetPackage)
    val shieldIntent = Intent(this, ZenShieldActivity::class.java).apply {
      addFlags(
        Intent.FLAG_ACTIVITY_NEW_TASK or
          Intent.FLAG_ACTIVITY_CLEAR_TOP or
          Intent.FLAG_ACTIVITY_SINGLE_TOP or
          Intent.FLAG_ACTIVITY_NO_ANIMATION
      )
      putExtra(ZenShieldActivity.EXTRA_BLOCKED_APP_NAME, appLabel)
      putExtra(ZenShieldActivity.EXTRA_IS_PREVIEW, false)
    }
    startActivity(shieldIntent)
  }

  override fun onInterrupt() {
    // Servicio silencioso sin interrupciones sonoras ni hápticas.
  }

  private fun refreshPackageCache(force: Boolean) {
    val now = SystemClock.elapsedRealtime()
    if (!force && (now - lastCacheRefreshMs) < CACHE_TTL_MS && launchablePackages.isNotEmpty()) {
      return
    }
    lastCacheRefreshMs = now
    launchablePackages = appsRepository.getLaunchablePackageSet()
    dynamicExemptPackages = appsRepository.getDynamicSystemExemptPackages()
  }

  companion object {
    private const val CACHE_TTL_MS = 45_000L
    private const val BLOCK_DEBOUNCE_MS = 650L
    private const val SHADE_DEBOUNCE_MS = 500L

    @Volatile
    var isInCalmaSettings: Boolean = false
  }
}
