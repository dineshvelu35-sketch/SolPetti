package com.solpetti.app.domain.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextFoldingTest {
    @Test fun `strips combining diacritics and lowercases`() {
        assertEquals("vanakkam", TextFolding.fold("Vaṇakkam"))
    }

    @Test fun `plain ascii is unchanged except case`() {
        assertEquals("hello", TextFolding.fold("Hello"))
    }

    @Test fun `tanglish variants include original and zh to l`() {
        val variants = TanglishMapper.variants("pazham")
        assertTrue(variants.contains("pazham"))
        assertTrue(variants.contains("palam"))
    }

    @Test fun `tanglish variants of blank query is empty`() {
        assertTrue(TanglishMapper.variants("").isEmpty())
    }

    @Test
    fun tanglishVariantsCombineSubstitutions() {
        assertTrue(TanglishMapper.variants("thanneer").contains("tannir"))
    }

    // Same cases as pipeline/tests/test_tanglish.py; the two sound keys must agree.
    @Test
    fun soundKeyMatchesDictionaryRomanisation() {
        val cases = listOf(
            "madikanini" to "maṭikkaṇiṉi", "nadigar" to "naṭikar", "thanneer" to "taṇṇīr",
            "saappadu" to "cāppāṭu", "vanakkam" to "vaṇakkam", "pazham" to "paḻam",
            "chennai" to "ceṉṉai", "nandri" to "naṉṟi", "kaatru" to "kāṟṟu", "kanini" to "kaṇiṉi",
        )
        for ((typed, roman) in cases) {
            assertTrue("$typed vs $roman", TanglishMapper.soundKey(roman) in TanglishMapper.soundKeys(typed))
        }
        assertEquals("matikanini", TanglishMapper.soundKey("madikanini"))
        // "oo" can mean ஓ: sooru should still find சோறு (cōṟu).
        assertTrue(TanglishMapper.soundKey("cōṟu") in TanglishMapper.soundKeys("sooru"))
    }
}
