package com.solpetti.app.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

// Entities that round-trip through BackupManager's JSON payload (see data.backup) are also
// annotated @Serializable; this is independent of Room's own annotations and both coexist
// safely on the same data class.

@Serializable
@Entity(tableName = "favorite")
data class FavoriteEntity(
    @PrimaryKey val wordId: Long,
    val headword: String,
    val lang: String,
    val addedAt: Long,
)

@Serializable
@Entity(tableName = "collection")
data class CollectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long,
    val colorTag: Int = 0,
)

@Serializable
@Entity(
    tableName = "collection_word",
    primaryKeys = ["collectionId", "wordId"],
    foreignKeys = [
        ForeignKey(
            entity = CollectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["collectionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("collectionId"), Index("wordId")],
)
data class CollectionWordCrossRef(
    val collectionId: Long,
    val wordId: Long,
    val headword: String,
    val lang: String,
    val addedAt: Long,
)

@Serializable
@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val query: String,
    val timestamp: Long,
    val resultWordId: Long? = null,
    val resultHeadword: String? = null,
)

/** Spaced-repetition state for a single word (simplified SM-2). One row is created the first
 * time a word is seen in any practice mode; it is then updated after every review. */
@Serializable
@Entity(tableName = "word_progress")
data class WordProgressEntity(
    @PrimaryKey val wordId: Long,
    val headword: String,
    val lang: String,
    val easeFactor: Float = 2.5f,
    val intervalDays: Int = 0,
    val repetitions: Int = 0,
    val dueAtEpochDay: Long = 0,
    val lastReviewedAt: Long = 0,
    val timesCorrect: Int = 0,
    val timesIncorrect: Int = 0,
    val isLearned: Boolean = false,
)

@Entity(tableName = "quiz_attempt")
data class QuizAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val wordId: Long,
    val headword: String,
    val mode: String, // flashcard | quiz_ta_en | quiz_en_ta | fill_blank
    val correct: Boolean,
    val timestamp: Long,
)

@Serializable
@Entity(tableName = "achievement")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val unlockedAt: Long? = null,
    val progress: Int = 0,
)

/** Single-row table (id is always 0) holding streak/overall stats. */
@Serializable
@Entity(tableName = "app_stats")
data class AppStatsEntity(
    @PrimaryKey val id: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val lastPracticeEpochDay: Long = 0,
    val totalWordsPracticed: Int = 0,
    val totalCorrectAnswers: Int = 0,
    val totalQuizzesTaken: Int = 0,
)

/** Keeps "Word of the Day" stable for a given calendar day instead of re-rolling on every open. */
@Entity(tableName = "word_of_day")
data class WordOfDayEntity(
    @PrimaryKey val epochDay: Long,
    val wordId: Long,
    @ColumnInfo(defaultValue = "0") val wasShared: Boolean = false,
)
