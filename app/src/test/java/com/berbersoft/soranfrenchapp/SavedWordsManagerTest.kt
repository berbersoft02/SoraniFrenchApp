package com.berbersoft.soranfrenchapp

import com.berbersoft.soranfrenchapp.data.InMemorySavedWordsStorage
import com.berbersoft.soranfrenchapp.data.SavedWordsManager
import com.berbersoft.soranfrenchapp.data.SavedWordsRepository
import com.berbersoft.soranfrenchapp.data.VocabularyItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SavedWordsManagerTest {

    private val sampleCatalog = listOf(
        VocabularyItem("v1", "Bonjour", "Hello", "سڵاو", "bohn-ZHOOR", lessonId = "1"),
        VocabularyItem("v2", "Merci", "Thank you", "سوپاس", "mehr-SEE", lessonId = "1"),
        VocabularyItem("p1", "J'ai faim", "I am hungry", "برسیمە", "zhay fam", lessonId = "phrases")
    )

    @Test
    fun testRepository_loadsInitialStateAndIgnoresBlankIds() {
        val storage = InMemorySavedWordsStorage(initialIds = setOf("v1"))
        val repository = SavedWordsRepository(storage)

        assertTrue(repository.isSaved("v1"))
        assertFalse(repository.isSaved("   "))
        assertEquals(setOf("v1"), repository.savedIds.value)

        assertFalse(repository.save("   "))
        assertFalse(repository.unsave(""))
        assertFalse(repository.toggle("   "))
        assertEquals(setOf("v1"), storage.loadIds())
    }

    @Test
    fun testRepository_saveUnsaveToggleAndClearPersistToStorage() {
        val storage = InMemorySavedWordsStorage()
        val repository = SavedWordsRepository(storage)

        assertTrue(repository.save(" v1 "))
        assertFalse("Duplicate save must return false", repository.save("v1"))
        assertTrue(repository.isSaved("v1"))
        assertEquals(setOf("v1"), storage.loadIds())

        assertTrue("Toggle should save unsaved item", repository.toggle("p1"))
        assertEquals(setOf("v1", "p1"), repository.savedIds.value)

        assertFalse("Toggle should unsave saved item", repository.toggle("v1"))
        assertEquals(setOf("p1"), repository.savedIds.value)
        assertEquals(setOf("p1"), storage.loadIds())

        assertTrue(repository.unsave("p1"))
        assertFalse("Removing missing item must return false", repository.unsave("p1"))
        assertTrue(repository.savedIds.value.isEmpty())

        assertTrue(repository.save("v2"))
        repository.clearAll()
        assertTrue(repository.savedIds.value.isEmpty())
        assertTrue(storage.loadIds().isEmpty())
    }

    @Test
    fun testResolveWordsForIds_preservesCatalogOrderAndHandlesEmpty() {
        assertTrue(SavedWordsManager.resolveWordsForIds(emptySet(), sampleCatalog).isEmpty())

        val resolved = SavedWordsManager.resolveWordsForIds(setOf("p1", "v1", "missing"), sampleCatalog)
        assertEquals(listOf("v1", "p1"), resolved.map { it.id })
    }
}
