package com.zen.calma.data

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.zen.calma.domain.FocusTrackerLogic
import com.zen.calma.domain.FocusTrackerState
import com.zen.calma.domain.HabitType
import com.zen.calma.domain.WinnerQuotes
import com.zen.calma.domain.ZenThemeMode
import java.time.LocalDate

/**
 * Genera y aplica un fondo zen OLED / Papel Zen limpio al sistema y una
 * pantalla de bloqueo dinámica con la Frase del Día en gran protagonismo,
 * tu Lo Único de hoy y tus hábitos pendientes — dejando libre toda la mitad
 * superior para el reloj nativo, el reproductor multimedia y tus notificaciones permitidas.
 */
object ZenWallpaperHelper {

  fun applyZenWallpaper(
    context: Context,
    themeMode: ZenThemeMode,
    tracker: FocusTrackerState? = null,
    lockScreenOnly: Boolean = false
  ): Boolean {
    return runCatching {
      val usePaper = themeMode == ZenThemeMode.PAPER_ZEN
      val wm = WallpaperManager.getInstance(context.applicationContext)

      if (!lockScreenOnly) {
        val homeBmp = renderBaseWallpaper(usePaper)
        wm.setBitmap(homeBmp, null, true, WallpaperManager.FLAG_SYSTEM)
        homeBmp.recycle()
      }

      val lockBmp = renderLockScreenWallpaper(usePaper, tracker)
      wm.setBitmap(lockBmp, null, true, WallpaperManager.FLAG_LOCK)
      lockBmp.recycle()
      true
    }.getOrDefault(false)
  }

  private fun renderBaseWallpaper(usePaper: Boolean): Bitmap {
    val width = 1080
    val height = 2400
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val bgColor = if (usePaper) Color.parseColor("#F4F1EA") else Color.parseColor("#0B0C0C")
    val accentColor = if (usePaper) Color.parseColor("#4C6A5B") else Color.parseColor("#9CB8A8")
    canvas.drawColor(bgColor)

    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = RadialGradient(
        width * 0.78f,
        height * 0.24f,
        width * 0.85f,
        Color.argb(if (usePaper) 24 else 30, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)),
        Color.TRANSPARENT,
        Shader.TileMode.CLAMP
      )
    }
    canvas.drawCircle(width * 0.78f, height * 0.24f, width * 0.85f, glowPaint)

    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 2.4f
    }
    listOf(width * 0.24f to 40, width * 0.44f to 24, width * 0.66f to 12).forEach { (r, alpha) ->
      ringPaint.color = Color.argb(alpha, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
      canvas.drawCircle(width * 0.78f, height * 0.24f, r, ringPaint)
    }

    return bitmap
  }

  private fun renderLockScreenWallpaper(
    usePaper: Boolean,
    tracker: FocusTrackerState?
  ): Bitmap {
    val bitmap = renderBaseWallpaper(usePaper)
    if (tracker == null) return bitmap

    val canvas = Canvas(bitmap)
    val width = bitmap.width
    val padX = 88f
    val contentWidth = (width - padX * 2).toInt()

    val fgColor = if (usePaper) Color.parseColor("#23221F") else Color.parseColor("#EAE7E1")
    val mutedColor = if (usePaper) Color.parseColor("#726D64") else Color.parseColor("#8B938E")
    val accentColor = if (usePaper) Color.parseColor("#4C6A5B") else Color.parseColor("#9CB8A8")
    val cardColor = if (usePaper) Color.argb(225, 235, 230, 220) else Color.argb(215, 19, 22, 21)
    val borderColor = if (usePaper) Color.parseColor("#D5CEC2") else Color.parseColor("#252A28")

    val today = LocalDate.now()
    val quote = WinnerQuotes.quoteForDay(today, tracker.quoteOffset)

    // Posicionamos el bloque editorial en la mitad inferior (1310..2090 px),
    // dejando completamente libre la mitad superior para el reloj, el reproductor y notificaciones permitidas.
    val cardTop = 1320f
    val cardRect = RectF(padX - 24f, cardTop, width - padX + 24f, 2090f)
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardColor }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = borderColor
      style = Paint.Style.STROKE
      strokeWidth = 2f
    }
    canvas.drawRoundRect(cardRect, 42f, 42f, cardPaint)
    canvas.drawRoundRect(cardRect, 42f, 42f, borderPaint)

    // Barra vertical salvia junto a la frase
    val accentBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
    var cursorY = cardTop + 56f

    val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accentColor
      textSize = 28f
      letterSpacing = 0.14f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    canvas.drawText("FRASE DEL DÍA", padX + 26f, cursorY, labelPaint)
    cursorY += 34f

    val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = fgColor
      textSize = 46f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val quoteLayout = StaticLayout.Builder
      .obtain("“$quote”", 0, quote.length + 2, quotePaint, contentWidth - 40)
      .setAlignment(Layout.Alignment.ALIGN_NORMAL)
      .setLineSpacing(10f, 1.0f)
      .setMaxLines(4)
      .build()

    canvas.drawRoundRect(
      RectF(padX + 10f, cursorY + 4f, padX + 18f, cursorY + quoteLayout.height.toFloat()),
      6f,
      6f,
      accentBarPaint
    )
    canvas.save()
    canvas.translate(padX + 34f, cursorY)
    quoteLayout.draw(canvas)
    canvas.restore()
    cursorY += quoteLayout.height + 54f

    // Separador fino
    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = borderColor
      strokeWidth = 2f
    }
    canvas.drawLine(padX + 10f, cursorY, width - padX - 10f, cursorY, linePaint)
    cursorY += 48f

    // Tu Lo Único de hoy
    canvas.drawText("LO ÚNICO · HOY", padX + 10f, cursorY, labelPaint)
    cursorY += 28f

    val taskPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = if (tracker.dailyOneThingDone) mutedColor else fgColor
      textSize = 36f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val dominoPrefix = if (tracker.dailyOneThingDone) "✓ " else "○ "
    val dominoLine = dominoPrefix + tracker.dailyOneThing.ifBlank { "Enfoque en tu prioridad del día" }
    val dominoLayout = StaticLayout.Builder
      .obtain(dominoLine, 0, dominoLine.length, taskPaint, contentWidth - 20)
      .setMaxLines(2)
      .setLineSpacing(6f, 1.0f)
      .build()
    canvas.save()
    canvas.translate(padX + 10f, cursorY)
    dominoLayout.draw(canvas)
    canvas.restore()
    cursorY += dominoLayout.height + 44f

    // Tus hábitos de hoy
    val habitsSummary = tracker.habits.joinToString("   ·   ") { habit ->
      val mark = if (habit.isDoneToday) "✓" else "○"
      when {
        habit.type == HabitType.COUNTER -> "$mark ${habit.shortLabel} ${habit.todayCount}/${habit.dailyGoal}"
        habit.weeklyTarget > 0 -> {
          val w = FocusTrackerLogic.currentWeekCount(habit.historyDates, today)
          "$mark ${habit.shortLabel} $w/${habit.weeklyTarget}"
        }
        else -> "$mark ${habit.shortLabel}"
      }
    }

    val habitsPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = mutedColor
      textSize = 31f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val habitsLayout = StaticLayout.Builder
      .obtain(habitsSummary, 0, habitsSummary.length, habitsPaint, contentWidth - 20)
      .setMaxLines(3)
      .setLineSpacing(10f, 1.0f)
      .build()
    canvas.save()
    canvas.translate(padX + 10f, cursorY)
    habitsLayout.draw(canvas)
    canvas.restore()

    return bitmap
  }
}
