package com.solpetti.app.domain.search

import com.solpetti.app.data.local.dictionary.WordEntry

/** Classic Levenshtein edit distance, used to rank a candidate pool when a search produced
 * no direct hits, so the user gets a short, genuinely-close "did you mean" list rather than
 * either nothing or an arbitrary unrelated set of words. */
object SpellSuggester {

    fun editDistance(a: String, b: String): Int {
        if (a == b) return 0
        val la = a.length
        val lb = b.length
        if (la == 0) return lb
        if (lb == 0) return la
        var prev = IntArray(lb + 1) { it }
        var curr = IntArray(lb + 1)
        for (i in 1..la) {
            curr[0] = i
            for (j in 1..lb) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = minOf(
                    prev[j] + 1,
                    curr[j - 1] + 1,
                    prev[j - 1] + cost,
                )
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[lb]
    }

    /** Returns [candidates] re-ranked by closeness to [query], keeping only reasonably close
     * matches (distance <= max(2, query.length / 3)) so unrelated words never show up. */
    fun suggest(query: String, candidates: List<WordEntry>, keyOf: (WordEntry) -> String, limit: Int = 6): List<WordEntry> {
        if (query.isBlank() || candidates.isEmpty()) return emptyList()
        val maxDistance = maxOf(2, query.length / 3)
        return candidates
            .map { it to editDistance(query, keyOf(it)) }
            .filter { it.second <= maxDistance }
            .sortedBy { it.second }
            .distinctBy { it.first.headword }
            .take(limit)
            .map { it.first }
    }
}
