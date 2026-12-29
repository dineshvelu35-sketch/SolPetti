package com.solpetti.app.domain.practice

import com.solpetti.app.data.local.dictionary.WordEntry
import com.solpetti.app.domain.search.DetectedScript
import com.solpetti.app.domain.search.LanguageDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QuestionBuilderTest {
    private fun ta(id: Long, headword: String, en: String, exampleTa: String? = null) = WordEntry(
        id = id, headword = headword, lang = "ta", transliteration = null, pos = null,
        meaningEn = en, meaningTa = null, exampleEn = null, exampleTa = exampleTa, source = "tamil_lexicon",
    )

    private fun en(id: Long, headword: String, taMeaning: String) = WordEntry(
        id = id, headword = headword, lang = "en", transliteration = null, pos = null,
        meaningEn = null, meaningTa = taMeaning, exampleEn = null, exampleTa = null, source = "test",
    )

    private val taPool = listOf(ta(2, "நீர்", "Water"), ta(3, "மரம்", "Tree"), ta(4, "வீடு", "House"), ta(5, "கல்", "Stone"))
    private val enPool = listOf(en(12, "water", "நீர்"), en(13, "tree", "மரம்"), en(14, "house", "வீடு"), en(15, "stone", "கல்"))

    @Test fun `tamil to english shows tamil word and only english options`() {
        val q = QuestionBuilder.taToEn(ta(1, "சவப்பெட்டி", "Coffin"), taPool, PracticeMode.QUIZ_TA_EN, Random(1))
        assertEquals(DetectedScript.TAMIL, LanguageDetector.detect(q.prompt))
        assertEquals(4, q.options.size)
        assertTrue(q.options.contains("Coffin"))
        q.options.forEach { assertEquals(DetectedScript.LATIN, LanguageDetector.detect(it)) }
    }

    @Test fun `english to tamil shows english word and only tamil options`() {
        val q = QuestionBuilder.enToTa(en(1, "quizzical", "விசித்திரமான"), enPool, PracticeMode.QUIZ_EN_TA, Random(2))
        assertEquals(DetectedScript.LATIN, LanguageDetector.detect(q.prompt))
        assertEquals("விசித்திரமான", q.correctAnswer)
        q.options.forEach { assertEquals(DetectedScript.TAMIL, LanguageDetector.detect(it)) }
    }

    @Test fun `options are unique and exclude the answer as a distractor`() {
        val pool = taPool + ta(6, "நீர்", "Water") + ta(7, "புனல்", "Coffin")
        val q = QuestionBuilder.taToEn(ta(1, "சவப்பெட்டி", "Coffin"), pool, PracticeMode.QUIZ_TA_EN, Random(3))
        assertEquals(q.options.size, q.options.toSet().size)
        assertEquals(1, q.options.count { it == "Coffin" })
    }

    @Test fun `tamil sentence gap uses the word and keeps three tamil distractors`() {
        val word = ta(1, "கொண்டி", "Grievance", exampleTa = "மனவருத்தம். உனக்கு அவன்மீது என்ன கொண்டி? (Colloq)")
        val q = QuestionBuilder.fillTamilSentence(word, taPool, Random(4))
        assertNotNull(q)
        q!!
        assertTrue(q.sentence!!.contains(QuestionBuilder.BLANK))
        assertFalse(q.sentence!!.contains("கொண்டி"))
        assertEquals("உனக்கு அவன்மீது என்ன கொண்டி?", q.fullSentence)
        assertEquals(4, q.options.size)
        assertEquals("Grievance", q.clue)
    }

    @Test fun `tamil sentence without the word is skipped`() {
        assertNull(QuestionBuilder.fillTamilSentence(ta(1, "கொண்டி", "x", exampleTa = "வேறு. ஒன்றும் இல்லை"), taPool))
    }

    @Test fun `english spelling shows first and last letters`() {
        assertEquals("w _ _ _ r", QuestionBuilder.letterPattern("water", 1))
        assertEquals("w a _ _ r", QuestionBuilder.letterPattern("water", 2))
        val q = QuestionBuilder.fillEnglishSpelling(en(1, "Water", "நீர்"))
        assertEquals("water", q.correctAnswer)
        assertTrue(q.isTyped)
    }

    @Test fun `typed answers ignore case and spaces`() {
        assertTrue(QuestionBuilder.isFillBlankCorrect("  WATER ", "water"))
        assertFalse(QuestionBuilder.isFillBlankCorrect("wader", "water"))
    }

    @Test fun `short meaning keeps the first sense`() {
        assertEquals("A corpse, a carcass", MeaningText.short("A corpse, a carcass; dead body"))
        assertEquals("உயர்வு, மேம்பாடு, பதவிமதிப்பு", MeaningText.short("உயர்வு, மேம்பாடு, பதவிமதிப்பு"))
        assertTrue(MeaningText.short("x".repeat(80)).length <= 48)
    }

    @Test fun `blank out replaces the first occurrence`() {
        assertEquals("a ${QuestionBuilder.BLANK} b", QuestionBuilder.blankOutWord("a word b", "word"))
        assertEquals("unchanged", QuestionBuilder.blankOutWord("unchanged", "zzz"))
    }
}
