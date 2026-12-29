package com.solpetti.app.data.local.dictionary

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Read-only query layer over the bundled dictionary SQLite file. Every function is a
 * suspend function dispatched on [Dispatchers.IO] so callers (ViewModels) never block the
 * main thread, and every query defensively returns an empty result instead of throwing if
 * the underlying cursor/database is in an unexpected state.
 */
class DictionaryDao(private val context: Context) {

    private suspend fun db(): SQLiteDatabase = DictionaryDatabaseProvider.getDatabase(context)

    private fun Cursor.toWordEntry(): WordEntry = WordEntry(
        id = getLong(getColumnIndexOrThrow("id")),
        headword = getString(getColumnIndexOrThrow("headword")),
        lang = getString(getColumnIndexOrThrow("lang")),
        transliteration = getStringOrNull("transliteration"),
        pos = getStringOrNull("pos"),
        meaningEn = getStringOrNull("meaning_en"),
        meaningTa = getStringOrNull("meaning_ta"),
        exampleEn = getStringOrNull("example_en"),
        exampleTa = getStringOrNull("example_ta"),
        source = getString(getColumnIndexOrThrow("source")),
        rank = getInt(getColumnIndexOrThrow("rank")),
    )

    private fun Cursor.getStringOrNull(col: String): String? {
        val idx = getColumnIndex(col)
        return if (idx < 0 || isNull(idx)) null else getString(idx)
    }

    private val wordColumns =
        "id, headword, lang, transliteration, pos, meaning_en, meaning_ta, example_en, example_ta, source, rank"
    private val wordColumnsPrefixed = wordColumns.split(", ").joinToString(", ") { "w.$it" }

    suspend fun getMeta(): DictionaryMeta = withContext(Dispatchers.IO) {
        runCatching {
            val database = db()
            fun read(key: String): Int {
                database.rawQuery("SELECT value FROM meta WHERE key = ?", arrayOf(key)).use { c ->
                    return if (c.moveToFirst()) c.getString(0).toIntOrNull() ?: 0 else 0
                }
            }
            DictionaryMeta(
                wordCount = read("word_count"),
                uniqueTamilHeadwords = read("unique_tamil_headwords"),
                uniqueEnglishHeadwords = read("unique_english_headwords"),
            )
        }.getOrDefault(DictionaryMeta(0, 0, 0))
    }

    suspend fun getById(id: Long): WordEntry? = withContext(Dispatchers.IO) {
        runCatching {
            db().rawQuery("SELECT $wordColumns FROM word WHERE id = ? LIMIT 1", arrayOf(id.toString()))
                .use { c -> if (c.moveToFirst()) c.toWordEntry() else null }
        }.getOrNull()
    }

    /** All senses sharing the same headword+language as [entry] (other meanings of the same word). */
    suspend fun getSensesForHeadword(headword: String, lang: String): List<WordEntry> =
        withContext(Dispatchers.IO) {
            runCatching {
                db().rawQuery(
                    "SELECT $wordColumns FROM word WHERE headword = ? AND lang = ? ORDER BY rank, id",
                    arrayOf(headword, lang),
                ).use { c -> c.mapAll { it.toWordEntry() } }
            }.getOrDefault(emptyList())
        }

    /** Exact headword match in either language (case-insensitive via the headword index). */
    suspend fun findExact(term: String): List<WordEntry> = withContext(Dispatchers.IO) {
        runCatching {
            db().rawQuery(
                "SELECT $wordColumns FROM word WHERE headword = ? COLLATE NOCASE ORDER BY rank, lang LIMIT 60",
                arrayOf(term),
            ).use { c -> c.mapAll { it.toWordEntry() } }
        }.getOrDefault(emptyList())
    }

    /** Prefix match against the folded search_key (handles transliteration / Tanglish prefixes). */
    suspend fun findByPrefix(prefix: String, limit: Int = 40): List<WordEntry> = withContext(Dispatchers.IO) {
        if (prefix.isBlank()) return@withContext emptyList()
        runCatching {
            // Range scan (>= p AND < p+U+FFFF) uses idx_word_search_key; LIKE 'p%' cannot (it
            // forced a full 395k-row scan per keystroke). Candidate pool is capped before sorting.
            val p = prefix.lowercase()
            db().rawQuery(
                """
                SELECT * FROM (
                    SELECT $wordColumns FROM word WHERE search_key >= ? AND search_key < ? LIMIT 2000
                ) ORDER BY rank, length(headword) LIMIT ?
                """.trimIndent(),
                arrayOf(p, p + "\uFFFF", limit.toString()),
            ).use { c -> c.mapAll { it.toWordEntry() } }
        }.getOrDefault(emptyList())
    }

    /**
     * Tanglish match: Tamil words whose sound key starts with [key], so "madikanini" finds
     * மடிக்கணினி (maṭikkaṇiṉi) and "nadigar" finds நடிகர். Everyday (low rank) words first.
     */
    suspend fun findBySoundKey(key: String, limit: Int = 40): List<WordEntry> = withContext(Dispatchers.IO) {
        if (key.length < 2) return@withContext emptyList()
        runCatching {
            db().rawQuery(
                """
                SELECT * FROM (
                    SELECT $wordColumns FROM word WHERE sound_key >= ? AND sound_key < ? LIMIT 2000
                ) ORDER BY rank, length(headword) LIMIT ?
                """.trimIndent(),
                arrayOf(key, key + "\uFFFF", limit.toString()),
            ).use { c -> c.mapAll { it.toWordEntry() } }
        }.getOrDefault(emptyList())
    }

    /** Full-text match across headword / transliteration / both meanings. */
    suspend fun searchFts(query: String, limit: Int = 60): List<WordEntry> = withContext(Dispatchers.IO) {
        val ftsQuery = sanitizeFtsQuery(query)
        if (ftsQuery.isBlank()) return@withContext emptyList()
        runCatching {
            db().rawQuery(
                """
                SELECT $wordColumnsPrefixed FROM word w
                JOIN word_fts f ON w.id = f.docid
                WHERE word_fts MATCH ?
                ORDER BY w.rank
                LIMIT ?
                """.trimIndent(),
                arrayOf(ftsQuery, limit.toString()),
            ).use { c -> c.mapAll { it.toWordEntry() } }
        }.getOrDefault(emptyList())
    }

    /** A handful of candidate headwords close in length, used as the pool for spelling suggestions. */
    suspend fun candidatesForSuggestion(term: String, lang: String, limit: Int = 400): List<WordEntry> =
        withContext(Dispatchers.IO) {
            if (term.length < 2) return@withContext emptyList()
            val first = term.take(1).lowercase()
            runCatching {
                db().rawQuery(
                    """
                    SELECT $wordColumns FROM word
                    WHERE lang = ? AND (search_key LIKE ? OR headword LIKE ?)
                    LIMIT ?
                    """.trimIndent(),
                    arrayOf(lang, "$first%", "$first%", limit.toString()),
                ).use { c -> c.mapAll { it.toWordEntry() } }
            }.getOrDefault(emptyList())
        }

    suspend fun getRandomWord(lang: String? = null, requireMeaning: Boolean = true, simpleOnly: Boolean = false): WordEntry? =
        withContext(Dispatchers.IO) {
            runCatching {
                val where = buildString {
                    append("1=1")
                    if (lang != null) append(" AND lang = '${if (lang == "ta") "ta" else "en"}'")
                    if (requireMeaning) append(" AND (meaning_en IS NOT NULL OR meaning_ta IS NOT NULL)")
                    if (simpleOnly) append(" AND rank <= 2 AND lang = 'ta' AND meaning_en IS NOT NULL")
                }
                db().rawQuery(
                    "SELECT $wordColumns FROM word WHERE $where ORDER BY RANDOM() LIMIT 1",
                    emptyArray(),
                ).use { c -> if (c.moveToFirst()) c.toWordEntry() else null }
            }.getOrNull()
        }

    suspend fun getRandomWords(count: Int, excludeIds: Set<Long> = emptySet()): List<WordEntry> =
        withContext(Dispatchers.IO) {
            runCatching {
                val exclusion = if (excludeIds.isEmpty()) "" else
                    "AND id NOT IN (${excludeIds.joinToString(",")})"
                db().rawQuery(
                    """
                    SELECT $wordColumns FROM word
                    WHERE (meaning_en IS NOT NULL OR meaning_ta IS NOT NULL) $exclusion
                    ORDER BY RANDOM() LIMIT ?
                    """.trimIndent(),
                    arrayOf(count.toString()),
                ).use { c -> c.mapAll { it.toWordEntry() } }
            }.getOrDefault(emptyList())
        }

    /**
     * Random words for one practice pool. The filters keep only entries that make a fair,
     * readable question in that direction: e.g. Tamil-to-English needs a Tamil headword with a
     * short English meaning (Tamil-only glosses are excluded, which used to mix languages).
     */
    suspend fun randomFromPool(pool: QuizPool, count: Int): List<WordEntry> =
        withContext(Dispatchers.IO) {
            runCatching {
                db().rawQuery(
                    "SELECT $wordColumns FROM word WHERE ${pool.where} ORDER BY RANDOM() LIMIT ?",
                    arrayOf(count.toString()),
                ).use { c -> c.mapAll { it.toWordEntry() } }
            }.getOrDefault(emptyList())
        }

    suspend fun getByIds(ids: List<Long>): List<WordEntry> = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext emptyList()
        runCatching {
            db().rawQuery(
                "SELECT $wordColumns FROM word WHERE id IN (${ids.joinToString(",")})",
                emptyArray(),
            ).use { c -> c.mapAll { it.toWordEntry() } }
        }.getOrDefault(emptyList())
    }

    private fun <T> Cursor.mapAll(transform: (Cursor) -> T): List<T> {
        val out = ArrayList<T>(count.coerceAtLeast(0))
        while (moveToNext()) out.add(transform(this))
        return out
    }

    /** FTS4/5 MATCH syntax treats punctuation specially; keep only word characters and quote each token. */
    private fun sanitizeFtsQuery(raw: String): String {
        val tokens = raw.split(Regex("\\s+"))
            .map { it.filter { ch -> ch.isLetterOrDigit() } }
            .filter { it.isNotBlank() }
        if (tokens.isEmpty()) return ""
        return tokens.joinToString(" ") { "\"$it\"*" }
    }
}
