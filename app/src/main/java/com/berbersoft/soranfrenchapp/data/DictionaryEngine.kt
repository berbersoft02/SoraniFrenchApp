package com.berbersoft.soranfrenchapp.data

/**
 * Domain engine responsible for aggregating dictionary entries (vocabulary + phrases),
 * applying combined lesson/saved/text search filters, and grouping entries for display.
 */
object DictionaryEngine {
    const val PHRASES_LESSON_ID = "phrases"
    const val PHRASEBOOK_CATEGORY_TITLE = "Phrasebook"
    const val OTHER_CATEGORY_TITLE = "Other"

    /**
     * Builds a unified dictionary catalog from lesson vocabulary and common phrases,
     * deduplicating entries by [VocabularyItem.id] while preserving insertion order.
     */
    fun buildDictionaryCatalog(
        vocabulary: List<VocabularyItem> = DummyData.getAllVocabulary(),
        phrases: List<Phrase> = DummyData.getAllPhrases()
    ): List<VocabularyItem> {
        val phraseAsVocabulary = phrases.map { phrase ->
            VocabularyItem(
                id = phrase.id,
                french = phrase.french,
                english = phrase.english,
                kurdish = phrase.kurdish,
                pronunciation = phrase.pronunciation,
                example = "",
                lessonId = PHRASES_LESSON_ID
            )
        }
        return (vocabulary + phraseAsVocabulary).distinctBy { it.id }
    }

    /**
     * Filters [items] by optional [lessonId], optional [savedIds] restriction, and [query].
     * All active filters compose together; [query] matches French, English, Kurdish,
     * pronunciation, or example text case-insensitively after trimming whitespace.
     */
    fun filterAndSearch(
        items: List<VocabularyItem>,
        query: String = "",
        lessonId: String? = null,
        savedIds: Set<String>? = null
    ): List<VocabularyItem> {
        val normalizedQuery = query.trim()
        return items.filter { item ->
            val matchesLesson = lessonId == null || item.lessonId == lessonId
            val matchesSaved = savedIds == null || item.id in savedIds
            val matchesQuery = normalizedQuery.isEmpty() ||
                item.french.contains(normalizedQuery, ignoreCase = true) ||
                item.english.contains(normalizedQuery, ignoreCase = true) ||
                item.kurdish.contains(normalizedQuery, ignoreCase = true) ||
                item.pronunciation.contains(normalizedQuery, ignoreCase = true) ||
                item.example.contains(normalizedQuery, ignoreCase = true)

            matchesLesson && matchesSaved && matchesQuery
        }
    }

    /**
     * Groups dictionary [items] by human-readable category title derived from [lessons].
     */
    fun groupByCategory(
        items: List<VocabularyItem>,
        lessons: List<Lesson> = DummyData.recentLessons
    ): Map<String, List<VocabularyItem>> {
        val lessonTitles = lessons.associate { it.id to it.title }
        return items.groupBy { item ->
            lessonTitles[item.lessonId]
                ?: if (item.lessonId == PHRASES_LESSON_ID) PHRASEBOOK_CATEGORY_TITLE else OTHER_CATEGORY_TITLE
        }
    }
}
