package com.zen.calma.data

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings

/**
 * Gestiona el modo "Silencio Zen" (No Molestar prioritario de Android):
 * - Por defecto (hideAllOnLockscreen = false): suprime banners emergentes y luces molestas,
 *   pero DEJA visibles en la pantalla de bloqueo tus notificaciones permitidas y el reproductor
 *   multimedia, mientras ZenNotificationBlockerService elimina todas las apps prohibidas.
 * - En modo ocultación total (hideAllOnLockscreen = true): oculta también iconos y lista en bloqueo.
 */
object ZenDndHelper {

  fun hasDndAccess(context: Context): Boolean {
    val nm = context.getSystemService(NotificationManager::class.java) ?: return false
    return runCatching { nm.isNotificationPolicyAccessGranted }.getOrDefault(false)
  }

  fun createDndAccessSettingsIntent(): Intent {
    return Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
  }

  fun applyZenSilence(
    context: Context,
    enabled: Boolean,
    hideAllOnLockscreen: Boolean = false
  ) {
    val nm = context.getSystemService(NotificationManager::class.java) ?: return
    if (!hasDndAccess(context)) return

    runCatching {
      if (enabled) {
        val suppressedVisualEffects = if (hideAllOnLockscreen) {
          NotificationManager.Policy.SUPPRESSED_EFFECT_FULL_SCREEN_INTENT or
            NotificationManager.Policy.SUPPRESSED_EFFECT_LIGHTS or
            NotificationManager.Policy.SUPPRESSED_EFFECT_PEEK or
            NotificationManager.Policy.SUPPRESSED_EFFECT_STATUS_BAR or
            NotificationManager.Policy.SUPPRESSED_EFFECT_BADGE or
            NotificationManager.Policy.SUPPRESSED_EFFECT_AMBIENT or
            NotificationManager.Policy.SUPPRESSED_EFFECT_NOTIFICATION_LIST
        } else {
          // Mantiene visibles en pantalla de bloqueo el reproductor y las notificaciones que tú permitas
          NotificationManager.Policy.SUPPRESSED_EFFECT_FULL_SCREEN_INTENT or
            NotificationManager.Policy.SUPPRESSED_EFFECT_LIGHTS or
            NotificationManager.Policy.SUPPRESSED_EFFECT_PEEK or
            NotificationManager.Policy.SUPPRESSED_EFFECT_BADGE
        }

        val policy = NotificationManager.Policy(
          NotificationManager.Policy.PRIORITY_CATEGORY_CALLS or
            NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS or
            NotificationManager.Policy.PRIORITY_CATEGORY_MEDIA or
            NotificationManager.Policy.PRIORITY_CATEGORY_SYSTEM,
          NotificationManager.Policy.PRIORITY_SENDERS_CONTACTS,
          NotificationManager.Policy.PRIORITY_SENDERS_CONTACTS,
          suppressedVisualEffects
        )
        nm.notificationPolicy = policy
        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
      } else {
        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
      }
    }
  }
}
