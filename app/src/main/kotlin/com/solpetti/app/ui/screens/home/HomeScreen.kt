package com.solpetti.app.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.solpetti.app.R
import com.solpetti.app.di.AppContainer
import com.solpetti.app.ui.SolPettiViewModelFactory
import com.solpetti.app.ui.components.EmptyState
import com.solpetti.app.ui.components.FullScreenLoading
import com.solpetti.app.ui.components.PillButton
import com.solpetti.app.ui.components.SolPettiCard
import com.solpetti.app.ui.theme.SolPetti

@Composable
fun HomeScreen(
    container: AppContainer,
    onOpenWord: (Long) -> Unit,
    onStartPractice: () -> Unit,
    onOpenDictionary: () -> Unit,
) {
    val viewModel: HomeViewModel = viewModel(factory = SolPettiViewModelFactory(container))
    val state by viewModel.uiState.collectAsState()

    if (state.loading) {
        FullScreenLoading(modifier = Modifier.fillMaxSize())
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SolPetti.colors.background),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text(
                stringRes(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = SolPetti.colors.textPrimary,
            )
        }

        item {
            state.stats?.let { stats ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    StatTile(label = stringRes(R.string.home_streak_label), value = stats.currentStreak.toString(), modifier = Modifier.weight(1f))
                    StatTile(label = stringRes(R.string.home_words_learned), value = stats.totalCorrectAnswers.toString(), modifier = Modifier.weight(1f))
                    StatTile(label = stringRes(R.string.home_total_words), value = state.totalWordCount.toString(), modifier = Modifier.weight(1f))
                }
            }
        }

        item {
            Text(
                stringRes(R.string.home_word_of_day),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SolPetti.colors.textPrimary,
            )
        }

        item {
            val word = state.wordOfDay
            if (word == null) {
                EmptyState(stringRes(R.string.error_dictionary_unavailable))
            } else {
                SolPettiCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(word.headword, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = SolPetti.colors.textPrimary, fontFamily = com.solpetti.app.ui.theme.scriptAwareFontFamily(word.headword))
                            word.transliteration?.let {
                                Text(it, style = MaterialTheme.typography.bodyMedium, color = SolPetti.colors.textSecondary)
                            }
                            Spacer(Modifier.height(8.dp))
                            word.primaryMeaning?.let {
                                Text(it, style = MaterialTheme.typography.bodyLarge, color = SolPetti.colors.textPrimary)
                            }
                        }
                        Column {
                            IconButton(onClick = { viewModel.speakWordOfDay() }) {
                                Icon(Icons.Filled.VolumeUp, contentDescription = stringRes(R.string.word_play_pronunciation), tint = SolPetti.colors.textPrimary)
                            }
                            IconButton(onClick = { viewModel.toggleFavoriteWordOfDay() }) {
                                Icon(
                                    if (state.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = stringRes(R.string.word_favourite),
                                    tint = SolPetti.colors.textPrimary,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    PillButton(
                        text = stringRes(R.string.home_see_full_entry),
                        onClick = { onOpenWord(word.id) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                PillButton(text = stringRes(R.string.nav_practice), onClick = onStartPractice, modifier = Modifier.weight(1f))
                PillButton(text = stringRes(R.string.nav_dictionary), onClick = onOpenDictionary, modifier = Modifier.weight(1f), variant = com.solpetti.app.ui.components.PillVariant.NEUTRAL)
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    SolPettiCard(modifier = modifier) {
        Column {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = SolPetti.colors.textPrimary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = SolPetti.colors.textSecondary)
        }
    }
}

@Composable
private fun stringRes(id: Int): String = androidx.compose.ui.res.stringResource(id)
