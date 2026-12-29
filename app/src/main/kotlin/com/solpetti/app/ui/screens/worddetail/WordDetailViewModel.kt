package com.solpetti.app.ui.screens.worddetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.solpetti.app.data.local.db.entity.CollectionEntity
import com.solpetti.app.data.local.dictionary.WordEntry
import com.solpetti.app.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class WordDetailUiState(
    val loading: Boolean = true,
    val primary: WordEntry? = null,
    val otherSenses: List<WordEntry> = emptyList(),
    val isFavorite: Boolean = false,
    val collections: List<CollectionEntity> = emptyList(),
    val memberCollectionIds: Set<Long> = emptySet(),
    val notFound: Boolean = false,
)

class WordDetailViewModel(private val container: AppContainer) : ViewModel() {
    private val _uiState = MutableStateFlow(WordDetailUiState())
    val uiState: StateFlow<WordDetailUiState> = _uiState.asStateFlow()

    private var loadedWordId: Long? = null

    fun load(wordId: Long) {
        if (loadedWordId == wordId) return
        loadedWordId = wordId
        _uiState.value = WordDetailUiState(loading = true)
        viewModelScope.launch {
            val word = container.dictionaryRepository.getWord(wordId)
            if (word == null) {
                _uiState.value = WordDetailUiState(loading = false, notFound = true)
                return@launch
            }
            val senses = container.dictionaryRepository.getSenses(word.headword, word.lang)
                .filter { it.id != word.id }
            _uiState.value = _uiState.value.copy(loading = false, primary = word, otherSenses = senses)
            observeFavorite(word.id)
            observeCollections(word.id)
        }
    }

    private fun observeFavorite(wordId: Long) {
        viewModelScope.launch {
            container.userDataRepository.isFavorite(wordId).collect { fav ->
                _uiState.value = _uiState.value.copy(isFavorite = fav)
            }
        }
    }

    private fun observeCollections(wordId: Long) {
        viewModelScope.launch {
            container.userDataRepository.observeCollections().collect { collections ->
                _uiState.value = _uiState.value.copy(collections = collections)
            }
        }
        viewModelScope.launch {
            val ids = container.userDataRepository.collectionIdsFor(wordId)
            _uiState.value = _uiState.value.copy(memberCollectionIds = ids.toSet())
        }
    }

    fun toggleFavorite() {
        val word = _uiState.value.primary ?: return
        viewModelScope.launch { container.userDataRepository.toggleFavorite(word, _uiState.value.isFavorite) }
    }

    fun toggleCollection(collectionId: Long) {
        val word = _uiState.value.primary ?: return
        val isMember = _uiState.value.memberCollectionIds.contains(collectionId)
        viewModelScope.launch {
            if (isMember) {
                container.userDataRepository.removeFromCollection(collectionId, word.id)
                _uiState.value = _uiState.value.copy(memberCollectionIds = _uiState.value.memberCollectionIds - collectionId)
            } else {
                container.userDataRepository.addToCollection(collectionId, word)
                _uiState.value = _uiState.value.copy(memberCollectionIds = _uiState.value.memberCollectionIds + collectionId)
            }
        }
    }

    fun createCollectionAndAdd(name: String) {
        val word = _uiState.value.primary ?: return
        viewModelScope.launch {
            val id = container.userDataRepository.createCollection(name)
            container.userDataRepository.addToCollection(id, word)
            _uiState.value = _uiState.value.copy(memberCollectionIds = _uiState.value.memberCollectionIds + id)
        }
    }

    fun speak() {
        val word = _uiState.value.primary ?: return
        container.ttsManager.speak(word.headword, word.lang)
    }

    fun shareText(): String {
        val word = _uiState.value.primary ?: return ""
        val meaning = com.solpetti.app.domain.practice.MeaningText.short(word.primaryMeaning.orEmpty(), maxLen = 100)
        return "${word.headword} - $meaning\n\nShared from SolPetti (சொற்பெட்டி)"
    }

    fun copyText(): String {
        val word = _uiState.value.primary ?: return ""
        return "${word.headword} - ${com.solpetti.app.domain.practice.MeaningText.short(word.primaryMeaning.orEmpty(), maxLen = 100)}"
    }
}
