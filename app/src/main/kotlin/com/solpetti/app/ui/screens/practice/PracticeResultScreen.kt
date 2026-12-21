package com.solpetti.app.ui.screens.practice

import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.solpetti.app.R
import com.solpetti.app.di.AppContainer
import com.solpetti.app.ui.SolPettiViewModelFactory
import com.solpetti.app.ui.components.PillButton
import com.solpetti.app.ui.components.ScoreRing
import com.solpetti.app.ui.components.SolPettiCard
import com.solpetti.app.ui.components.StreakDot
import com.solpetti.app.ui.screens.home.HomeViewModel
import com.solpetti.app.ui.theme.SolPetti

@Composable
fun PracticeResultScreen(
    container: AppContainer,
    correct: Int,
    total: Int,
    onFinish: () -> Unit,
    onOpenReminderSettings: () -> Unit,
    onNewSet: () -> Unit,
) {
    val homeViewModel: HomeViewModel = viewModel(factory = SolPettiViewModelFactory(container))
    val homeState by homeViewModel.uiState.collectAsState()
    val streak = homeState.stats?.currentStreak ?: 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(androidx.compose.foundation.rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(24.dp))
        Text(
            stringResource(R.string.practice_results_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = SolPetti.colors.textPrimary,
        )
        Spacer(Modifier.height(32.dp))
        ScoreRing(correct = correct, total = total)
        Spacer(Modifier.height(32.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(5) { index ->
                StreakDot(filled = index < streak.coerceAtMost(5))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.home_streak, streak),
            style = MaterialTheme.typography.bodyMedium,
            color = SolPetti.colors.textSecondary,
        )
        Spacer(Modifier.height(24.dp))
        SolPettiCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                stringResource(R.string.practice_reminder_prompt),
                style = MaterialTheme.typography.bodyMedium,
                color = SolPetti.colors.textPrimary,
            )
            Spacer(Modifier.height(12.dp))
            PillButton(
                text = stringResource(R.string.settings_notifications),
                onClick = onOpenReminderSettings,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(24.dp))
        // A brand-new set: words already practised are skipped, so nothing repeats.
        PillButton(text = stringResource(R.string.practice_new_set), onClick = onNewSet, modifier = Modifier.fillMaxWidth().testTag("practice_new_set"))
        Spacer(Modifier.height(12.dp))
        PillButton(
            text = stringResource(R.string.practice_finish),
            onClick = onFinish,
            variant = com.solpetti.app.ui.components.PillVariant.NEUTRAL,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
