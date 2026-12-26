package com.zen.calma.ui.focus

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zen.calma.domain.FocusTrackerLogic
import com.zen.calma.domain.ZenAmbientSound
import com.zen.calma.ui.CalmaUiState
import com.zen.calma.ui.components.ZenAnimatedBackground

@Composable
fun ZenFocusTimerScreen(
  uiState: CalmaUiState,
  onBack: () -> Unit,
  onSelectDuration: (Int) -> Unit,
  onSelectQuickDomino: (String) -> Unit,
  onStartOrPause: () -> Unit,
  onReset: () -> Unit,
  onCompleteDominoAndClose: () -> Unit,
  onDismissCompletion: () -> Unit,
  onCycleAmbientSound: () -> Unit
) {
  val timer = uiState.timer
  val tracker = uiState.tracker
  val settings = uiState.settings

  // Mantiene la pantalla encendida suavemente mientras el bloque de enfoque está activo
  val view = LocalView.current
  DisposableEffect(timer.isRunning) {
    val window = (view.context as? Activity)?.window
    if (timer.isRunning) {
      window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
    onDispose {
      window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
  }

  val ambientShortLabel = when (settings.ambientSound) {
    ZenAmbientSound.OFF -> "♪ Silencio"
    ZenAmbientSound.SOFT_RAIN -> "♪ Lluvia"
    ZenAmbientSound.ZEN_BREEZE -> "♪ Brisa"
    ZenAmbientSound.SOFT_BOWL -> "♪ Cuenco"
  }

  val progress = FocusTrackerLogic.timerProgress(timer.totalSeconds, timer.remainingSeconds)
  val countdownText = FocusTrackerLogic.formatCountdown(timer.remainingSeconds)

  val breathTransition = rememberInfiniteTransition(label = "timer_breath")
  val pulse by breathTransition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 4400, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "timer_pulse"
  )

  val primary = MaterialTheme.colorScheme.primary
  val outline = MaterialTheme.colorScheme.outline

  Box(modifier = Modifier.fillMaxSize()) {
    ZenAnimatedBackground(motion = settings.backgroundMotion)

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 28.dp, vertical = 18.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      // Cabecera
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        TextButton(onClick = onBack) {
          Text(
            text = "← Volver",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Text(
          text = "Bloque de Enfoque",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground
        )
        Text(
          text = ambientShortLabel,
          style = MaterialTheme.typography.labelMedium,
          color = if (settings.ambientSound == ZenAmbientSound.OFF) {
            MaterialTheme.colorScheme.onSurfaceVariant
          } else {
            primary
          },
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null
            ) { onCycleAmbientSound() }
            .padding(horizontal = 6.dp, vertical = 6.dp)
        )
      }

      // Centro: Tu dominó activo + anillo de tiempo zen
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(22.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text(
            text = "TU ÚNICO DOMINÓ AHORA",
            style = MaterialTheme.typography.labelMedium,
            color = primary
          )
          Text(
            text = tracker.dailyOneThing.ifBlank { "Enfoque absoluto en tu objetivo principal." },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
          )
        }

        // Anillo minimalista de cuenta regresiva con aura suave
        Box(
          modifier = Modifier.size(228.dp),
          contentAlignment = Alignment.Center
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 4.dp.toPx()
            val radius = (size.minDimension / 2f) - strokePx * 2f

            if (timer.isRunning) {
              drawCircle(
                color = primary.copy(alpha = 0.05f + 0.06f * pulse),
                radius = radius * (0.82f + 0.14f * pulse)
              )
            }

            drawCircle(
              color = outline,
              radius = radius,
              style = Stroke(width = strokePx)
            )

            drawArc(
              color = primary,
              startAngle = -90f,
              sweepAngle = 360f * progress,
              useCenter = false,
              style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
          }

          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = countdownText,
              style = MaterialTheme.typography.displayLarge,
              color = MaterialTheme.colorScheme.onBackground
            )
            Text(
              text = when {
                timer.justCompleted -> "Bloque completado"
                timer.isRunning -> "Sin distracciones"
                progress > 0f -> "En pausa"
                else -> "Modo Gary Keller"
              },
              style = MaterialTheme.typography.labelMedium,
              color = if (timer.isRunning || timer.justCompleted) primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        if (timer.justCompleted) {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, primary.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Text(
                text = "Gran trabajo. +${timer.selectedMinutes} min de foco profundo.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
              )
              Button(
                onClick = onCompleteDominoAndClose,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.fillMaxWidth()
              ) {
                Text("✓ Marcar mi dominó de hoy y volver", style = MaterialTheme.typography.labelLarge)
              }
              TextButton(onClick = onDismissCompletion) {
                Text(
                  text = "Hacer otro bloque",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          }
        } else {
          // Selector rápido de objetivo y duración cuando no está corriendo
          if (!timer.isRunning) {
            val quickPicks = listOf(
              "Autobús" to "Estudiar el carnet del autobús sin distracciones hoy.",
              "Backtesting" to "Avanzar el backtesting de las 2 estrategias que me quedan.",
              "Hybrid" to "Avanzar y cerrar módulos del curso de Hybrid hoy.",
              "Gym" to "Cumplir mi sesión de gym al máximo esfuerzo hoy."
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              quickPicks.forEach { (shortName, fullText) ->
                val active = tracker.dailyOneThing.equals(fullText, ignoreCase = true)
                Surface(
                  onClick = { onSelectQuickDomino(fullText) },
                  modifier = Modifier.weight(1f),
                  shape = RoundedCornerShape(9.dp),
                  color = if (active) primary.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                  border = BorderStroke(1.dp, if (active) primary else outline)
                ) {
                  Text(
                    text = shortName,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (active) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp)
                  )
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              listOf(25, 45, 60, 90).forEach { mins ->
                val selected = timer.selectedMinutes == mins
                Surface(
                  onClick = { onSelectDuration(mins) },
                  modifier = Modifier.weight(1f),
                  shape = RoundedCornerShape(10.dp),
                  color = if (selected) primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                  border = if (selected) null else BorderStroke(1.dp, outline)
                ) {
                  Text(
                    text = "${mins}m",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 10.dp)
                  )
                }
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            if (progress > 0f) {
              OutlinedButton(
                onClick = onReset,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, outline),
                modifier = Modifier.weight(1f)
              ) {
                Text(
                  text = "Reiniciar",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(vertical = 5.dp)
                )
              }
            }
            Button(
              onClick = onStartOrPause,
              shape = RoundedCornerShape(999.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
              ),
              modifier = Modifier.weight(if (progress > 0f) 1.5f else 1f)
            ) {
              Text(
                text = when {
                  timer.isRunning -> "Pausar bloque"
                  progress > 0f -> "Continuar"
                  else -> "Iniciar ${timer.selectedMinutes} min de enfoque"
                },
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(vertical = 5.dp)
              )
            }
          }
        }
      }

      // Pie tranquilo con minutos enfocados hoy
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = if (tracker.focusedMinutesToday > 0) {
            "Enfoque profundo acumulado hoy: ${tracker.focusedMinutesToday} min"
          } else {
            "Deja el móvil en la mesa y conquista tu bloque sin pausas."
          },
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
      }
    }
  }
}
