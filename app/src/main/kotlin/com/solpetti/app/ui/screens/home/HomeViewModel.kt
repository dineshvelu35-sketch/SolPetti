package com.solpetti.app.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.solpetti.app.data.local.db.entity.AppStatsEntity
import com.solpetti.app.data.local.dictionary.WordEntry
import com.solpetti.app.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HomeUiState(
    val loading: Boolean = true,
    val wordOfDay: WordEntry? = null,
    val isFavorite: Boolean = false,
    val stats: AppStatsEntity? = null,
    val totalWordCount: Int = 0,
)

class HomeViewModel(private val container: AppContainer) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        refresh()
        viewModelScope.launch {
            container.userDataRepository.observeStats().collect { stats ->
                _uiState.value = _uiState.value.copy(stats = stats)
            }
        }
    }

    private fun refresh() {
        viewModelScope.launch {
            val word = runCatching { container.dictionaryRepository.getWordOfTheDay() }.getOrNull()
            val meta = runCatching { container.dictionaryRepository.getMeta() }.getOrNull()
            _uiState.value = _uiState.value.copy(
                loading = false,
                wordOfDay = word,
                totalWordCount = (meta?.uniqueTamilHeadwords ?: 0) + (meta?.uniqueEnglishHeadwords ?: 0),
            )
            word?.let { observeFavorite(it.id) }
        }
    }

    private fun observeFavorite(wordId: Long) {
        viewModelScope.launch {
            container.userDataRepository.isFavorite(wordId).collect { fav ->
                _uiState.value = _uiState.value.copy(isFavorite = fav)
            }
        }
    }

    fun toggleFavoriteWordOfDay() {
        val word = _uiState.value.wordOfDay ?: return
        viewModelScope.launch {
            container.userDataRepository.toggleFavorite(word, _uiState.value.isFavorite)
        }
    }

    fun speakWordOfDay() {
        val word = _uiState.value.wordOfDay ?: return
        container.ttsManager.speak(word.headword, word.lang)
    }
}
