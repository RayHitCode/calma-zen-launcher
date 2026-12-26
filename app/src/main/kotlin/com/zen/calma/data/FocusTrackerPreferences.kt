package com.zen.calma.data

import android.content.Context
import android.content.SharedPreferences
import com.zen.calma.domain.FocusTrackerLogic
import com.zen.calma.domain.FocusTrackerState
import com.zen.calma.domain.HabitTemplate
import com.zen.calma.domain.HabitType
import com.zen.calma.domain.UserHabit
import com.zen.calma.domain.WeeklyMilestone
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Almacenamiento local inmediato y reactivo para Hábitos configurables,
 * Lo Único (Gary Keller) y Frases de Ganador. Migra automáticamente datos de v1.0.0.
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

  fun tapHabit(habitId: String): Boolean {
    val today = LocalDate.now()
    val todayIso = today.toString()
    ensureDayAndWeek(today)

    var reachedGoalNow = false
    val updated = loadHabits().map { habit ->
      if (habit.id != habitId) return@map habit

      val nextCount = when (habit.type) {
        HabitType.CHECK -> if (habit.isDoneToday) 0 else habit.dailyGoal
        HabitType.COUNTER -> {
          val cap = (habit.dailyGoal + 4).coerceAtMost(999)
          (habit.todayCount + 1).coerceAtMost(cap)
        }
      }
      val nowDone = nextCount >= habit.dailyGoal.coerceAtLeast(1)
      reachedGoalNow = nowDone && (!habit.isDoneToday || habit.type == HabitType.CHECK)

      val newHistory = habit.historyDates.toMutableSet().apply {
        if (nowDone) add(todayIso) else remove(todayIso)
      }
      habit.copy(
        todayCount = nextCount,
        historyDates = FocusTrackerLogic.pruneOldHistory(newHistory, today)
      )
    }

    saveHabits(updated)
    syncWeeklyTargetMilestoneIfMatching(updated, habitId, today)
    _state.value = loadState()
    return reachedGoalNow
  }

  fun decrementHabit(habitId: String) {
    val today = LocalDate.now()
    val todayIso = today.toString()
    ensureDayAndWeek(today)

    val updated = loadHabits().map { habit ->
      if (habit.id != habitId) return@map habit
      val nextCount = (habit.todayCount - 1).coerceAtLeast(0)
      val nowDone = nextCount >= habit.dailyGoal.coerceAtLeast(1)
      val newHistory = habit.historyDates.toMutableSet().apply {
        if (nowDone) add(todayIso) else remove(todayIso)
      }
      habit.copy(
        todayCount = nextCount,
        historyDates = FocusTrackerLogic.pruneOldHistory(newHistory, today)
      )
    }

    saveHabits(updated)
    syncWeeklyTargetMilestoneIfMatching(updated, habitId, today)
    _state.value = loadState()
  }

  fun addHabit(
    name: String,
    shortLabel: String = "",
    type: HabitType = HabitType.CHECK,
    dailyGoal: Int = 1,
    unitLabel: String = "",
    weeklyTarget: Int = 0
  ) {
    val cleanName = sanitize(name).take(40)
    if (cleanName.isBlank()) return
    val current = loadHabits().toMutableList()
    if (current.size >= MAX_HABITS) return

    val safeShort = sanitize(shortLabel).ifBlank { FocusTrackerLogic.shortChipLabel(cleanName) }.take(14)
    val safeGoal = if (type == HabitType.CHECK) 1 else dailyGoal.coerceIn(1, 200)
    val safeUnit = if (type == HabitType.CHECK) "" else sanitize(unitLabel).take(12)
    val safeWeekly = weeklyTarget.coerceIn(0, 7)

    current.add(
      UserHabit(
        id = "h_${UUID.randomUUID().toString().take(8)}",
        name = cleanName,
        shortLabel = safeShort,
        type = type,
        dailyGoal = safeGoal,
        unitLabel = safeUnit,
        weeklyTarget = safeWeekly
      )
    )
    saveHabits(current)
    _state.value = loadState()
  }

  fun toggleHabitTemplate(template: HabitTemplate) {
    val current = loadHabits().toMutableList()
    val existingIdx = current.indexOfFirst {
      it.id == template.key || it.name.equals(template.name, ignoreCase = true)
    }
    if (existingIdx >= 0) {
      if (current.size > 1) {
        current.removeAt(existingIdx)
        saveHabits(current)
        _state.value = loadState()
      }
    } else if (current.size < MAX_HABITS) {
      current.add(
        UserHabit(
          id = template.key,
          name = template.name,
          shortLabel = template.shortLabel,
          type = template.type,
          dailyGoal = template.dailyGoal,
          unitLabel = template.unitLabel,
          weeklyTarget = template.weeklyTarget
        )
      )
      saveHabits(current)
      _state.value = loadState()
    }
  }

  fun updateHabit(
    habitId: String,
    name: String,
    shortLabel: String,
    dailyGoal: Int,
    unitLabel: String,
    weeklyTarget: Int
  ) {
    val today = LocalDate.now()
    val todayIso = today.toString()
    val cleanName = sanitize(name).take(40)
    if (cleanName.isBlank()) return

    val updated = loadHabits().map { habit ->
      if (habit.id != habitId) return@map habit
      val safeGoal = if (habit.type == HabitType.CHECK) 1 else dailyGoal.coerceIn(1, 200)
      val nowDone = habit.todayCount >= safeGoal
      val newHistory = habit.historyDates.toMutableSet().apply {
        if (nowDone) add(todayIso) else remove(todayIso)
      }
      habit.copy(
        name = cleanName,
        shortLabel = sanitize(shortLabel).ifBlank { FocusTrackerLogic.shortChipLabel(cleanName) }.take(14),
        dailyGoal = safeGoal,
        unitLabel = if (habit.type == HabitType.CHECK) "" else sanitize(unitLabel).take(12),
        weeklyTarget = weeklyTarget.coerceIn(0, 7),
        historyDates = FocusTrackerLogic.pruneOldHistory(newHistory, today)
      )
    }
    saveHabits(updated)
    _state.value = loadState()
  }

  fun removeHabit(habitId: String) {
    val current = loadHabits()
    if (current.size <= 1) return
    saveHabits(current.filterNot { it.id == habitId })
    _state.value = loadState()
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
    val sanitized = sanitize(title).take(110)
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
    val sanitized = sanitize(title.trim().ifEmpty { "Nuevo avance clave de esta semana" }).take(110)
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

  private fun syncWeeklyTargetMilestoneIfMatching(
    habits: List<UserHabit>,
    changedHabitId: String,
    today: LocalDate
  ) {
    val habit = habits.firstOrNull { it.id == changedHabitId } ?: return
    if (habit.weeklyTarget <= 0) return
    val countThisWeek = FocusTrackerLogic.currentWeekCount(habit.historyDates, today)
    val milestones = loadWeeklyMilestones()
    val updated = milestones.map { m ->
      if (m.id == "w1" && m.title.contains(habit.shortLabel, ignoreCase = true)) {
        m.copy(completed = countThisWeek >= habit.weeklyTarget)
      } else {
        m
      }
    }
    if (updated != milestones) {
      saveWeeklyMilestones(updated)
    }
  }

  private fun ensureDayAndWeek(today: LocalDate) {
    migrateLegacyHabitsIfNeeded()

    val todayIso = today.toString()
    val storedDay = prefs.getString(KEY_TRACKER_DATE, null)
    val currentWeek = FocusTrackerLogic.weekKeyFor(today)
    val storedWeek = prefs.getString(KEY_WEEK_KEY, null)

    val editor = prefs.edit()
    var changed = false

    if (storedDay != todayIso) {
      editor.putString(KEY_TRACKER_DATE, todayIso)
      editor.putBoolean(KEY_DAILY_ONE_THING_DONE, false)
      editor.putInt(KEY_FOCUSED_MINUTES_TODAY, 0)
      if (storedDay != null) {
        val resetHabits = loadHabits().map { it.copy(todayCount = 0) }
        editor.putString(KEY_DYNAMIC_HABITS, serializeHabits(resetHabits))
      }
      changed = true
    }

    if (storedWeek != currentWeek) {
      editor.putString(KEY_WEEK_KEY, currentWeek)
      editor.putInt(KEY_DOMINOES_WEEK, 0)
      if (storedWeek != null) {
        val refreshed = loadWeeklyMilestones().map { it.copy(completed = false) }
        editor.putString(KEY_WEEKLY_MILESTONES, serializeMilestones(refreshed))
      }
      changed = true
    }

    if (changed) {
      editor.apply()
    }
  }

  /**
   * Migración silenciosa para quienes ya tenían v1.0.0 instalada:
   * conserva intactos su Gym (4/sem.), Comer bien, Estudio, Agua y metas semanales.
   */
  private fun migrateLegacyHabitsIfNeeded() {
    if (prefs.contains(KEY_DYNAMIC_HABITS)) return

    val hadLegacyData = prefs.contains(KEY_LEGACY_GYM_DONE) ||
      prefs.contains(KEY_LEGACY_WATER_TODAY) ||
      prefs.contains(KEY_TRACKER_DATE)

    val initialHabits = if (hadLegacyData) {
      val waterGoal = prefs.getInt(KEY_LEGACY_WATER_GOAL, 8).coerceIn(4, 16)
      listOf(
        UserHabit(
          id = "gym",
          name = "Ir al gym",
          shortLabel = "Gym",
          type = HabitType.CHECK,
          dailyGoal = 1,
          weeklyTarget = 4,
          todayCount = if (prefs.getBoolean(KEY_LEGACY_GYM_DONE, false)) 1 else 0,
          historyDates = prefs.getStringSet(KEY_LEGACY_GYM_HISTORY, emptySet())?.toSet() ?: emptySet()
        ),
        UserHabit(
          id = "eat_well",
          name = "Comer bien",
          shortLabel = "Comer bien",
          type = HabitType.CHECK,
          dailyGoal = 1,
          todayCount = if (prefs.getBoolean(KEY_LEGACY_EAT_DONE, false)) 1 else 0,
          historyDates = prefs.getStringSet(KEY_LEGACY_EAT_HISTORY, emptySet())?.toSet() ?: emptySet()
        ),
        UserHabit(
          id = "study",
          name = "Estudiar / Cursos",
          shortLabel = "Estudio",
          type = HabitType.CHECK,
          dailyGoal = 1,
          todayCount = if (prefs.getBoolean(KEY_LEGACY_COURSES_DONE, false)) 1 else 0,
          historyDates = prefs.getStringSet(KEY_LEGACY_COURSES_HISTORY, emptySet())?.toSet() ?: emptySet()
        ),
        UserHabit(
          id = "water",
          name = "Beber agua",
          shortLabel = "Agua",
          type = HabitType.COUNTER,
          dailyGoal = waterGoal,
          unitLabel = "vasos",
          todayCount = prefs.getInt(KEY_LEGACY_WATER_TODAY, 0),
          historyDates = prefs.getStringSet(KEY_LEGACY_WATER_HISTORY, emptySet())?.toSet() ?: emptySet()
        )
      )
    } else {
      FocusTrackerLogic.defaultHabits()
    }

    val editor = prefs.edit().putString(KEY_DYNAMIC_HABITS, serializeHabits(initialHabits))

    // Si actualiza desde la v1.0.0 personalizada del creador sin haber reescrito metas,
    // conservamos sus 4 metas reales intactas.
    if (hadLegacyData && !prefs.contains(KEY_WEEKLY_MILESTONES)) {
      val legacyPersonalMilestones = listOf(
        WeeklyMilestone("w1", "Ir al gym mínimo 4 veces esta semana"),
        WeeklyMilestone("w2", "Estudiar el carnet del autobús"),
        WeeklyMilestone("w3", "Hacer backtesting de las 2 estrategias que me quedan"),
        WeeklyMilestone("w4", "Terminar el curso de Hybrid")
      )
      editor.putString(KEY_WEEKLY_MILESTONES, serializeMilestones(legacyPersonalMilestones))
    }

    editor.apply()
  }

  private fun loadState(): FocusTrackerState {
    val today = LocalDate.now()
    ensureDayAndWeek(today)

    return FocusTrackerState(
      dateIso = today.toString(),
      weekKey = FocusTrackerLogic.weekKeyFor(today),
      habits = loadHabits(),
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

  private fun loadHabits(): List<UserHabit> {
    val raw = prefs.getString(KEY_DYNAMIC_HABITS, null)
    if (raw.isNullOrBlank()) return FocusTrackerLogic.defaultHabits()
    val parsed = raw.split(ITEM_SEP).mapNotNull { entry ->
      val p = entry.split(FIELD_SEP)
      if (p.size < 9) return@mapNotNull null
      val type = HabitType.entries.firstOrNull { it.name == p[3] } ?: HabitType.CHECK
      val dates = if (p[8].isBlank()) emptySet() else p[8].split(',').filter { it.isNotBlank() }.toSet()
      UserHabit(
        id = p[0],
        name = p[1],
        shortLabel = p[2],
        type = type,
        dailyGoal = p[4].toIntOrNull()?.coerceAtLeast(1) ?: 1,
        unitLabel = p[5],
        weeklyTarget = p[6].toIntOrNull()?.coerceIn(0, 7) ?: 0,
        todayCount = p[7].toIntOrNull()?.coerceAtLeast(0) ?: 0,
        historyDates = dates
      )
    }
    return parsed.ifEmpty { FocusTrackerLogic.defaultHabits() }
  }

  private fun saveHabits(items: List<UserHabit>) {
    prefs.edit().putString(KEY_DYNAMIC_HABITS, serializeHabits(items)).apply()
  }

  private fun serializeHabits(items: List<UserHabit>): String {
    return items.joinToString(ITEM_SEP) { h ->
      listOf(
        sanitize(h.id),
        sanitize(h.name),
        sanitize(h.shortLabel),
        h.type.name,
        h.dailyGoal.toString(),
        sanitize(h.unitLabel),
        h.weeklyTarget.toString(),
        h.todayCount.toString(),
        h.historyDates.joinToString(",")
      ).joinToString(FIELD_SEP)
    }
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
      "${sanitize(m.id)}$FIELD_SEP${if (m.completed) "1" else "0"}$FIELD_SEP${sanitize(m.title)}"
    }
  }

  private fun sanitize(value: String): String =
    value.replace("\n", " ").replace(FIELD_SEP, " ").replace(ITEM_SEP, " ").trim()

  companion object {
    private const val PREFS_NAME = "calma_focus_tracker_prefs"
    private const val MAX_HABITS = 6

    private const val KEY_TRACKER_DATE = "tracker_date"
    private const val KEY_WEEK_KEY = "tracker_week_key"
    private const val KEY_DYNAMIC_HABITS = "dynamic_habits_v2"
    private const val KEY_BIG_ONE_THING = "big_one_thing"
    private const val KEY_WEEKLY_MILESTONES = "weekly_milestones"
    private const val KEY_DAILY_ONE_THING = "daily_one_thing"
    private const val KEY_DAILY_ONE_THING_DONE = "daily_one_thing_done"
    private const val KEY_DOMINOES_WEEK = "dominoes_week"
    private const val KEY_FOCUSED_MINUTES_TODAY = "focused_minutes_today"
    private const val KEY_SHOW_WINNER_QUOTES = "show_winner_quotes"
    private const val KEY_QUOTE_OFFSET = "quote_offset"

    // Claves legacy v1.0.0 para migración automática sin pérdida de datos
    private const val KEY_LEGACY_GYM_DONE = "gym_done"
    private const val KEY_LEGACY_EAT_DONE = "eat_done"
    private const val KEY_LEGACY_COURSES_DONE = "courses_done"
    private const val KEY_LEGACY_WATER_TODAY = "water_today"
    private const val KEY_LEGACY_WATER_GOAL = "water_goal"
    private const val KEY_LEGACY_GYM_HISTORY = "gym_history"
    private const val KEY_LEGACY_EAT_HISTORY = "eat_history"
    private const val KEY_LEGACY_COURSES_HISTORY = "courses_history"
    private const val KEY_LEGACY_WATER_HISTORY = "water_history"

    private const val FIELD_SEP = "\u001F"
    private const val ITEM_SEP = "\u001E"

    private const val DEFAULT_BIG_ONE_THING =
      "Construir mi versión más fuerte, enfocada y libre."
    private const val DEFAULT_DAILY_ONE_THING =
      "Dedicar un bloque sin distracciones a mi prioridad de hoy."

    @Volatile
    private var INSTANCE: FocusTrackerPreferences? = null

    fun getInstance(context: Context): FocusTrackerPreferences {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: FocusTrackerPreferences(context).also { INSTANCE = it }
      }
    }
  }
}
