package com.solpetti.app.ui.screens.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.solpetti.app.data.local.dictionary.WordEntry
import com.solpetti.app.di.AppContainer
import com.solpetti.app.domain.practice.PracticeMode
import com.solpetti.app.domain.practice.PracticeQuestion
import com.solpetti.app.domain.practice.QuestionBuilder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val SESSION_SIZE = 10
private const val MIN_WORDS_REQUIRED = 4

enum class AnswerFeedback { NONE, CORRECT, INCORRECT }

data class PracticeSessionState(
    val mode: PracticeMode? = null,
    val loading: Boolean = false,
    val notEnoughWords: Boolean = false,
    val questions: List<PracticeQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val correctCount: Int = 0,
    val selectedOption: String? = null,
    val feedback: AnswerFeedback = AnswerFeedback.NONE,
    val flashcardRevealed: Boolean = false,
    val fillBlankInput: String = "",
    val sessionComplete: Boolean = false,
) {
    val currentQuestion: PracticeQuestion? get() = questions.getOrNull(currentIndex)
    val progress: Float get() = if (questions.isEmpty()) 0f else (currentIndex).toFloat() / questions.size
}

class PracticeViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(PracticeSessionState())
    val state: StateFlow<PracticeSessionState> = _state.asStateFlow()

    fun startSession(mode: PracticeMode) {
        _state.value = PracticeSessionState(mode = mode, loading = true)
        viewModelScope.launch {
            val targetWords = buildWordPool(mode)
            if (targetWords.size < MIN_WORDS_REQUIRED) {
                _state.value = PracticeSessionState(mode = mode, loading = false, notEnoughWords = true)
                return@launch
            }
            val distractorPool = container.dictionaryRepository.getRandomWords(40, targetWords.map { it.id }.toSet())
            val questions = targetWords.map { QuestionBuilder.buildQuestion(it, distractorPool, mode) }
            _state.value = PracticeSessionState(mode = mode, loading = false, questions = questions)
        }
    }

    private suspend fun buildWordPool(mode: PracticeMode): List<WordEntry> {
        val ids = if (mode == PracticeMode.REVISION) {
            container.userDataRepository.recentIncorrectWordIds(SESSION_SIZE)
        } else {
            val due = container.userDataRepository.getDueWords(SESSION_SIZE)
            due.ifEmpty { emptyList() }
        }
        val fromIds = if (ids.isNotEmpty()) container.dictionaryRepository.getByIds(ids) else emptyList()
        if (fromIds.size >= SESSION_SIZE || mode == PracticeMode.REVISION) return fromIds
        val fillerNeeded = SESSION_SIZE - fromIds.size
        val filler = container.dictionaryRepository.getRandomWords(fillerNeeded, fromIds.map { it.id }.toSet())
            .filter { !it.primaryMeaning.isNullOrBlank() }
        return (fromIds + filler).distinctBy { it.id }
    }

    fun selectOption(option: String) {
        val current = _state.value
        if (current.feedback != AnswerFeedback.NONE) return
        val question = current.currentQuestion ?: return
        val correct = option == question.correctAnswer
        _state.value = current.copy(
            selectedOption = option,
            feedback = if (correct) AnswerFeedback.CORRECT else AnswerFeedback.INCORRECT,
            correctCount = current.correctCount + if (correct) 1 else 0,
        )
        recordAnswer(question, correct)
    }

    fun submitFillBlank() {
        val current = _state.value
        if (current.feedback != AnswerFeedback.NONE) return
        val question = current.currentQuestion ?: return
        val correct = QuestionBuilder.isFillBlankCorrect(current.fillBlankInput, question.correctAnswer)
        _state.value = current.copy(
            feedback = if (correct) AnswerFeedback.CORRECT else AnswerFeedback.INCORRECT,
            correctCount = current.correctCount + if (correct) 1 else 0,
        )
        recordAnswer(question, correct)
    }

    fun onFillBlankInputChange(text: String) {
        _state.value = _state.value.copy(fillBlankInput = text)
    }

    fun revealFlashcard() {
        _state.value = _state.value.copy(flashcardRevealed = true)
    }

    /** Flashcards are self-graded: the learner says whether they knew it. */
    fun answerFlashcard(knewIt: Boolean) {
        val current = _state.value
        val question = current.currentQuestion ?: return
        _state.value = current.copy(
            feedback = if (knewIt) AnswerFeedback.CORRECT else AnswerFeedback.INCORRECT,
            correctCount = current.correctCount + if (knewIt) 1 else 0,
        )
        recordAnswer(question, knewIt)
    }

    private fun recordAnswer(question: PracticeQuestion, correct: Boolean) {
        viewModelScope.launch {
            container.userDataRepository.recordAnswer(question.word, question.mode.name, correct)
        }
    }

    fun nextQuestion() {
        val current = _state.value
        val nextIndex = current.currentIndex + 1
        if (nextIndex >= current.questions.size) {
            _state.value = current.copy(sessionComplete = true)
            viewModelScope.launch { container.userDataRepository.recordQuizSessionCompleted() }
        } else {
            _state.value = current.copy(
                currentIndex = nextIndex,
                selectedOption = null,
                feedback = AnswerFeedback.NONE,
                flashcardRevealed = false,
                fillBlankInput = "",
            )
        }
    }

    fun reset() {
        _state.value = PracticeSessionState()
    }
}
