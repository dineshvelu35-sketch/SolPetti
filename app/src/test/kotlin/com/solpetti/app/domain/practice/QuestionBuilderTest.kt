package com.solpetti.app.domain.practice

import com.solpetti.app.data.local.dictionary.WordEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QuestionBuilderTest {
    private fun entry(id: Long, headword: String, lang: String = "ta", meaningEn: String? = "meaning-$id", exampleEn: String? = null) = WordEntry(
        id = id, headword = headword, lang = lang, transliteration = null, pos = "n.",
        meaningEn = meaningEn, meaningTa = null, exampleEn = exampleEn, exampleTa = null, source = "test",
    )

    private val pool = listOf(entry(2, "rendu"), entry(3, "moonu"), entry(4, "naalu"), entry(5, "anju"))

    @Test fun `quiz ta-en has four options including correct`() {
        val word = entry(1, "ondru", meaningEn = "one")
        val q = QuestionBuilder.buildQuestion(word, pool, PracticeMode.QUIZ_TA_EN, Random(42))
        assertEquals(4, q.options.size)
        assertTrue(q.options.contains("ondru"))
        assertEquals("ondru", q.correctAnswer)
    }

    @Test fun `quiz en-ta prompt is the headword and answer is the meaning`() {
        val word = entry(1, "ondru", meaningEn = "one")
        val q = QuestionBuilder.buildQuestion(word, pool, PracticeMode.QUIZ_EN_TA, Random(1))
        assertEquals("ondru", q.prompt)
        assertEquals("one", q.correctAnswer)
        assertTrue(q.options.contains("one"))
    }

    @Test fun `flashcard has no options`() {
        val word = entry(1, "ondru", meaningEn = "one")
        val q = QuestionBuilder.buildQuestion(word, pool, PracticeMode.FLASHCARDS)
        assertTrue(q.options.isEmpty())
        assertEquals("one", q.correctAnswer)
    }

    @Test fun `fill blank masks the headword in the example sentence`() {
        val blanked = QuestionBuilder.blankOutWord("The cat sat on the mat", "cat")
        assertEquals("The _____ sat on the mat", blanked)
    }

    @Test fun `fill blank falls back to full sentence when word not found`() {
        val blanked = QuestionBuilder.blankOutWord("No matching word here", "xyz")
        assertEquals("No matching word here", blanked)
    }

    @Test fun `fill blank answer check is case insensitive and trims whitespace`() {
        assertTrue(QuestionBuilder.isFillBlankCorrect("  Cat ", "cat"))
        assertFalse(QuestionBuilder.isFillBlankCorrect("dog", "cat"))
    }

    @Test fun `distractors never include the correct answer twice`() {
        val word = entry(1, "ondru", meaningEn = "one")
        val q = QuestionBuilder.buildQuestion(word, pool, PracticeMode.QUIZ_TA_EN, Random(7))
        assertEquals(1, q.options.count { it == "ondru" })
    }
}
