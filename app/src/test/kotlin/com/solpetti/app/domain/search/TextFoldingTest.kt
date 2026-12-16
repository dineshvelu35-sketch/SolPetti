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
}
