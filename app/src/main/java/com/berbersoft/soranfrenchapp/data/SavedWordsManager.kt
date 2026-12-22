package com.berbersoft.soranfrenchapp.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persistence abstraction for saved vocabulary item IDs.
 */
interface SavedWordsStorage {
    fun loadIds(): Set<String>
    fun saveIds(ids: Set<String>)
}

/**
 * In-memory [SavedWordsStorage] suitable for JVM unit tests and Compose previews.
 */
class InMemorySavedWordsStorage(initialIds: Set<String> = emptySet()) : SavedWordsStorage {
    private var stored: Set<String> = initialIds.toSet()

    override fun loadIds(): Set<String> = stored.toSet()

    override fun saveIds(ids: Set<String>) {
        stored = ids.toSet()
    }
}

/**
 * [SharedPreferences]-backed [SavedWordsStorage] for persisting saved word IDs across app restarts.
 */
class SharedPreferencesSavedWordsStorage(context: Context) : SavedWordsStorage {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun loadIds(): Set<String> {
        return prefs.getStringSet(KEY_SAVED_WORD_IDS, emptySet())?.toSet() ?: emptySet()
    }

    override fun saveIds(ids: Set<String>) {
        prefs.edit().putStringSet(KEY_SAVED_WORD_IDS, LinkedHashSet(ids)).apply()
    }

    private companion object {
        const val PREFS_NAME = "saved_words_prefs"
        const val KEY_SAVED_WORD_IDS = "saved_word_ids"
    }
}

/**
 * Pure, testable repository managing saved vocabulary IDs and reactive [StateFlow] updates.
 */
class SavedWordsRepository(private val storage: SavedWordsStorage = InMemorySavedWordsStorage()) {
    private val _savedIds = MutableStateFlow(storage.loadIds())
    val savedIds: StateFlow<Set<String>> = _savedIds.asStateFlow()

    fun isSaved(wordId: String): Boolean {
        val normalizedId = wordId.trim()
        return normalizedId.isNotEmpty() && normalizedId in _savedIds.value
    }

    @Synchronized
    fun save(wordId: String): Boolean {
        val normalizedId = wordId.trim()
        if (normalizedId.isEmpty() || normalizedId in _savedIds.value) return false
        val updated = _savedIds.value + normalizedId
        storage.saveIds(updated)
        _savedIds.value = updated
        return true
    }

    @Synchronized
    fun unsave(wordId: String): Boolean {
        val normalizedId = wordId.trim()
        if (normalizedId.isEmpty() || normalizedId !in _savedIds.value) return false
        val updated = _savedIds.value - normalizedId
        storage.saveIds(updated)
        _savedIds.value = updated
        return true
    }

    /**
     * Toggles the saved state of [wordId].
     * @return true if [wordId] is now saved, false if removed or blank.
     */
    @Synchronized
    fun toggle(wordId: String): Boolean {
        val normalizedId = wordId.trim()
        if (normalizedId.isEmpty()) return false
        return if (normalizedId in _savedIds.value) {
            unsave(normalizedId)
            false
        } else {
            save(normalizedId)
            true
        }
    }

    @Synchronized
    fun clearAll() {
        if (_savedIds.value.isEmpty()) return
        storage.saveIds(emptySet())
        _savedIds.value = emptySet()
    }

    fun resolveSavedWords(catalog: List<VocabularyItem>): List<VocabularyItem> {
        return SavedWordsManager.resolveWordsForIds(_savedIds.value, catalog)
    }
}

/**
 * App-wide manager for user-bookmarked vocabulary words and phrases.
 */
object SavedWordsManager {
    @Volatile
    private var repository: SavedWordsRepository = SavedWordsRepository()

    val savedIds: StateFlow<Set<String>>
        get() = repository.savedIds

    fun init(context: Context) {
        repository = SavedWordsRepository(SharedPreferencesSavedWordsStorage(context))
    }

    fun isSaved(wordId: String): Boolean = repository.isSaved(wordId)

    fun save(wordId: String): Boolean = repository.save(wordId)

    fun unsave(wordId: String): Boolean = repository.unsave(wordId)

    fun toggle(wordId: String): Boolean = repository.toggle(wordId)

    fun clearAll() = repository.clearAll()

    fun resolveSavedWords(
        catalog: List<VocabularyItem> = DictionaryEngine.buildDictionaryCatalog()
    ): List<VocabularyItem> = repository.resolveSavedWords(catalog)

    fun resolveWordsForIds(
        savedIds: Set<String>,
        catalog: List<VocabularyItem>
    ): List<VocabularyItem> {
        if (savedIds.isEmpty()) return emptyList()
        return catalog.filter { it.id in savedIds }
    }
}
