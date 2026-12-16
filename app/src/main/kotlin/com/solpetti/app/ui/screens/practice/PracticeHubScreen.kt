package com.solpetti.app.ui.screens.practice

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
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
        Triple(PracticeMode.FLASHCARDS, stringResource(R.string.practice_flashcards), Icons.Filled.Style),
        Triple(PracticeMode.QUIZ_TA_EN, stringResource(R.string.practice_quiz_ta_en), Icons.Filled.Translate),
        Triple(PracticeMode.QUIZ_EN_TA, stringResource(R.string.practice_quiz_en_ta), Icons.Filled.Translate),
        Triple(PracticeMode.FILL_BLANK, stringResource(R.string.practice_fill_blank), Icons.Filled.EditNote),
        Triple(PracticeMode.REVISION, stringResource(R.string.practice_revise_mistakes), Icons.Filled.History),
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SolPetti.colors.background)
            .padding(16.dp),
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
        items(modes) { (mode, label, icon) ->
            ModeTile(label, icon) { onSelectMode(mode) }
        }
    }
}

@Composable
private fun ModeTile(label: String, icon: ImageVector, onClick: () -> Unit) {
    SolPettiCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(icon, contentDescription = null, tint = SolPetti.colors.textPrimary)
            Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = SolPetti.colors.textPrimary)
        }
    }
}
