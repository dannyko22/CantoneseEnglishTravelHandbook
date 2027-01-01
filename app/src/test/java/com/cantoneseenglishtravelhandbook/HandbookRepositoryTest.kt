package com.cantoneseenglishtravelhandbook

import com.cantoneseenglishtravelhandbook.data.local.CategorySummary
import com.cantoneseenglishtravelhandbook.data.local.FavoriteDao
import com.cantoneseenglishtravelhandbook.data.local.FavoriteEntity
import com.cantoneseenglishtravelhandbook.data.local.NoteDao
import com.cantoneseenglishtravelhandbook.data.local.NoteEntity
import com.cantoneseenglishtravelhandbook.data.local.TravelPhraseDao
import com.cantoneseenglishtravelhandbook.data.local.TravelPhraseEntity
import com.cantoneseenglishtravelhandbook.data.repository.HandbookRepository
import com.cantoneseenglishtravelhandbook.tts.CantoneseTtsManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HandbookRepositoryTest {

    private class FakeTravelPhraseDao(
        private val phrases: List<TravelPhraseEntity> = emptyList(),
    ) : TravelPhraseDao {
        override fun observeCategories(): Flow<List<CategorySummary>> =
            MutableStateFlow(
                phrases.groupBy { it.category.orEmpty() }.map { (cat, list) ->
                    CategorySummary(cat, list.firstOrNull()?.filename, list.size)
                }
            )

        override fun observePhrasesByCategory(category: String): Flow<List<TravelPhraseEntity>> =
            MutableStateFlow(phrases.filter { it.category == category })

        override fun observePhrasesByIds(ids: List<Int>): Flow<List<TravelPhraseEntity>> =
            MutableStateFlow(phrases.filter { it.id in ids })

        override fun searchPhrases(query: String): Flow<List<TravelPhraseEntity>> =
            MutableStateFlow(
                phrases.filter {
                    it.homePhrase.orEmpty().contains(query, ignoreCase = true) ||
                        it.travelPhrase.orEmpty().contains(query, ignoreCase = true) ||
                        it.pronunciation.orEmpty().contains(query, ignoreCase = true)
                }
            )
    }

    private class FakeFavoriteDao : FavoriteDao {
        private val favoritesFlow = MutableStateFlow<List<FavoriteEntity>>(emptyList())

        override fun observeFavoriteIds(): Flow<List<Int>> =
            favoritesFlow.map { list ->
                list.sortedByDescending { it.addedAt }.map { it.phraseId }
            }

        override suspend fun isFavorite(phraseId: Int): Boolean =
            favoritesFlow.value.any { it.phraseId == phraseId }

        override suspend fun addFavorite(favorite: FavoriteEntity) {
            favoritesFlow.value = favoritesFlow.value.filterNot { it.phraseId == favorite.phraseId } + favorite
        }

        override suspend fun removeFavorite(phraseId: Int) {
            favoritesFlow.value = favoritesFlow.value.filterNot { it.phraseId == phraseId }
        }
    }

    private class FakeNoteDao : NoteDao {
        private var nextId = 1
        private val notesFlow = MutableStateFlow<List<NoteEntity>>(emptyList())

        override fun observeAllNotes(): Flow<List<NoteEntity>> =
            notesFlow.map { list -> list.sortedByDescending { it.modifiedDate ?: 0L } }

        override suspend fun getNoteById(noteId: Int): NoteEntity? =
            notesFlow.value.firstOrNull { it.id == noteId }

        override suspend fun insertNote(note: NoteEntity): Long {
            val id = if (note.id > 0) note.id else nextId++
            val saved = note.copy(id = id)
            notesFlow.value = notesFlow.value.filterNot { it.id == id } + saved
            return id.toLong()
        }

        override suspend fun updateNote(note: NoteEntity) {
            notesFlow.value = notesFlow.value.map { if (it.id == note.id) note else it }
        }

        override suspend fun deleteNoteById(noteId: Int) {
            notesFlow.value = notesFlow.value.filterNot { it.id == noteId }
        }
    }

    @Test
    fun editNoteAfterDeletingEarlierNoteDoesNotCrash() = runTest {
        val repo = HandbookRepository(FakeTravelPhraseDao(), FakeNoteDao(), FakeFavoriteDao())

        val firstId = repo.saveNote(null, "First", "Body 1", nowMillis = 100L)!!
        val secondId = repo.saveNote(null, "Second", "Body 2", nowMillis = 200L)!!

        repo.deleteNote(firstId)
        repo.saveNote(secondId, "Second Updated", "Body 2 Updated", nowMillis = 300L)

        val remaining = repo.observeNotes().first()
        assertEquals(1, remaining.size)
        assertEquals(secondId, remaining.first().id)
        assertEquals("Second Updated", remaining.first().title)
        assertEquals("Body 2 Updated", remaining.first().body)
    }

    @Test
    fun saveEmptyNewNoteIsIgnored() = runTest {
        val repo = HandbookRepository(FakeTravelPhraseDao(), FakeNoteDao(), FakeFavoriteDao())
        val savedId = repo.saveNote(null, "   ", "  ")
        assertNull(savedId)
        assertEquals(0, repo.observeNotes().first().size)
    }

    @Test
    fun savePhraseToNotepadFormatsFieldsCorrectly() = runTest {
        val repo = HandbookRepository(FakeTravelPhraseDao(), FakeNoteDao(), FakeFavoriteDao())
        val phrase = TravelPhraseEntity(
            id = 1,
            category = "Basics",
            homePhrase = "Hello.",
            travelPhrase = "你好.",
            pronunciation = "Néih hóu.",
            filename = "file:///android_asset/basics.png",
        )

        val id = repo.savePhraseToNotepad(phrase, nowMillis = 500L)
        val note = repo.getNoteById(id)

        assertEquals("Hello.", note?.title)
        assertEquals("你好.\nNéih hóu.", note?.body)
    }

    @Test
    fun toggleFavoriteAddsOrdersAndRemovesPhrases() = runTest {
        val p1 = TravelPhraseEntity(1, "Basics", "Hello", "你好", "Néih hóu", null)
        val p2 = TravelPhraseEntity(2, "Food", "Water", "水", "Séui", null)
        val repo = HandbookRepository(FakeTravelPhraseDao(listOf(p1, p2)), FakeNoteDao(), FakeFavoriteDao())

        assertTrue(repo.toggleFavorite(1, nowMillis = 100L))
        assertTrue(repo.toggleFavorite(2, nowMillis = 200L))

        val favorites = repo.observeFavoritePhrases().first()
        assertEquals(listOf(2, 1), favorites.map { it.id })
        assertEquals(setOf(1, 2), repo.observeFavoriteIds().first())

        assertFalse(repo.toggleFavorite(2, nowMillis = 300L))
        assertEquals(listOf(1), repo.observeFavoritePhrases().first().map { it.id })
    }

    @Test
    fun sanitizeForSpeechReplacesUnderscores() {
        assertEquals("我叫 ...", CantoneseTtsManager.sanitizeForSpeech("我叫_..."))
    }
}
