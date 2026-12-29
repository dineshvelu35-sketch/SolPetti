package com.solpetti.app.ui.screens.worddetail

import android.content.Intent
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.solpetti.app.R
import com.solpetti.app.di.AppContainer
import com.solpetti.app.ui.SolPettiViewModelFactory
import com.solpetti.app.ui.components.EmptyState
import com.solpetti.app.ui.components.FullScreenLoading
import com.solpetti.app.ui.components.SectionHeader
import com.solpetti.app.ui.components.SolPettiCard
import com.solpetti.app.ui.theme.SolPetti

@Composable
fun WordDetailScreen(container: AppContainer, wordId: Long, onBack: () -> Unit) {
    val viewModel: WordDetailViewModel = viewModel(factory = SolPettiViewModelFactory(container))
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showCollectionDialog by remember { mutableStateOf(false) }
    var newCollectionName by remember { mutableStateOf("") }
    var showShareSheet by remember { mutableStateOf(false) }
    var showExploreApps by remember { mutableStateOf(false) }
    var showMoreMeanings by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(wordId) { viewModel.load(wordId) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = stringResource(R.string.action_cancel), tint = SolPetti.colors.textPrimary)
            }
        }

        when {
            state.loading -> FullScreenLoading(Modifier.fillMaxSize())
            state.notFound -> EmptyState(stringResource(R.string.word_no_data))
            else -> {
                val word = state.primary!!
                LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    item {
                        SolPettiCard(modifier = Modifier.fillMaxWidth()) {
                            Text(word.headword, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = SolPetti.colors.textPrimary, fontFamily = com.solpetti.app.ui.theme.scriptAwareFontFamily(word.headword))
                            word.transliteration?.let {
                                Text(it, style = MaterialTheme.typography.bodyLarge, color = SolPetti.colors.textSecondary)
                            }
                            word.pos?.let {
                                Spacer(Modifier.height(4.dp))
                                Text(it, style = MaterialTheme.typography.labelLarge, color = SolPetti.colors.primaryVariant, fontWeight = FontWeight.SemiBold)
                            }
                            Spacer(Modifier.height(12.dp))
                            // Simple meaning first, in big type. The long dictionary wording stays one tap away.
                            MeaningBlock(word.meaningEn, tamil = false)
                            word.meaningTa?.let {
                                if (word.meaningEn != null) Spacer(Modifier.height(8.dp))
                                MeaningBlock(it, tamil = true)
                            }
                            val example = word.exampleTa ?: word.exampleEn
                            if (!example.isNullOrBlank()) {
                                Spacer(Modifier.height(12.dp))
                                Text(stringResource(R.string.word_example), style = MaterialTheme.typography.labelMedium, color = SolPetti.colors.textSecondary)
                                Text(example, style = MaterialTheme.typography.bodyMedium, color = SolPetti.colors.textPrimary, fontFamily = com.solpetti.app.ui.theme.scriptAwareFontFamily(example))
                                if (word.exampleTa != null && word.exampleEn != null) {
                                    Text(word.exampleEn, style = MaterialTheme.typography.bodySmall, color = SolPetti.colors.textSecondary)
                                }
                            }

                            Spacer(Modifier.height(16.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IconButton(onClick = { showShareSheet = true }) {
                                    Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.word_share), tint = SolPetti.colors.textPrimary)
                                }

                                IconButton(onClick = { viewModel.speak() }) {
                                    Icon(Icons.Filled.VolumeUp, contentDescription = stringResource(R.string.word_play_pronunciation), tint = SolPetti.colors.textPrimary)
                                }

                                IconButton(onClick = { viewModel.toggleFavorite() }) {
                                    Icon(
                                        if (state.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                        contentDescription = stringResource(R.string.word_favourite),
                                        tint = SolPetti.colors.textPrimary,
                                    )
                                }

                                IconButton(onClick = { showCollectionDialog = true }) {
                                    Icon(
                                        if (state.memberCollectionIds.isNotEmpty()) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                        contentDescription = stringResource(R.string.word_add_to_collection),
                                        tint = SolPetti.colors.textPrimary,
                                    )
                                }

                                IconButton(onClick = {
                                    clipboard.setText(AnnotatedString(viewModel.copyText()))
                                    android.widget.Toast.makeText(context, R.string.word_copied_toast, android.widget.Toast.LENGTH_SHORT).show()
                                }) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = stringResource(R.string.word_copy), tint = SolPetti.colors.textPrimary)
                                }
                            }
                        }
                    }

                    if (state.otherSenses.isNotEmpty()) {
                        item {
                            // Older dictionaries list many formal senses; keep them folded away.
                            TextButton(onClick = { showMoreMeanings = !showMoreMeanings }) {
                                Text(
                                    stringResource(if (showMoreMeanings) R.string.word_hide_more_meanings else R.string.word_more_meanings, state.otherSenses.size),
                                    color = SolPetti.colors.primaryVariant,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        if (showMoreMeanings) {
                            items(state.otherSenses, key = { it.id }) { sense ->
                                SolPettiCard(modifier = Modifier.fillMaxWidth()) {
                                    sense.pos?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = SolPetti.colors.textSecondary) }
                                    MeaningBlock(sense.meaningEn, tamil = false)
                                    sense.meaningTa?.let { MeaningBlock(it, tamil = true) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCollectionDialog) {
        AlertDialog(
            onDismissRequest = { showCollectionDialog = false },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { showCollectionDialog = false }) {
                    Text(stringResource(R.string.action_ok))
                }
            },
            title = { Text(stringResource(R.string.word_add_to_collection)) },
            text = {
                Column {
                    state.collections.forEach { collection ->
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Checkbox(
                                checked = state.memberCollectionIds.contains(collection.id),
                                onCheckedChange = { viewModel.toggleCollection(collection.id) },
                            )
                            Text(collection.name, color = SolPetti.colors.textPrimary)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newCollectionName,
                            onValueChange = { newCollectionName = it },
                            placeholder = { Text(stringResource(R.string.saved_collection_name_hint)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    androidx.compose.material3.TextButton(
                        onClick = {
                            if (newCollectionName.isNotBlank()) {
                                viewModel.createCollectionAndAdd(newCollectionName.trim())
                                newCollectionName = ""
                            }
                        },
                        enabled = newCollectionName.isNotBlank(),
                    ) { Text(stringResource(R.string.saved_new_collection)) }
                }
            },
        )
    }

    if (showShareSheet) {
        state.primary?.let { word ->
            com.solpetti.app.ui.components.WordShareSheet(
                word = word,
                onDismiss = { showShareSheet = false },
                onExploreApps = { showExploreApps = true },
            )
        }
    }
    if (showExploreApps) {
        com.solpetti.app.ui.components.ExploreAppsDialog(onDismiss = { showExploreApps = false })
    }
}

/** Short, simple meaning; tap "Full meaning" to see the dictionary's complete wording. */
@Composable
private fun MeaningBlock(meaning: String?, tamil: Boolean) {
    if (meaning.isNullOrBlank()) return
    val simple = com.solpetti.app.domain.practice.MeaningText.short(meaning, maxLen = 90)
    var expanded by remember(meaning) { mutableStateOf(false) }
    val font = if (tamil) com.solpetti.app.ui.theme.SolPettiTamilFontFamily else null
    Text(
        if (expanded) meaning else simple,
        style = MaterialTheme.typography.titleMedium,
        color = SolPetti.colors.textPrimary,
        fontFamily = font,
    )
    if (simple.length < meaning.trim().length - 3) {
        TextButton(onClick = { expanded = !expanded }, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
            Text(
                stringResource(if (expanded) R.string.word_show_less else R.string.word_full_meaning),
                color = SolPetti.colors.textSecondary,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
