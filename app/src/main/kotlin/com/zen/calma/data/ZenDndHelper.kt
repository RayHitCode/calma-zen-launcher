package com.zen.calma.data

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings

/**
 * Gestiona el modo "Silencio Zen" (No Molestar prioritario de Android):
 * silencia avisos emergentes, pantallas encendidas y vibraciones de apps distractoras,
 * dejando pasar únicamente llamadas de tus contactos guardados, alarmas y multimedia.
 */
object ZenDndHelper {

  fun hasDndAccess(context: Context): Boolean {
    val nm = context.getSystemService(NotificationManager::class.java) ?: return false
    return runCatching { nm.isNotificationPolicyAccessGranted }.getOrDefault(false)
  }

  fun createDndAccessSettingsIntent(): Intent {
    return Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
  }

  fun applyZenSilence(context: Context, enabled: Boolean) {
    val nm = context.getSystemService(NotificationManager::class.java) ?: return
    if (!hasDndAccess(context)) return

    runCatching {
      if (enabled) {
        val policy = NotificationManager.Policy(
          NotificationManager.Policy.PRIORITY_CATEGORY_CALLS or
            NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS or
            NotificationManager.Policy.PRIORITY_CATEGORY_MEDIA or
            NotificationManager.Policy.PRIORITY_CATEGORY_SYSTEM,
          NotificationManager.Policy.PRIORITY_SENDERS_CONTACTS,
          NotificationManager.Policy.PRIORITY_SENDERS_CONTACTS,
          NotificationManager.Policy.SUPPRESSED_EFFECT_PEEK or
            NotificationManager.Policy.SUPPRESSED_EFFECT_LIGHTS or
            NotificationManager.Policy.SUPPRESSED_EFFECT_AMBIENT or
            NotificationManager.Policy.SUPPRESSED_EFFECT_SCREEN_ON
        )
        nm.notificationPolicy = policy
        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
      } else {
        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
      }
    }
  }
}
