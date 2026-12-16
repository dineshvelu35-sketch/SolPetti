package com.solpetti.app.domain.practice

import com.solpetti.app.data.local.dictionary.WordEntry

enum class PracticeMode { FLASHCARDS, QUIZ_TA_EN, QUIZ_EN_TA, FILL_BLANK, REVISION }

/** One practice question: a prompt to show and, for multiple-choice modes, the shuffled option
 * list plus which one is correct. Built by [QuestionBuilder], which is pure/stateless so it can
 * be unit-tested without Android. */
data class PracticeQuestion(
    val word: WordEntry,
    val prompt: String,
    val options: List<String>,
    val correctAnswer: String,
    val mode: PracticeMode,
)

/** Builds practice questions and multiple-choice distractors from a target word plus a pool of
 * "other" words to draw wrong answers from. No Android dependency - pure data in, data out. */
object QuestionBuilder {

    fun buildQuestion(word: WordEntry, distractorPool: List<WordEntry>, mode: PracticeMode, random: kotlin.random.Random = kotlin.random.Random): PracticeQuestion {
        return when (mode) {
            PracticeMode.QUIZ_TA_EN, PracticeMode.REVISION -> {
                val prompt = word.primaryMeaning ?: word.headword
                val correct = word.headword
                val distractors = pickDistractors(word, distractorPool, random) { it.headword }
                PracticeQuestion(word, prompt, shuffle(correct, distractors, random), correct, mode)
            }
            PracticeMode.QUIZ_EN_TA -> {
                val prompt = word.headword
                val correct = word.primaryMeaning ?: word.headword
                val distractors = pickDistractors(word, distractorPool, random) { it.primaryMeaning ?: it.headword }
                PracticeQuestion(word, prompt, shuffle(correct, distractors, random), correct, mode)
            }
            PracticeMode.FLASHCARDS -> {
                PracticeQuestion(word, word.headword, emptyList(), word.primaryMeaning ?: "", mode)
            }
            PracticeMode.FILL_BLANK -> {
                val sentence = word.exampleEn ?: word.exampleTa
                val prompt = sentence?.let { blankOutWord(it, word.headword) } ?: word.primaryMeaning.orEmpty()
                PracticeQuestion(word, prompt, emptyList(), word.headword, mode)
            }
        }
    }

    private fun pickDistractors(word: WordEntry, pool: List<WordEntry>, random: kotlin.random.Random, keyOf: (WordEntry) -> String): List<String> {
        val ownKey = keyOf(word)
        return pool
            .asSequence()
            .filter { it.id != word.id }
            .map(keyOf)
            .filter { it.isNotBlank() && it != ownKey }
            .distinct()
            .shuffled(random)
            .take(3)
            .toList()
    }

    private fun shuffle(correct: String, distractors: List<String>, random: kotlin.random.Random): List<String> =
        (distractors + correct).shuffled(random)

    /** Replaces the first case-insensitive occurrence of [headword] in [sentence] with a blank. */
    fun blankOutWord(sentence: String, headword: String): String {
        if (headword.isBlank()) return sentence
        val idx = sentence.indexOf(headword, ignoreCase = true)
        if (idx < 0) return sentence
        return sentence.substring(0, idx) + "_____" + sentence.substring(idx + headword.length)
    }

    /** Fill-in-the-blank answers are checked loosely: trimmed, case-insensitive. */
    fun isFillBlankCorrect(userAnswer: String, correct: String): Boolean =
        userAnswer.trim().equals(correct.trim(), ignoreCase = true)
}
