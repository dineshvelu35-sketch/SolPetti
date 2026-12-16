package com.solpetti.app.domain.search

import java.text.Normalizer

/** Shared ASCII-folding used both when the dictionary was built and at query time, so a typed
 * query and a stored `search_key` end up in the same normalised space. */
object TextFolding {
    fun fold(input: String): String {
        val decomposed = Normalizer.normalize(input, Normalizer.Form.NFD)
        val sb = StringBuilder(decomposed.length)
        for (ch in decomposed) {
            if (Character.getType(ch) != Character.NON_SPACING_MARK.toInt()) sb.append(ch)
        }
        return sb.toString().lowercase()
    }
}

/**
 * Generates casual-Tanglish spelling variants of a folded query so that common English-keyboard
 * renderings of Tamil sounds (zh/z for ழ, th for dental/retroflex t, dh for voiced d, etc.) have
 * a chance of matching the lexicon's own (diacritic-derived) transliteration even when the two
 * spellings disagree. This is a best-effort heuristic, not a full phonetic model: it simply
 * expands one query into several plausible alternate spellings and all are tried.
 */
object TanglishMapper {
    private val substitutions = listOf(
        "zh" to "l", "z" to "l",
        "dh" to "d", "th" to "t",
        "aa" to "a", "ee" to "i", "oo" to "u",
        "ph" to "f",
        "ksh" to "chs",
        "ng" to "ng",
    )
    private const val MAX_VARIANTS = 12

    fun variants(foldedQuery: String): List<String> {
        if (foldedQuery.isBlank()) return emptyList()
        // Apply substitutions cumulatively so combined spellings resolve, e.g.
        // "thanneer" -> "tanneer" -> "tannir" (th->t and ee->i together). Capped for speed.
        val results = linkedSetOf(foldedQuery)
        for ((from, to) in substitutions) {
            for (v in results.toList()) {
                if (results.size >= MAX_VARIANTS) break
                if (v.contains(from)) results.add(v.replace(from, to))
            }
        }
        return results.toList()
    }
}
