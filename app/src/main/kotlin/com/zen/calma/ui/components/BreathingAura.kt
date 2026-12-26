package com.zen.calma.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun BreathingAura(
  modifier: Modifier = Modifier,
  size: Dp = 148.dp,
  showBreathCue: Boolean = true
) {
  val primary = MaterialTheme.colorScheme.primary
  val muted = MaterialTheme.colorScheme.onSurfaceVariant

  val transition = rememberInfiniteTransition(label = "zen_breath")
  val breathProgress by transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "breath_scale"
  )

  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Canvas(modifier = Modifier.size(size)) {
      val maxR = this.size.minDimension / 2f
      val outerR = maxR * (0.68f + 0.28f * breathProgress)
      val midR = maxR * (0.45f + 0.22f * breathProgress)
      val coreR = maxR * (0.10f + 0.04f * breathProgress)

      drawCircle(
        color = primary.copy(alpha = 0.08f + 0.08f * breathProgress),
        radius = outerR
      )
      drawCircle(
        color = primary.copy(alpha = 0.28f + 0.22f * breathProgress),
        radius = midR,
        style = Stroke(width = 1.5.dp.toPx())
      )
      drawCircle(
        color = primary.copy(alpha = 0.85f),
        radius = coreR
      )
    }

    if (showBreathCue) {
      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = if (breathProgress > 0.5f) "Inhala despacio" else "Exhala despacio",
        style = MaterialTheme.typography.labelMedium,
        color = muted
      )
    }
  }
}

@Composable
fun BreathingStatusDot(modifier: Modifier = Modifier) {
  val primary = MaterialTheme.colorScheme.primary
  val transition = rememberInfiniteTransition(label = "dot_breath")
  val alpha by transition.animateFloat(
    initialValue = 0.35f,
    targetValue = 0.95f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "dot_alpha"
  )

  Canvas(modifier = modifier.size(7.dp)) {
    drawCircle(color = primary.copy(alpha = alpha))
  }
}

@Composable
fun MindfulHoldOverlay(
  holdSeconds: Int = 4,
  onUnlocked: () -> Unit,
  onDismiss: () -> Unit
) {
  var isHolding by remember { mutableStateOf(false) }
  var progress by remember { mutableFloatStateOf(0f) }

  LaunchedEffect(isHolding) {
    if (!isHolding) {
      progress = 0f
      return@LaunchedEffect
    }
    val totalMs = holdSeconds * 1000L
    val stepMs = 32L
    var elapsed = 0L
    while (isHolding && elapsed < totalMs) {
      delay(stepMs)
      elapsed += stepMs
      progress = (elapsed.toFloat() / totalMs).coerceIn(0f, 1f)
    }
    if (isHolding && progress >= 1f) {
      onUnlocked()
    }
  }

  val primary = MaterialTheme.colorScheme.primary
  val outline = MaterialTheme.colorScheme.outline

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
      .padding(horizontal = 32.dp),
    contentAlignment = Alignment.Center
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
      Text(
        text = "Pausa consciente",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground
      )

      Text(
        text = if (isHolding) {
          "Respira despacio…"
        } else {
          "Mantén pulsado el círculo $holdSeconds segundos para abrir los ajustes."
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
      )

      Box(
        modifier = Modifier
          .size(144.dp)
          .pointerInput(Unit) {
            awaitEachGesture {
              awaitFirstDown(requireUnconsumed = false)
              isHolding = true
              waitForUpOrCancellation()
              isHolding = false
            }
          },
        contentAlignment = Alignment.Center
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val stroke = 3.dp.toPx()
          drawCircle(
            color = outline,
            style = Stroke(width = stroke)
          )
          if (progress > 0f) {
            drawCircle(
              color = primary.copy(alpha = 0.14f * progress),
              radius = (size.minDimension / 2f) * (0.5f + 0.5f * progress)
            )
            drawArc(
              color = primary,
              startAngle = -90f,
              sweepAngle = 360f * progress,
              useCenter = false,
              style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
          }
        }
        Text(
          text = if (isHolding) "${((1f - progress) * holdSeconds).toInt() + 1}s" else "Mantén",
          style = MaterialTheme.typography.labelLarge,
          color = if (isHolding) primary else MaterialTheme.colorScheme.onBackground
        )
      }

      TextButton(onClick = onDismiss) {
        Text(
          text = "Seguir en calma",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }
}
