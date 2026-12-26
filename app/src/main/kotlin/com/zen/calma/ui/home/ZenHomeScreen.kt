package com.zen.calma.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zen.calma.domain.FocusTrackerLogic
import com.zen.calma.domain.HabitType
import com.zen.calma.domain.UserHabit
import com.zen.calma.domain.WinnerQuotes
import com.zen.calma.domain.ZenAmbientSound
import com.zen.calma.ui.CalmaUiState
import com.zen.calma.ui.components.BreathingStatusDot
import com.zen.calma.ui.components.MindfulHoldOverlay
import com.zen.calma.ui.components.ZenAnimatedBackground
import com.zen.calma.ui.focus.DominoPillRow
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun ZenHomeScreen(
  uiState: CalmaUiState,
  onLaunchApp: (String) -> Unit,
  onOpenSettings: (initialTab: Int) -> Unit,
  onRequestDefaultLauncher: () -> Unit,
  onOpenFocusHub: (initialTab: Int) -> Unit,
  onOpenFocusTimer: () -> Unit,
  onTapHabitQuick: (UserHabit) -> Unit,
  onDecrementHabitQuick: (UserHabit) -> Unit,
  onToggleDailyOneThing: () -> Unit,
  onNextQuote: () -> Unit,
  onWaterTouch: () -> Unit,
  onCycleAmbientSound: () -> Unit,
  onHoldUnlockedSound: () -> Unit,
  onRefreshDate: () -> Unit
) {
  var now by remember { mutableStateOf(LocalDateTime.now()) }
  var showHoldOverlay by remember { mutableStateOf(false) }
  val haptics = LocalHapticFeedback.current

  LaunchedEffect(Unit) {
    while (true) {
      now = LocalDateTime.now()
      val msToNextMinute = (60 - now.second) * 1000L - (now.nano / 1_000_000L)
      delay(msToNextMinute.coerceIn(500L, 60_000L))
    }
  }

  val settings = uiState.settings
  val tracker = uiState.tracker
  val timer = uiState.timer
  val protection = uiState.protectionStatus
  val requireHold = settings.holdToOpenSettings && protection.isAccessibilityEnabled

  // Cambio automático al cruzar la medianoche incluso si el launcher lleva días abierto
  val currentLocalDate = now.toLocalDate()
  LaunchedEffect(currentLocalDate, tracker.dateIso) {
    if (currentLocalDate.toString() != tracker.dateIso) {
      onRefreshDate()
    }
  }

  val spanish = remember { Locale.forLanguageTag("es") }
  val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm", spanish) }
  val dateFormatter = remember { DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", spanish) }
  val formattedDate = remember(currentLocalDate) {
    now.format(dateFormatter).replaceFirstChar { it.titlecase(spanish) }
  }

  val activeQuote = remember(currentLocalDate, tracker.quoteOffset, tracker.showDailyWinnerQuotes, settings.calmIntention) {
    if (tracker.showDailyWinnerQuotes) {
      WinnerQuotes.quoteForDay(currentLocalDate, tracker.quoteOffset)
    } else {
      settings.calmIntention
    }
  }

  val ambientShortLabel = when (settings.ambientSound) {
    ZenAmbientSound.OFF -> "♪ Silencio"
    ZenAmbientSound.SOFT_RAIN -> "♪ Lluvia"
    ZenAmbientSound.ZEN_BREEZE -> "♪ Brisa"
    ZenAmbientSound.SOFT_BOWL -> "♪ Cuenco"
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .pointerInput(Unit) {
        var totalDragX = 0f
        detectHorizontalDragGestures(
          onDragStart = { totalDragX = 0f },
          onHorizontalDrag = { _, dragAmount -> totalDragX += dragAmount },
          onDragEnd = {
            if (totalDragX < -120f) {
              onOpenFocusHub(0)
            }
          }
        )
      }
  ) {
    ZenAnimatedBackground(
      motion = settings.backgroundMotion,
      onWaterTouch = onWaterTouch
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 26.dp, vertical = 18.dp),
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      // 1. Reloj, fecha, estado silencioso y frase diaria de ganador (1 toque para rotar)
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Bottom
        ) {
          Column {
            Text(
              text = now.format(timeFormatter),
              style = MaterialTheme.typography.displayLarge,
              color = MaterialTheme.colorScheme.onBackground
            )
            Text(
              text = formattedDate,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }

          if (timer.isRunning) {
            Surface(
              onClick = onOpenFocusTimer,
              shape = RoundedCornerShape(999.dp),
              color = MaterialTheme.colorScheme.primary.copy(alpha = 0.20f),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                BreathingStatusDot()
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = FocusTrackerLogic.formatCountdown(timer.remainingSeconds),
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary
                )
              }
            }
          } else if (uiState.update.availableRelease != null) {
            Surface(
              onClick = { onOpenSettings(2) },
              shape = RoundedCornerShape(999.dp),
              color = MaterialTheme.colorScheme.primary.copy(alpha = 0.20f),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
            ) {
              Text(
                text = "↑ Actualizar ${uiState.update.availableRelease.versionLabel}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
              )
            }
          } else if (!protection.allProtectionsReady) {
            Surface(
              onClick = { onOpenSettings(1) },
              shape = RoundedCornerShape(999.dp),
              color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                BreathingStatusDot()
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Activar escudos (${protection.completedStepsCount}/4) →",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary
                )
              }
            }
          } else {
            Row(
              modifier = Modifier.padding(bottom = 4.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              BreathingStatusDot()
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (settings.callFilterEnabled) "Solo contactos" else "Enfoque",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }

        if (activeQuote.isNotBlank()) {
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = "“$activeQuote”",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.80f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(8.dp))
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
              ) {
                if (tracker.showDailyWinnerQuotes) onNextQuote()
              }
              .padding(vertical = 2.dp)
          )
        }

        if (!protection.isDefaultLauncher) {
          Spacer(modifier = Modifier.height(10.dp))
          Surface(
            onClick = onRequestDefaultLauncher,
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
              Text(
                text = "Fijar Calma como Launcher principal →",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
              )
              Text(
                text = "Sustituye tu inicio para no poder salirte con el botón Home.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 2. Tarjeta compacta «LO ÚNICO · HOY» (Gary Keller + acceso directo al Bloque de Enfoque)
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
          border = BorderStroke(
            width = 1.dp,
            color = if (tracker.dailyOneThingDone) {
              MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            } else {
              MaterialTheme.colorScheme.outline
            }
          ),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier
              .clickable { onOpenFocusHub(0) }
              .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "LO ÚNICO · HOY",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary
                )
                Surface(
                  onClick = onOpenFocusTimer,
                  shape = RoundedCornerShape(999.dp),
                  color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                ) {
                  Text(
                    text = if (timer.isRunning) {
                      "● ${FocusTrackerLogic.formatCountdown(timer.remainingSeconds)}"
                    } else {
                      "▶ Enfocar"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                  )
                }
              }

              Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                DominoPillRow(
                  total = tracker.weeklyMilestones.size,
                  filled = tracker.completedWeeklyCount
                )
                Text(
                  text = "${tracker.completedWeeklyCount}/${tracker.weeklyMilestones.size}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Text(
                text = tracker.dailyOneThing.ifBlank { "Define tu dominó de hoy →" },
                style = MaterialTheme.typography.bodyLarge.copy(
                  textDecoration = if (tracker.dailyOneThingDone) {
                    TextDecoration.LineThrough
                  } else {
                    TextDecoration.None
                  }
                ),
                color = if (tracker.dailyOneThingDone) {
                  MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                  MaterialTheme.colorScheme.onBackground
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
              )

              Surface(
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                  onToggleDailyOneThing()
                },
                shape = CircleShape,
                color = if (tracker.dailyOneThingDone) {
                  MaterialTheme.colorScheme.primary
                } else {
                  MaterialTheme.colorScheme.background.copy(alpha = 0.7f)
                },
                border = if (tracker.dailyOneThingDone) {
                  null
                } else {
                  BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                },
                modifier = Modifier.size(28.dp)
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = if (tracker.dailyOneThingDone) "✓" else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimary
                  )
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 3. Tracker rápido de tus hábitos configurables (1 toque; pulsación larga en contador resta -1)
        val habitRows = remember(tracker.habits) { tracker.habits.chunked(2) }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          habitRows.forEach { rowHabits ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              rowHabits.forEach { habit ->
                val chipLabel = when {
                  habit.type == HabitType.COUNTER ->
                    "${habit.shortLabel} ${habit.todayCount}/${habit.dailyGoal}"

                  habit.weeklyTarget > 0 -> {
                    val weekCount = FocusTrackerLogic.currentWeekCount(habit.historyDates, currentLocalDate)
                    "${habit.shortLabel} $weekCount/${habit.weeklyTarget}"
                  }

                  else -> habit.shortLabel
                }

                QuickHabitChip(
                  label = chipLabel,
                  done = habit.isDoneToday,
                  onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTapHabitQuick(habit)
                  },
                  onLongClick = if (habit.type == HabitType.COUNTER) {
                    {
                      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                      onDecrementHabitQuick(habit)
                    }
                  } else {
                    null
                  },
                  modifier = Modifier.weight(1f)
                )
              }
              if (rowHabits.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        }
      }

      // 4. Tus pocas apps permitidas (lista limpia y aireada)
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .padding(vertical = 12.dp),
        contentAlignment = Alignment.CenterStart
      ) {
        if (!uiState.isLoadingApps && uiState.allowedApps.isEmpty()) {
          Text(
            text = "Elige tus pocas apps esenciales en Ajustes.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.clickable { onOpenSettings(0) }
          )
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp)
          ) {
            items(
              items = uiState.allowedApps,
              key = { it.packageName }
            ) { app ->
              Text(
                text = app.label,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { onLaunchApp(app.packageName) }
                  .padding(vertical = 8.dp, horizontal = 2.dp)
              )
            }
          }
        }
      }

      // 5. Pie silencioso con resumen discreto opcional, Mi Enfoque, Sonido y Ajustes
      Column(modifier = Modifier.fillMaxWidth()) {
        if (settings.showQuietStats) {
          val statsText = buildString {
            append("${uiState.prohibitedCount} prohibidas")
            val blockedToday =
              settings.blockedAppsToday + settings.blockedNotificationsToday + settings.blockedCallsToday
            if (blockedToday > 0) append(" · $blockedToday bloqueos")
            if (tracker.focusedMinutesToday > 0) append(" · ${tracker.focusedMinutesToday}m foco")
          }
          Text(
            text = statsText,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
            modifier = Modifier.padding(bottom = 8.dp)
          )
        }

        HorizontalDivider(
          thickness = 0.5.dp,
          color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Mi Enfoque (${tracker.completedHabitsToday}/${tracker.totalHabits})",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
              ) {
                onOpenFocusHub(1)
              }
              .padding(horizontal = 4.dp, vertical = 4.dp)
          )

          Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = ambientShortLabel,
              style = MaterialTheme.typography.labelMedium,
              color = if (settings.ambientSound == ZenAmbientSound.OFF) {
                MaterialTheme.colorScheme.onSurfaceVariant
              } else {
                MaterialTheme.colorScheme.primary
              },
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(
                  interactionSource = remember { MutableInteractionSource() },
                  indication = null
                ) {
                  onCycleAmbientSound()
                }
                .padding(horizontal = 4.dp, vertical = 4.dp)
            )

            Text(
              text = "Ajustes",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(
                  interactionSource = remember { MutableInteractionSource() },
                  indication = null
                ) {
                  if (requireHold) {
                    showHoldOverlay = true
                  } else {
                    onOpenSettings(0)
                  }
                }
                .padding(horizontal = 4.dp, vertical = 4.dp)
            )
          }
        }
      }
    }

    if (showHoldOverlay) {
      MindfulHoldOverlay(
        holdSeconds = 4,
        onUnlocked = {
          showHoldOverlay = false
          onHoldUnlockedSound()
          onOpenSettings(0)
        },
        onDismiss = {
          showHoldOverlay = false
        }
      )
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickHabitChip(
  label: String,
  done: Boolean,
  onClick: () -> Unit,
  onLongClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val shape = RoundedCornerShape(12.dp)
  Surface(
    modifier = modifier
      .clip(shape)
      .combinedClickable(
        onClick = onClick,
        onLongClick = onLongClick
      ),
    shape = shape,
    color = if (done) {
      MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
    } else {
      MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
    },
    border = BorderStroke(
      width = 1.dp,
      color = if (done) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
      } else {
        MaterialTheme.colorScheme.outline
      }
    )
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 9.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = if (done) {
          MaterialTheme.colorScheme.primary
        } else {
          MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)
        },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = if (done) "✓" else "○",
        style = MaterialTheme.typography.labelMedium,
        color = if (done) {
          MaterialTheme.colorScheme.primary
        } else {
          MaterialTheme.colorScheme.onSurfaceVariant
        }
      )
    }
  }
}
