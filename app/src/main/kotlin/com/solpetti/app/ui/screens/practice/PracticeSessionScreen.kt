package com.solpetti.app.ui.screens.practice

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.solpetti.app.domain.practice.PracticeMode
import com.solpetti.app.ui.SolPettiViewModelFactory
import com.solpetti.app.ui.components.EmptyState
import com.solpetti.app.ui.components.FullScreenLoading
import com.solpetti.app.ui.components.OptionPill
import com.solpetti.app.ui.components.OptionState
import com.solpetti.app.ui.components.PillButton
import com.solpetti.app.ui.components.PillVariant
import com.solpetti.app.ui.components.SolPettiCard
import com.solpetti.app.ui.components.TopProgressBar
import com.solpetti.app.ui.theme.SolPetti

@Composable
fun PracticeSessionScreen(
    container: AppContainer,
    mode: PracticeMode,
    onClose: () -> Unit,
    onComplete: (correct: Int, total: Int) -> Unit,
) {
    val viewModel: PracticeViewModel = viewModel(factory = SolPettiViewModelFactory(container))
    val state by viewModel.state.collectAsState()

    androidx.compose.runtime.LaunchedEffect(mode) { viewModel.startSession(mode) }

    androidx.compose.runtime.LaunchedEffect(state.sessionComplete) {
        if (state.sessionComplete) onComplete(state.correctCount, state.questions.size)
    }

    Column(modifier = Modifier.fillMaxSize().background(SolPetti.colors.background).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_cancel), tint = SolPetti.colors.textPrimary)
            }
            Spacer(Modifier.padding(start = 4.dp))
            TopProgressBar(progress = state.progress, modifier = Modifier.height(10.dp))
        }

        when {
            state.loading -> FullScreenLoading(Modifier.fillMaxSize())
            state.notEnoughWords -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        stringResource(R.string.practice_not_enough_words_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = SolPetti.colors.textPrimary,
                    )
                    Spacer(Modifier.height(8.dp))
                    EmptyState(stringResource(R.string.practice_not_enough_words_body))
                    PillButton(text = stringResource(R.string.action_ok), onClick = onClose)
                }
            }
            else -> {
                val question = state.currentQuestion
                if (question == null) {
                    FullScreenLoading(Modifier.fillMaxSize())
                } else {
                    Spacer(Modifier.height(32.dp))
                    SolPettiCard(modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                            Text(
                                if (mode == PracticeMode.FLASHCARDS && state.flashcardRevealed) question.correctAnswer else question.prompt,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = SolPetti.colors.textPrimary,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                fontFamily = com.solpetti.app.ui.theme.scriptAwareFontFamily(
                                    if (mode == PracticeMode.FLASHCARDS && state.flashcardRevealed) question.correctAnswer else question.prompt,
                                ),
                            )
                        }
                    }
                    Spacer(Modifier.height(24.dp))

                    when (mode) {
                        PracticeMode.FLASHCARDS -> FlashcardControls(state, viewModel)
                        PracticeMode.FILL_BLANK -> FillBlankControls(state, viewModel)
                        else -> QuizControls(state, viewModel)
                    }

                    if (state.feedback != AnswerFeedback.NONE) {
                        Spacer(Modifier.height(16.dp))
                        FeedbackCard(state, isLast = state.currentIndex == state.questions.size - 1, onNext = viewModel::nextQuestion)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizControls(state: PracticeSessionState, viewModel: PracticeViewModel) {
    val question = state.currentQuestion ?: return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        question.options.forEach { option ->
            val optionState = when {
                state.feedback == AnswerFeedback.NONE -> OptionState.NONE
                option == question.correctAnswer -> OptionState.CORRECT
                option == state.selectedOption -> OptionState.INCORRECT_SELECTED
                else -> OptionState.NONE
            }
            OptionPill(
                text = option,
                state = optionState,
                enabled = state.feedback == AnswerFeedback.NONE,
                onClick = { viewModel.selectOption(option) },
            )
        }
    }
}

@Composable
private fun FillBlankControls(state: PracticeSessionState, viewModel: PracticeViewModel) {
    Column {
        OutlinedTextField(
            value = state.fillBlankInput,
            onValueChange = viewModel::onFillBlankInputChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = state.feedback == AnswerFeedback.NONE,
            singleLine = true,
        )
        Spacer(Modifier.height(12.dp))
        if (state.feedback == AnswerFeedback.NONE) {
            PillButton(
                text = stringResource(R.string.action_ok),
                onClick = viewModel::submitFillBlank,
                enabled = state.fillBlankInput.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun FlashcardControls(state: PracticeSessionState, viewModel: PracticeViewModel) {
    if (!state.flashcardRevealed) {
        PillButton(text = stringResource(R.string.practice_show_answer), onClick = viewModel::revealFlashcard, modifier = Modifier.fillMaxWidth())
    } else if (state.feedback == AnswerFeedback.NONE) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PillButton(text = stringResource(R.string.practice_incorrect), onClick = { viewModel.answerFlashcard(false) }, variant = PillVariant.ERROR, modifier = Modifier.weight(1f))
            PillButton(text = stringResource(R.string.practice_correct), onClick = { viewModel.answerFlashcard(true) }, variant = PillVariant.SUCCESS, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun FeedbackCard(state: PracticeSessionState, isLast: Boolean, onNext: () -> Unit) {
    val correct = state.feedback == AnswerFeedback.CORRECT
    SolPettiCard(modifier = Modifier.fillMaxWidth(), backgroundColor = SolPetti.colors.surfaceAlt) {
        Text(
            if (correct) stringResource(R.string.practice_correct) else stringResource(R.string.practice_incorrect),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = SolPetti.colors.textPrimary,
        )
        state.currentQuestion?.let { q ->
            if (!correct) {
                Spacer(Modifier.height(4.dp))
                Text(q.correctAnswer, fontWeight = FontWeight.SemiBold, color = SolPetti.colors.textPrimary)
            }
        }
        Spacer(Modifier.height(12.dp))
        PillButton(
            text = if (isLast) stringResource(R.string.practice_score) else stringResource(R.string.practice_next_word),
            onClick = onNext,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
