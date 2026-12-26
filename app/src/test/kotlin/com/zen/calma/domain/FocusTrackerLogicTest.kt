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
    assertTrue("Should provide at least 60 motivating quotes", WinnerQuotes.ALL.size >= 60)
    assertEquals(WinnerQuotes.ALL.size, WinnerQuotes.ALL.toSet().size)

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
    // 2026-12-26 is Saturday (index 5 in Monday..Sunday)
    val saturday = LocalDate.of(2026, 12, 26)
    val monday = LocalDate.of(2026, 12, 21)
    val dots = FocusTrackerLogic.currentWeekDots(
      completedDatesIso = setOf(monday.toString(), saturday.toString()),
      today = saturday
    )
    assertEquals(7, dots.size)
    assertTrue(dots[0])  // Monday
    assertFalse(dots[1]) // Tuesday
    assertTrue(dots[5])  // Saturday
    assertFalse(dots[6]) // Sunday
  }

  @Test
  fun defaultWeeklyMilestonesIncludesAllFourPersonalGoals() {
    val defaults = FocusTrackerLogic.defaultWeeklyMilestones()
    assertEquals(4, defaults.size)
    assertTrue(defaults.any { it.title.contains("gym", ignoreCase = true) })
    assertTrue(defaults.any { it.title.contains("autobús", ignoreCase = true) })
    assertTrue(defaults.any { it.title.contains("backtesting", ignoreCase = true) })
    assertTrue(defaults.any { it.title.contains("Hybrid", ignoreCase = true) })
  }

  @Test
  fun countsWeeklyGymSessionsAccurately() {
    val saturday = LocalDate.of(2026, 12, 26)
    val monday = LocalDate.of(2026, 12, 21)
    val dates = setOf(
      monday.toString(),
      monday.plusDays(1).toString(),
      monday.plusDays(3).toString(),
      saturday.toString(),
      monday.minusDays(2).toString() // semana anterior, no debe sumar
    )
    assertEquals(4, FocusTrackerLogic.currentWeekCount(dates, saturday))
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
