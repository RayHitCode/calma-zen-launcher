package com.zen.calma.service

import android.app.Notification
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
 * Filtra al instante las notificaciones de las apps no permitidas,
 * respetando tus apps de notificaciones elegidas, llamadas, alarmas
 * y el reproductor multimedia en pantalla de bloqueo y cortina.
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
      isMediaPlayback = isMediaNotification(sbn),
      allowMediaNotifications = settings.allowMediaNotifications,
      blockerEnabled = settings.notificationBlockerEnabled,
      allowedPackages = settings.effectiveNotificationAllowedPackages,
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
        isMediaPlayback = isMediaNotification(sbn),
        allowMediaNotifications = settings.allowMediaNotifications,
        blockerEnabled = settings.notificationBlockerEnabled,
        allowedPackages = settings.effectiveNotificationAllowedPackages,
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

  private fun isMediaNotification(sbn: StatusBarNotification): Boolean {
    val notification = sbn.notification ?: return false
    if (notification.category == Notification.CATEGORY_TRANSPORT) return true
    val extras = notification.extras ?: return false
    return extras.containsKey(Notification.EXTRA_MEDIA_SESSION)
  }

  companion object {
    @Volatile
    private var activeInstance: ZenNotificationBlockerService? = null

    fun triggerImmediateSweep(): Int {
      return activeInstance?.sweepProhibitedNotifications() ?: 0
    }
  }
}
