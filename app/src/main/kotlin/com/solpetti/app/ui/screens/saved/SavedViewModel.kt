package com.solpetti.app.ui.screens.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.solpetti.app.data.local.db.entity.CollectionEntity
import com.solpetti.app.data.local.db.entity.FavoriteEntity
import com.solpetti.app.data.local.db.entity.SearchHistoryEntity
import com.solpetti.app.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SavedUiState(
    val favorites: List<FavoriteEntity> = emptyList(),
    val collections: List<CollectionEntity> = emptyList(),
    val history: List<SearchHistoryEntity> = emptyList(),
    /** Words in each collection, keyed by collection id. */
    val collectionWords: Map<Long, List<com.solpetti.app.data.local.db.entity.CollectionWordCrossRef>> = emptyMap(),
)

class SavedViewModel(private val container: AppContainer) : ViewModel() {
    private val _uiState = MutableStateFlow(SavedUiState())
    val uiState: StateFlow<SavedUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            container.userDataRepository.observeFavorites().collect { favs ->
                _uiState.value = _uiState.value.copy(favorites = favs)
            }
        }
        viewModelScope.launch {
            container.userDataRepository.observeCollections().collect { collections ->
                _uiState.value = _uiState.value.copy(collections = collections)
            }
        }
        viewModelScope.launch {
            container.userDataRepository.observeAllCollectionWords().collect { refs ->
                _uiState.value = _uiState.value.copy(collectionWords = refs.groupBy { it.collectionId })
            }
        }
        viewModelScope.launch {
            container.userDataRepository.observeHistory().collect { history ->
                _uiState.value = _uiState.value.copy(history = history)
            }
        }
    }

    fun createCollection(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { container.userDataRepository.createCollection(name.trim()) }
    }

    fun deleteCollection(id: Long) {
        viewModelScope.launch { container.userDataRepository.deleteCollection(id) }
    }

    fun removeFromCollection(collectionId: Long, wordId: Long) {
        viewModelScope.launch { container.userDataRepository.removeFromCollection(collectionId, wordId) }
    }

    /** Opens a history entry: its saved word, or the best match for the query. */
    fun resolveHistory(item: SearchHistoryEntity, onWord: (Long) -> Unit) {
        item.resultWordId?.let { onWord(it); return }
        viewModelScope.launch {
            container.dictionaryRepository.search(item.query).results.firstOrNull()?.let { onWord(it.id) }
        }
    }

    fun removeFavorite(wordId: Long, headword: String, lang: String) {
        viewModelScope.launch {
            container.userDataRepository.toggleFavorite(
                com.solpetti.app.data.local.dictionary.WordEntry(
                    id = wordId, headword = headword, lang = lang, transliteration = null, pos = null,
                    meaningEn = null, meaningTa = null, exampleEn = null, exampleTa = null, source = "",
                ),
                currentlyFavorite = true,
            )
        }
    }
}
