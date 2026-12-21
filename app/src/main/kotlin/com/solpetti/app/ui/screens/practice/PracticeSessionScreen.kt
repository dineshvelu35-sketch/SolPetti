package com.solpetti.app.ui.screens.practice

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.solpetti.app.R
import com.solpetti.app.di.AppContainer
import com.solpetti.app.domain.practice.PracticeMode
import com.solpetti.app.domain.practice.PracticeQuestion
import com.solpetti.app.domain.practice.QuestionBuilder
import com.solpetti.app.domain.practice.QuestionKind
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
import com.solpetti.app.ui.theme.scriptAwareFontFamily

@Composable
fun PracticeSessionScreen(
    container: AppContainer,
    mode: PracticeMode,
    onClose: () -> Unit,
    onComplete: (correct: Int, total: Int) -> Unit,
) {
    val viewModel: PracticeViewModel = viewModel(factory = SolPettiViewModelFactory(container))
    val state by viewModel.state.collectAsState()

    LaunchedEffect(mode) { if (state.mode != mode || state.questions.isEmpty()) viewModel.startSession(mode) }
    LaunchedEffect(state.sessionComplete) {
        if (state.sessionComplete) onComplete(state.correctCount, state.questions.size)
    }

    Column(modifier = Modifier.fillMaxSize().imePadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_cancel), tint = SolPetti.colors.textPrimary)
            }
            TopProgressBar(progress = state.progress, modifier = Modifier.weight(1f).height(10.dp))
            if (state.questions.isNotEmpty()) {
                Text(
                    "${(state.currentIndex + 1).coerceAtMost(state.questions.size)}/${state.questions.size}",
                    modifier = Modifier.padding(start = 12.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = SolPetti.colors.textSecondary,
                )
            }
        }

        when {
            state.loading -> FullScreenLoading(Modifier.fillMaxSize())
            state.notEnoughWords -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        stringResource(if (mode == PracticeMode.REVISION) R.string.practice_no_mistakes_title else R.string.practice_not_enough_words_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = SolPetti.colors.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                    EmptyState(stringResource(if (mode == PracticeMode.REVISION) R.string.practice_no_mistakes_body else R.string.practice_not_enough_words_body))
                    PillButton(text = stringResource(R.string.action_ok), onClick = onClose)
                }
            }
            else -> {
                val question = state.currentQuestion
                if (question == null) {
                    FullScreenLoading(Modifier.fillMaxSize())
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Spacer(Modifier.height(4.dp))
                        InstructionChip(question)
                        PromptCard(question, state)
                        when {
                            question.kind == QuestionKind.FLASHCARD -> FlashcardControls(state, viewModel)
                            question.isTyped -> TypedAnswerControls(question, state, viewModel)
                            else -> ChoiceControls(question, state, viewModel)
                        }
                        if (state.feedback != AnswerFeedback.NONE) {
                            FeedbackCard(question, state, isLast = state.currentIndex == state.questions.size - 1, onNext = viewModel::nextQuestion)
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun InstructionChip(question: PracticeQuestion) {
    val text = when (question.kind) {
        QuestionKind.FLASHCARD -> stringResource(R.string.practice_hint_flashcard)
        QuestionKind.TA_TO_EN -> stringResource(R.string.practice_hint_ta_en)
        QuestionKind.EN_TO_TA -> stringResource(R.string.practice_hint_en_ta)
        QuestionKind.FILL_TAMIL_SENTENCE -> stringResource(R.string.practice_hint_fill_sentence)
        QuestionKind.FILL_ENGLISH_SPELLING -> stringResource(R.string.practice_hint_fill_spelling)
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = SolPetti.colors.surfaceAlt,
        border = BorderStroke(1.dp, SolPetti.colors.divider),
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelLarge,
            color = SolPetti.colors.textSecondary,
        )
    }
}

@Composable
private fun PromptCard(question: PracticeQuestion, state: PracticeSessionState) {
    SolPettiCard(modifier = Modifier.fillMaxWidth().testTag("practice_prompt"), contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            when (question.kind) {
                QuestionKind.FILL_TAMIL_SENTENCE -> {
                    Text(
                        gappedSentence(question.sentence.orEmpty()),
                        style = MaterialTheme.typography.titleLarge,
                        color = SolPetti.colors.textPrimary,
                        textAlign = TextAlign.Center,
                        fontFamily = scriptAwareFontFamily(question.sentence.orEmpty()),
                    )
                    question.clue?.let { ClueLine(stringResource(R.string.practice_clue_meaning), it) }
                }
                QuestionKind.FILL_ENGLISH_SPELLING -> {
                    Text(
                        question.prompt,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = SolPetti.colors.textPrimary,
                        textAlign = TextAlign.Center,
                        fontFamily = scriptAwareFontFamily(question.prompt),
                    )
                    Spacer(Modifier.height(16.dp))
                    val pattern = if (state.feedback == AnswerFeedback.NONE) {
                        QuestionBuilder.letterPattern(question.correctAnswer, state.hintLetters)
                    } else {
                        question.correctAnswer.toCharArray().joinToString(" ")
                    }
                    Text(
                        pattern,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SolPetti.colors.textPrimary,
                        letterSpacing = androidx.compose.ui.unit.TextUnit.Unspecified,
                    )
                    Text(
                        stringResource(R.string.practice_letters_count, question.correctAnswer.length),
                        style = MaterialTheme.typography.bodySmall,
                        color = SolPetti.colors.textSecondary,
                    )
                }
                else -> {
                    val showBack = question.kind == QuestionKind.FLASHCARD && state.flashcardRevealed
                    Text(
                        question.prompt,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = SolPetti.colors.textPrimary,
                        textAlign = TextAlign.Center,
                        fontFamily = scriptAwareFontFamily(question.prompt),
                    )
                    question.promptSub?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = SolPetti.colors.textSecondary)
                    }
                    if (showBack) {
                        Spacer(Modifier.height(16.dp))
                        Text(
                            question.correctAnswer,
                            style = MaterialTheme.typography.titleMedium,
                            color = SolPetti.colors.textPrimary,
                            textAlign = TextAlign.Center,
                            fontFamily = scriptAwareFontFamily(question.correctAnswer),
                        )
                        question.fullSentence?.let {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                it,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SolPetti.colors.textSecondary,
                                textAlign = TextAlign.Center,
                                fontFamily = scriptAwareFontFamily(it),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClueLine(label: String, value: String) {
    Spacer(Modifier.height(12.dp))
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append("$label ") }
            append(value)
        },
        style = MaterialTheme.typography.bodyMedium,
        color = SolPetti.colors.textSecondary,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun gappedSentence(sentence: String) = buildAnnotatedString {
    val idx = sentence.indexOf(QuestionBuilder.BLANK)
    if (idx < 0) {
        append(sentence)
    } else {
        append(sentence.substring(0, idx))
        withStyle(SpanStyle(color = SolPetti.colors.primaryVariant, fontWeight = FontWeight.Bold)) { append(QuestionBuilder.BLANK) }
        append(sentence.substring(idx + QuestionBuilder.BLANK.length))
    }
}

@Composable
private fun ChoiceControls(question: PracticeQuestion, state: PracticeSessionState, viewModel: PracticeViewModel) {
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
                modifier = Modifier.testTag("quiz_option"),
            )
        }
    }
}

@Composable
private fun TypedAnswerControls(question: PracticeQuestion, state: PracticeSessionState, viewModel: PracticeViewModel) {
    val answering = state.feedback == AnswerFeedback.NONE
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = state.fillBlankInput,
            onValueChange = viewModel::onFillBlankInputChange,
            modifier = Modifier.fillMaxWidth().testTag("fill_input"),
            enabled = answering,
            singleLine = true,
            placeholder = { Text(stringResource(R.string.practice_type_word)) },
            keyboardOptions = KeyboardOptions(
                imeAction = ImeAction.Done,
                capitalization = KeyboardCapitalization.None,
            ),
            keyboardActions = KeyboardActions(onDone = { viewModel.submitFillBlank() }),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SolPetti.colors.surface,
                unfocusedContainerColor = SolPetti.colors.surface,
                disabledContainerColor = SolPetti.colors.surface,
                focusedBorderColor = SolPetti.colors.border,
                unfocusedBorderColor = SolPetti.colors.border,
            ),
        )
        if (answering) {
            PillButton(
                text = stringResource(R.string.practice_check),
                onClick = viewModel::submitFillBlank,
                enabled = state.fillBlankInput.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                TextButton(
                    onClick = viewModel::showMoreLetters,
                    enabled = state.hintLetters < question.correctAnswer.length - 1,
                ) { Text(stringResource(R.string.practice_hint_letter), color = SolPetti.colors.textPrimary) }
                TextButton(onClick = viewModel::revealTypedAnswer) {
                    Text(stringResource(R.string.practice_show_answer), color = SolPetti.colors.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun FlashcardControls(state: PracticeSessionState, viewModel: PracticeViewModel) {
    if (!state.flashcardRevealed) {
        PillButton(text = stringResource(R.string.practice_flip_card), onClick = viewModel::revealFlashcard, modifier = Modifier.fillMaxWidth())
    } else if (state.feedback == AnswerFeedback.NONE) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PillButton(text = stringResource(R.string.practice_still_learning), onClick = { viewModel.answerFlashcard(false) }, variant = PillVariant.ERROR, modifier = Modifier.weight(1f))
            PillButton(text = stringResource(R.string.practice_knew_it), onClick = { viewModel.answerFlashcard(true) }, variant = PillVariant.SUCCESS, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun FeedbackCard(question: PracticeQuestion, state: PracticeSessionState, isLast: Boolean, onNext: () -> Unit) {
    val correct = state.feedback == AnswerFeedback.CORRECT
    val isFlashcard = question.kind == QuestionKind.FLASHCARD
    SolPettiCard(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = if (correct) SolPetti.colors.success else SolPetti.colors.surfaceAlt,
    ) {
        if (!isFlashcard) {
            Text(
                stringResource(if (correct) R.string.practice_correct else R.string.practice_incorrect),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (correct) SolPetti.colors.onSuccess else SolPetti.colors.textPrimary,
            )
            val textColor = if (correct) SolPetti.colors.onSuccess else SolPetti.colors.textPrimary
            Spacer(Modifier.height(6.dp))
            // Always show the full word and meaning, so every answer teaches something.
            Text(
                "${question.word.headword}${question.word.transliteration?.let { "  ($it)" }.orEmpty()}",
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                fontFamily = scriptAwareFontFamily(question.word.headword),
            )
            val meaning = when (question.kind) {
                QuestionKind.EN_TO_TA, QuestionKind.FILL_ENGLISH_SPELLING -> question.word.meaningTa
                else -> question.word.meaningEn
            }
            meaning?.let {
                Text(
                    com.solpetti.app.domain.practice.MeaningText.short(it, maxLen = 90),
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColor,
                    fontFamily = scriptAwareFontFamily(it),
                )
            }
            question.fullSentence?.takeIf { question.kind == QuestionKind.FILL_TAMIL_SENTENCE }?.let {
                Spacer(Modifier.height(4.dp))
                Text(it, style = MaterialTheme.typography.bodyMedium, color = textColor, fontFamily = scriptAwareFontFamily(it))
            }
            Spacer(Modifier.height(12.dp))
        }
        PillButton(
            text = if (isLast) stringResource(R.string.practice_score) else stringResource(R.string.practice_next_word),
            onClick = onNext,
            variant = PillVariant.NEUTRAL,
            modifier = Modifier.fillMaxWidth().testTag("practice_next"),
        )
    }
}
