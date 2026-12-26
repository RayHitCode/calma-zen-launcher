package com.zen.calma.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.zen.calma.data.ZenPreferences
import com.zen.calma.domain.NotificationFilterPolicy

/**
 * Elimina al instante las notificaciones de todas las apps prohibidas
 * (fuera de tu lista blanca), respetando llamadas, alarmas y apps permitidas.
 */
class ZenNotificationBlockerService : NotificationListenerService() {

  override fun onListenerConnected() {
    super.onListenerConnected()
    sweepProhibitedNotifications()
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

  private fun sweepProhibitedNotifications() {
    val prefs = ZenPreferences.getInstance(applicationContext)
    val settings = prefs.currentSettings()
    if (!settings.notificationBlockerEnabled) return

    val active = runCatching { activeNotifications }.getOrNull() ?: return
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
        runCatching { cancelNotification(sbn.key) }
      }
    }
  }
}
