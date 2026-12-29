package com.solpetti.app.domain.practice

import com.solpetti.app.data.local.dictionary.WordEntry
import kotlin.random.Random

enum class PracticeMode { FLASHCARDS, QUIZ_TA_EN, QUIZ_EN_TA, FILL_BLANK, REVISION }

/** What the learner is asked to do. The UI picks the instruction text from this. */
enum class QuestionKind {
    /** Flip a card, then say whether you knew it. */
    FLASHCARD,

    /** Tamil word shown, pick the English meaning. */
    TA_TO_EN,

    /** English word shown, pick the Tamil meaning. */
    EN_TO_TA,

    /** Tamil sentence with a gap, pick the missing Tamil word. */
    FILL_TAMIL_SENTENCE,

    /** Tamil meaning shown, type the English word using the letter pattern. */
    FILL_ENGLISH_SPELLING,
}

/**
 * One practice question. [options] is empty for flashcards and typed answers.
 * [sentence] holds the gapped sentence (fill-in modes), [clue] a helper meaning,
 * [fullSentence] the sentence with the answer put back (shown after answering).
 */
data class PracticeQuestion(
    val word: WordEntry,
    val mode: PracticeMode,
    val kind: QuestionKind,
    val prompt: String,
    val promptSub: String? = null,
    val options: List<String> = emptyList(),
    val correctAnswer: String,
    val clue: String? = null,
    val sentence: String? = null,
    val fullSentence: String? = null,
) {
    val isTyped: Boolean get() = kind == QuestionKind.FILL_ENGLISH_SPELLING
    val isChoice: Boolean get() = options.isNotEmpty()
}

/** Builds questions from dictionary rows. Pure Kotlin, so it is unit-tested without Android. */
object QuestionBuilder {

    const val BLANK = "______"

    fun taToEn(word: WordEntry, pool: List<WordEntry>, mode: PracticeMode, random: Random = Random): PracticeQuestion {
        val correct = MeaningText.short(word.meaningEn.orEmpty())
        val distractors = pickDistractors(word, correct, pool, random) { MeaningText.short(it.meaningEn.orEmpty()) }
        return PracticeQuestion(
            word = word, mode = mode, kind = QuestionKind.TA_TO_EN,
            prompt = word.headword, promptSub = word.transliteration,
            options = (distractors + correct).shuffled(random), correctAnswer = correct,
        )
    }

    fun enToTa(word: WordEntry, pool: List<WordEntry>, mode: PracticeMode, random: Random = Random): PracticeQuestion {
        val correct = MeaningText.short(word.meaningTa.orEmpty())
        val distractors = pickDistractors(word, correct, pool, random) { MeaningText.short(it.meaningTa.orEmpty()) }
        return PracticeQuestion(
            word = word, mode = mode, kind = QuestionKind.EN_TO_TA,
            prompt = word.headword,
            options = (distractors + correct).shuffled(random), correctAnswer = correct,
        )
    }

    fun flashcard(word: WordEntry, mode: PracticeMode): PracticeQuestion {
        val meaning = if (word.lang == "ta") word.meaningEn ?: word.meaningTa else word.meaningTa ?: word.meaningEn
        val example = word.exampleTa?.let { MeaningText.cleanSentence(it, hasGlossPrefix = word.source == "tamil_lexicon") }?.takeIf { it.contains(word.headword) }
        return PracticeQuestion(
            word = word, mode = mode, kind = QuestionKind.FLASHCARD,
            prompt = word.headword, promptSub = word.transliteration,
            correctAnswer = MeaningText.short(meaning.orEmpty(), maxLen = 90),
            fullSentence = example,
        )
    }

    /** Returns null when the word's example sentence doesn't actually contain the word. */
    fun fillTamilSentence(word: WordEntry, pool: List<WordEntry>, random: Random = Random): PracticeQuestion? {
        val sentence = MeaningText.cleanSentence(word.exampleTa ?: return null, hasGlossPrefix = word.source == "tamil_lexicon")
        val gapped = blankOutWord(sentence, word.headword)
        if (gapped == sentence) return null
        val distractors = pool.asSequence()
            .map { it.headword }
            .filter { it != word.headword && !sentence.contains(it) && it.length in 2..14 }
            .distinct().shuffled(random).take(3).toList()
        if (distractors.size < 3) return null
        return PracticeQuestion(
            word = word, mode = PracticeMode.FILL_BLANK, kind = QuestionKind.FILL_TAMIL_SENTENCE,
            prompt = gapped, options = (distractors + word.headword).shuffled(random),
            correctAnswer = word.headword, clue = MeaningText.short(word.meaningEn.orEmpty()),
            sentence = gapped, fullSentence = sentence,
        )
    }

    fun fillEnglishSpelling(word: WordEntry): PracticeQuestion = PracticeQuestion(
        word = word, mode = PracticeMode.FILL_BLANK, kind = QuestionKind.FILL_ENGLISH_SPELLING,
        prompt = MeaningText.short(word.meaningTa.orEmpty()),
        correctAnswer = word.headword.lowercase(),
        clue = letterPattern(word.headword, revealed = 1),
    )

    /** "w _ _ _ r": first [revealed] letters and the last letter shown, the rest hidden. */
    fun letterPattern(answer: String, revealed: Int): String {
        val a = answer.lowercase()
        return a.mapIndexed { i, ch ->
            if (i < revealed || i == a.lastIndex || !ch.isLetter()) ch.toString() else "_"
        }.joinToString(" ")
    }

    private fun pickDistractors(
        word: WordEntry,
        correct: String,
        pool: List<WordEntry>,
        random: Random,
        keyOf: (WordEntry) -> String,
    ): List<String> = pool.asSequence()
        .filter { it.id != word.id && it.headword != word.headword }
        .map(keyOf)
        .filter { it.isNotBlank() && !it.equals(correct, ignoreCase = true) }
        .distinct().shuffled(random).take(3).toList()

    /** Replaces the first case-insensitive occurrence of [headword] in [sentence] with a blank. */
    fun blankOutWord(sentence: String, headword: String): String {
        if (headword.isBlank()) return sentence
        val idx = sentence.indexOf(headword, ignoreCase = true)
        if (idx < 0) return sentence
        return sentence.substring(0, idx) + BLANK + sentence.substring(idx + headword.length)
    }

    /** Typed answers are checked loosely: trimmed, case-insensitive. */
    fun isFillBlankCorrect(userAnswer: String, correct: String): Boolean =
        userAnswer.trim().equals(correct.trim(), ignoreCase = true)
}

/** Tidies raw dictionary text into short, readable answer options. */
object MeaningText {
    private val brackets = Regex("""\([^)]*\)|\[[^\]]*]""")
    private val trailingTags = Regex("""\s+(Colloq|Loc|Chr|Mod|W)\.?\s*$""")

    fun short(text: String, maxLen: Int = 48): String {
        val firstSense = text.replace(brackets, " ").split(';').first()
        val parts = firstSense.split(',').map { it.trim().trimEnd('.', ':') }.filter { it.isNotBlank() }
        if (parts.isEmpty()) return text.trim().take(maxLen)
        val out = StringBuilder(parts.first())
        for (p in parts.drop(1)) {
            if (out.length + p.length + 2 > maxLen) break
            out.append(", ").append(p)
        }
        val s = out.toString().replace(Regex("\\s+"), " ").trim()
        return if (s.length > maxLen) s.take(maxLen - 1).trimEnd() + "…" else s
    }

    /** Tamil Lexicon examples look like "gloss. sentence (source 12)". Keep just the sentence. */
    fun cleanSentence(raw: String, hasGlossPrefix: Boolean = true): String {
        var s = raw.trim()
        val dot = s.indexOf(". ")
        if (hasGlossPrefix && dot in 1 until s.length - 2) s = s.substring(dot + 2)
        s = s.replace(brackets, " ")
        repeat(2) { s = s.replace(trailingTags, "") }
        return s.replace(Regex("\\s+"), " ").trim().trimEnd(',', ';')
    }
}
