package com.cantoneseenglishtravelhandbook.data.repository

import com.cantoneseenglishtravelhandbook.data.local.CategorySummary
import com.cantoneseenglishtravelhandbook.data.local.FavoriteDao
import com.cantoneseenglishtravelhandbook.data.local.FavoriteEntity
import com.cantoneseenglishtravelhandbook.data.local.NoteDao
import com.cantoneseenglishtravelhandbook.data.local.NoteEntity
import com.cantoneseenglishtravelhandbook.data.local.TravelPhraseDao
import com.cantoneseenglishtravelhandbook.data.local.TravelPhraseEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalCoroutinesApi::class)
class HandbookRepository(
    private val travelPhraseDao: TravelPhraseDao,
    private val noteDao: NoteDao,
    private val favoriteDao: FavoriteDao,
) {
    fun observeCategories(): Flow<List<CategorySummary>> = travelPhraseDao.observeCategories()

    fun observePhrasesByCategory(category: String): Flow<List<TravelPhraseEntity>> =
        travelPhraseDao.observePhrasesByCategory(category)

    fun searchPhrases(query: String): Flow<List<TravelPhraseEntity>> =
        travelPhraseDao.searchPhrases(query.trim())

    fun observeFavoriteIds(): Flow<Set<Int>> =
        favoriteDao.observeFavoriteIds().map { it.toSet() }

    fun observeFavoritePhrases(): Flow<List<TravelPhraseEntity>> =
        favoriteDao.observeFavoriteIds().flatMapLatest { orderedIds ->
            if (orderedIds.isEmpty()) {
                flowOf(emptyList())
            } else {
                travelPhraseDao.observePhrasesByIds(orderedIds).map { phrases ->
                    val byId = phrases.associateBy { it.id }
                    orderedIds.mapNotNull { byId[it] }
                }
            }
        }

    /**
     * Toggles the favorite state of [phraseId].
     * @return true if the phrase is now favorited, false if removed.
     */
    suspend fun toggleFavorite(
        phraseId: Int,
        nowMillis: Long = System.currentTimeMillis(),
    ): Boolean {
        return if (favoriteDao.isFavorite(phraseId)) {
            favoriteDao.removeFavorite(phraseId)
            false
        } else {
            favoriteDao.addFavorite(FavoriteEntity(phraseId = phraseId, addedAt = nowMillis))
            true
        }
    }

    fun observeNotes(): Flow<List<NoteEntity>> = noteDao.observeAllNotes()

    suspend fun getNoteById(noteId: Int): NoteEntity? = noteDao.getNoteById(noteId)

    suspend fun saveNote(
        id: Int?,
        title: String,
        body: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): Int? {
        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        if (cleanTitle.isEmpty() && cleanBody.isEmpty()) {
            if (id != null && id > 0) {
                noteDao.deleteNoteById(id)
            }
            return null
        }

        return if (id == null || id <= 0) {
            noteDao.insertNote(
                NoteEntity(
                    title = cleanTitle.ifEmpty { "Untitled Note" },
                    body = body,
                    modifiedDate = nowMillis,
                )
            ).toInt()
        } else {
            noteDao.updateNote(
                NoteEntity(
                    id = id,
                    title = cleanTitle.ifEmpty { "Untitled Note" },
                    body = body,
                    modifiedDate = nowMillis,
                )
            )
            id
        }
    }

    suspend fun savePhraseToNotepad(
        phrase: TravelPhraseEntity,
        nowMillis: Long = System.currentTimeMillis(),
    ): Int {
        val title = phrase.homePhrase.orEmpty().ifBlank { "Cantonese Phrase" }
        val body = buildString {
            phrase.travelPhrase?.takeIf { it.isNotBlank() }?.let { append(it) }
            phrase.pronunciation?.takeIf { it.isNotBlank() }?.let {
                if (isNotEmpty()) append('\n')
                append(it)
            }
        }
        return noteDao.insertNote(
            NoteEntity(
                title = title,
                body = body,
                modifiedDate = nowMillis,
            )
        ).toInt()
    }

    suspend fun deleteNote(noteId: Int) {
        noteDao.deleteNoteById(noteId)
    }
}
