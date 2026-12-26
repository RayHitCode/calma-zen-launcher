package com.zen.calma.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusTrackerLogicTest {

  @Test
  fun winnerQuotesHasRichLibraryAndRotatesCleanly() {
    assertTrue("Should provide at least 180 motivating quotes", WinnerQuotes.ALL.size >= 180)
    assertEquals(WinnerQuotes.ALL.size, WinnerQuotes.ALL.toSet().size)
    assertTrue(WinnerQuotes.ALL.any { it.contains("Seminario Fénix") || it.contains("Brian Tracy") })

    val day1 = LocalDate.of(2026, 12, 26)
    val day2 = day1.plusDays(1)
    assertNotEquals(WinnerQuotes.quoteForDay(day1), WinnerQuotes.quoteForDay(day2))
    assertNotEquals(WinnerQuotes.quoteForDay(day1, 0), WinnerQuotes.quoteForDay(day1, 1))
  }

  @Test
  fun calculatesConsecutiveStreakIncludingTodayOrYesterday() {
    val today = LocalDate.of(2026, 12, 26)
    val consecutiveWithToday = setOf(
      today.toString(),
      today.minusDays(1).toString(),
      today.minusDays(2).toString(),
      today.minusDays(5).toString()
    )
    assertEquals(3, FocusTrackerLogic.calculateStreak(consecutiveWithToday, today))

    val activeThroughYesterday = setOf(
      today.minusDays(1).toString(),
      today.minusDays(2).toString()
    )
    assertEquals(2, FocusTrackerLogic.calculateStreak(activeThroughYesterday, today))

    val brokenStreak = setOf(today.minusDays(3).toString())
    assertEquals(0, FocusTrackerLogic.calculateStreak(brokenStreak, today))
  }

  @Test
  fun generatesSevenDayWeekDotsMondayToSunday() {
    val saturday = LocalDate.of(2026, 12, 26)
    val monday = LocalDate.of(2026, 12, 21)
    val dots = FocusTrackerLogic.currentWeekDots(
      completedDatesIso = setOf(monday.toString(), saturday.toString()),
      today = saturday
    )
    assertEquals(7, dots.size)
    assertTrue(dots[0])
    assertFalse(dots[1])
    assertTrue(dots[5])
    assertFalse(dots[6])
  }

  @Test
  fun providesUniversalDefaultsAndTemplatesForAnyUser() {
    assertTrue(FocusTrackerLogic.defaultWeeklyMilestones().size >= 3)
    assertEquals(4, FocusTrackerLogic.defaultHabits().size)
    assertTrue(FocusTrackerLogic.HABIT_TEMPLATES.size >= 8)
  }

  @Test
  fun generatesCleanShortChipLabelsFromAnyUserGoal() {
    assertEquals("Carnet", FocusTrackerLogic.shortChipLabel("Estudiar el carnet del autobús"))
    assertEquals("Backtesting", FocusTrackerLogic.shortChipLabel("Hacer backtesting de 2 estrategias"))
    assertEquals("Curso", FocusTrackerLogic.shortChipLabel("Terminar el curso de Hybrid"))
    assertEquals("Gym", FocusTrackerLogic.shortChipLabel("Ir al gym mínimo 4 veces"))
  }

  @Test
  fun countsWeeklySessionsAndTracksCounterHabitProgress() {
    val saturday = LocalDate.of(2026, 12, 26)
    val monday = LocalDate.of(2026, 12, 21)
    val dates = setOf(
      monday.toString(),
      monday.plusDays(1).toString(),
      monday.plusDays(3).toString(),
      saturday.toString(),
      monday.minusDays(2).toString()
    )
    assertEquals(4, FocusTrackerLogic.currentWeekCount(dates, saturday))

    val water = UserHabit(
      id = "water",
      name = "Beber agua",
      shortLabel = "Agua",
      type = HabitType.COUNTER,
      dailyGoal = 8,
      unitLabel = "vasos",
      todayCount = 4
    )
    assertFalse(water.isDoneToday)
    assertEquals(0.5f, water.progressFraction, 0.001f)
    assertTrue(water.copy(todayCount = 8).isDoneToday)
  }

  @Test
  fun formatsFocusTimerCountdownAndProgressCleanly() {
    assertEquals("45:00", FocusTrackerLogic.formatCountdown(45 * 60))
    assertEquals("05:09", FocusTrackerLogic.formatCountdown(309))
    assertEquals("00:00", FocusTrackerLogic.formatCountdown(-10))
    assertEquals(0.5f, FocusTrackerLogic.timerProgress(1200, 600), 0.001f)
    assertEquals(1.0f, FocusTrackerLogic.timerProgress(1200, 0), 0.001f)
  }
}
