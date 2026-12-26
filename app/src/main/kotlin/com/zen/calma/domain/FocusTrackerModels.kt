package com.zen.calma.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.WeekFields

enum class HabitType {
  CHECK,
  COUNTER
}

data class UserHabit(
  val id: String,
  val name: String,
  val shortLabel: String,
  val type: HabitType = HabitType.CHECK,
  val dailyGoal: Int = 1,
  val unitLabel: String = "",
  val weeklyTarget: Int = 0,
  val todayCount: Int = 0,
  val historyDates: Set<String> = emptySet()
) {
  val isDoneToday: Boolean
    get() = todayCount >= dailyGoal.coerceAtLeast(1)

  val progressFraction: Float
    get() = (todayCount.toFloat() / dailyGoal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
}

data class HabitTemplate(
  val key: String,
  val name: String,
  val shortLabel: String,
  val type: HabitType = HabitType.CHECK,
  val dailyGoal: Int = 1,
  val unitLabel: String = "",
  val weeklyTarget: Int = 0
)

data class WeeklyMilestone(
  val id: String,
  val title: String,
  val completed: Boolean = false
)

data class FocusTrackerState(
  val dateIso: String = LocalDate.now().toString(),
  val weekKey: String = FocusTrackerLogic.weekKeyFor(LocalDate.now()),
  // Hábitos totalmente configurables por cada usuario (hasta 6 activos)
  val habits: List<UserHabit> = FocusTrackerLogic.defaultHabits(),
  // Lo Único (Gary Keller — Efecto Dominó)
  val bigOneThing: String = "Construir mi versión más fuerte, enfocada y libre.",
  val weeklyMilestones: List<WeeklyMilestone> = FocusTrackerLogic.defaultWeeklyMilestones(),
  val dailyOneThing: String = "Dedicar un bloque sin distracciones a mi prioridad de hoy.",
  val dailyOneThingDone: Boolean = false,
  val dominoesKnockedThisWeek: Int = 0,
  // Bloques de enfoque profundo (Time Blocking de Gary Keller)
  val focusedMinutesToday: Int = 0,
  // Frases de ganador
  val showDailyWinnerQuotes: Boolean = true,
  val quoteOffset: Int = 0
) {
  val completedHabitsToday: Int
    get() = habits.count { it.isDoneToday }

  val totalHabits: Int
    get() = habits.size

  val completedWeeklyCount: Int
    get() = weeklyMilestones.count { it.completed }
}

object FocusTrackerLogic {

  val HABIT_TEMPLATES: List<HabitTemplate> = listOf(
    HabitTemplate(
      key = "gym",
      name = "Ir al gym",
      shortLabel = "Gym",
      type = HabitType.CHECK,
      dailyGoal = 1,
      weeklyTarget = 4
    ),
    HabitTemplate(
      key = "eat_well",
      name = "Comer bien",
      shortLabel = "Comer bien",
      type = HabitType.CHECK,
      dailyGoal = 1
    ),
    HabitTemplate(
      key = "study",
      name = "Estudiar / Cursos",
      shortLabel = "Estudio",
      type = HabitType.CHECK,
      dailyGoal = 1
    ),
    HabitTemplate(
      key = "water",
      name = "Beber agua",
      shortLabel = "Agua",
      type = HabitType.COUNTER,
      dailyGoal = 8,
      unitLabel = "vasos"
    ),
    HabitTemplate(
      key = "read",
      name = "Leer cada día",
      shortLabel = "Leer",
      type = HabitType.COUNTER,
      dailyGoal = 20,
      unitLabel = "min"
    ),
    HabitTemplate(
      key = "meditate",
      name = "Meditar / Respirar",
      shortLabel = "Meditar",
      type = HabitType.CHECK,
      dailyGoal = 1
    ),
    HabitTemplate(
      key = "walk",
      name = "Caminar",
      shortLabel = "Caminar",
      type = HabitType.CHECK,
      dailyGoal = 1
    ),
    HabitTemplate(
      key = "sleep",
      name = "Dormir 8 horas",
      shortLabel = "Dormir",
      type = HabitType.CHECK,
      dailyGoal = 1
    )
  )

  fun defaultHabits(): List<UserHabit> = HABIT_TEMPLATES.take(4).map { t ->
    UserHabit(
      id = t.key,
      name = t.name,
      shortLabel = t.shortLabel,
      type = t.type,
      dailyGoal = t.dailyGoal,
      unitLabel = t.unitLabel,
      weeklyTarget = t.weeklyTarget
    )
  }

  fun weekKeyFor(date: LocalDate): String {
    val wf = WeekFields.ISO
    val weekYear = date.get(wf.weekBasedYear())
    val weekNum = date.get(wf.weekOfWeekBasedYear())
    return "$weekYear-W${weekNum.toString().padStart(2, '0')}"
  }

  fun weekStartFor(date: LocalDate): LocalDate {
    return date.with(DayOfWeek.MONDAY)
  }

  fun calculateStreak(completedDatesIso: Set<String>, today: LocalDate): Int {
    if (completedDatesIso.isEmpty()) return 0
    val todayStr = today.toString()
    val yesterdayStr = today.minusDays(1).toString()

    var cursor = when {
      todayStr in completedDatesIso -> today
      yesterdayStr in completedDatesIso -> today.minusDays(1)
      else -> return 0
    }

    var streak = 0
    while (cursor.toString() in completedDatesIso) {
      streak++
      cursor = cursor.minusDays(1)
    }
    return streak
  }

  fun currentWeekDots(completedDatesIso: Set<String>, today: LocalDate): List<Boolean> {
    val monday = weekStartFor(today)
    return (0L..6L).map { offset ->
      monday.plusDays(offset).toString() in completedDatesIso
    }
  }

  fun currentWeekCount(completedDatesIso: Set<String>, today: LocalDate): Int {
    return currentWeekDots(completedDatesIso, today).count { it }
  }

  fun defaultWeeklyMilestones(): List<WeeklyMilestone> = listOf(
    WeeklyMilestone(
      id = "w1",
      title = "Cumplir mi entrenamiento esta semana"
    ),
    WeeklyMilestone(
      id = "w2",
      title = "Avanzar mi objetivo principal de estudio o trabajo"
    ),
    WeeklyMilestone(
      id = "w3",
      title = "Completar una tarea decisiva que me acerque a Lo Único"
    )
  )

  /**
   * Genera una etiqueta corta y limpia para el botón de 1 toque de cualquier meta semanal.
   */
  fun shortChipLabel(title: String): String {
    val stopWords = setOf(
      "ir", "al", "la", "el", "los", "las", "de", "del", "en", "para", "por",
      "mi", "mis", "un", "una", "hacer", "terminar", "estudiar", "cumplir",
      "avanzar", "completar", "dar", "esta", "semana"
    )
    val words = title.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (words.isEmpty()) return "Meta"
    val meaningful = words.firstOrNull { w ->
      w.lowercase().replace(Regex("[^a-záéíóúñ0-9]"), "") !in stopWords
    } ?: words.first()
    val cleaned = meaningful.replace(Regex("[^A-Za-zÁÉÍÓÚáéíóúÑñ0-9]"), "")
    val base = cleaned.ifBlank { words.first() }
    return base.replaceFirstChar { it.uppercaseChar() }.take(12)
  }

  fun pruneOldHistory(datesIso: Set<String>, today: LocalDate, keepDays: Long = 90): Set<String> {
    val cutoff = today.minusDays(keepDays).toString()
    return datesIso.filterTo(mutableSetOf()) { it >= cutoff }
  }

  fun formatCountdown(remainingSeconds: Int): String {
    val safe = remainingSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
  }

  fun timerProgress(totalSeconds: Int, remainingSeconds: Int): Float {
    if (totalSeconds <= 0) return 0f
    val elapsed = (totalSeconds - remainingSeconds).coerceIn(0, totalSeconds)
    return elapsed.toFloat() / totalSeconds.toFloat()
  }
}
