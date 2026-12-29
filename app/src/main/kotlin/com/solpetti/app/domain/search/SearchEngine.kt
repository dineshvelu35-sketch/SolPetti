package com.solpetti.app.domain.search

import com.solpetti.app.data.local.dictionary.DictionaryDao
import com.solpetti.app.data.local.dictionary.WordEntry

data class SearchResult(
    val query: String,
    val detectedScript: DetectedScript,
    val results: List<WordEntry>,
    val suggestions: List<WordEntry> = emptyList(),
)

/**
 * Combines exact / prefix / full-text / Tanglish-transliteration lookups into one ranked
 * result list, and falls back to edit-distance spelling suggestions when nothing matches.
 * This is the single entry point the UI layer calls for instant search.
 */
class SearchEngine(private val dao: DictionaryDao) {

    suspend fun search(rawQuery: String, limit: Int = 50): SearchResult {
        val query = rawQuery.trim()
        val script = LanguageDetector.detect(query)
        if (script == DetectedScript.EMPTY) return SearchResult(query, script, emptyList())

        val merged = LinkedHashMap<Long, WordEntry>()
        fun addAll(entries: List<WordEntry>) {
            for (e in entries) merged.putIfAbsent(e.id, e)
        }

        when (script) {
            DetectedScript.TAMIL -> {
                addAll(dao.findExact(query))
                addAll(dao.searchFts(query, limit))
            }
            DetectedScript.LATIN, DetectedScript.MIXED -> {
                addAll(dao.findExact(query))
                addAll(dao.searchFts(query, limit))
                val folded = TextFolding.fold(query)
                // Tanglish ("madikanini", "nadigar") first, then plain prefix variants.
                for (key in TanglishMapper.soundKeys(query)) {
                    addAll(dao.findBySoundKey(key, limit))
                }
                for (variant in TanglishMapper.variants(folded)) {
                    addAll(dao.findByPrefix(variant, limit))
                }
            }
            DetectedScript.EMPTY -> {}
        }

        val soundKeys = if (script == DetectedScript.TAMIL) emptySet() else TanglishMapper.soundKeys(query)
        val ranked = merged.values.sortedWith(
            compareByDescending<WordEntry> { it.headword.equals(query, ignoreCase = true) }
                // A Tamil word that sounds exactly like the typed Tanglish is as good as exact.
                .thenByDescending { it.lang == "ta" && it.transliteration != null && TanglishMapper.soundKey(it.transliteration) in soundKeys }
                // Everyday words with simple meanings before old scholarly entries.
                .thenBy { it.rank }
                .thenBy { it.headword.length }
                .thenBy { it.headword },
        ).take(limit)

        if (ranked.isNotEmpty()) {
            return SearchResult(query, script, ranked)
        }

        // Nothing matched directly: offer spelling-assistance suggestions.
        val suggestLang = if (script == DetectedScript.TAMIL) "ta" else "en"
        val folded = TextFolding.fold(query)
        val pool = dao.candidatesForSuggestion(query, suggestLang)
        val suggestions = SpellSuggester.suggest(
            query = if (suggestLang == "en") folded else query,
            candidates = pool,
            keyOf = { entry -> if (suggestLang == "en") TextFolding.fold(entry.headword) else entry.headword },
        )
        return SearchResult(query, script, emptyList(), suggestions)
    }
}
