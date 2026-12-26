package com.zen.calma.ui.focus

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.zen.calma.domain.FocusTrackerLogic
import com.zen.calma.domain.FocusTrackerState
import com.zen.calma.domain.HabitTemplate
import com.zen.calma.domain.HabitType
import com.zen.calma.domain.UserHabit
import com.zen.calma.domain.WeeklyMilestone
import com.zen.calma.domain.WinnerQuotes
import com.zen.calma.ui.CalmaUiState
import com.zen.calma.ui.components.ZenAnimatedBackground
import java.time.LocalDate

@Composable
fun ZenFocusHubScreen(
  uiState: CalmaUiState,
  initialTab: Int = 0,
  onBack: () -> Unit,
  onTapHabit: (UserHabit) -> Unit,
  onDecrementHabit: (UserHabit) -> Unit,
  onAddCustomHabit: (name: String, type: HabitType, dailyGoal: Int, unit: String, weeklyTarget: Int) -> Unit,
  onToggleHabitTemplate: (HabitTemplate) -> Unit,
  onUpdateHabitGoal: (UserHabit, Int) -> Unit,
  onRemoveHabit: (String) -> Unit,
  onChangeBigOneThing: (String) -> Unit,
  onChangeDailyOneThing: (String) -> Unit,
  onToggleDailyOneThingDone: () -> Unit,
  onToggleWeeklyMilestone: (String) -> Unit,
  onUpdateWeeklyMilestoneTitle: (String, String) -> Unit,
  onAddWeeklyMilestone: () -> Unit,
  onRemoveWeeklyMilestone: (String) -> Unit,
  onStartFreshWeek: () -> Unit,
  onNextQuote: () -> Unit,
  onOpenFocusTimer: () -> Unit,
  onPlayBambooTap: () -> Unit
) {
  var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
  val tracker = uiState.tracker

  Box(modifier = Modifier.fillMaxSize()) {
    ZenAnimatedBackground(motion = uiState.settings.backgroundMotion)

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        TextButton(onClick = {
          onPlayBambooTap()
          onBack()
        }) {
          Text(
            text = "← Inicio",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Text(
          text = "Mi Enfoque",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.width(64.dp))
      }

      Spacer(modifier = Modifier.height(10.dp))

      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(4.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          val tabs = listOf("Lo Único", "Hábitos (${tracker.completedHabitsToday}/${tracker.totalHabits})")
          tabs.forEachIndexed { index, title ->
            val active = selectedTab == index
            Surface(
              onClick = {
                selectedTab = index
                onPlayBambooTap()
              },
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(10.dp),
              color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
            ) {
              Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) {
                  MaterialTheme.colorScheme.onPrimary
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.padding(vertical = 9.dp),
                textAlign = TextAlign.Center
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      if (selectedTab == 0) {
        TheOneThingTab(
          tracker = tracker,
          onChangeBigOneThing = onChangeBigOneThing,
          onChangeDailyOneThing = onChangeDailyOneThing,
          onToggleDailyOneThingDone = onToggleDailyOneThingDone,
          onToggleWeeklyMilestone = onToggleWeeklyMilestone,
          onUpdateWeeklyMilestoneTitle = onUpdateWeeklyMilestoneTitle,
          onAddWeeklyMilestone = onAddWeeklyMilestone,
          onRemoveWeeklyMilestone = onRemoveWeeklyMilestone,
          onStartFreshWeek = onStartFreshWeek,
          onNextQuote = onNextQuote,
          onOpenFocusTimer = onOpenFocusTimer,
          onPlayBambooTap = onPlayBambooTap
        )
      } else {
        HabitsTrackerTab(
          tracker = tracker,
          onTapHabit = onTapHabit,
          onDecrementHabit = onDecrementHabit,
          onAddCustomHabit = onAddCustomHabit,
          onToggleHabitTemplate = onToggleHabitTemplate,
          onUpdateHabitGoal = onUpdateHabitGoal,
          onRemoveHabit = onRemoveHabit,
          onPlayBambooTap = onPlayBambooTap
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TheOneThingTab(
  tracker: FocusTrackerState,
  onChangeBigOneThing: (String) -> Unit,
  onChangeDailyOneThing: (String) -> Unit,
  onToggleDailyOneThingDone: () -> Unit,
  onToggleWeeklyMilestone: (String) -> Unit,
  onUpdateWeeklyMilestoneTitle: (String, String) -> Unit,
  onAddWeeklyMilestone: () -> Unit,
  onRemoveWeeklyMilestone: (String) -> Unit,
  onStartFreshWeek: () -> Unit,
  onNextQuote: () -> Unit,
  onOpenFocusTimer: () -> Unit,
  onPlayBambooTap: () -> Unit
) {
  val today = remember(tracker.dateIso) { LocalDate.now() }
  val todayQuote = remember(today, tracker.quoteOffset) {
    WinnerQuotes.quoteForDay(today, tracker.quoteOffset)
  }

  var bigDraft by remember { mutableStateOf(tracker.bigOneThing) }
  var dailyDraft by remember { mutableStateOf(tracker.dailyOneThing) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    FocusCard {
      Text(
        text = "LA PREGUNTA DE ENFOQUE · GARY KELLER",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary
      )
      Text(
        text = "«¿Qué es lo ÚNICO que puedo hacer, tal que al hacerlo, todo lo demás sea más fácil o innecesario?»",
        style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f)
      )
    }

    FocusCard {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Tu dominó de HOY",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
          )
          Text(
            text = "1 paso diario que derrumba el siguiente hacia Lo Único",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        DominoPillRow(
          total = 7,
          filled = tracker.dominoesKnockedThisWeek
        )
      }

      OutlinedTextField(
        value = dailyDraft,
        onValueChange = { updated ->
          if (updated != dailyDraft) onPlayBambooTap()
          dailyDraft = updated.take(120)
          onChangeDailyOneThing(dailyDraft)
        },
        placeholder = {
          Text(
            text = "¿Cuál es tu único paso clave de hoy?",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        },
        maxLines = 2,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = MaterialTheme.colorScheme.primary,
          unfocusedBorderColor = MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.fillMaxWidth()
      )

      // Selector rápido DINÁMICO generado automáticamente desde las metas semanales del usuario
      val dynamicPicks = tracker.weeklyMilestones.filter { it.title.isNotBlank() }.take(4)
      if (dynamicPicks.isNotEmpty()) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          dynamicPicks.forEach { milestone ->
            val shortName = FocusTrackerLogic.shortChipLabel(milestone.title)
            val active = dailyDraft.equals(milestone.title, ignoreCase = true)
            Surface(
              onClick = {
                onPlayBambooTap()
                dailyDraft = milestone.title
                onChangeDailyOneThing(milestone.title)
              },
              shape = RoundedCornerShape(9.dp),
              color = if (active) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
              } else {
                MaterialTheme.colorScheme.background.copy(alpha = 0.65f)
              },
              border = BorderStroke(
                1.dp,
                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
              )
            ) {
              Text(
                text = shortName,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) {
                  MaterialTheme.colorScheme.primary
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.padding(vertical = 7.dp, horizontal = 10.dp)
              )
            }
          }
        }
      }

      Button(
        onClick = onToggleDailyOneThingDone,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = if (tracker.dailyOneThingDone) {
            MaterialTheme.colorScheme.primary
          } else {
            MaterialTheme.colorScheme.surfaceVariant
          },
          contentColor = if (tracker.dailyOneThingDone) {
            MaterialTheme.colorScheme.onPrimary
          } else {
            MaterialTheme.colorScheme.onBackground
          }
        ),
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(
          text = if (tracker.dailyOneThingDone) {
            "✓ Dominó de hoy derribado (${tracker.dominoesKnockedThisWeek}/7 sem.)"
          } else {
            "Marcar mi dominó de hoy como cumplido"
          },
          style = MaterialTheme.typography.labelLarge
        )
      }

      OutlinedButton(
        onClick = onOpenFocusTimer,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(
          text = if (tracker.focusedMinutesToday > 0) {
            "▶ Iniciar bloque de enfoque (${tracker.focusedMinutesToday} min hoy)"
          } else {
            "▶ Iniciar bloque de enfoque (25–90 min)"
          },
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary
        )
      }
    }

    FocusCard {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Esta semana · Lo que da sentido",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
          )
          Text(
            text = "Mínimo 3 avances clave semanales (${tracker.completedWeeklyCount}/${tracker.weeklyMilestones.size})",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
          )
        }
        DominoPillRow(
          total = tracker.weeklyMilestones.size,
          filled = tracker.completedWeeklyCount
        )
      }

      tracker.weeklyMilestones.forEachIndexed { index, milestone ->
        WeeklyMilestoneRow(
          index = index + 1,
          milestone = milestone,
          canRemove = tracker.weeklyMilestones.size > 3,
          onToggle = { onToggleWeeklyMilestone(milestone.id) },
          onUpdateTitle = { newTitle ->
            onPlayBambooTap()
            onUpdateWeeklyMilestoneTitle(milestone.id, newTitle)
          },
          onRemove = {
            onPlayBambooTap()
            onRemoveWeeklyMilestone(milestone.id)
          }
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        if (tracker.weeklyMilestones.size < 6) {
          TextButton(onClick = {
            onPlayBambooTap()
            onAddWeeklyMilestone()
          }) {
            Text(
              text = "+ Añadir logro semanal",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary
            )
          }
        } else {
          Spacer(modifier = Modifier.width(8.dp))
        }

        TextButton(onClick = {
          onPlayBambooTap()
          onStartFreshWeek()
        }) {
          Text(
            text = "Nueva semana",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }

    FocusCard {
      Text(
        text = "Mi Gran «Lo Único» (Tu Norte)",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground
      )
      Text(
        text = "La gran meta hacia la que apuntan tus semanas y tus días.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      OutlinedTextField(
        value = bigDraft,
        onValueChange = { updated ->
          if (updated != bigDraft) onPlayBambooTap()
          bigDraft = updated.take(140)
          onChangeBigOneThing(bigDraft)
        },
        placeholder = {
          Text(
            text = "Ej. Dominar mi profesión, estar en mi mejor forma y ser libre",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        },
        maxLines = 2,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = MaterialTheme.colorScheme.primary,
          unfocusedBorderColor = MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.fillMaxWidth()
      )
    }

    FocusCard {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "MENTALIDAD DE GANADOR",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary
        )
        Text(
          text = "Otra frase →",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onNextQuote() }
            .padding(horizontal = 6.dp, vertical = 2.dp)
        )
      }
      AnimatedContent(
        targetState = todayQuote,
        transitionSpec = {
          (fadeIn(tween(400, easing = FastOutSlowInEasing)) +
            slideInVertically(tween(400, easing = FastOutSlowInEasing)) { it / 5 }) togetherWith
            (fadeOut(tween(200)) + slideOutVertically(tween(200)) { -it / 6 })
        },
        label = "hub_quote_transition"
      ) { quoteText ->
        Text(
          text = "“$quoteText”",
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onBackground
        )
      }
    }

    Spacer(modifier = Modifier.height(12.dp))
  }
}

@Composable
private fun WeeklyMilestoneRow(
  index: Int,
  milestone: WeeklyMilestone,
  canRemove: Boolean,
  onToggle: () -> Unit,
  onUpdateTitle: (String) -> Unit,
  onRemove: () -> Unit
) {
  var titleDraft by remember(milestone.id) { mutableStateOf(milestone.title) }

  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    Surface(
      onClick = onToggle,
      shape = RoundedCornerShape(8.dp),
      color = if (milestone.completed) {
        MaterialTheme.colorScheme.primary
      } else {
        MaterialTheme.colorScheme.background.copy(alpha = 0.7f)
      },
      border = if (milestone.completed) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      modifier = Modifier.size(30.dp)
    ) {
      Box(contentAlignment = Alignment.Center) {
        Text(
          text = if (milestone.completed) "✓" else "$index",
          style = MaterialTheme.typography.labelMedium,
          color = if (milestone.completed) {
            MaterialTheme.colorScheme.onPrimary
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          }
        )
      }
    }

    OutlinedTextField(
      value = titleDraft,
      onValueChange = { updated ->
        titleDraft = updated.take(110)
        onUpdateTitle(titleDraft)
      },
      textStyle = MaterialTheme.typography.bodyMedium.copy(
        textDecoration = if (milestone.completed) TextDecoration.LineThrough else TextDecoration.None
      ),
      singleLine = false,
      maxLines = 2,
      shape = RoundedCornerShape(10.dp),
      colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
      ),
      modifier = Modifier.weight(1f)
    )

    if (canRemove) {
      Text(
        text = "×",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
          .clip(CircleShape)
          .clickable { onRemove() }
          .padding(horizontal = 6.dp, vertical = 2.dp)
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HabitsTrackerTab(
  tracker: FocusTrackerState,
  onTapHabit: (UserHabit) -> Unit,
  onDecrementHabit: (UserHabit) -> Unit,
  onAddCustomHabit: (name: String, type: HabitType, dailyGoal: Int, unit: String, weeklyTarget: Int) -> Unit,
  onToggleHabitTemplate: (HabitTemplate) -> Unit,
  onUpdateHabitGoal: (UserHabit, Int) -> Unit,
  onRemoveHabit: (String) -> Unit,
  onPlayBambooTap: () -> Unit
) {
  val today = remember(tracker.dateIso) { LocalDate.now() }
  var showAddCreator by remember { mutableStateOf(false) }
  var newName by remember { mutableStateOf("") }
  var newType by remember { mutableStateOf(HabitType.CHECK) }
  var newGoalText by remember { mutableStateOf("8") }
  var newUnitText by remember { mutableStateOf("vasos") }
  var newWeeklyTarget by remember { mutableIntStateOf(0) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    FocusCard {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Disciplina de hoy",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground
        )
        Text(
          text = "${tracker.completedHabitsToday} / ${tracker.totalHabits}",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary
        )
      }
      val total = tracker.totalHabits.coerceAtLeast(1)
      val animatedHabitProgress by animateFloatAsState(
        targetValue = tracker.completedHabitsToday.toFloat() / total.toFloat(),
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "habits_daily_progress"
      )
      LinearProgressIndicator(
        progress = { animatedHabitProgress },
        modifier = Modifier
          .fillMaxWidth()
          .height(6.dp)
          .clip(RoundedCornerShape(999.dp)),
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.outline
      )
      Text(
        text = if (tracker.completedHabitsToday == tracker.totalHabits && tracker.totalHabits > 0) {
          "Día ganado al cien por ciento. Sigue así."
        } else {
          "Un toque en cada hábito para registrar tu avance diario."
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }

    tracker.habits.forEach { habit ->
      DynamicHabitCard(
        habit = habit,
        today = today,
        canRemove = tracker.habits.size > 1,
        onTap = { onTapHabit(habit) },
        onDecrement = { onDecrementHabit(habit) },
        onUpdateGoal = { newGoal -> onUpdateHabitGoal(habit, newGoal) },
        onRemove = {
          onPlayBambooTap()
          onRemoveHabit(habit.id)
        }
      )
    }

    // Personalizar o añadir hábitos (100 % flexible para cualquier usuario)
    FocusCard {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Personalizar tus hábitos (${tracker.habits.size}/6)",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground
        )
        if (tracker.habits.size < 6) {
          TextButton(onClick = {
            onPlayBambooTap()
            showAddCreator = !showAddCreator
          }) {
            Text(
              text = if (showAddCreator) "Cerrar" else "+ Crear propio",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary
            )
          }
        }
      }

      if (showAddCreator && tracker.habits.size < 6) {
        OutlinedTextField(
          value = newName,
          onValueChange = {
            if (it != newName) onPlayBambooTap()
            newName = it.take(40)
          },
          placeholder = {
            Text("Ej. Leer 20 min, Sin azúcar, Correr…", style = MaterialTheme.typography.bodyMedium)
          },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline
          ),
          modifier = Modifier.fillMaxWidth()
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          listOf(HabitType.CHECK to "Check diario", HabitType.COUNTER to "Contador (ej. vasos)").forEach { (type, label) ->
            val selected = newType == type
            Surface(
              onClick = {
                onPlayBambooTap()
                newType = type
              },
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(10.dp),
              color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background,
              border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 8.dp)
              )
            }
          }
        }

        if (newType == HabitType.COUNTER) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            OutlinedTextField(
              value = newGoalText,
              onValueChange = { newGoalText = it.filter(Char::isDigit).take(3) },
              label = { Text("Meta", style = MaterialTheme.typography.labelMedium) },
              singleLine = true,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
              value = newUnitText,
              onValueChange = { newUnitText = it.take(12) },
              label = { Text("Unidad", style = MaterialTheme.typography.labelMedium) },
              singleLine = true,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(1.4f)
            )
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Meta sem.:",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            listOf(0 to "Diario", 3 to "3/sem", 4 to "4/sem", 5 to "5/sem").forEach { (target, label) ->
              val selected = newWeeklyTarget == target
              Surface(
                onClick = {
                  onPlayBambooTap()
                  newWeeklyTarget = target
                },
                shape = RoundedCornerShape(8.dp),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background,
                border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
              ) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelMedium,
                  color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                )
              }
            }
          }
        }

        Button(
          onClick = {
            if (newName.isNotBlank()) {
              onAddCustomHabit(
                newName,
                newType,
                newGoalText.toIntOrNull()?.coerceIn(1, 200) ?: 1,
                newUnitText,
                if (newType == HabitType.CHECK) newWeeklyTarget else 0
              )
              newName = ""
              showAddCreator = false
            }
          },
          enabled = newName.isNotBlank(),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
          ),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text("Añadir hábito", style = MaterialTheme.typography.labelLarge)
        }

        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
      }

      Text(
        text = "Plantillas rápidas (toca para añadir o quitar):",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        FocusTrackerLogic.HABIT_TEMPLATES.forEach { template ->
          val active = tracker.habits.any {
            it.id == template.key || it.name.equals(template.name, ignoreCase = true)
          }
          Surface(
            onClick = {
              onPlayBambooTap()
              onToggleHabitTemplate(template)
            },
            shape = RoundedCornerShape(10.dp),
            color = if (active) {
              MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
            } else {
              MaterialTheme.colorScheme.background.copy(alpha = 0.7f)
            },
            border = BorderStroke(
              1.dp,
              if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
            )
          ) {
            Text(
              text = "${if (active) "✓ " else "+ "}${template.shortLabel}",
              style = MaterialTheme.typography.labelMedium,
              color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))
  }
}

@Composable
private fun DynamicHabitCard(
  habit: UserHabit,
  today: LocalDate,
  canRemove: Boolean,
  onTap: () -> Unit,
  onDecrement: () -> Unit,
  onUpdateGoal: (Int) -> Unit,
  onRemove: () -> Unit
) {
  val streak = remember(habit.historyDates, today) {
    FocusTrackerLogic.calculateStreak(habit.historyDates, today)
  }
  val weekDots = remember(habit.historyDates, today) {
    FocusTrackerLogic.currentWeekDots(habit.historyDates, today)
  }
  val weekCount = remember(weekDots) { weekDots.count { it } }

  Surface(
    onClick = if (habit.type == HabitType.CHECK) onTap else ({}),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
    border = BorderStroke(
      width = 1.dp,
      color = if (habit.isDoneToday) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline
    ),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
          Text(
            text = habit.name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
          )
          if (habit.type == HabitType.COUNTER) {
            val unit = habit.unitLabel.ifBlank { "unid." }
            Text(
              text = "${habit.todayCount} de ${habit.dailyGoal} $unit hoy",
              style = MaterialTheme.typography.bodyMedium,
              color = if (habit.isDoneToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
          } else if (habit.weeklyTarget > 0) {
            Text(
              text = if (weekCount >= habit.weeklyTarget) {
                "✓ Meta semanal cumplida ($weekCount/${habit.weeklyTarget})"
              } else {
                "Esta semana: $weekCount / ${habit.weeklyTarget} mínimas"
              },
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary
            )
          }
        }

        if (habit.type == HabitType.CHECK) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            if (canRemove) {
              Text(
                text = "×",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                  .clip(CircleShape)
                  .clickable { onRemove() }
                  .padding(horizontal = 6.dp, vertical = 2.dp)
              )
            }
            Surface(
              shape = CircleShape,
              color = if (habit.isDoneToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background,
              border = if (habit.isDoneToday) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              modifier = Modifier.size(34.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = if (habit.isDoneToday) "✓" else "",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onPrimary
                )
              }
            }
          }
        } else {
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            OutlinedButton(
              onClick = onDecrement,
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
              Text("−", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(
              onClick = onTap,
              shape = RoundedCornerShape(10.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
              )
            ) {
              Text("+1", style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }

      if (habit.type == HabitType.COUNTER) {
        val animatedCounterProgress by animateFloatAsState(
          targetValue = habit.progressFraction,
          animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
          label = "counter_habit_progress"
        )
        LinearProgressIndicator(
          progress = { animatedCounterProgress },
          modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(999.dp)),
          color = MaterialTheme.colorScheme.primary,
          trackColor = MaterialTheme.colorScheme.outline
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Meta:",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val presets = if (habit.dailyGoal > 12) listOf(10, 15, 20, 30) else listOf(6, 8, 10, 12)
            presets.forEach { target ->
              val selected = habit.dailyGoal == target
              Surface(
                onClick = { onUpdateGoal(target) },
                shape = RoundedCornerShape(8.dp),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background,
                border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
              ) {
                Text(
                  text = "$target",
                  style = MaterialTheme.typography.labelMedium,
                  color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
              }
            }
          }

          if (canRemove) {
            Text(
              text = "Quitar",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable { onRemove() }
                .padding(horizontal = 6.dp, vertical = 2.dp)
            )
          }
        }
      }

      HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
      WeekConsistencyRow(streak = streak, dots = weekDots)
    }
  }
}

@Composable
private fun WeekConsistencyRow(
  streak: Int,
  dots: List<Boolean>
) {
  val dayLabels = listOf("L", "M", "X", "J", "V", "S", "D")
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = if (streak > 0) "Racha · $streak ${if (streak == 1) "día" else "días"}" else "Empieza hoy",
      style = MaterialTheme.typography.labelMedium,
      color = if (streak > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    )

    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      dots.forEachIndexed { i, completed ->
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
          Box(
            modifier = Modifier
              .size(8.dp)
              .clip(CircleShape)
              .background(
                if (completed) {
                  MaterialTheme.colorScheme.primary
                } else {
                  MaterialTheme.colorScheme.outline
                }
              )
          )
          Text(
            text = dayLabels[i],
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }
  }
}

@Composable
fun DominoPillRow(
  total: Int,
  filled: Int,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    repeat(total.coerceIn(1, 7)) { idx ->
      val active = idx < filled
      Box(
        modifier = Modifier
          .width(6.dp)
          .height(14.dp)
          .clip(RoundedCornerShape(2.dp))
          .background(
            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
          )
      )
    }
  }
}

@Composable
private fun FocusCard(
  highlighted: Boolean = false,
  content: @Composable () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
    border = BorderStroke(
      width = 1.dp,
      color = if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline
    ),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      content()
    }
  }
}
