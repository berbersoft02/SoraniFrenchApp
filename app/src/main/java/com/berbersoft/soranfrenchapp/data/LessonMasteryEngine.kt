package com.berbersoft.soranfrenchapp.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

/**
 * Persistence abstraction for mastered vocabulary item IDs.
 */
interface LessonMasteryStorage {
    fun loadMasteredIds(): Set<String>
    fun saveMasteredIds(ids: Set<String>)
}

/**
 * In-memory [LessonMasteryStorage] suitable for JVM unit tests and Compose previews.
 */
class InMemoryLessonMasteryStorage(initialIds: Set<String> = emptySet()) : LessonMasteryStorage {
    private var stored: Set<String> = initialIds.toSet()

    override fun loadMasteredIds(): Set<String> = stored.toSet()

    override fun saveMasteredIds(ids: Set<String>) {
        stored = ids.toSet()
    }
}

/**
 * [SharedPreferences]-backed [LessonMasteryStorage] for persisting mastered vocabulary IDs.
 */
class SharedPreferencesLessonMasteryStorage(context: Context) : LessonMasteryStorage {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun loadMasteredIds(): Set<String> {
        return prefs.getStringSet(KEY_MASTERED_WORD_IDS, emptySet())?.toSet() ?: emptySet()
    }

    override fun saveMasteredIds(ids: Set<String>) {
        prefs.edit().putStringSet(KEY_MASTERED_WORD_IDS, LinkedHashSet(ids)).apply()
    }

    private companion object {
        const val PREFS_NAME = "lesson_mastery_prefs"
        const val KEY_MASTERED_WORD_IDS = "mastered_word_ids"
    }
}

/**
 * Computed mastery summary for a single lesson.
 */
data class LessonProgressStats(
    val lessonId: String,
    val masteredCount: Int,
    val totalCount: Int,
    val progressRatio: Float
)

/**
 * Pure-Kotlin domain engine for computing per-lesson and overall vocabulary mastery progress.
 */
object LessonMasteryEngine {

    /**
     * Computes [LessonProgressStats] for [lessonId] given the set of [masteredIds]
     * and vocabulary [catalog].
     */
    fun calculateLessonProgress(
        lessonId: String,
        masteredIds: Set<String>,
        catalog: List<VocabularyItem> = DummyData.getAllVocabulary()
    ): LessonProgressStats {
        val lessonItems = catalog.filter { it.lessonId == lessonId }
        val totalCount = lessonItems.size
        if (totalCount == 0) {
            return LessonProgressStats(
                lessonId = lessonId,
                masteredCount = 0,
                totalCount = 0,
                progressRatio = 0f
            )
        }
        val masteredCount = lessonItems.count { it.id in masteredIds }
        val ratio = (masteredCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
        return LessonProgressStats(
            lessonId = lessonId,
            masteredCount = masteredCount,
            totalCount = totalCount,
            progressRatio = ratio
        )
    }

    /**
     * Calculates overall mastery across [catalog] as an integer percentage from 0 to 100.
     */
    fun calculateOverallMasteryPercent(
        masteredIds: Set<String>,
        catalog: List<VocabularyItem> = DummyData.getAllVocabulary()
    ): Int {
        if (catalog.isEmpty()) return 0
        val distinctIds = catalog.map { it.id }.toSet()
        val masteredInCatalog = masteredIds.count { it in distinctIds }
        val ratio = masteredInCatalog.toFloat() / distinctIds.size.toFloat()
        return (ratio * 100f).roundToInt().coerceIn(0, 100)
    }
}

/**
 * Pure, testable repository managing mastered vocabulary IDs and reactive [StateFlow] updates.
 */
class LessonMasteryRepository(
    private val storage: LessonMasteryStorage = InMemoryLessonMasteryStorage()
) {
    private val _masteredIds = MutableStateFlow(storage.loadMasteredIds())
    val masteredIds: StateFlow<Set<String>> = _masteredIds.asStateFlow()

    fun isMastered(wordId: String): Boolean = wordId in _masteredIds.value

    /**
     * Records a practice attempt for [wordId]. Marks the word as mastered when [isCorrect] is true.
     * @return true if [wordId] was newly added to the mastered set, false otherwise.
     */
    fun recordAttempt(wordId: String, isCorrect: Boolean): Boolean {
        val normalizedId = wordId.trim()
        if (!isCorrect || normalizedId.isEmpty() || normalizedId in _masteredIds.value) {
            return false
        }
        val updated = _masteredIds.value + normalizedId
        storage.saveMasteredIds(updated)
        _masteredIds.value = updated
        return true
    }

    /**
     * Clears mastery progress only for vocabulary items belonging to [lessonId].
     */
    fun resetLesson(
        lessonId: String,
        catalog: List<VocabularyItem> = DummyData.getAllVocabulary()
    ) {
        val lessonWordIds = catalog.filter { it.lessonId == lessonId }.map { it.id }.toSet()
        if (lessonWordIds.isEmpty()) return
        val updated = _masteredIds.value - lessonWordIds
        if (updated == _masteredIds.value) return
        storage.saveMasteredIds(updated)
        _masteredIds.value = updated
    }

    fun clearAll() {
        if (_masteredIds.value.isEmpty()) return
        storage.saveIdsSafely(emptySet())
    }

    fun getLessonStats(
        lessonId: String,
        catalog: List<VocabularyItem> = DummyData.getAllVocabulary()
    ): LessonProgressStats {
        return LessonMasteryEngine.calculateLessonProgress(
            lessonId = lessonId,
            masteredIds = _masteredIds.value,
            catalog = catalog
        )
    }

    private fun LessonMasteryStorage.saveIdsSafely(ids: Set<String>) {
        saveMasteredIds(ids)
        _masteredIds.value = ids
    }
}

/**
 * App-wide manager tracking per-lesson mastered words with reactive state updates.
 */
object LessonProgressManager {
    @Volatile
    private var repository: LessonMasteryRepository = LessonMasteryRepository()

    val masteredIds: StateFlow<Set<String>>
        get() = repository.masteredIds

    fun init(context: Context) {
        repository = LessonMasteryRepository(SharedPreferencesLessonMasteryStorage(context))
    }

    fun recordAnswer(wordId: String, isCorrect: Boolean): Boolean {
        return repository.recordAttempt(wordId = wordId, isCorrect = isCorrect)
    }

    fun isMastered(wordId: String): Boolean = repository.isMastered(wordId)

    fun getLessonStats(
        lessonId: String,
        catalog: List<VocabularyItem> = DummyData.getAllVocabulary()
    ): LessonProgressStats {
        return repository.getLessonStats(lessonId = lessonId, catalog = catalog)
    }

    fun resetLesson(
        lessonId: String,
        catalog: List<VocabularyItem> = DummyData.getAllVocabulary()
    ) {
        repository.resetLesson(lessonId = lessonId, catalog = catalog)
    }
}
