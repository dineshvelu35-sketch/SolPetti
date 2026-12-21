package com.solpetti.app.data.repository

import android.content.Context
import com.solpetti.app.data.local.db.AppDatabase
import com.solpetti.app.data.local.db.entity.AchievementEntity
import com.solpetti.app.data.local.db.entity.AppStatsEntity
import com.solpetti.app.data.local.db.entity.CollectionEntity
import com.solpetti.app.data.local.db.entity.CollectionWordCrossRef
import com.solpetti.app.data.local.db.entity.FavoriteEntity
import com.solpetti.app.data.local.db.entity.QuizAttemptEntity
import com.solpetti.app.data.local.db.entity.SearchHistoryEntity
import com.solpetti.app.data.local.dictionary.WordEntry
import com.solpetti.app.domain.achievements.AchievementStats
import com.solpetti.app.domain.achievements.Achievements
import com.solpetti.app.domain.srs.SpacedRepetitionScheduler
import com.solpetti.app.domain.srs.SrsState
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class UserDataRepository(context: Context) {
    private val db = AppDatabase.getInstance(context.applicationContext)
    private val favoriteDao = db.favoriteDao()
    private val collectionDao = db.collectionDao()
    private val historyDao = db.historyDao()
    private val progressDao = db.progressDao()
    private val statsDao = db.statsDao()
    private val achievementDao = db.achievementDao()

    // ---- Favourites ----
    fun observeFavorites(): Flow<List<FavoriteEntity>> = favoriteDao.observeAll()
    fun isFavorite(wordId: Long): Flow<Boolean> = favoriteDao.isFavorite(wordId)

    suspend fun toggleFavorite(word: WordEntry, currentlyFavorite: Boolean) {
        withContext(Dispatchers.IO) {
            if (currentlyFavorite) {
                favoriteDao.remove(word.id)
            } else {
                favoriteDao.add(FavoriteEntity(word.id, word.headword, word.lang, System.currentTimeMillis()))
            }
            refreshAchievements()
        }
    }

    // ---- Collections ----
    fun observeCollections(): Flow<List<CollectionEntity>> = collectionDao.observeCollections()
    fun observeWordsInCollection(collectionId: Long): Flow<List<CollectionWordCrossRef>> =
        collectionDao.observeWordsInCollection(collectionId)

    suspend fun createCollection(name: String): Long = withContext(Dispatchers.IO) {
        collectionDao.createCollection(CollectionEntity(name = name, createdAt = System.currentTimeMillis()))
    }

    suspend fun deleteCollection(id: Long) = withContext(Dispatchers.IO) {
        collectionDao.deleteWordsOfCollection(id)
        collectionDao.deleteCollection(id)
    }

    fun observeAllCollectionWords(): Flow<List<CollectionWordCrossRef>> = collectionDao.observeAllCollectionWords()

    suspend fun addToCollection(collectionId: Long, word: WordEntry) = withContext(Dispatchers.IO) {
        collectionDao.addWordToCollection(
            CollectionWordCrossRef(collectionId, word.id, word.headword, word.lang, System.currentTimeMillis()),
        )
    }

    suspend fun removeFromCollection(collectionId: Long, wordId: Long) =
        withContext(Dispatchers.IO) { collectionDao.removeWordFromCollection(collectionId, wordId) }

    suspend fun collectionIdsFor(wordId: Long): List<Long> =
        withContext(Dispatchers.IO) { collectionDao.collectionIdsForWord(wordId) }

    // ---- History ----
    fun observeHistory(): Flow<List<SearchHistoryEntity>> = historyDao.observeRecent()

    suspend fun recordSearch(query: String, result: WordEntry?) = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext
        historyDao.insert(SearchHistoryEntity(query = query, timestamp = System.currentTimeMillis(), resultWordId = result?.id, resultHeadword = result?.headword))
        historyDao.trimToLimit()
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) { historyDao.clear() }
    suspend fun deleteHistoryItem(id: Long) = withContext(Dispatchers.IO) { historyDao.delete(id) }

    // ---- Practice / spaced repetition ----
    suspend fun recordAnswer(word: WordEntry, mode: String, correct: Boolean) = withContext(Dispatchers.IO) {
        val today = LocalDate.now(ZoneId.systemDefault()).toEpochDay()
        val now = System.currentTimeMillis()
        val existingEntity = progressDao.get(word.id)
        val existingState = existingEntity?.toSrsState()
            ?: SpacedRepetitionScheduler.initial(word.id, word.headword, word.lang)
        val updatedState = SpacedRepetitionScheduler.review(existingState, correct, today, now)
        progressDao.upsert(updatedState.toEntity())
        progressDao.insertAttempt(
            QuizAttemptEntity(wordId = word.id, headword = word.headword, mode = mode, correct = correct, timestamp = now),
        )
        updateStatsAfterAnswer(correct, today)
        refreshAchievements()
    }

    private fun com.solpetti.app.data.local.db.entity.WordProgressEntity.toSrsState() = SrsState(
        wordId = wordId, headword = headword, lang = lang, easeFactor = easeFactor,
        intervalDays = intervalDays, repetitions = repetitions, dueAtEpochDay = dueAtEpochDay,
        lastReviewedAt = lastReviewedAt, timesCorrect = timesCorrect, timesIncorrect = timesIncorrect,
        isLearned = isLearned,
    )

    private fun SrsState.toEntity() = com.solpetti.app.data.local.db.entity.WordProgressEntity(
        wordId = wordId, headword = headword, lang = lang, easeFactor = easeFactor,
        intervalDays = intervalDays, repetitions = repetitions, dueAtEpochDay = dueAtEpochDay,
        lastReviewedAt = lastReviewedAt, timesCorrect = timesCorrect, timesIncorrect = timesIncorrect,
        isLearned = isLearned,
    )

    suspend fun getDueWords(limit: Int = 20): List<Long> = withContext(Dispatchers.IO) {
        val today = LocalDate.now(ZoneId.systemDefault()).toEpochDay()
        progressDao.getDue(today, limit).map { it.wordId }
    }

    suspend fun practisedHeadwords(): Set<String> = withContext(Dispatchers.IO) {
        progressDao.practisedHeadwords().toHashSet()
    }

    suspend fun recentIncorrectWordIds(limit: Int = 30): List<Long> = withContext(Dispatchers.IO) {
        progressDao.recentIncorrect(limit).map { it.wordId }.distinct()
    }

    fun observeHardestWords(limit: Int = 30) = progressDao.observeHardestWords(limit)
    fun observeLearnedCount(): Flow<Int> = progressDao.observeLearnedCount()
    fun observeTotalPracticed(): Flow<Int> = progressDao.observeTotalPracticed()

    // ---- Stats / streak ----
    fun observeStats(): Flow<AppStatsEntity?> = statsDao.observeStats()

    private suspend fun updateStatsAfterAnswer(correct: Boolean, todayEpochDay: Long) {
        val current = statsDao.getStats() ?: AppStatsEntity()
        val isNewDay = current.lastPracticeEpochDay != todayEpochDay
        val newStreak = when {
            !isNewDay -> current.currentStreak.coerceAtLeast(1)
            current.lastPracticeEpochDay == todayEpochDay - 1 -> current.currentStreak + 1
            else -> 1
        }
        statsDao.upsert(
            current.copy(
                currentStreak = newStreak,
                bestStreak = maxOf(current.bestStreak, newStreak),
                lastPracticeEpochDay = todayEpochDay,
                totalWordsPracticed = current.totalWordsPracticed + 1,
                totalCorrectAnswers = current.totalCorrectAnswers + if (correct) 1 else 0,
            ),
        )
    }

    suspend fun recordQuizSessionCompleted() = withContext(Dispatchers.IO) {
        val current = statsDao.getStats() ?: AppStatsEntity()
        statsDao.upsert(current.copy(totalQuizzesTaken = current.totalQuizzesTaken + 1))
        refreshAchievements()
    }

    // ---- Achievements ----
    fun observeAchievements(): Flow<List<AchievementEntity>> = achievementDao.observeAll()

    private suspend fun refreshAchievements() {
        val favoriteCount = favoriteDao.count()
        val stats = statsDao.getStats() ?: AppStatsEntity()
        val learnedCount = progressDao.observeLearnedCount().first()
        val practicedCount = progressDao.observeTotalPracticed().first()
        val snapshot = AchievementStats(
            favoriteCount = favoriteCount,
            currentStreak = stats.currentStreak,
            totalCorrectAnswers = stats.totalCorrectAnswers,
            uniqueWordsPracticed = practicedCount,
            wordsLearned = learnedCount,
            quizzesTaken = stats.totalQuizzesTaken,
        )
        val unlockedIds = Achievements.evaluateUnlocked(snapshot)
        val now = System.currentTimeMillis()
        for (id in unlockedIds) {
            achievementDao.upsert(AchievementEntity(id = id, unlockedAt = now, progress = 100))
        }
    }

    // ---- Reset ----
    suspend fun resetAllUserData() = withContext(Dispatchers.IO) {
        favoriteDao.clear()
        collectionDao.clearAll()
        historyDao.clear()
        progressDao.clear()
        progressDao.clearAttempts()
        statsDao.clear()
        achievementDao.clear()
    }
}
