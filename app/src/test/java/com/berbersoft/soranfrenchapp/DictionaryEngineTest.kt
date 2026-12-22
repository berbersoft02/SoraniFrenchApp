package com.berbersoft.soranfrenchapp

import com.berbersoft.soranfrenchapp.data.DictionaryEngine
import com.berbersoft.soranfrenchapp.data.DummyData
import com.berbersoft.soranfrenchapp.data.Lesson
import com.berbersoft.soranfrenchapp.data.Phrase
import com.berbersoft.soranfrenchapp.data.PhraseCategory
import com.berbersoft.soranfrenchapp.data.VocabularyItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DictionaryEngineTest {

    private val sampleVocabulary = listOf(
        VocabularyItem(
            id = "v1",
            french = "Bonjour",
            english = "Hello",
            kurdish = "سڵاو",
            pronunciation = "bohn-ZHOOR",
            example = "Bonjour, comment ça va?",
            lessonId = "1"
        ),
        VocabularyItem(
            id = "v2",
            french = "Un",
            english = "One",
            kurdish = "یەک",
            pronunciation = "uhn",
            example = "Un café, s'il vous plaît.",
            lessonId = "2"
        ),
        VocabularyItem(
            id = "v3",
            french = "Merci",
            english = "Thank you",
            kurdish = "سوپاس",
            pronunciation = "mehr-SEE",
            example = "Merci beaucoup!",
            lessonId = "1"
        )
    )

    private val samplePhrases = listOf(
        Phrase(
            id = "p1",
            french = "J'ai faim",
            english = "I am hungry",
            kurdish = "برسیمە",
            pronunciation = "zhay fam",
            category = PhraseCategory.DINING
        ),
        Phrase(
            id = "v1",
            french = "Duplicate ID should be deduplicated",
            english = "Duplicate",
            kurdish = "دووبارە",
            pronunciation = "dup",
            category = PhraseCategory.BASIC_EXPRESSIONS
        )
    )

    @Test
    fun testBuildDictionaryCatalog_combinesAndDeduplicatesById() {
        val catalog = DictionaryEngine.buildDictionaryCatalog(sampleVocabulary, samplePhrases)
        assertEquals(4, catalog.size)
        assertEquals(listOf("v1", "v2", "v3", "p1"), catalog.map { it.id })
        assertEquals(DictionaryEngine.PHRASES_LESSON_ID, catalog.last().lessonId)
        assertEquals("Bonjour", catalog.first().french)
    }

    @Test
    fun testBuildDictionaryCatalog_dummyDataHasUniqueIds() {
        val catalog = DictionaryEngine.buildDictionaryCatalog()
        assertTrue(catalog.isNotEmpty())
        assertEquals(catalog.size, catalog.map { it.id }.toSet().size)
        assertTrue(catalog.any { it.lessonId == DictionaryEngine.PHRASES_LESSON_ID })
    }

    @Test
    fun testFilterAndSearch_composesLessonAndQueryFilters() {
        val catalog = DictionaryEngine.buildDictionaryCatalog(sampleVocabulary, samplePhrases)

        val all = DictionaryEngine.filterAndSearch(catalog)
        assertEquals(4, all.size)

        val lesson1Only = DictionaryEngine.filterAndSearch(catalog, lessonId = "1")
        assertEquals(listOf("v1", "v3"), lesson1Only.map { it.id })

        val lesson1AndQuery = DictionaryEngine.filterAndSearch(
            items = catalog,
            query = "  thank ",
            lessonId = "1"
        )
        assertEquals(listOf("v3"), lesson1AndQuery.map { it.id })

        val lesson2WithLesson1Query = DictionaryEngine.filterAndSearch(
            items = catalog,
            query = "Bonjour",
            lessonId = "2"
        )
        assertTrue(lesson2WithLesson1Query.isEmpty())
    }

    @Test
    fun testFilterAndSearch_matchesKurdishPronunciationAndExample() {
        val catalog = DictionaryEngine.buildDictionaryCatalog(sampleVocabulary, samplePhrases)

        val kurdishMatch = DictionaryEngine.filterAndSearch(catalog, query = "سڵاو")
        assertEquals(listOf("v1"), kurdishMatch.map { it.id })

        val pronunciationMatch = DictionaryEngine.filterAndSearch(catalog, query = "ZHAY")
        assertEquals(listOf("p1"), pronunciationMatch.map { it.id })

        val exampleMatch = DictionaryEngine.filterAndSearch(catalog, query = "café")
        assertEquals(listOf("v2"), exampleMatch.map { it.id })
    }

    @Test
    fun testFilterAndSearch_respectsSavedIdsFilter() {
        val catalog = DictionaryEngine.buildDictionaryCatalog(sampleVocabulary, samplePhrases)

        val savedInLesson1 = DictionaryEngine.filterAndSearch(
            items = catalog,
            lessonId = "1",
            savedIds = setOf("v2", "v3")
        )
        assertEquals(listOf("v3"), savedInLesson1.map { it.id })
    }

    @Test
    fun testGroupByCategory_mapsLessonsPhrasebookAndFallbackWithoutCollision() {
        val lessons = listOf(
            Lesson("1", "Basic Greetings", "Desc", 0),
            Lesson("3", "Common Phrases", "Desc", 0)
        )
        val items = listOf(
            sampleVocabulary[0],
            VocabularyItem("v99", "S'il vous plaît", "Please", "تکایە", "seel voo play", lessonId = "3"),
            VocabularyItem("p1", "J'ai faim", "I am hungry", "برسیمە", "zhay fam", lessonId = DictionaryEngine.PHRASES_LESSON_ID),
            VocabularyItem("x1", "Extra", "Extra", "زیادە", "ekstra", lessonId = "unknown")
        )

        val grouped = DictionaryEngine.groupByCategory(items, lessons)
        assertEquals(4, grouped.size)
        assertTrue(grouped.containsKey("Basic Greetings"))
        assertTrue(grouped.containsKey("Common Phrases"))
        assertTrue(grouped.containsKey(DictionaryEngine.PHRASEBOOK_CATEGORY_TITLE))
        assertTrue(grouped.containsKey(DictionaryEngine.OTHER_CATEGORY_TITLE))
        assertFalse(
            grouped["Common Phrases"]!!.any { it.lessonId == DictionaryEngine.PHRASES_LESSON_ID }
        )

        val dummyGrouped = DictionaryEngine.groupByCategory(DictionaryEngine.buildDictionaryCatalog())
        assertEquals(
            DummyData.recentLessons.map { it.title }.toSet() +
                DictionaryEngine.PHRASEBOOK_CATEGORY_TITLE +
                DictionaryEngine.OTHER_CATEGORY_TITLE,
            dummyGrouped.keys
        )
    }
}
