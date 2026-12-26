package com.zen.calma.data

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import com.zen.calma.domain.ZenThemeMode

/**
 * Genera y aplica un fondo zen OLED / Papel Zen limpio directamente a la
 * pantalla de bloqueo y al fondo del sistema Android (en 1 toque).
 */
object ZenWallpaperHelper {

  fun applyZenWallpaper(context: Context, themeMode: ZenThemeMode): Boolean {
    return runCatching {
      val usePaper = themeMode == ZenThemeMode.PAPER_ZEN
      val width = 1080
      val height = 2400
      val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(bitmap)

      val bgColor = if (usePaper) Color.parseColor("#F4F1EA") else Color.parseColor("#0B0C0C")
      val accentColor = if (usePaper) Color.parseColor("#4C6A5B") else Color.parseColor("#9CB8A8")
      canvas.drawColor(bgColor)

      // Halo suave en la zona superior derecha
      val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
          width * 0.78f,
          height * 0.26f,
          width * 0.85f,
          Color.argb(if (usePaper) 26 else 32, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)),
          Color.TRANSPARENT,
          Shader.TileMode.CLAMP
        )
      }
      canvas.drawCircle(width * 0.78f, height * 0.26f, width * 0.85f, glowPaint)

      // Ondas concéntricas zen muy delicadas
      val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.6f
      }
      val radii = listOf(width * 0.24f, width * 0.44f, width * 0.66f)
      val alphas = listOf(42, 26, 14)
      radii.forEachIndexed { idx, r ->
        ringPaint.color = Color.argb(alphas[idx], Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        canvas.drawCircle(width * 0.78f, height * 0.26f, r, ringPaint)
      }

      // Segundo conjunto tenue abajo a la izquierda
      ringPaint.color = Color.argb(18, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
      canvas.drawCircle(width * 0.18f, height * 0.82f, width * 0.30f, ringPaint)
      ringPaint.color = Color.argb(10, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
      canvas.drawCircle(width * 0.18f, height * 0.82f, width * 0.48f, ringPaint)

      val wm = WallpaperManager.getInstance(context.applicationContext)
      wm.setBitmap(bitmap, null, true, WallpaperManager.FLAG_LOCK or WallpaperManager.FLAG_SYSTEM)
      bitmap.recycle()
      true
    }.getOrDefault(false)
  }
}
