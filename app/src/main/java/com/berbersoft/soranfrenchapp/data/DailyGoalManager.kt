package com.berbersoft.soranfrenchapp.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

object DailyGoalManager {
    private const val PREFS_NAME = "daily_goal_prefs"
    private const val KEY_DAILY_PROGRESS = "daily_progress"
    private const val KEY_LAST_UPDATE = "last_update"
    private const val KEY_LAST_ACTIVE_DAY = "last_active_day"
    private const val KEY_DAILY_GOAL = "daily_goal"
    private const val KEY_CURRENT_STREAK = "current_streak"
    private const val KEY_LONGEST_STREAK = "longest_streak"
    private const val KEY_TOTAL_EXERCISES = "total_exercises"
    private const val KEY_TOTAL_CORRECT = "total_correct"
    private const val KEY_COMPLETED_SESSION = "completed_session"
    private const val KEY_PERFECT_SESSION = "perfect_session"
    private const val DEFAULT_DAILY_GOAL = ProgressSnapshot.DEFAULT_DAILY_GOAL

    private lateinit var prefs: SharedPreferences
    private val _snapshotFlow = MutableStateFlow(ProgressSnapshot())
    val snapshotFlow: StateFlow<ProgressSnapshot> = _snapshotFlow.asStateFlow()

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        checkAndResetProgress()
        _snapshotFlow.value = LearningProgressEngine.normalizeForDay(
            readRawSnapshot(),
            LocalDate.now().toEpochDay()
        )
    }

    fun incrementProgress() {
        recordAnswer(isCorrect = true)
    }

    fun recordAnswer(isCorrect: Boolean, todayEpochDay: Long = LocalDate.now().toEpochDay()) {
        if (!::prefs.isInitialized) return
        val updated = LearningProgressEngine.recordPracticeAnswer(
            snapshot = readRawSnapshot(),
            isCorrect = isCorrect,
            todayEpochDay = todayEpochDay
        )
        persistSnapshot(updated, lastUpdateEpochDay = todayEpochDay)
    }

    fun recordSessionCompleted(results: List<ExerciseResult>) {
        if (!::prefs.isInitialized || results.isEmpty()) return
        val updated = LearningProgressEngine.recordSessionCompletion(
            snapshot = readRawSnapshot(),
            results = results
        )
        prefs.edit()
            .putBoolean(KEY_COMPLETED_SESSION, updated.hasCompletedSession)
            .putBoolean(KEY_PERFECT_SESSION, updated.hasPerfectSession)
            .apply()
        _snapshotFlow.value = LearningProgressEngine.normalizeForDay(
            readRawSnapshot(),
            LocalDate.now().toEpochDay()
        )
    }

    fun getProgress(): Int {
        if (!::prefs.isInitialized) return 0
        checkAndResetProgress()
        return prefs.getInt(KEY_DAILY_PROGRESS, 0)
    }

    fun getDailyGoal(): Int {
        if (!::prefs.isInitialized) return DEFAULT_DAILY_GOAL
        return prefs.getInt(KEY_DAILY_GOAL, DEFAULT_DAILY_GOAL)
    }

    fun setDailyGoal(goal: Int) {
        if (!::prefs.isInitialized) return
        val safeGoal = if (goal > 0) goal else DEFAULT_DAILY_GOAL
        prefs.edit().putInt(KEY_DAILY_GOAL, safeGoal).apply()
        _snapshotFlow.value = LearningProgressEngine.normalizeForDay(
            readRawSnapshot(),
            LocalDate.now().toEpochDay()
        )
    }

    fun getCurrentStreak(): Int = getSnapshot().currentStreak

    fun getLongestStreak(): Int = getSnapshot().longestStreak

    fun getTotalExercises(): Int = getSnapshot().totalExercisesCompleted

    fun getOverallAccuracyPercent(): Int =
        LearningProgressEngine.calculateOverallAccuracyPercent(getSnapshot())

    fun getAchievements(): List<AchievementStatus> =
        LearningProgressEngine.evaluateAchievements(getSnapshot())

    fun getSnapshot(todayEpochDay: Long = LocalDate.now().toEpochDay()): ProgressSnapshot {
        if (!::prefs.isInitialized) return ProgressSnapshot()
        checkAndResetProgress(todayEpochDay)
        return LearningProgressEngine.normalizeForDay(readRawSnapshot(), todayEpochDay)
    }

    fun calculateProgressPercentage(progress: Int, goal: Int): Float {
        if (goal <= 0 || progress <= 0) return 0f
        return (progress.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
    }

    fun getProgressPercentage(): Float {
        return calculateProgressPercentage(getProgress(), getDailyGoal())
    }

    private fun checkAndResetProgress(todayEpochDay: Long = LocalDate.now().toEpochDay()) {
        if (!::prefs.isInitialized) return
        val lastUpdate = prefs.getLong(KEY_LAST_UPDATE, 0L)
        if (lastUpdate < todayEpochDay) {
            val normalized = LearningProgressEngine.normalizeForDay(readRawSnapshot(), todayEpochDay)
            persistSnapshot(normalized, lastUpdateEpochDay = todayEpochDay)
        }
    }

    private fun readRawSnapshot(): ProgressSnapshot {
        return ProgressSnapshot(
            dailyProgress = prefs.getInt(KEY_DAILY_PROGRESS, 0),
            dailyGoal = prefs.getInt(KEY_DAILY_GOAL, DEFAULT_DAILY_GOAL),
            currentStreak = prefs.getInt(KEY_CURRENT_STREAK, 0),
            longestStreak = prefs.getInt(KEY_LONGEST_STREAK, 0),
            lastActiveEpochDay = prefs.getLong(KEY_LAST_ACTIVE_DAY, 0L),
            totalExercisesCompleted = prefs.getInt(KEY_TOTAL_EXERCISES, 0),
            totalCorrectAnswers = prefs.getInt(KEY_TOTAL_CORRECT, 0),
            hasCompletedSession = prefs.getBoolean(KEY_COMPLETED_SESSION, false),
            hasPerfectSession = prefs.getBoolean(KEY_PERFECT_SESSION, false)
        )
    }

    private fun persistSnapshot(snapshot: ProgressSnapshot, lastUpdateEpochDay: Long) {
        prefs.edit()
            .putInt(KEY_DAILY_PROGRESS, snapshot.dailyProgress)
            .putInt(KEY_DAILY_GOAL, snapshot.dailyGoal)
            .putInt(KEY_CURRENT_STREAK, snapshot.currentStreak)
            .putInt(KEY_LONGEST_STREAK, snapshot.longestStreak)
            .putLong(KEY_LAST_ACTIVE_DAY, snapshot.lastActiveEpochDay)
            .putLong(KEY_LAST_UPDATE, lastUpdateEpochDay)
            .putInt(KEY_TOTAL_EXERCISES, snapshot.totalExercisesCompleted)
            .putInt(KEY_TOTAL_CORRECT, snapshot.totalCorrectAnswers)
            .putBoolean(KEY_COMPLETED_SESSION, snapshot.hasCompletedSession)
            .putBoolean(KEY_PERFECT_SESSION, snapshot.hasPerfectSession)
            .apply()
        _snapshotFlow.value = snapshot
    }
}
