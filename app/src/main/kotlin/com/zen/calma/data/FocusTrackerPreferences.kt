package com.zen.calma.data

import android.content.Context
import android.content.SharedPreferences
import com.zen.calma.domain.FocusTrackerLogic
import com.zen.calma.domain.FocusTrackerState
import com.zen.calma.domain.HabitId
import com.zen.calma.domain.WeeklyMilestone
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Almacenamiento local inmediato y reactivo para Hábitos diarios, Lo Único (Gary Keller)
 * y rotación de Frases de Ganador.
 */
class FocusTrackerPreferences private constructor(context: Context) {

  private val prefs: SharedPreferences =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private val _state = MutableStateFlow(loadState())
  val state: StateFlow<FocusTrackerState> = _state.asStateFlow()

  fun refreshForToday(): FocusTrackerState {
    val latest = loadState()
    if (latest != _state.value) {
      _state.value = latest
    }
    return latest
  }

  fun toggleHabit(habit: HabitId): Boolean {
    val today = LocalDate.now()
    val todayIso = today.toString()
    ensureDayAndWeek(today)

    return when (habit) {
      HabitId.GYM -> {
        val done = toggleBooleanHabit(KEY_GYM_DONE, KEY_GYM_HISTORY, today, todayIso)
        syncWeeklyGymMilestone(today)
        done
      }
      HabitId.EAT_WELL -> toggleBooleanHabit(KEY_EAT_DONE, KEY_EAT_HISTORY, today, todayIso)
      HabitId.COURSES -> toggleBooleanHabit(KEY_COURSES_DONE, KEY_COURSES_HISTORY, today, todayIso)
      HabitId.WATER -> {
        incrementWaterGlass()
        _state.value.waterDoneToday
      }
    }
  }

  fun incrementWaterGlass(): Int {
    val today = LocalDate.now()
    ensureDayAndWeek(today)
    val goal = prefs.getInt(KEY_WATER_GOAL, 8).coerceIn(4, 16)
    val maxCap = (goal + 4).coerceAtMost(20)
    val current = prefs.getInt(KEY_WATER_TODAY, 0)
    val next = (current + 1).coerceAtMost(maxCap)
    saveWaterCount(next, goal, today)
    return next
  }

  fun decrementWaterGlass(): Int {
    val today = LocalDate.now()
    ensureDayAndWeek(today)
    val goal = prefs.getInt(KEY_WATER_GOAL, 8).coerceIn(4, 16)
    val current = prefs.getInt(KEY_WATER_TODAY, 0)
    val next = (current - 1).coerceAtLeast(0)
    saveWaterCount(next, goal, today)
    return next
  }

  fun setWaterGoal(goal: Int) {
    val today = LocalDate.now()
    ensureDayAndWeek(today)
    val clamped = goal.coerceIn(4, 16)
    prefs.edit().putInt(KEY_WATER_GOAL, clamped).apply()
    val current = prefs.getInt(KEY_WATER_TODAY, 0)
    saveWaterCount(current, clamped, today)
  }

  fun setBigOneThing(text: String) {
    prefs.edit().putString(KEY_BIG_ONE_THING, text.take(140)).apply()
    _state.value = loadState()
  }

  fun setDailyOneThing(text: String) {
    val today = LocalDate.now()
    ensureDayAndWeek(today)
    prefs.edit().putString(KEY_DAILY_ONE_THING, text.take(120)).apply()
    _state.value = loadState()
  }

  fun toggleDailyOneThingDone(): Boolean {
    val today = LocalDate.now()
    ensureDayAndWeek(today)
    val wasDone = prefs.getBoolean(KEY_DAILY_ONE_THING_DONE, false)
    val nowDone = !wasDone
    val currentDominoes = prefs.getInt(KEY_DOMINOES_WEEK, 0)
    val updatedDominoes = if (nowDone) {
      (currentDominoes + 1).coerceAtMost(7)
    } else {
      (currentDominoes - 1).coerceAtLeast(0)
    }
    prefs.edit()
      .putBoolean(KEY_DAILY_ONE_THING_DONE, nowDone)
      .putInt(KEY_DOMINOES_WEEK, updatedDominoes)
      .apply()
    _state.value = loadState()
    return nowDone
  }

  fun toggleWeeklyMilestone(id: String): Boolean {
    val today = LocalDate.now()
    ensureDayAndWeek(today)
    var nowCompleted = false
    val updated = loadWeeklyMilestones().map { m ->
      if (m.id == id) {
        nowCompleted = !m.completed
        m.copy(completed = nowCompleted)
      } else {
        m
      }
    }
    saveWeeklyMilestones(updated)
    _state.value = loadState()
    return nowCompleted
  }

  fun updateWeeklyMilestoneTitle(id: String, title: String) {
    val today = LocalDate.now()
    ensureDayAndWeek(today)
    val sanitized = title.replace("\n", " ").replace(FIELD_SEP, " ").replace(ITEM_SEP, " ").take(110)
    val updated = loadWeeklyMilestones().map { m ->
      if (m.id == id) m.copy(title = sanitized) else m
    }
    saveWeeklyMilestones(updated)
    _state.value = loadState()
  }

  fun addWeeklyMilestone(title: String = "") {
    val today = LocalDate.now()
    ensureDayAndWeek(today)
    val current = loadWeeklyMilestones().toMutableList()
    if (current.size >= 6) return
    val sanitized = title.trim().ifEmpty { "Nuevo avance clave de esta semana" }
      .replace("\n", " ").replace(FIELD_SEP, " ").replace(ITEM_SEP, " ").take(110)
    current.add(
      WeeklyMilestone(
        id = "w_${UUID.randomUUID().toString().take(8)}",
        title = sanitized,
        completed = false
      )
    )
    saveWeeklyMilestones(current)
    _state.value = loadState()
  }

  fun removeWeeklyMilestone(id: String) {
    val today = LocalDate.now()
    ensureDayAndWeek(today)
    val current = loadWeeklyMilestones()
    // Mantenemos al menos 3 cosas clave por semana como pidió el usuario
    if (current.size <= 3) return
    saveWeeklyMilestones(current.filterNot { it.id == id })
    _state.value = loadState()
  }

  fun startFreshWeek() {
    val today = LocalDate.now()
    val reset = loadWeeklyMilestones().map { it.copy(completed = false) }
    prefs.edit()
      .putString(KEY_WEEK_KEY, FocusTrackerLogic.weekKeyFor(today))
      .putInt(KEY_DOMINOES_WEEK, 0)
      .apply()
    saveWeeklyMilestones(reset)
    _state.value = loadState()
  }

  fun nextWinnerQuote() {
    val nextOffset = prefs.getInt(KEY_QUOTE_OFFSET, 0) + 1
    prefs.edit().putInt(KEY_QUOTE_OFFSET, nextOffset).apply()
    _state.value = loadState()
  }

  fun setShowDailyWinnerQuotes(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_SHOW_WINNER_QUOTES, enabled).apply()
    _state.value = loadState()
  }

  fun addFocusedMinutes(minutes: Int) {
    if (minutes <= 0) return
    val today = LocalDate.now()
    ensureDayAndWeek(today)
    val current = prefs.getInt(KEY_FOCUSED_MINUTES_TODAY, 0)
    prefs.edit().putInt(KEY_FOCUSED_MINUTES_TODAY, current + minutes).apply()
    _state.value = loadState()
  }

  private fun toggleBooleanHabit(
    doneKey: String,
    historyKey: String,
    today: LocalDate,
    todayIso: String
  ): Boolean {
    val nowDone = !prefs.getBoolean(doneKey, false)
    val history = prefs.getStringSet(historyKey, emptySet())?.toMutableSet() ?: mutableSetOf()
    if (nowDone) {
      history.add(todayIso)
    } else {
      history.remove(todayIso)
    }
    val pruned = FocusTrackerLogic.pruneOldHistory(history, today)
    prefs.edit()
      .putBoolean(doneKey, nowDone)
      .putStringSet(historyKey, pruned)
      .apply()
    _state.value = loadState()
    return nowDone
  }

  private fun syncWeeklyGymMilestone(today: LocalDate) {
    val history = prefs.getStringSet(KEY_GYM_HISTORY, emptySet())?.toSet() ?: emptySet()
    val sessionsThisWeek = FocusTrackerLogic.currentWeekCount(history, today)
    val currentMilestones = loadWeeklyMilestones()
    val updated = currentMilestones.map { m ->
      if (m.id == "w1") m.copy(completed = sessionsThisWeek >= 4) else m
    }
    if (updated != currentMilestones) {
      saveWeeklyMilestones(updated)
      _state.value = loadState()
    }
  }

  private fun saveWaterCount(count: Int, goal: Int, today: LocalDate) {
    val todayIso = today.toString()
    val history = prefs.getStringSet(KEY_WATER_HISTORY, emptySet())?.toMutableSet() ?: mutableSetOf()
    if (count >= goal) {
      history.add(todayIso)
    } else {
      history.remove(todayIso)
    }
    val pruned = FocusTrackerLogic.pruneOldHistory(history, today)
    prefs.edit()
      .putInt(KEY_WATER_TODAY, count)
      .putStringSet(KEY_WATER_HISTORY, pruned)
      .apply()
    _state.value = loadState()
  }

  private fun ensureDayAndWeek(today: LocalDate) {
    val todayIso = today.toString()
    val storedDay = prefs.getString(KEY_TRACKER_DATE, null)
    val currentWeek = FocusTrackerLogic.weekKeyFor(today)
    val storedWeek = prefs.getString(KEY_WEEK_KEY, null)

    val editor = prefs.edit()
    var changed = false

    if (storedDay != todayIso) {
      editor.putString(KEY_TRACKER_DATE, todayIso)
      editor.putBoolean(KEY_GYM_DONE, false)
      editor.putBoolean(KEY_EAT_DONE, false)
      editor.putBoolean(KEY_COURSES_DONE, false)
      editor.putInt(KEY_WATER_TODAY, 0)
      editor.putBoolean(KEY_DAILY_ONE_THING_DONE, false)
      editor.putInt(KEY_FOCUSED_MINUTES_TODAY, 0)
      changed = true
    }

    if (storedWeek != currentWeek) {
      editor.putString(KEY_WEEK_KEY, currentWeek)
      editor.putInt(KEY_DOMINOES_WEEK, 0)
      if (storedWeek != null) {
        // Nueva semana: conserva los títulos de tus 3+ pilares semanales pero reinicia los checks
        val refreshed = loadWeeklyMilestones().map { it.copy(completed = false) }
        editor.putString(KEY_WEEKLY_MILESTONES, serializeMilestones(refreshed))
      }
      changed = true
    }

    if (changed) {
      editor.apply()
    }
  }

  private fun loadState(): FocusTrackerState {
    val today = LocalDate.now()
    ensureDayAndWeek(today)

    return FocusTrackerState(
      dateIso = today.toString(),
      weekKey = FocusTrackerLogic.weekKeyFor(today),
      gymDoneToday = prefs.getBoolean(KEY_GYM_DONE, false),
      eatWellDoneToday = prefs.getBoolean(KEY_EAT_DONE, false),
      coursesDoneToday = prefs.getBoolean(KEY_COURSES_DONE, false),
      waterGlassesToday = prefs.getInt(KEY_WATER_TODAY, 0),
      waterGoalGlasses = prefs.getInt(KEY_WATER_GOAL, 8).coerceIn(4, 16),
      gymHistoryDates = prefs.getStringSet(KEY_GYM_HISTORY, emptySet())?.toSet() ?: emptySet(),
      eatWellHistoryDates = prefs.getStringSet(KEY_EAT_HISTORY, emptySet())?.toSet() ?: emptySet(),
      coursesHistoryDates = prefs.getStringSet(KEY_COURSES_HISTORY, emptySet())?.toSet() ?: emptySet(),
      waterHistoryDates = prefs.getStringSet(KEY_WATER_HISTORY, emptySet())?.toSet() ?: emptySet(),
      bigOneThing = prefs.getString(KEY_BIG_ONE_THING, DEFAULT_BIG_ONE_THING) ?: DEFAULT_BIG_ONE_THING,
      weeklyMilestones = loadWeeklyMilestones(),
      dailyOneThing = prefs.getString(KEY_DAILY_ONE_THING, DEFAULT_DAILY_ONE_THING) ?: DEFAULT_DAILY_ONE_THING,
      dailyOneThingDone = prefs.getBoolean(KEY_DAILY_ONE_THING_DONE, false),
      dominoesKnockedThisWeek = prefs.getInt(KEY_DOMINOES_WEEK, 0),
      focusedMinutesToday = prefs.getInt(KEY_FOCUSED_MINUTES_TODAY, 0),
      showDailyWinnerQuotes = prefs.getBoolean(KEY_SHOW_WINNER_QUOTES, true),
      quoteOffset = prefs.getInt(KEY_QUOTE_OFFSET, 0)
    )
  }

  private fun loadWeeklyMilestones(): List<WeeklyMilestone> {
    val raw = prefs.getString(KEY_WEEKLY_MILESTONES, null)
    if (raw.isNullOrBlank()) return FocusTrackerLogic.defaultWeeklyMilestones()
    val parsed = raw.split(ITEM_SEP).mapNotNull { entry ->
      val parts = entry.split(FIELD_SEP)
      if (parts.size < 3) return@mapNotNull null
      WeeklyMilestone(
        id = parts[0],
        completed = parts[1] == "1",
        title = parts[2]
      )
    }
    return if (parsed.size >= 3) parsed else FocusTrackerLogic.defaultWeeklyMilestones()
  }

  private fun saveWeeklyMilestones(items: List<WeeklyMilestone>) {
    prefs.edit().putString(KEY_WEEKLY_MILESTONES, serializeMilestones(items)).apply()
  }

  private fun serializeMilestones(items: List<WeeklyMilestone>): String {
    return items.joinToString(ITEM_SEP) { m ->
      val cleanTitle = m.title.replace(FIELD_SEP, " ").replace(ITEM_SEP, " ")
      "${m.id}$FIELD_SEP${if (m.completed) "1" else "0"}$FIELD_SEP$cleanTitle"
    }
  }

  companion object {
    private const val PREFS_NAME = "calma_focus_tracker_prefs"
    private const val KEY_TRACKER_DATE = "tracker_date"
    private const val KEY_WEEK_KEY = "tracker_week_key"
    private const val KEY_GYM_DONE = "gym_done"
    private const val KEY_EAT_DONE = "eat_done"
    private const val KEY_COURSES_DONE = "courses_done"
    private const val KEY_WATER_TODAY = "water_today"
    private const val KEY_WATER_GOAL = "water_goal"
    private const val KEY_GYM_HISTORY = "gym_history"
    private const val KEY_EAT_HISTORY = "eat_history"
    private const val KEY_COURSES_HISTORY = "courses_history"
    private const val KEY_WATER_HISTORY = "water_history"
    private const val KEY_BIG_ONE_THING = "big_one_thing"
    private const val KEY_WEEKLY_MILESTONES = "weekly_milestones"
    private const val KEY_DAILY_ONE_THING = "daily_one_thing"
    private const val KEY_DAILY_ONE_THING_DONE = "daily_one_thing_done"
    private const val KEY_DOMINOES_WEEK = "dominoes_week"
    private const val KEY_FOCUSED_MINUTES_TODAY = "focused_minutes_today"
    private const val KEY_SHOW_WINNER_QUOTES = "show_winner_quotes"
    private const val KEY_QUOTE_OFFSET = "quote_offset"

    private const val FIELD_SEP = "\u001F"
    private const val ITEM_SEP = "\u001E"

    private const val DEFAULT_BIG_ONE_THING =
      "Estar en mi mejor forma, sacar el carnet del autobús, validar mis 2 estrategias y terminar Hybrid."
    private const val DEFAULT_DAILY_ONE_THING =
      "Estudiar el carnet del autobús sin distracciones hoy."

    @Volatile
    private var INSTANCE: FocusTrackerPreferences? = null

    fun getInstance(context: Context): FocusTrackerPreferences {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: FocusTrackerPreferences(context).also { INSTANCE = it }
      }
    }
  }
}
