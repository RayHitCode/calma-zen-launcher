package com.zen.calma.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.zen.calma.domain.ZenBackgroundMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

private data class TouchRipple(
  val center: Offset,
  val createdAtMs: Long
)

private data class RainDropSeed(
  val xFraction: Float,
  val phaseOffset: Float,
  val speedFactor: Float,
  val lengthDp: Float,
  val alphaFactor: Float
)

/**
 * Fondo zen animado muy sutil y relajante (Ondas de agua, Niebla, Lluvia o Liso).
 * Tocar cualquier espacio vacío en Ondas genera una onda tranquila bajo el dedo.
 */
@Composable
fun ZenAnimatedBackground(
  motion: ZenBackgroundMotion,
  modifier: Modifier = Modifier,
  onWaterTouch: (() -> Unit)? = null
) {
  val primary = MaterialTheme.colorScheme.primary
  val onBackground = MaterialTheme.colorScheme.onBackground

  if (motion == ZenBackgroundMotion.STILL) {
    Box(modifier = modifier.fillMaxSize())
    return
  }

  val transition = rememberInfiniteTransition(label = "zen_bg_motion")
  val slowCycle by transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 16_000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "slow_cycle"
  )
  val mediumCycle by transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 9_500, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "medium_cycle"
  )

  val touchRipples = remember { mutableStateListOf<TouchRipple>() }
  var frameClockMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

  LaunchedEffect(touchRipples.size) {
    while (touchRipples.isNotEmpty()) {
      frameClockMs = System.currentTimeMillis()
      touchRipples.removeAll { (frameClockMs - it.createdAtMs) > 2_600L }
      delay(16L)
    }
  }

  val rainSeeds = remember {
    List(18) { idx ->
      RainDropSeed(
        xFraction = ((idx * 37 + 11) % 96) / 100f + 0.02f,
        phaseOffset = ((idx * 53) % 100) / 100f,
        speedFactor = 0.72f + ((idx * 17) % 5) * 0.12f,
        lengthDp = 24f + ((idx * 23) % 28),
        alphaFactor = 0.45f + ((idx * 13) % 5) * 0.11f
      )
    }
  }

  val interactiveModifier = if (motion == ZenBackgroundMotion.WATER_RIPPLES && onWaterTouch != null) {
    modifier
      .fillMaxSize()
      .pointerInput(motion) {
        detectTapGestures { tapOffset ->
          touchRipples.add(TouchRipple(center = tapOffset, createdAtMs = System.currentTimeMillis()))
          if (touchRipples.size > 6) {
            touchRipples.removeAt(0)
          }
          onWaterTouch()
        }
      }
  } else {
    modifier.fillMaxSize()
  }

  Canvas(modifier = interactiveModifier) {
    val w = size.width
    val h = size.height

    when (motion) {
      ZenBackgroundMotion.WATER_RIPPLES -> {
        // Resplandor orgánico muy suave en la esquina superior derecha
        val driftX = w * (0.76f + 0.06f * sin(2.0 * PI * slowCycle).toFloat())
        val driftY = h * (0.24f + 0.05f * cos(2.0 * PI * slowCycle).toFloat())

        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(primary.copy(alpha = 0.09f), Color.Transparent),
            center = Offset(driftX, driftY),
            radius = w * 0.75f
          ),
          radius = w * 0.75f,
          center = Offset(driftX, driftY)
        )

        // Tres ondas concéntricas lentas como agua en calma
        val rippleOrigin = Offset(w * 0.80f, h * 0.28f)
        val maxRadius = w * 0.92f
        val strokeWidth = 1.15.dp.toPx()

        for (i in 0 until 3) {
          val phase = (slowCycle + i / 3f) % 1f
          val radius = maxRadius * (0.08f + 0.92f * phase)
          val alpha = sin(PI * phase).toFloat() * 0.16f
          drawCircle(
            color = primary.copy(alpha = alpha),
            radius = radius,
            center = rippleOrigin,
            style = Stroke(width = strokeWidth)
          )
        }

        // Segunda fuente de ondas muy tenues abajo a la izquierda
        val lowerOrigin = Offset(w * 0.16f, h * 0.84f)
        for (i in 0 until 2) {
          val phase = (mediumCycle + i * 0.5f) % 1f
          val radius = w * 0.52f * (0.10f + 0.90f * phase)
          val alpha = sin(PI * phase).toFloat() * 0.09f
          drawCircle(
            color = onBackground.copy(alpha = alpha),
            radius = radius,
            center = lowerOrigin,
            style = Stroke(width = 0.9.dp.toPx())
          )
        }

        // Ondas interactivas donde el usuario toca suavemente
        val nowMs = frameClockMs
        for (ripple in touchRipples) {
          val progress = ((nowMs - ripple.createdAtMs) / 2_600f).coerceIn(0f, 1f)
          val ease = 1f - (1f - progress) * (1f - progress)
          val radius = w * 0.42f * ease
          val alpha = (1f - progress) * 0.28f
          drawCircle(
            color = primary.copy(alpha = alpha),
            radius = radius,
            center = ripple.center,
            style = Stroke(width = 1.4.dp.toPx())
          )
          if (progress > 0.15f) {
            val innerProgress = ((progress - 0.15f) / 0.85f).coerceIn(0f, 1f)
            drawCircle(
              color = primary.copy(alpha = (1f - innerProgress) * 0.14f),
              radius = w * 0.26f * innerProgress,
              center = ripple.center,
              style = Stroke(width = 1.0.dp.toPx())
            )
          }
        }
      }

      ZenBackgroundMotion.SOFT_MIST -> {
        val c1 = Offset(
          x = w * (0.28f + 0.22f * sin(2.0 * PI * slowCycle).toFloat()),
          y = h * (0.22f + 0.10f * cos(2.0 * PI * slowCycle).toFloat())
        )
        val c2 = Offset(
          x = w * (0.78f - 0.20f * cos(2.0 * PI * slowCycle).toFloat()),
          y = h * (0.76f - 0.12f * sin(2.0 * PI * slowCycle).toFloat())
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(primary.copy(alpha = 0.14f), Color.Transparent),
            center = c1,
            radius = w * 0.95f
          ),
          radius = w * 0.95f,
          center = c1
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(primary.copy(alpha = 0.10f), Color.Transparent),
            center = c2,
            radius = w * 0.85f
          ),
          radius = w * 0.85f,
          center = c2
        )
      }

      ZenBackgroundMotion.GENTLE_RAIN -> {
        // Niebla sutil en la parte superior
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(primary.copy(alpha = 0.07f), Color.Transparent),
            center = Offset(w * 0.5f, h * 0.12f),
            radius = w * 0.9f
          ),
          radius = w * 0.9f,
          center = Offset(w * 0.5f, h * 0.12f)
        )

        val strokePx = 1.1.dp.toPx()
        for (seed in rainSeeds) {
          val travel = ((mediumCycle * seed.speedFactor) + seed.phaseOffset) % 1f
          val yStart = -seed.lengthDp.dp.toPx() + travel * (h + seed.lengthDp.dp.toPx() * 2f)
          val x = w * seed.xFraction
          val len = seed.lengthDp.dp.toPx()
          val edgeFade = sin(PI * travel).toFloat()
          val alpha = 0.18f * seed.alphaFactor * edgeFade

          drawLine(
            color = primary.copy(alpha = alpha),
            start = Offset(x, yStart),
            end = Offset(x - 2.dp.toPx(), yStart + len),
            strokeWidth = strokePx,
            cap = StrokeCap.Round
          )
        }
      }

      ZenBackgroundMotion.STILL -> Unit
    }
  }
}
