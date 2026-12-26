package com.zen.calma.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.WeekFields

enum class HabitId(
  val shortLabel: String,
  val fullLabel: String,
  val subtitle: String,
  val isCounter: Boolean = false
) {
  GYM(
    shortLabel = "Gym",
    fullLabel = "Ir al gym (mín. 4/sem.)",
    subtitle = "Fuerza, constancia y mínimo 4 sesiones por semana"
  ),
  EAT_WELL(
    shortLabel = "Comer bien",
    fullLabel = "Comer bien",
    subtitle = "Alimentación limpia que nutre tu mente"
  ),
  COURSES(
    shortLabel = "Estudio",
    fullLabel = "Carnet · Hybrid · Backtesting",
    subtitle = "Estudiar autobús, curso Hybrid y tus 2 estrategias"
  ),
  WATER(
    shortLabel = "Agua",
    fullLabel = "Beber agua a diario",
    subtitle = "Hidratación constante todo el día",
    isCounter = true
  )
}

data class WeeklyMilestone(
  val id: String,
  val title: String,
  val completed: Boolean = false
)

data class FocusTrackerState(
  val dateIso: String = LocalDate.now().toString(),
  val weekKey: String = FocusTrackerLogic.weekKeyFor(LocalDate.now()),
  // Hábitos de hoy
  val gymDoneToday: Boolean = false,
  val eatWellDoneToday: Boolean = false,
  val coursesDoneToday: Boolean = false,
  val waterGlassesToday: Int = 0,
  val waterGoalGlasses: Int = 8,
  // Historial por fecha ISO ("2026-12-26") para rachas y vista de 7 días
  val gymHistoryDates: Set<String> = emptySet(),
  val eatWellHistoryDates: Set<String> = emptySet(),
  val coursesHistoryDates: Set<String> = emptySet(),
  val waterHistoryDates: Set<String> = emptySet(),
  // Lo Único (Gary Keller — Efecto Dominó)
  val bigOneThing: String =
    "Estar en mi mejor forma, sacar el carnet del autobús, validar mis 2 estrategias y terminar Hybrid.",
  val weeklyMilestones: List<WeeklyMilestone> = FocusTrackerLogic.defaultWeeklyMilestones(),
  val dailyOneThing: String = "Estudiar el carnet del autobús sin distracciones hoy.",
  val dailyOneThingDone: Boolean = false,
  val dominoesKnockedThisWeek: Int = 0,
  // Bloques de enfoque profundo (Time Blocking de Gary Keller)
  val focusedMinutesToday: Int = 0,
  // Frases de ganador
  val showDailyWinnerQuotes: Boolean = true,
  val quoteOffset: Int = 0
) {
  val waterDoneToday: Boolean
    get() = waterGlassesToday >= waterGoalGlasses

  val completedHabitsToday: Int
    get() = listOf(gymDoneToday, eatWellDoneToday, coursesDoneToday, waterDoneToday).count { it }

  val totalHabits: Int
    get() = 4

  val completedWeeklyCount: Int
    get() = weeklyMilestones.count { it.completed }
}

object FocusTrackerLogic {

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

  /**
   * Devuelve el estado de los 7 días de la semana actual (Lunes..Domingo) para mostrar puntos zen.
   */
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
      title = "Ir al gym mínimo 4 veces esta semana"
    ),
    WeeklyMilestone(
      id = "w2",
      title = "Estudiar el carnet del autobús"
    ),
    WeeklyMilestone(
      id = "w3",
      title = "Hacer backtesting de las 2 estrategias que me quedan"
    ),
    WeeklyMilestone(
      id = "w4",
      title = "Terminar el curso de Hybrid"
    )
  )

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
