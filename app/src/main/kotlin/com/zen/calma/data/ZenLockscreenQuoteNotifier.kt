package com.zen.calma.data

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.zen.calma.MainActivity
import com.zen.calma.R
import com.zen.calma.domain.WinnerQuotes
import com.zen.calma.service.LockscreenQuoteReceiver
import java.time.LocalDate

/**
 * Muestra una tarjeta zen silenciosa y pública en la pantalla de bloqueo con
 * la Frase del Día, tu Lo Único de hoy y el botón «↻ Otra frase» para cambiarla
 * al instante sin desbloquear el teléfono.
 */
object ZenLockscreenQuoteNotifier {

  const val CHANNEL_ID = "calma_lockscreen_quote"
  const val NOTIFICATION_ID = 4108

  fun hasPostNotificationsPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun sync(context: Context) {
    val appCtx = context.applicationContext
    val settings = ZenPreferences.getInstance(appCtx).currentSettings()
    if (!settings.lockscreenQuoteCardEnabled || !hasPostNotificationsPermission(appCtx)) {
      cancel(appCtx)
      return
    }
    showOrUpdate(appCtx)
  }

  fun cancel(context: Context) {
    val nm = context.applicationContext.getSystemService(NotificationManager::class.java) ?: return
    runCatching { nm.cancel(NOTIFICATION_ID) }
  }

  private fun showOrUpdate(context: Context) {
    val nm = context.getSystemService(NotificationManager::class.java) ?: return
    ensureChannel(nm)

    val tracker = FocusTrackerPreferences.getInstance(context).refreshForToday()
    val settings = ZenPreferences.getInstance(context).currentSettings()

    val quote = if (tracker.showDailyWinnerQuotes) {
      WinnerQuotes.quoteForDay(LocalDate.now(), tracker.quoteOffset)
    } else {
      settings.calmIntention.ifBlank { WinnerQuotes.quoteForDay(LocalDate.now(), tracker.quoteOffset) }
    }

    val dominoLine = if (tracker.dailyOneThing.isNotBlank()) {
      val mark = if (tracker.dailyOneThingDone) "✓" else "○"
      "\n\nLo Único hoy: $mark ${tracker.dailyOneThing}"
    } else {
      ""
    }

    val openHomeIntent = Intent(context, MainActivity::class.java).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    }
    val openHomePending = PendingIntent.getActivity(
      context,
      100,
      openHomeIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val nextQuoteIntent = Intent(context, LockscreenQuoteReceiver::class.java).apply {
      action = LockscreenQuoteReceiver.ACTION_NEXT_QUOTE
    }
    val nextQuotePending = PendingIntent.getBroadcast(
      context,
      101,
      nextQuoteIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val title = if (tracker.dailyOneThing.isNotBlank() && tracker.dailyOneThingDone) {
      "Frase del día · Lo Único ✓"
    } else {
      "Frase del día"
    }

    val nextQuoteAction = NotificationCompat.Action.Builder(
      0,
      "↻ Otra frase",
      nextQuotePending
    )
      .setAuthenticationRequired(false)
      .setShowsUserInterface(false)
      .build()

    val builder = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_zen_quote_notif)
      .setContentTitle(title)
      .setContentText("“$quote”")
      .setStyle(
        NotificationCompat.BigTextStyle()
          .setBigContentTitle(title)
          .bigText("“$quote”$dominoLine")
      )
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .setCategory(NotificationCompat.CATEGORY_STATUS)
      .setOngoing(true)
      .setAutoCancel(false)
      .setSilent(true)
      .setOnlyAlertOnce(true)
      .setShowWhen(false)
      .setContentIntent(openHomePending)
      .addAction(nextQuoteAction)

    if (!tracker.dailyOneThingDone && tracker.dailyOneThing.isNotBlank()) {
      val completeDominoIntent = Intent(context, LockscreenQuoteReceiver::class.java).apply {
        action = LockscreenQuoteReceiver.ACTION_COMPLETE_DOMINO
      }
      val completeDominoPending = PendingIntent.getBroadcast(
        context,
        102,
        completeDominoIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )
      val completeDominoAction = NotificationCompat.Action.Builder(
        0,
        "✓ Dominó",
        completeDominoPending
      )
        .setAuthenticationRequired(false)
        .setShowsUserInterface(false)
        .build()
      builder.addAction(completeDominoAction)
    }

    runCatching {
      nm.notify(NOTIFICATION_ID, builder.build())
    }
  }

  private fun ensureChannel(nm: NotificationManager) {
    val existing = nm.getNotificationChannel(CHANNEL_ID)
    if (existing != null) return
    val channel = NotificationChannel(
      CHANNEL_ID,
      "Frase del día en bloqueo",
      NotificationManager.IMPORTANCE_DEFAULT
    ).apply {
      description = "Muestra tu frase motivadora y tu Lo Único en la pantalla de bloqueo con botón para cambiar de frase sin sonido."
      setShowBadge(false)
      enableLights(false)
      enableVibration(false)
      setSound(null, null)
      lockscreenVisibility = Notification.VISIBILITY_PUBLIC
    }
    nm.createNotificationChannel(channel)
  }
}
