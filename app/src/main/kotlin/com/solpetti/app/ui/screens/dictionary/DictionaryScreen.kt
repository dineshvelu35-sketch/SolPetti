package com.solpetti.app.ui.screens.dictionary

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.lifecycle.viewmodel.compose.viewModel
import com.solpetti.app.R
import com.solpetti.app.data.local.dictionary.WordEntry
import com.solpetti.app.di.AppContainer
import com.solpetti.app.ui.SolPettiViewModelFactory
import com.solpetti.app.ui.components.EmptyState
import com.solpetti.app.ui.components.SectionHeader
import com.solpetti.app.ui.components.SolPettiCard
import com.solpetti.app.ui.theme.SolPetti

@Composable
fun DictionaryScreen(container: AppContainer, onOpenWord: (Long) -> Unit) {
    val viewModel: DictionaryViewModel = viewModel(factory = SolPettiViewModelFactory(container))
    val state by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::onQueryChange,
            modifier = Modifier.fillMaxWidth().testTag("search_field"),
            placeholder = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (state.query.isNotEmpty()) {
                    IconButton(onClick = { viewModel.onQueryChange("") }) {
                        Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.action_cancel))
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    // Records a history entry even when the user searches but never taps a
                    // result (e.g. they just wanted to confirm a word exists/spelling), instead
                    // of only recording history on result selection.
                    viewModel.submitSearchWithNoSelection()
                    focusManager.clearFocus()
                },
            ),
            shape = RoundedCornerShape(50),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SolPetti.colors.surface,
                unfocusedContainerColor = SolPetti.colors.surface,
                focusedBorderColor = SolPetti.colors.border,
                unfocusedBorderColor = SolPetti.colors.border,
            ),
        )

        Spacer()

        when {
            state.query.isBlank() -> HistorySection(
                history = state.history,
                onClickItem = { item -> viewModel.onHistoryItemClick(item, onOpenWord) },
                onClear = viewModel::clearHistory,
                onDelete = viewModel::deleteHistoryItem,
            )
            state.results.isNotEmpty() -> ResultsList(state.results) {
                viewModel.recordSelection(it)
                onOpenWord(it.id)
            }
            state.hasSearched && !state.searching -> NoResultsSection(state.suggestions) {
                viewModel.recordSelection(it)
                onOpenWord(it.id)
            }
            else -> {}
        }
    }
}

@Composable
private fun Spacer() = androidx.compose.foundation.layout.Spacer(Modifier.height(12.dp))

@Composable
private fun ResultsList(results: List<WordEntry>, onClick: (WordEntry) -> Unit) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
        items(results, key = { it.id }) { word ->
            WordRow(word, onClick)
        }
    }
}

@Composable
private fun NoResultsSection(suggestions: List<WordEntry>, onClick: (WordEntry) -> Unit) {
    Column {
        EmptyState(stringResource(R.string.search_empty_title) + "\n" + stringResource(R.string.search_empty_body))
        if (suggestions.isNotEmpty()) {
            SectionHeader(stringResource(R.string.search_suggestions_title))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(suggestions, key = { it.id }) { word -> WordRow(word, onClick) }
            }
        }
    }
}

@Composable
private fun HistorySection(
    history: List<com.solpetti.app.data.local.db.entity.SearchHistoryEntity>,
    onClickItem: (com.solpetti.app.data.local.db.entity.SearchHistoryEntity) -> Unit,
    onClear: () -> Unit,
    onDelete: (Long) -> Unit,
) {
    if (history.isEmpty()) {
        EmptyState(stringResource(R.string.saved_empty_history))
        return
    }
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            SectionHeader(stringResource(R.string.search_history_title))
            IconButton(onClick = onClear) {
                Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.search_clear_history))
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
            items(history, key = { it.id }) { item ->
                SolPettiCard(
                    modifier = Modifier.fillMaxWidth().testTag("history_row").clickable { onClickItem(item) },
                    contentPadding = PaddingValues(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.History, contentDescription = null, tint = SolPetti.colors.textSecondary)
                            Text(
                                item.query,
                                modifier = Modifier.padding(start = 8.dp),
                                color = SolPetti.colors.textPrimary,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                        IconButton(onClick = { onDelete(item.id) }) {
                            Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.action_delete), tint = SolPetti.colors.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WordRow(word: WordEntry, onClick: (WordEntry) -> Unit) {
    SolPettiCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("word_row")
            .clickable { onClick(word) },
    ) {
        Text(word.headword, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SolPetti.colors.textPrimary, fontFamily = com.solpetti.app.ui.theme.scriptAwareFontFamily(word.headword))
        word.transliteration?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = SolPetti.colors.textSecondary)
        }
        word.primaryMeaning?.let {
            val simple = com.solpetti.app.domain.practice.MeaningText.short(it, maxLen = 70)
            Text(
                simple, style = MaterialTheme.typography.bodyMedium, color = SolPetti.colors.textPrimary, maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                fontFamily = com.solpetti.app.ui.theme.scriptAwareFontFamily(simple),
            )
        }
    }
}
