package com.solpetti.app.domain.search

import com.solpetti.app.data.local.dictionary.WordEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpellSuggesterTest {
    private fun entry(headword: String) = WordEntry(
        id = headword.hashCode().toLong(), headword = headword, lang = "en",
        transliteration = null, pos = null, meaningEn = "meaning", meaningTa = null,
        exampleEn = null, exampleTa = null, source = "test",
    )

    @Test fun `edit distance of identical strings is zero`() {
        assertEquals(0, SpellSuggester.editDistance("hello", "hello"))
    }

    @Test fun `edit distance of one substitution is one`() {
        assertEquals(1, SpellSuggester.editDistance("cat", "cot"))
    }

    @Test fun `edit distance handles insertions`() {
        assertEquals(1, SpellSuggester.editDistance("cat", "cats"))
    }

    @Test fun `suggest finds close misspelling`() {
        val candidates = listOf(entry("hello"), entry("world"), entry("banana"))
        val result = SpellSuggester.suggest("helo", candidates, keyOf = { it.headword })
        assertTrue(result.isNotEmpty())
        assertEquals("hello", result.first().headword)
    }

    @Test fun `suggest excludes unrelated words`() {
        val candidates = listOf(entry("hello"), entry("zebra"))
        val result = SpellSuggester.suggest("helo", candidates, keyOf = { it.headword })
        assertTrue(result.none { it.headword == "zebra" })
    }

    @Test fun `suggest on empty query returns empty`() {
        val candidates = listOf(entry("hello"))
        assertTrue(SpellSuggester.suggest("", candidates, keyOf = { it.headword }).isEmpty())
    }
}
