package com.berbersoft.soranfrenchapp

import com.berbersoft.soranfrenchapp.data.ExerciseResult
import com.berbersoft.soranfrenchapp.data.ExerciseType
import com.berbersoft.soranfrenchapp.data.LearningProgressEngine
import com.berbersoft.soranfrenchapp.data.ProgressSnapshot
import com.berbersoft.soranfrenchapp.data.VocabularyItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LearningProgressEngineTest {

    private val sampleItem = VocabularyItem(
        id = "v1",
        french = "Bonjour",
        english = "Hello",
        kurdish = "سڵاو",
        pronunciation = "bohn-ZHOOR",
        lessonId = "1"
    )

    @Test
    fun testRecordPracticeAnswer_firstActivityStartsStreakAtOne() {
        val initial = ProgressSnapshot()
        val updated = LearningProgressEngine.recordPracticeAnswer(
            snapshot = initial,
            isCorrect = true,
            todayEpochDay = 100L
        )

        assertEquals(1, updated.dailyProgress)
        assertEquals(1, updated.currentStreak)
        assertEquals(1, updated.longestStreak)
        assertEquals(100L, updated.lastActiveEpochDay)
        assertEquals(1, updated.totalExercisesCompleted)
        assertEquals(1, updated.totalCorrectAnswers)
    }

    @Test
    fun testRecordPracticeAnswer_sameDayDoesNotInflateStreak() {
        val day1First = LearningProgressEngine.recordPracticeAnswer(ProgressSnapshot(), true, 100L)
        val day1Second = LearningProgressEngine.recordPracticeAnswer(day1First, false, 100L)
        val day1Third = LearningProgressEngine.recordPracticeAnswer(day1Second, true, 100L)

        assertEquals(3, day1Third.dailyProgress)
        assertEquals(1, day1Third.currentStreak)
        assertEquals(1, day1Third.longestStreak)
        assertEquals(3, day1Third.totalExercisesCompleted)
        assertEquals(2, day1Third.totalCorrectAnswers)
    }

    @Test
    fun testRecordPracticeAnswer_consecutiveDaysIncrementStreakAndResetDailyProgress() {
        val day1 = LearningProgressEngine.recordPracticeAnswer(ProgressSnapshot(), true, 100L)
        val day1Again = LearningProgressEngine.recordPracticeAnswer(day1, true, 100L)
        val day2 = LearningProgressEngine.recordPracticeAnswer(day1Again, true, 101L)
        val day3 = LearningProgressEngine.recordPracticeAnswer(day2, false, 102L)

        assertEquals(1, day3.dailyProgress)
        assertEquals(3, day3.currentStreak)
        assertEquals(3, day3.longestStreak)
        assertEquals(102L, day3.lastActiveEpochDay)
        assertEquals(4, day3.totalExercisesCompleted)
        assertEquals(3, day3.totalCorrectAnswers)
    }

    @Test
    fun testNormalizeForDay_missedDayResetsCurrentStreakButPreservesLongest() {
        val afterStreak = ProgressSnapshot(
            dailyProgress = 6,
            dailyGoal = 10,
            currentStreak = 4,
            longestStreak = 4,
            lastActiveEpochDay = 100L,
            totalExercisesCompleted = 20,
            totalCorrectAnswers = 16
        )

        // Day 101 (next day) keeps streak alive and resets dailyProgress
        val nextDay = LearningProgressEngine.normalizeForDay(afterStreak, todayEpochDay = 101L)
        assertEquals(0, nextDay.dailyProgress)
        assertEquals(4, nextDay.currentStreak)

        // Day 102 (one full day skipped) resets currentStreak to 0, keeps longestStreak = 4
        val missedDay = LearningProgressEngine.normalizeForDay(afterStreak, todayEpochDay = 102L)
        assertEquals(0, missedDay.dailyProgress)
        assertEquals(0, missedDay.currentStreak)
        assertEquals(4, missedDay.longestStreak)

        // Practicing again on Day 102 restarts streak at 1
        val restarted = LearningProgressEngine.recordPracticeAnswer(afterStreak, true, todayEpochDay = 102L)
        assertEquals(1, restarted.dailyProgress)
        assertEquals(1, restarted.currentStreak)
        assertEquals(4, restarted.longestStreak)
    }

    @Test
    fun testRecordSessionCompletion_tracksPerfectAndNonPerfectSessions() {
        val initial = ProgressSnapshot()

        val emptyUpdated = LearningProgressEngine.recordSessionCompletion(initial, emptyList())
        assertFalse(emptyUpdated.hasCompletedSession)
        assertFalse(emptyUpdated.hasPerfectSession)

        val mixedResults = listOf(
            ExerciseResult("1", sampleItem, ExerciseType.MULTIPLE_CHOICE, isCorrect = true),
            ExerciseResult("2", sampleItem, ExerciseType.TRANSLATION, isCorrect = false)
        )
        val afterMixed = LearningProgressEngine.recordSessionCompletion(initial, mixedResults)
        assertTrue(afterMixed.hasCompletedSession)
        assertFalse(afterMixed.hasPerfectSession)

        val perfectResults = listOf(
            ExerciseResult("3", sampleItem, ExerciseType.MULTIPLE_CHOICE, isCorrect = true),
            ExerciseResult("4", sampleItem, ExerciseType.MATCHING, isCorrect = true)
        )
        val afterPerfect = LearningProgressEngine.recordSessionCompletion(afterMixed, perfectResults)
        assertTrue(afterPerfect.hasCompletedSession)
        assertTrue(afterPerfect.hasPerfectSession)
    }

    @Test
    fun testCalculateSessionStats_andOverallAccuracy() {
        val emptySummary = LearningProgressEngine.calculateSessionStats(emptyList())
        assertEquals(0, emptySummary.totalAnswered)
        assertEquals(0, emptySummary.correctCount)
        assertEquals(0, emptySummary.accuracyPercent)
        assertFalse(emptySummary.isPerfect)

        val results = listOf(
            ExerciseResult("1", sampleItem, ExerciseType.MULTIPLE_CHOICE, isCorrect = true),
            ExerciseResult("2", sampleItem, ExerciseType.TRANSLATION, isCorrect = true),
            ExerciseResult("3", sampleItem, ExerciseType.MATCHING, isCorrect = false),
            ExerciseResult("4", sampleItem, ExerciseType.MULTIPLE_CHOICE, isCorrect = true)
        )
        val summary = LearningProgressEngine.calculateSessionStats(results)
        assertEquals(4, summary.totalAnswered)
        assertEquals(3, summary.correctCount)
        assertEquals(75, summary.accuracyPercent)
        assertFalse(summary.isPerfect)

        val perfectSummary = LearningProgressEngine.calculateSessionStats(results.filter { it.isCorrect })
        assertTrue(perfectSummary.isPerfect)
        assertEquals(100, perfectSummary.accuracyPercent)

        val snapshot = ProgressSnapshot(totalExercisesCompleted = 8, totalCorrectAnswers = 6)
        assertEquals(75, LearningProgressEngine.calculateOverallAccuracyPercent(snapshot))
        assertEquals(0, LearningProgressEngine.calculateOverallAccuracyPercent(ProgressSnapshot()))
    }

    @Test
    fun testEvaluateAchievements_unlocksExpectedMilestones() {
        val locked = LearningProgressEngine.evaluateAchievements(ProgressSnapshot())
        assertEquals(4, locked.size)
        assertTrue(locked.none { it.unlocked })

        val unlockedSnapshot = ProgressSnapshot(
            dailyProgress = 10,
            dailyGoal = 10,
            currentStreak = 3,
            longestStreak = 3,
            totalExercisesCompleted = 10,
            totalCorrectAnswers = 10,
            hasCompletedSession = true,
            hasPerfectSession = true
        )
        val unlocked = LearningProgressEngine.evaluateAchievements(unlockedSnapshot)
        assertTrue(unlocked.all { it.unlocked })
    }

    @Test
    fun testFormatGreeting_handlesTimesAndBlankNames() {
        assertEquals("Good morning, Soran", LearningProgressEngine.formatGreeting(9, "  Soran  "))
        assertEquals("Good afternoon, Learner", LearningProgressEngine.formatGreeting(14, null))
        assertEquals("Good evening, Learner", LearningProgressEngine.formatGreeting(20, "   "))
    }
}
