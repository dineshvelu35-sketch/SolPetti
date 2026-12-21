package com.solpetti.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import com.solpetti.app.data.local.db.entity.AchievementEntity
import com.solpetti.app.data.local.db.entity.AppStatsEntity
import com.solpetti.app.data.local.db.entity.CollectionEntity
import com.solpetti.app.data.local.db.entity.CollectionWordCrossRef
import com.solpetti.app.data.local.db.entity.FavoriteEntity
import com.solpetti.app.data.local.db.entity.QuizAttemptEntity
import com.solpetti.app.data.local.db.entity.SearchHistoryEntity
import com.solpetti.app.data.local.db.entity.WordOfDayEntity
import com.solpetti.app.data.local.db.entity.WordProgressEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorite ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite WHERE wordId = :wordId)")
    fun isFavorite(wordId: Long): Flow<Boolean>

    @Upsert
    suspend fun add(entity: FavoriteEntity)

    @Query("DELETE FROM favorite WHERE wordId = :wordId")
    suspend fun remove(wordId: Long)

    @Query("DELETE FROM favorite")
    suspend fun clear()

    @Query("SELECT COUNT(*) FROM favorite")
    suspend fun count(): Int

    @Query("SELECT * FROM favorite")
    suspend fun getAllOnce(): List<FavoriteEntity>
}

@Dao
interface CollectionDao {
    @Query("SELECT * FROM collection ORDER BY createdAt DESC")
    fun observeCollections(): Flow<List<CollectionEntity>>

    @Insert
    suspend fun createCollection(entity: CollectionEntity): Long

    @Query("DELETE FROM collection WHERE id = :collectionId")
    suspend fun deleteCollection(collectionId: Long)

    @Query("SELECT * FROM collection_word WHERE collectionId = :collectionId ORDER BY addedAt DESC")
    fun observeWordsInCollection(collectionId: Long): Flow<List<CollectionWordCrossRef>>

    @Query("SELECT * FROM collection_word ORDER BY addedAt DESC")
    fun observeAllCollectionWords(): Flow<List<CollectionWordCrossRef>>

    @Query("DELETE FROM collection_word WHERE collectionId = :collectionId")
    suspend fun deleteWordsOfCollection(collectionId: Long)

    @Query("SELECT DISTINCT collectionId FROM collection_word WHERE wordId = :wordId")
    suspend fun collectionIdsForWord(wordId: Long): List<Long>

    @Upsert
    suspend fun addWordToCollection(crossRef: CollectionWordCrossRef)

    @Query("DELETE FROM collection_word WHERE collectionId = :collectionId AND wordId = :wordId")
    suspend fun removeWordFromCollection(collectionId: Long, wordId: Long)

    @Query("SELECT COUNT(*) FROM collection_word WHERE collectionId = :collectionId")
    fun observeCollectionSize(collectionId: Long): Flow<Int>

    @Query("DELETE FROM collection")
    suspend fun clearAll()

    @Query("SELECT * FROM collection")
    suspend fun getAllOnce(): List<CollectionEntity>

    @Query("SELECT * FROM collection_word")
    suspend fun getAllCrossRefsOnce(): List<CollectionWordCrossRef>

    /** Inserts a collection with its original (backed-up) id, for restore - as opposed to
     * [createCollection], which always lets Room/SQLite assign a fresh id. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun restoreCollection(entity: CollectionEntity)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM search_history ORDER BY timestamp DESC LIMIT 100")
    fun observeRecent(): Flow<List<SearchHistoryEntity>>

    @Insert
    suspend fun insert(entity: SearchHistoryEntity)

    @Query("DELETE FROM search_history")
    suspend fun clear()

    @Query("DELETE FROM search_history WHERE id = :id")
    suspend fun delete(id: Long)

    @Query(
        "DELETE FROM search_history WHERE id NOT IN " +
            "(SELECT id FROM search_history ORDER BY timestamp DESC LIMIT 200)",
    )
    suspend fun trimToLimit()

    @Query("SELECT * FROM search_history")
    suspend fun getAllOnce(): List<SearchHistoryEntity>

    /** Inserts a history row with its original (backed-up) id, for restore. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun restoreItem(entity: SearchHistoryEntity)
}

@Dao
interface ProgressDao {
    @Query("SELECT * FROM word_progress WHERE wordId = :wordId")
    suspend fun get(wordId: Long): WordProgressEntity?

    @Query("SELECT * FROM word_progress WHERE dueAtEpochDay <= :todayEpochDay ORDER BY dueAtEpochDay ASC LIMIT :limit")
    suspend fun getDue(todayEpochDay: Long, limit: Int): List<WordProgressEntity>

    @Query("SELECT * FROM word_progress ORDER BY timesIncorrect DESC, lastReviewedAt DESC LIMIT :limit")
    fun observeHardestWords(limit: Int): Flow<List<WordProgressEntity>>

    @Query("SELECT COUNT(*) FROM word_progress WHERE isLearned = 1")
    fun observeLearnedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM word_progress")
    fun observeTotalPracticed(): Flow<Int>

    @Upsert
    suspend fun upsert(entity: WordProgressEntity)

    @Query("DELETE FROM word_progress")
    suspend fun clear()

    @Insert
    suspend fun insertAttempt(attempt: QuizAttemptEntity)

    /** Words whose most recent attempt was wrong (answering one right takes it off the list). */
    @Query(
        "SELECT * FROM quiz_attempt a WHERE correct = 0 AND timestamp = " +
            "(SELECT MAX(b.timestamp) FROM quiz_attempt b WHERE b.wordId = a.wordId) " +
            "ORDER BY timestamp DESC LIMIT :limit",
    )
    suspend fun recentIncorrect(limit: Int): List<QuizAttemptEntity>

    /** Every headword already used in practice, so new sessions never repeat one. */
    @Query("SELECT DISTINCT headword FROM quiz_attempt")
    suspend fun practisedHeadwords(): List<String>

    @Query("DELETE FROM quiz_attempt")
    suspend fun clearAttempts()

    @Query("SELECT * FROM word_progress")
    suspend fun getAllOnce(): List<WordProgressEntity>
}

@Dao
interface StatsDao {
    @Query("SELECT * FROM app_stats WHERE id = 0")
    fun observeStats(): Flow<AppStatsEntity?>

    @Query("SELECT * FROM app_stats WHERE id = 0")
    suspend fun getStats(): AppStatsEntity?

    @Upsert
    suspend fun upsert(entity: AppStatsEntity)

    @Query("DELETE FROM app_stats")
    suspend fun clear()
}

@Dao
interface AchievementDao {
    @Query("SELECT * FROM achievement")
    fun observeAll(): Flow<List<AchievementEntity>>

    @Upsert
    suspend fun upsert(entity: AchievementEntity)

    @Query("DELETE FROM achievement")
    suspend fun clear()

    @Query("SELECT * FROM achievement")
    suspend fun getAllOnce(): List<AchievementEntity>
}

@Dao
interface WordOfDayDao {
    @Query("SELECT * FROM word_of_day WHERE epochDay = :epochDay LIMIT 1")
    suspend fun get(epochDay: Long): WordOfDayEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: WordOfDayEntity)

    @Query("DELETE FROM word_of_day")
    suspend fun clear()
}
