package com.solpetti.app.domain.search

enum class DetectedScript { TAMIL, LATIN, MIXED, EMPTY }

/** Detects which script a raw search query is written in, purely from Unicode code points -
 * no network, no ML model, fully deterministic and instant. */
object LanguageDetector {
    private val TAMIL_RANGE = '஀'..'௿'

    fun detect(query: String): DetectedScript {
        if (query.isBlank()) return DetectedScript.EMPTY
        var hasTamil = false
        var hasLatin = false
        for (ch in query) {
            when {
                ch in TAMIL_RANGE -> hasTamil = true
                ch.isLetter() -> hasLatin = true
            }
        }
        return when {
            hasTamil && hasLatin -> DetectedScript.MIXED
            hasTamil -> DetectedScript.TAMIL
            hasLatin -> DetectedScript.LATIN
            else -> DetectedScript.EMPTY
        }
    }
}
