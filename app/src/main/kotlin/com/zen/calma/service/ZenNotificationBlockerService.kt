package com.zen.calma.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.zen.calma.data.ZenPreferences
import com.zen.calma.domain.NotificationFilterPolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Elimina al instante las notificaciones de todas las apps prohibidas
 * (tanto al llegar como al cambiar tu lista blanca o activar el bloqueo).
 */
class ZenNotificationBlockerService : NotificationListenerService() {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var settingsObserverJob: Job? = null

  @Volatile
  private var isConnected: Boolean = false

  override fun onListenerConnected() {
    super.onListenerConnected()
    isConnected = true
    activeInstance = this
    sweepProhibitedNotifications()

    settingsObserverJob?.cancel()
    settingsObserverJob = scope.launch {
      ZenPreferences.getInstance(applicationContext).settings.collect { settings ->
        if (isConnected && settings.notificationBlockerEnabled) {
          sweepProhibitedNotifications()
        }
      }
    }
  }

  override fun onListenerDisconnected() {
    isConnected = false
    settingsObserverJob?.cancel()
    if (activeInstance === this) {
      activeInstance = null
    }
    super.onListenerDisconnected()
  }

  override fun onNotificationPosted(sbn: StatusBarNotification?) {
    if (sbn == null) return
    val prefs = ZenPreferences.getInstance(applicationContext)
    val settings = prefs.currentSettings()

    val shouldCancel = NotificationFilterPolicy.shouldCancelNotification(
      packageName = sbn.packageName,
      category = sbn.notification?.category,
      isOngoing = sbn.isOngoing,
      blockerEnabled = settings.notificationBlockerEnabled,
      allowedPackages = settings.allowedPackages,
      selfPackageName = packageName
    )

    if (shouldCancel) {
      runCatching {
        cancelNotification(sbn.key)
        prefs.incrementBlockedNotificationsToday()
      }
    }
  }

  fun sweepProhibitedNotifications(): Int {
    if (!isConnected) return 0
    val prefs = ZenPreferences.getInstance(applicationContext)
    val settings = prefs.currentSettings()
    if (!settings.notificationBlockerEnabled) return 0

    val active = runCatching { activeNotifications }.getOrNull() ?: return 0
    var cleared = 0
    for (sbn in active) {
      val shouldCancel = NotificationFilterPolicy.shouldCancelNotification(
        packageName = sbn.packageName,
        category = sbn.notification?.category,
        isOngoing = sbn.isOngoing,
        blockerEnabled = settings.notificationBlockerEnabled,
        allowedPackages = settings.allowedPackages,
        selfPackageName = packageName
      )
      if (shouldCancel) {
        runCatching {
          cancelNotification(sbn.key)
          cleared++
        }
      }
    }
    return cleared
  }

  companion object {
    @Volatile
    private var activeInstance: ZenNotificationBlockerService? = null

    fun triggerImmediateSweep(): Int {
      return activeInstance?.sweepProhibitedNotifications() ?: 0
    }
  }
}
