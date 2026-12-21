package com.solpetti.app.ui.screens.practice

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.solpetti.app.R
import com.solpetti.app.domain.practice.PracticeMode
import com.solpetti.app.ui.components.SolPettiCard
import com.solpetti.app.ui.theme.SolPetti

@Composable
fun PracticeHubScreen(onSelectMode: (PracticeMode) -> Unit) {
    val modes = listOf(
        ModeInfo(PracticeMode.FLASHCARDS, stringResource(R.string.practice_flashcards), stringResource(R.string.practice_flashcards_desc), Icons.Filled.Style),
        ModeInfo(PracticeMode.QUIZ_TA_EN, stringResource(R.string.practice_quiz_ta_en), stringResource(R.string.practice_quiz_ta_en_desc), Icons.Filled.Translate),
        ModeInfo(PracticeMode.QUIZ_EN_TA, stringResource(R.string.practice_quiz_en_ta), stringResource(R.string.practice_quiz_en_ta_desc), Icons.Filled.Translate),
        ModeInfo(PracticeMode.FILL_BLANK, stringResource(R.string.practice_fill_blank), stringResource(R.string.practice_fill_blank_desc), Icons.Filled.EditNote),
        ModeInfo(PracticeMode.REVISION, stringResource(R.string.practice_revise_mistakes), stringResource(R.string.practice_revise_desc), Icons.Filled.History),
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                stringResource(R.string.nav_practice),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = SolPetti.colors.textPrimary,
            )
        }
        items(modes) { info ->
            ModeTile(info.label, info.description, info.icon) { onSelectMode(info.mode) }
        }
    }
}

private data class ModeInfo(val mode: PracticeMode, val label: String, val description: String, val icon: ImageVector)

@Composable
private fun ModeTile(label: String, description: String, icon: ImageVector, onClick: () -> Unit) {
    SolPettiCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            androidx.compose.material3.Surface(
                shape = androidx.compose.foundation.shape.CircleShape,
                color = SolPetti.colors.primary,
                modifier = Modifier.size(44.dp),
            ) {
                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = SolPetti.colors.onPrimary)
                }
            }
            androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = SolPetti.colors.textPrimary)
                Text(description, style = MaterialTheme.typography.bodySmall, color = SolPetti.colors.textSecondary)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = SolPetti.colors.textSecondary)
        }
    }
}
