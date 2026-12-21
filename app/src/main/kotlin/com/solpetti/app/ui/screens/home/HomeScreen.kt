package com.solpetti.app.ui.screens.home

import androidx.compose.runtime.setValue
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.foundation.layout.fillMaxHeight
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
    val context = androidx.compose.ui.platform.LocalContext.current
    var showShareSheet by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var showExploreApps by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    if (showShareSheet) {
        state.wordOfDay?.let { word ->
            com.solpetti.app.ui.components.WordShareSheet(word, onDismiss = { showShareSheet = false }, onExploreApps = { showExploreApps = true })
        }
    }
    if (showExploreApps) com.solpetti.app.ui.components.ExploreAppsDialog(onDismiss = { showExploreApps = false })

    if (state.loading) {
        FullScreenLoading(modifier = Modifier.fillMaxSize())
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize(),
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
                val fmt = java.text.NumberFormat.getIntegerInstance(java.util.Locale("en", "IN"))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min),
                ) {
                    StatTile(label = stringRes(R.string.home_streak_label), value = fmt.format(stats.currentStreak), modifier = Modifier.weight(1f).fillMaxHeight())
                    StatTile(label = stringRes(R.string.home_words_learned), value = fmt.format(stats.totalCorrectAnswers), modifier = Modifier.weight(1f).fillMaxHeight())
                    StatTile(label = stringRes(R.string.home_total_words), value = fmt.format(state.totalWordCount), modifier = Modifier.weight(1f).fillMaxHeight())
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
                            word.meaningEn?.let {
                                Text(com.solpetti.app.domain.practice.MeaningText.short(it, 90), style = MaterialTheme.typography.bodyLarge, color = SolPetti.colors.textPrimary)
                            }
                            word.meaningTa?.let {
                                Text(
                                    it, style = MaterialTheme.typography.bodyLarge, color = SolPetti.colors.textPrimary, maxLines = 3,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    fontFamily = com.solpetti.app.ui.theme.SolPettiTamilFontFamily,
                                )
                            }
                        }
                        Column {
                            IconButton(onClick = { viewModel.speakWordOfDay() }) {
                                Icon(Icons.Filled.VolumeUp, contentDescription = stringRes(R.string.word_play_pronunciation), tint = SolPetti.colors.textPrimary)
                            }
                            IconButton(onClick = { showShareSheet = true }) {
                                Icon(Icons.Filled.Share, contentDescription = stringRes(R.string.word_share), tint = SolPetti.colors.textPrimary)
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

        item {
            SolPettiCard(
                modifier = Modifier.fillMaxWidth().clickable {
                    com.solpetti.app.share.Sharing.shareText(context, com.solpetti.app.share.Sharing.referText(context), whatsappOnly = true)
                },
            ) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Icon(Icons.Filled.Share, contentDescription = null, tint = SolPetti.colors.textPrimary)
                    Column(Modifier.weight(1f).padding(start = 16.dp)) {
                        Text(stringRes(R.string.refer_friend), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = SolPetti.colors.textPrimary)
                        Text(stringRes(R.string.refer_friend_desc), style = MaterialTheme.typography.bodySmall, color = SolPetti.colors.textSecondary)
                    }
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = SolPetti.colors.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    SolPettiCard(modifier = modifier) {
        Column {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = SolPetti.colors.textPrimary)
            Text(label, style = MaterialTheme.typography.labelMedium, color = SolPetti.colors.textSecondary, maxLines = 2)
        }
    }
}

@Composable
private fun stringRes(id: Int): String = androidx.compose.ui.res.stringResource(id)
