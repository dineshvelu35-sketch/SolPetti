package com.solpetti.app.ui.screens.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.solpetti.app.data.local.dictionary.QuizPool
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
private const val DISTRACTOR_POOL = 60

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
    /** How many letters of a typed answer the learner has revealed with Hint. */
    val hintLetters: Int = 1,
    val sessionComplete: Boolean = false,
) {
    val currentQuestion: PracticeQuestion? get() = questions.getOrNull(currentIndex)
    val progress: Float get() = if (questions.isEmpty()) 0f else currentIndex.toFloat() / questions.size
}

/**
 * Builds a fresh set of questions for each session. Every new session skips headwords the
 * learner has already practised (in any mode), so questions and flashcards don't repeat.
 * "Revise mistakes" is the one mode that deliberately brings back words answered wrongly.
 */
class PracticeViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(PracticeSessionState())
    val state: StateFlow<PracticeSessionState> = _state.asStateFlow()

    fun startSession(mode: PracticeMode) {
        _state.value = PracticeSessionState(mode = mode, loading = true)
        viewModelScope.launch {
            val questions = runCatching { buildQuestions(mode) }.getOrDefault(emptyList())
            _state.value = if (questions.size < MIN_WORDS_REQUIRED) {
                PracticeSessionState(mode = mode, notEnoughWords = true)
            } else {
                PracticeSessionState(mode = mode, questions = questions)
            }
        }
    }

    private suspend fun buildQuestions(mode: PracticeMode): List<PracticeQuestion> {
        val repo = container.dictionaryRepository
        val seen = if (mode == PracticeMode.REVISION) emptySet() else container.userDataRepository.practisedHeadwords()
        return when (mode) {
            PracticeMode.QUIZ_TA_EN -> {
                val words = repo.freshPoolWords(QuizPool.TA_EN, SESSION_SIZE, seen)
                val pool = repo.poolWords(QuizPool.TA_EN, DISTRACTOR_POOL)
                words.map { QuestionBuilder.taToEn(it, pool, mode) }.filter { it.options.size == 4 }
            }
            PracticeMode.QUIZ_EN_TA -> {
                val words = repo.freshPoolWords(QuizPool.EN_TA, SESSION_SIZE, seen)
                val pool = repo.poolWords(QuizPool.EN_TA, DISTRACTOR_POOL)
                words.map { QuestionBuilder.enToTa(it, pool, mode) }.filter { it.options.size == 4 }
            }
            PracticeMode.FLASHCARDS -> {
                val ta = repo.freshPoolWords(QuizPool.TA_EN, SESSION_SIZE / 2, seen)
                val en = repo.freshPoolWords(QuizPool.EN_TA, SESSION_SIZE - ta.size, seen + ta.map { it.headword })
                interleave(ta, en).map { QuestionBuilder.flashcard(it, mode) }
            }
            PracticeMode.FILL_BLANK -> {
                val half = SESSION_SIZE / 2
                val sentenceWords = repo.freshPoolWords(QuizPool.FILL_TA, half + 3, seen)
                val pool = repo.poolWords(QuizPool.FILL_TA, DISTRACTOR_POOL)
                val sentenceQs = sentenceWords.mapNotNull { QuestionBuilder.fillTamilSentence(it, pool) }.take(half)
                val spellWords = repo.freshPoolWords(
                    QuizPool.EN_TA, SESSION_SIZE - sentenceQs.size, seen + sentenceWords.map { it.headword },
                ).filter { it.headword.length in 4..10 }
                interleave(sentenceQs, spellWords.map { QuestionBuilder.fillEnglishSpelling(it) })
            }
            PracticeMode.REVISION -> {
                val ids = container.userDataRepository.recentIncorrectWordIds(SESSION_SIZE)
                val words = repo.getByIds(ids).distinctBy { it.headword }
                val taPool = repo.poolWords(QuizPool.TA_EN, DISTRACTOR_POOL)
                val enPool = repo.poolWords(QuizPool.EN_TA, DISTRACTOR_POOL)
                words.map { revisionQuestion(it, taPool, enPool) }
            }
        }
    }

    private fun revisionQuestion(word: WordEntry, taPool: List<WordEntry>, enPool: List<WordEntry>): PracticeQuestion {
        val q = when {
            word.lang == "ta" && !word.meaningEn.isNullOrBlank() -> QuestionBuilder.taToEn(word, taPool, PracticeMode.REVISION)
            word.lang == "en" && !word.meaningTa.isNullOrBlank() -> QuestionBuilder.enToTa(word, enPool, PracticeMode.REVISION)
            else -> null
        }
        return q?.takeIf { it.options.size == 4 } ?: QuestionBuilder.flashcard(word, PracticeMode.REVISION)
    }

    private fun <T> interleave(a: List<T>, b: List<T>): List<T> {
        val out = ArrayList<T>(a.size + b.size)
        for (i in 0 until maxOf(a.size, b.size)) {
            a.getOrNull(i)?.let(out::add)
            b.getOrNull(i)?.let(out::add)
        }
        return out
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
        if (current.feedback != AnswerFeedback.NONE || current.fillBlankInput.isBlank()) return
        val question = current.currentQuestion ?: return
        val correct = QuestionBuilder.isFillBlankCorrect(current.fillBlankInput, question.correctAnswer)
        _state.value = current.copy(
            feedback = if (correct) AnswerFeedback.CORRECT else AnswerFeedback.INCORRECT,
            correctCount = current.correctCount + if (correct) 1 else 0,
        )
        recordAnswer(question, correct)
    }

    /** Gives up on a typed answer: counts as wrong and shows the word. */
    fun revealTypedAnswer() {
        val current = _state.value
        if (current.feedback != AnswerFeedback.NONE) return
        val question = current.currentQuestion ?: return
        _state.value = current.copy(feedback = AnswerFeedback.INCORRECT)
        recordAnswer(question, false)
    }

    fun showMoreLetters() {
        val current = _state.value
        val answer = current.currentQuestion?.correctAnswer ?: return
        if (current.feedback != AnswerFeedback.NONE) return
        _state.value = current.copy(hintLetters = (current.hintLetters + 1).coerceAtMost(answer.length - 1))
    }

    fun onFillBlankInputChange(text: String) {
        if (_state.value.feedback != AnswerFeedback.NONE) return
        _state.value = _state.value.copy(fillBlankInput = text.take(30))
    }

    fun revealFlashcard() {
        _state.value = _state.value.copy(flashcardRevealed = true)
    }

    /** Flashcards are self-graded: the learner says whether they knew it. */
    fun answerFlashcard(knewIt: Boolean) {
        val current = _state.value
        if (current.feedback != AnswerFeedback.NONE) return
        val question = current.currentQuestion ?: return
        _state.value = current.copy(
            feedback = if (knewIt) AnswerFeedback.CORRECT else AnswerFeedback.INCORRECT,
            correctCount = current.correctCount + if (knewIt) 1 else 0,
        )
        recordAnswer(question, knewIt)
    }

    private fun recordAnswer(question: PracticeQuestion, correct: Boolean) {
        container.appScope.launch {
            container.userDataRepository.recordAnswer(question.word, question.mode.name, correct)
        }
    }

    fun nextQuestion() {
        val current = _state.value
        if (current.feedback == AnswerFeedback.NONE) return
        val nextIndex = current.currentIndex + 1
        if (nextIndex >= current.questions.size) {
            _state.value = current.copy(sessionComplete = true)
            container.appScope.launch { container.userDataRepository.recordQuizSessionCompleted() }
        } else {
            _state.value = current.copy(
                currentIndex = nextIndex,
                selectedOption = null,
                feedback = AnswerFeedback.NONE,
                flashcardRevealed = false,
                fillBlankInput = "",
                hintLetters = 1,
            )
        }
    }

    fun reset() {
        _state.value = PracticeSessionState()
    }
}
