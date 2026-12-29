package com.solpetti.app.data.repository

import android.content.Context
import com.solpetti.app.data.local.db.AppDatabase
import com.solpetti.app.data.local.db.entity.WordOfDayEntity
import com.solpetti.app.data.local.dictionary.DictionaryDao
import com.solpetti.app.data.local.dictionary.DictionaryMeta
import com.solpetti.app.data.local.dictionary.WordEntry
import com.solpetti.app.domain.search.SearchEngine
import com.solpetti.app.domain.search.SearchResult
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DictionaryRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dao = DictionaryDao(appContext)
    private val searchEngine = SearchEngine(dao)
    private val wordOfDayDao get() = AppDatabase.getInstance(appContext).wordOfDayDao()

    suspend fun search(query: String): SearchResult = searchEngine.search(query)

    suspend fun getWord(id: Long): WordEntry? = dao.getById(id)

    suspend fun getSenses(headword: String, lang: String): List<WordEntry> =
        dao.getSensesForHeadword(headword, lang)

    suspend fun getMeta(): DictionaryMeta = dao.getMeta()

    suspend fun getByIds(ids: List<Long>): List<WordEntry> = dao.getByIds(ids)

    /**
     * Up to [count] words from [pool] whose headword is not in [exclude] and not repeated
     * within the result. Samples a few random batches so already-practised words are skipped.
     */
    suspend fun freshPoolWords(pool: com.solpetti.app.data.local.dictionary.QuizPool, count: Int, exclude: Set<String>): List<WordEntry> {
        val picked = LinkedHashMap<String, WordEntry>()
        // Everyday words with simple meanings first; the big scholarly pool only tops it up.
        pool.simpler?.let { simple ->
            repeat(3) {
                if (picked.size >= count) return@repeat
                for (w in dao.randomFromPool(simple, count * 3)) {
                    if (picked.size >= count) break
                    if (w.headword !in exclude && w.headword !in picked) picked[w.headword] = w
                }
            }
        }
        repeat(4) {
            if (picked.size >= count) return@repeat
            for (w in dao.randomFromPool(pool, count * 3)) {
                if (picked.size >= count) break
                if (w.headword !in exclude && w.headword !in picked) picked[w.headword] = w
            }
        }
        return picked.values.toList()
    }

    /** Distractor words, also preferring everyday words so wrong options read simply too. */
    suspend fun poolWords(pool: com.solpetti.app.data.local.dictionary.QuizPool, count: Int): List<WordEntry> {
        val simple = pool.simpler?.let { dao.randomFromPool(it, count) }.orEmpty()
        return if (simple.size >= count / 2) simple else simple + dao.randomFromPool(pool, count)
    }

    suspend fun getRandomWords(count: Int, excludeIds: Set<Long> = emptySet()): List<WordEntry> =
        dao.getRandomWords(count, excludeIds)

    /** Stable "word of the day" for the current calendar day: computed once and cached so it
     * doesn't change every time Home is reopened, and survives app restarts. */
    suspend fun getWordOfTheDay(): WordEntry? = withContext(Dispatchers.IO) {
        val today = LocalDate.now(ZoneId.systemDefault()).toEpochDay()
        val existing = wordOfDayDao.get(today)
        if (existing != null) {
            dao.getById(existing.wordId)?.let { return@withContext it }
        }
        // Word of the Day comes from everyday words with simple meanings when we have them.
        val candidate = dao.getRandomWord(simpleOnly = true) ?: dao.getRandomWord() ?: return@withContext null
        wordOfDayDao.insert(WordOfDayEntity(epochDay = today, wordId = candidate.id))
        candidate
    }
}
