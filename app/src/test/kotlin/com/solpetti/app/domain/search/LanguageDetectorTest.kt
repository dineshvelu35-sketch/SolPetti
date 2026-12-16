package com.solpetti.app.domain.search

import org.junit.Assert.assertEquals
import org.junit.Test

class LanguageDetectorTest {
    @Test fun `detects pure tamil script`() {
        assertEquals(DetectedScript.TAMIL, LanguageDetector.detect("அம்மா"))
    }

    @Test fun `detects pure latin script`() {
        assertEquals(DetectedScript.LATIN, LanguageDetector.detect("amma"))
    }

    @Test fun `detects mixed script`() {
        assertEquals(DetectedScript.MIXED, LanguageDetector.detect("அம்மா amma"))
    }

    @Test fun `blank query is empty`() {
        assertEquals(DetectedScript.EMPTY, LanguageDetector.detect("   "))
    }

    @Test fun `digits alone are empty not latin`() {
        assertEquals(DetectedScript.EMPTY, LanguageDetector.detect("12345"))
    }
}
