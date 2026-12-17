package com.berbersoft.soranfrenchapp

import com.berbersoft.soranfrenchapp.data.DummyData
import com.berbersoft.soranfrenchapp.data.InMemoryLessonMasteryStorage
import com.berbersoft.soranfrenchapp.data.LessonMasteryEngine
import com.berbersoft.soranfrenchapp.data.LessonMasteryRepository
import com.berbersoft.soranfrenchapp.data.LessonStudyGuideProvider
import com.berbersoft.soranfrenchapp.data.StudyGuideSectionType
import com.berbersoft.soranfrenchapp.data.VocabularyItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonMasteryEngineTest {

    private val sampleCatalog = listOf(
        VocabularyItem("w1", "Bonjour", "Hello", "سڵاو", "bohn-ZHOOR", lessonId = "1"),
        VocabularyItem("w2", "Merci", "Thank you", "سوپاس", "mehr-SEE", lessonId = "1"),
        VocabularyItem("w3", "Un", "One", "یەک", "uhn", lessonId = "2"),
        VocabularyItem("w4", "Deux", "Two", "دوو", "duh", lessonId = "2")
    )

    @Test
    fun testCalculateLessonProgress_tracksMasteredCountsAndRatio() {
        val noneMastered = LessonMasteryEngine.calculateLessonProgress(
            lessonId = "1",
            masteredIds = emptySet(),
            catalog = sampleCatalog
        )
        assertEquals(0, noneMastered.masteredCount)
        assertEquals(2, noneMastered.totalCount)
        assertEquals(0f, noneMastered.progressRatio, 0.001f)

        val partial = LessonMasteryEngine.calculateLessonProgress(
            lessonId = "1",
            masteredIds = setOf("w1", "w3"),
            catalog = sampleCatalog
        )
        assertEquals(1, partial.masteredCount)
        assertEquals(2, partial.totalCount)
        assertEquals(0.5f, partial.progressRatio, 0.001f)

        val complete = LessonMasteryEngine.calculateLessonProgress(
            lessonId = "1",
            masteredIds = setOf("w1", "w2"),
            catalog = sampleCatalog
        )
        assertEquals(2, complete.masteredCount)
        assertEquals(1.0f, complete.progressRatio, 0.001f)
    }

    @Test
    fun testCalculateLessonProgress_emptyOrUnknownLessonReturnsZero() {
        val unknown = LessonMasteryEngine.calculateLessonProgress(
            lessonId = "999",
            masteredIds = setOf("w1"),
            catalog = sampleCatalog
        )
        assertEquals(0, unknown.masteredCount)
        assertEquals(0, unknown.totalCount)
        assertEquals(0f, unknown.progressRatio, 0.001f)
    }

    @Test
    fun testCalculateOverallMasteryPercent() {
        assertEquals(0, LessonMasteryEngine.calculateOverallMasteryPercent(setOf("w1"), emptyList()))
        assertEquals(0, LessonMasteryEngine.calculateOverallMasteryPercent(emptySet(), sampleCatalog))
        assertEquals(50, LessonMasteryEngine.calculateOverallMasteryPercent(setOf("w1", "w3"), sampleCatalog))
        assertEquals(100, LessonMasteryEngine.calculateOverallMasteryPercent(setOf("w1", "w2", "w3", "w4", "extra"), sampleCatalog))
    }

    @Test
    fun testRepository_recordsPersistsAndResetsMastery() {
        val storage = InMemoryLessonMasteryStorage(initialIds = setOf("w1"))
        val repository = LessonMasteryRepository(storage)

        assertTrue(repository.isMastered("w1"))
        assertEquals(setOf("w1"), repository.masteredIds.value)

        assertFalse("Incorrect attempt must not mark mastered", repository.recordAttempt("w2", isCorrect = false))
        assertFalse(repository.isMastered("w2"))

        assertFalse("Blank IDs must be ignored", repository.recordAttempt("   ", isCorrect = true))

        assertTrue("First correct attempt should mark mastered", repository.recordAttempt("w2", isCorrect = true))
        assertFalse("Duplicate correct attempt should return false", repository.recordAttempt("w2", isCorrect = true))
        assertEquals(setOf("w1", "w2"), storage.loadMasteredIds())

        assertTrue(repository.recordAttempt("w3", isCorrect = true))
        repository.resetLesson("1", sampleCatalog)
        assertEquals(setOf("w3"), repository.masteredIds.value)
        assertEquals(setOf("w3"), storage.loadMasteredIds())

        repository.clearAll()
        assertTrue(repository.masteredIds.value.isEmpty())
        assertTrue(storage.loadMasteredIds().isEmpty())
    }

    @Test
    fun testStudyGuideProvider_returnsGuidesForAllLessonsAndFallback() {
        DummyData.recentLessons.forEach { lesson ->
            StudyGuideSectionType.values().forEach { sectionType ->
                val guide = LessonStudyGuideProvider.getGuide(lesson.id, sectionType)
                assertEquals(lesson.id, guide.lessonId)
                assertTrue(guide.title.isNotBlank())
                assertTrue(guide.summary.isNotBlank())
                assertTrue("Expected study tips for lesson ${lesson.id} ($sectionType)", guide.tips.isNotEmpty())
                guide.tips.forEach { tip ->
                    assertTrue(tip.heading.isNotBlank())
                    assertTrue(tip.explanation.isNotBlank())
                    assertTrue(tip.example.isNotBlank())
                }
            }
        }

        val fallback = LessonStudyGuideProvider.getGuide("unknown_lesson", StudyGuideSectionType.GRAMMAR)
        assertEquals("unknown_lesson", fallback.lessonId)
        assertTrue(fallback.tips.isNotEmpty())
    }
}
