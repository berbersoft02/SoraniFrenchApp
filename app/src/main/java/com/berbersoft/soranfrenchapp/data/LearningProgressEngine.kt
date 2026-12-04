package com.berbersoft.soranfrenchapp.data

import kotlin.math.roundToInt

/**
 * Immutable snapshot of the learner's daily progress, streak, and achievement milestones.
 */
data class ProgressSnapshot(
    val dailyProgress: Int = 0,
    val dailyGoal: Int = DEFAULT_DAILY_GOAL,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastActiveEpochDay: Long = 0L,
    val totalExercisesCompleted: Int = 0,
    val totalCorrectAnswers: Int = 0,
    val hasCompletedSession: Boolean = false,
    val hasPerfectSession: Boolean = false
) {
    companion object {
        const val DEFAULT_DAILY_GOAL = 10
    }
}

/**
 * Represents a learner achievement and whether it has been unlocked.
 */
data class AchievementStatus(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean
)

/**
 * Aggregated statistics for a single practice session.
 */
data class SessionSummary(
    val totalAnswered: Int,
    val correctCount: Int,
    val accuracyPercent: Int,
    val isPerfect: Boolean
)

/**
 * Pure-Kotlin domain engine for daily progress rollovers, consecutive-day streak tracking,
 * session summaries, achievement evaluation, and personalized greetings.
 */
object LearningProgressEngine {

    /**
     * Normalizes [snapshot] for [todayEpochDay], resetting daily progress when a new day starts
     * and resetting the active streak if at least one full day was missed.
     */
    fun normalizeForDay(snapshot: ProgressSnapshot, todayEpochDay: Long): ProgressSnapshot {
        val safeGoal = if (snapshot.dailyGoal > 0) snapshot.dailyGoal else ProgressSnapshot.DEFAULT_DAILY_GOAL
        val safeDaily = snapshot.dailyProgress.coerceAtLeast(0)
        val safeStreak = snapshot.currentStreak.coerceAtLeast(0)
        val safeLongest = maxOf(snapshot.longestStreak.coerceAtLeast(0), safeStreak)

        if (snapshot.lastActiveEpochDay <= 0L || todayEpochDay <= snapshot.lastActiveEpochDay) {
            return snapshot.copy(
                dailyProgress = safeDaily,
                dailyGoal = safeGoal,
                currentStreak = safeStreak,
                longestStreak = safeLongest,
                totalExercisesCompleted = snapshot.totalExercisesCompleted.coerceAtLeast(0),
                totalCorrectAnswers = snapshot.totalCorrectAnswers.coerceAtLeast(0)
            )
        }

        val daysElapsed = todayEpochDay - snapshot.lastActiveEpochDay
        val updatedStreak = if (daysElapsed > 1L) 0 else safeStreak

        return snapshot.copy(
            dailyProgress = 0,
            dailyGoal = safeGoal,
            currentStreak = updatedStreak,
            longestStreak = safeLongest,
            totalExercisesCompleted = snapshot.totalExercisesCompleted.coerceAtLeast(0),
            totalCorrectAnswers = snapshot.totalCorrectAnswers.coerceAtLeast(0)
        )
    }

    /**
     * Records a completed practice answer on [todayEpochDay], updating daily progress,
     * total counts, and consecutive-day streak state.
     */
    fun recordPracticeAnswer(
        snapshot: ProgressSnapshot,
        isCorrect: Boolean,
        todayEpochDay: Long
    ): ProgressSnapshot {
        val normalized = normalizeForDay(snapshot, todayEpochDay)

        val updatedStreak = when {
            normalized.lastActiveEpochDay == todayEpochDay -> maxOf(1, normalized.currentStreak)
            normalized.lastActiveEpochDay == todayEpochDay - 1L -> normalized.currentStreak + 1
            else -> 1
        }
        val updatedLongest = maxOf(normalized.longestStreak, updatedStreak)
        val updatedTotal = normalized.totalExercisesCompleted + 1
        val updatedCorrect = normalized.totalCorrectAnswers + if (isCorrect) 1 else 0

        return normalized.copy(
            dailyProgress = normalized.dailyProgress + 1,
            currentStreak = updatedStreak,
            longestStreak = updatedLongest,
            lastActiveEpochDay = todayEpochDay,
            totalExercisesCompleted = updatedTotal,
            totalCorrectAnswers = updatedCorrect
        )
    }

    /**
     * Records completion of a practice session, unlocking session-level achievement flags.
     */
    fun recordSessionCompletion(
        snapshot: ProgressSnapshot,
        results: List<ExerciseResult>
    ): ProgressSnapshot {
        if (results.isEmpty()) return snapshot
        val sessionPerfect = results.all { it.isCorrect }
        return snapshot.copy(
            hasCompletedSession = true,
            hasPerfectSession = snapshot.hasPerfectSession || sessionPerfect
        )
    }

    /**
     * Calculates overall lifetime accuracy as an integer percentage from 0 to 100.
     */
    fun calculateOverallAccuracyPercent(snapshot: ProgressSnapshot): Int {
        val ratio = ExerciseEngine.calculateAccuracy(
            correctCount = snapshot.totalCorrectAnswers,
            totalCount = snapshot.totalExercisesCompleted
        )
        return (ratio * 100f).roundToInt().coerceIn(0, 100)
    }

    /**
     * Summarizes a practice session's [results] using [ExerciseEngine.calculateScore].
     */
    fun calculateSessionStats(results: List<ExerciseResult>): SessionSummary {
        val total = results.size
        val correct = results.count { it.isCorrect }
        val ratio = ExerciseEngine.calculateScore(results)
        val percent = (ratio * 100f).roundToInt().coerceIn(0, 100)
        return SessionSummary(
            totalAnswered = total,
            correctCount = correct,
            accuracyPercent = percent,
            isPerfect = total > 0 && correct == total
        )
    }

    /**
     * Evaluates learner achievement milestones from [snapshot].
     */
    fun evaluateAchievements(snapshot: ProgressSnapshot): List<AchievementStatus> {
        return listOf(
            AchievementStatus(
                id = "first_practice",
                title = "First Steps",
                description = "Complete your first practice exercise",
                unlocked = snapshot.hasCompletedSession || snapshot.totalExercisesCompleted > 0
            ),
            AchievementStatus(
                id = "three_day_streak",
                title = "3-Day Streak",
                description = "Maintain a 3-day learning streak",
                unlocked = snapshot.currentStreak >= 3 || snapshot.longestStreak >= 3
            ),
            AchievementStatus(
                id = "daily_goal",
                title = "Daily Goal",
                description = "Reach your daily practice target",
                unlocked = snapshot.dailyGoal > 0 && snapshot.dailyProgress >= snapshot.dailyGoal
            ),
            AchievementStatus(
                id = "perfect_score",
                title = "Perfect Score",
                description = "Get 100% accuracy in a practice session",
                unlocked = snapshot.hasPerfectSession
            )
        )
    }

    /**
     * Formats a time-of-day greeting for the home screen, falling back to "Learner"
     * when [userName] is null or blank.
     */
    fun formatGreeting(hourOfDay: Int, userName: String?): String {
        val greeting = when (hourOfDay) {
            in 0..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
        val displayName = userName?.trim().takeUnless { it.isNullOrEmpty() } ?: "Learner"
        return "$greeting, $displayName"
    }
}
