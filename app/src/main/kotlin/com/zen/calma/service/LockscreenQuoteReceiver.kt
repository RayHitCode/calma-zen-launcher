package com.zen.calma.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.zen.calma.data.FocusTrackerPreferences
import com.zen.calma.data.ZenLockscreenQuoteNotifier
import com.zen.calma.data.ZenPreferences
import com.zen.calma.data.ZenWallpaperHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Permite cambiar la frase del día o marcar tu dominó directamente desde
 * la pantalla de bloqueo sin desbloquear el móvil, y restaura la tarjeta tras reiniciar.
 */
class LockscreenQuoteReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context?, intent: Intent?) {
    if (context == null || intent == null) return
    val appCtx = context.applicationContext

    when (intent.action) {
      ACTION_NEXT_QUOTE -> {
        val trackerPrefs = FocusTrackerPreferences.getInstance(appCtx)
        if (!trackerPrefs.refreshForToday().showDailyWinnerQuotes) {
          trackerPrefs.setShowDailyWinnerQuotes(true)
        }
        trackerPrefs.nextWinnerQuote()
        ZenLockscreenQuoteNotifier.sync(appCtx)
        refreshWallpaperAsync(appCtx)
      }

      ACTION_COMPLETE_DOMINO -> {
        val trackerPrefs = FocusTrackerPreferences.getInstance(appCtx)
        if (!trackerPrefs.refreshForToday().dailyOneThingDone) {
          trackerPrefs.toggleDailyOneThingDone()
        }
        ZenLockscreenQuoteNotifier.sync(appCtx)
        refreshWallpaperAsync(appCtx)
      }

      Intent.ACTION_BOOT_COMPLETED,
      Intent.ACTION_MY_PACKAGE_REPLACED -> {
        ZenLockscreenQuoteNotifier.sync(appCtx)
      }
    }
  }

  private fun refreshWallpaperAsync(appCtx: Context) {
    val settings = ZenPreferences.getInstance(appCtx).currentSettings()
    if (!settings.dynamicLockscreenWallpaper) return

    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        ZenWallpaperHelper.applyZenWallpaper(
          context = appCtx,
          themeMode = settings.themeMode,
          tracker = FocusTrackerPreferences.getInstance(appCtx).refreshForToday(),
          lockScreenOnly = true
        )
      } finally {
        pendingResult.finish()
      }
    }
  }

  companion object {
    const val ACTION_NEXT_QUOTE = "com.zen.calma.ACTION_NEXT_LOCKSCREEN_QUOTE"
    const val ACTION_COMPLETE_DOMINO = "com.zen.calma.ACTION_COMPLETE_LOCKSCREEN_DOMINO"
  }
}
