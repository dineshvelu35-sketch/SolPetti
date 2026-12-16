package com.solpetti.app.ui.screens.saved

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.solpetti.app.R
import com.solpetti.app.di.AppContainer
import com.solpetti.app.ui.SolPettiViewModelFactory
import com.solpetti.app.ui.components.EmptyState
import com.solpetti.app.ui.components.SolPettiCard
import com.solpetti.app.ui.theme.SolPetti

@Composable
fun SavedScreen(container: AppContainer, onOpenWord: (Long) -> Unit) {
    val viewModel: SavedViewModel = viewModel(factory = SolPettiViewModelFactory(container))
    val state by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    var showNewCollectionDialog by remember { mutableStateOf(false) }
    var newCollectionName by remember { mutableStateOf("") }

    val tabs = listOf(
        stringResource(R.string.saved_favourites),
        stringResource(R.string.saved_collections),
        stringResource(R.string.saved_history),
    )

    Column(modifier = Modifier.fillMaxSize().background(SolPetti.colors.background)) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = SolPetti.colors.background,
            contentColor = SolPetti.colors.textPrimary,
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(selected = selectedTab == index, onClick = { selectedTab = index }, text = { Text(title) })
            }
        }

        when (selectedTab) {
            0 -> {
                if (state.favorites.isEmpty()) {
                    EmptyState(stringResource(R.string.saved_empty_favourites))
                } else {
                    LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.favorites, key = { it.wordId }) { fav ->
                            SolPettiCard(
                                modifier = Modifier.fillMaxWidth().clickable { onOpenWord(fav.wordId) },
                            ) {
                                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(fav.headword, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SolPetti.colors.textPrimary)
                                    IconButton(onClick = { viewModel.removeFavorite(fav.wordId, fav.headword, fav.lang) }) {
                                        Icon(Icons.Filled.FavoriteBorder, contentDescription = stringResource(R.string.action_delete), tint = SolPetti.colors.textSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    TextButton(onClick = { showNewCollectionDialog = true }) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.height(0.dp))
                        Text(stringResource(R.string.saved_new_collection))
                    }
                    if (state.collections.isEmpty()) {
                        EmptyState(stringResource(R.string.saved_empty_collections))
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(state.collections, key = { it.id }) { collection ->
                                SolPettiCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text(collection.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SolPetti.colors.textPrimary)
                                        IconButton(onClick = { viewModel.deleteCollection(collection.id) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.action_delete), tint = SolPetti.colors.textSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                if (state.history.isEmpty()) {
                    EmptyState(stringResource(R.string.saved_empty_history))
                } else {
                    LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.history, key = { it.id }) { item ->
                            SolPettiCard(
                                modifier = Modifier.fillMaxWidth().let { m ->
                                    if (item.resultWordId != null) m.clickable { onOpenWord(item.resultWordId) } else m
                                },
                            ) {
                                Text(item.query, style = MaterialTheme.typography.bodyLarge, color = SolPetti.colors.textPrimary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewCollectionDialog) {
        AlertDialog(
            onDismissRequest = { showNewCollectionDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.createCollection(newCollectionName)
                    newCollectionName = ""
                    showNewCollectionDialog = false
                }) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showNewCollectionDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            },
            title = { Text(stringResource(R.string.saved_new_collection)) },
            text = {
                OutlinedTextField(
                    value = newCollectionName,
                    onValueChange = { newCollectionName = it },
                    placeholder = { Text(stringResource(R.string.saved_collection_name_hint)) },
                    singleLine = true,
                )
            },
        )
    }
}
