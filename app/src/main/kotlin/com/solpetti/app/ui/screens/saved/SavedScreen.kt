package com.solpetti.app.ui.screens.saved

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Folder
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
    var expandedCollection by remember { mutableStateOf<Long?>(null) }
    var pendingDeleteCollection by remember { mutableStateOf<com.solpetti.app.data.local.db.entity.CollectionEntity?>(null) }

    val tabs = listOf(
        stringResource(R.string.saved_favourites),
        stringResource(R.string.saved_collections),
        stringResource(R.string.saved_history),
    )

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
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
                LazyColumn(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        com.solpetti.app.ui.components.PillButton(
                            text = stringResource(R.string.saved_new_collection),
                            onClick = { showNewCollectionDialog = true },
                            variant = com.solpetti.app.ui.components.PillVariant.NEUTRAL,
                            leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (state.collections.isEmpty()) {
                        item { EmptyState(stringResource(R.string.saved_empty_collections)) }
                    }
                    items(state.collections, key = { it.id }) { collection ->
                        val words = state.collectionWords[collection.id].orEmpty()
                        val expanded = expandedCollection == collection.id
                        SolPettiCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedCollection = if (expanded) null else collection.id },
                            ) {
                                Icon(
                                    if (expanded) Icons.Filled.FolderOpen else Icons.Filled.Folder,
                                    contentDescription = null,
                                    tint = SolPetti.colors.textPrimary,
                                )
                                Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                    Text(collection.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SolPetti.colors.textPrimary)
                                    Text(
                                        pluralStringResource(R.plurals.saved_collection_count, words.size, words.size),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SolPetti.colors.textSecondary,
                                    )
                                }
                                IconButton(onClick = { pendingDeleteCollection = collection }) {
                                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.action_delete), tint = SolPetti.colors.textSecondary)
                                }
                            }
                            if (expanded) {
                                if (words.isEmpty()) {
                                    Text(
                                        stringResource(R.string.saved_collection_empty_words),
                                        modifier = Modifier.padding(top = 12.dp),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SolPetti.colors.textSecondary,
                                    )
                                }
                                words.forEach { ref ->
                                    androidx.compose.material3.HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 6.dp),
                                        color = SolPetti.colors.divider,
                                    )
                                    Row(
                                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("collection_word")
                                            .clickable { onOpenWord(ref.wordId) },
                                    ) {
                                        Text(
                                            ref.headword,
                                            modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SolPetti.colors.textPrimary,
                                            fontFamily = com.solpetti.app.ui.theme.scriptAwareFontFamily(ref.headword),
                                        )
                                        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = SolPetti.colors.textSecondary)
                                        IconButton(onClick = { viewModel.removeFromCollection(collection.id, ref.wordId) }) {
                                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.saved_remove_from_collection), tint = SolPetti.colors.textSecondary)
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
                                modifier = Modifier.fillMaxWidth().clickable { viewModel.resolveHistory(item, onOpenWord) },
                            ) {
                                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    Icon(Icons.Filled.History, contentDescription = null, tint = SolPetti.colors.textSecondary)
                                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                        Text(item.query, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = SolPetti.colors.textPrimary)
                                        item.resultHeadword?.takeIf { it != item.query }?.let {
                                            Text(it, style = MaterialTheme.typography.bodySmall, color = SolPetti.colors.textSecondary)
                                        }
                                    }
                                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = SolPetti.colors.textSecondary)
                                }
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

    pendingDeleteCollection?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteCollection = null },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteCollection(target.id)
                    pendingDeleteCollection = null
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteCollection = null }) { Text(stringResource(R.string.action_cancel)) }
            },
            title = { Text(stringResource(R.string.saved_delete_collection_title, target.name)) },
        )
    }
}
