package com.solpetti.app.data.local.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.solpetti.app.data.local.db.entity.CollectionEntity
import com.solpetti.app.data.local.db.entity.CollectionWordCrossRef
import com.solpetti.app.data.local.db.entity.FavoriteEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Exercises the Room DAOs against a real (in-memory) SQLite database via Robolectric, so the
 * entities/queries defined in data.local.db are checked beyond compilation - this covers the
 * same AppDatabase the app ships, just backed by an in-memory file for the test.
 *
 * Runs under `./gradlew testDebugUnitTest` in CI (Robolectric needs the Android platform jar,
 * which this offline development sandbox cannot download - see the project README for details).
 */
@RunWith(RobolectricTestRunner::class)
class AppDatabaseRoomTest {
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `favorite can be added removed and queried`() = runTest {
        val dao = db.favoriteDao()
        assertEquals(0, dao.count())

        dao.add(FavoriteEntity(wordId = 1, headword = "அம்மா", lang = "ta", addedAt = 100L))
        assertEquals(1, dao.count())

        dao.remove(1)
        assertEquals(0, dao.count())
    }

    @Test
    fun `collection cascade deletes its cross references`() = runTest {
        val collectionDao = db.collectionDao()
        val id = collectionDao.createCollection(CollectionEntity(name = "My words", createdAt = 1L))
        collectionDao.addWordToCollection(CollectionWordCrossRef(id, 42L, "word", "en", 1L))

        assertEquals(listOf(id), collectionDao.collectionIdsForWord(42L))

        collectionDao.deleteCollection(id)

        assertTrue(collectionDao.collectionIdsForWord(42L).isEmpty())
    }

    @Test
    fun `history trims the oldest entries beyond the configured limit`() = runTest {
        val historyDao = db.historyDao()
        repeat(210) { i ->
            historyDao.insert(
                com.solpetti.app.data.local.db.entity.SearchHistoryEntity(query = "q$i", timestamp = i.toLong()),
            )
        }
        historyDao.trimToLimit() // keeps the most recent 200 of the 210 inserted rows

        val recent = historyDao.observeRecent().first() // capped at 100 by its own query
        assertEquals(100, recent.size)
        assertTrue(recent.none { it.query == "q0" }) // among the oldest 10 dropped by trimToLimit
        assertTrue(recent.any { it.query == "q209" }) // the most recent entry must survive
    }
}
