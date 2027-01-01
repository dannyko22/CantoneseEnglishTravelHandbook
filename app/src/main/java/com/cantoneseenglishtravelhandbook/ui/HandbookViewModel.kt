package com.cantoneseenglishtravelhandbook.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cantoneseenglishtravelhandbook.data.local.CategorySummary
import com.cantoneseenglishtravelhandbook.data.local.NoteEntity
import com.cantoneseenglishtravelhandbook.data.local.TravelPhraseEntity
import com.cantoneseenglishtravelhandbook.data.repository.HandbookRepository
import com.cantoneseenglishtravelhandbook.tts.CantoneseTtsManager
import com.cantoneseenglishtravelhandbook.tts.TtsState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class HandbookViewModel(
    private val repository: HandbookRepository,
    private val ttsManager: CantoneseTtsManager,
) : ViewModel() {

    val categories: StateFlow<List<CategorySummary>> = repository.observeCategories()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val favoriteIds: StateFlow<Set<Int>> = repository.observeFavoriteIds()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptySet(),
        )

    val favoritePhrases: StateFlow<List<TravelPhraseEntity>> = repository.observeFavoritePhrases()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val notes: StateFlow<List<NoteEntity>> = repository.observeNotes()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val searchResults: StateFlow<List<TravelPhraseEntity>> = _searchQuery
        .flatMapLatest { query ->
            if (query.isBlank()) flowOf(emptyList()) else repository.searchPhrases(query)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val ttsState: StateFlow<TtsState> = ttsManager.state

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun observePhrasesByCategory(category: String): Flow<List<TravelPhraseEntity>> =
        repository.observePhrasesByCategory(category)

    fun toggleFavorite(phraseId: Int, onResult: (isNowFavorite: Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val isNowFavorite = repository.toggleFavorite(phraseId)
            onResult(isNowFavorite)
        }
    }

    fun speakPhrase(text: String): Boolean = ttsManager.speak(text)

    fun stopSpeaking() = ttsManager.stop()

    fun savePhraseToNotepad(phrase: TravelPhraseEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.savePhraseToNotepad(phrase)
            onSaved()
        }
    }

    suspend fun getNoteById(noteId: Int): NoteEntity? = repository.getNoteById(noteId)

    fun saveNote(id: Int?, title: String, body: String, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveNote(id = id, title = title, body = body)
            onSaved()
        }
    }

    fun deleteNote(noteId: Int) {
        viewModelScope.launch {
            repository.deleteNote(noteId)
        }
    }

    class Factory(
        private val repository: HandbookRepository,
        private val ttsManager: CantoneseTtsManager,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HandbookViewModel(repository, ttsManager) as T
        }
    }
}
