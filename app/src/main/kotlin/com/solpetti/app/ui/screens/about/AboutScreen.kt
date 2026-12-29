package com.solpetti.app.ui.screens.about

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.solpetti.app.BuildConfig
import com.solpetti.app.R
import com.solpetti.app.data.local.dictionary.DictionaryMeta
import com.solpetti.app.di.AppContainer
import com.solpetti.app.ui.components.SolPettiCard
import com.solpetti.app.ui.theme.SolPetti

@Composable
fun AboutScreen(container: AppContainer, onBack: () -> Unit) {
    val meta by produceState<DictionaryMeta?>(initialValue = null) {
        value = runCatching { container.dictionaryRepository.getMeta() }.getOrNull()
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = stringResource(R.string.action_cancel), tint = SolPetti.colors.textPrimary)
            }
            Text(stringResource(R.string.settings_about), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = SolPetti.colors.textPrimary)
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(top = 16.dp)) {
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_splash),
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier.size(96.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = SolPetti.colors.textPrimary)
                    Text(stringResource(R.string.app_tagline), style = MaterialTheme.typography.bodyMedium, color = SolPetti.colors.textSecondary)
                    Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.labelMedium, color = SolPetti.colors.textSecondary)
                }
            }

            item {
                SolPettiCard(modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.about_dataset_heading), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SolPetti.colors.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    val m = meta
                    if (m == null) {
                        Text("…", color = SolPetti.colors.textSecondary)
                    } else {
                        Text("${m.uniqueTamilHeadwords} unique Tamil headwords", color = SolPetti.colors.textPrimary)
                        Text("${m.uniqueEnglishHeadwords} unique English headwords", color = SolPetti.colors.textPrimary)
                        Text("${m.wordCount} total dictionary rows", color = SolPetti.colors.textPrimary)
                    }
                }
            }

            item {
                SolPettiCard(modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.about_sources_heading), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SolPetti.colors.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    SourceLine("Wiktionary, via kaikki.org (everyday words and simple meanings)", "CC BY-SA 4.0")
                    SourceLine("Tamil Lexicon (University of Madras, 1924-1936)", "Public domain")
                    SourceLine("Winslow's Comprehensive Tamil and English Dictionary (1862)", "Public domain")
                    SourceLine("TamilVU English-Tamil Dictionary (Tamil Virtual University)", "Government open resource")
                    SourceLine("Open-Tamil parallel_dictionary.json (Ezhil Language Foundation)", "MIT License")
                    SourceLine("rprabhu/TamilDictionary", "MIT License")
                }
            }

            item {
                Text(
                    "SolPetti works fully offline. No account, servers, or internet connection are required for dictionary lookup, learning, or practice features.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SolPetti.colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun SourceLine(name: String, licence: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(name, style = MaterialTheme.typography.bodyMedium, color = SolPetti.colors.textPrimary)
        Text(licence, style = MaterialTheme.typography.labelSmall, color = SolPetti.colors.textSecondary)
    }
}
