package com.solpetti.app.ui.screens.dictionary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.solpetti.app.data.local.db.entity.SearchHistoryEntity
import com.solpetti.app.data.local.dictionary.WordEntry
import com.solpetti.app.di.AppContainer
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DictionaryUiState(
    val query: String = "",
    val results: List<WordEntry> = emptyList(),
    val suggestions: List<WordEntry> = emptyList(),
    val history: List<SearchHistoryEntity> = emptyList(),
    val searching: Boolean = false,
    val hasSearched: Boolean = false,
)

class DictionaryViewModel(private val container: AppContainer) : ViewModel() {
    private val _uiState = MutableStateFlow(DictionaryUiState())
    val uiState: StateFlow<DictionaryUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            container.userDataRepository.observeHistory().collect { history ->
                _uiState.value = _uiState.value.copy(history = history)
            }
        }
    }

    fun onQueryChange(newQuery: String) {
        _uiState.value = _uiState.value.copy(query = newQuery)
        searchJob?.cancel()
        if (newQuery.isBlank()) {
            _uiState.value = _uiState.value.copy(results = emptyList(), suggestions = emptyList(), hasSearched = false, searching = false)
            return
        }
        searchJob = viewModelScope.launch {
            kotlinx.coroutines.delay(150) // debounce instant-search so fast typing doesn't spam queries
            _uiState.value = _uiState.value.copy(searching = true)
            val result = container.dictionaryRepository.search(newQuery)
            _uiState.value = _uiState.value.copy(
                results = result.results,
                suggestions = result.suggestions,
                searching = false,
                hasSearched = true,
            )
        }
    }

    fun recordSelection(word: WordEntry) {
        viewModelScope.launch { container.userDataRepository.recordSearch(_uiState.value.query, word) }
    }

    fun submitSearchWithNoSelection() {
        if (_uiState.value.query.isBlank()) return
        viewModelScope.launch { container.userDataRepository.recordSearch(_uiState.value.query, null) }
    }

    fun onHistoryItemClick(item: SearchHistoryEntity) {
        onQueryChange(item.query)
    }

    fun clearHistory() {
        viewModelScope.launch { container.userDataRepository.clearHistory() }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { container.userDataRepository.deleteHistoryItem(id) }
    }
}
