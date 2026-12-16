package com.solpetti.app.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.solpetti.app.data.local.db.dao.AchievementDao
import com.solpetti.app.data.local.db.dao.CollectionDao
import com.solpetti.app.data.local.db.dao.FavoriteDao
import com.solpetti.app.data.local.db.dao.HistoryDao
import com.solpetti.app.data.local.db.dao.ProgressDao
import com.solpetti.app.data.local.db.dao.StatsDao
import com.solpetti.app.data.local.db.dao.WordOfDayDao
import com.solpetti.app.data.local.db.entity.AchievementEntity
import com.solpetti.app.data.local.db.entity.AppStatsEntity
import com.solpetti.app.data.local.db.entity.CollectionEntity
import com.solpetti.app.data.local.db.entity.CollectionWordCrossRef
import com.solpetti.app.data.local.db.entity.FavoriteEntity
import com.solpetti.app.data.local.db.entity.QuizAttemptEntity
import com.solpetti.app.data.local.db.entity.SearchHistoryEntity
import com.solpetti.app.data.local.db.entity.WordOfDayEntity
import com.solpetti.app.data.local.db.entity.WordProgressEntity

/**
 * Room database for all *user-generated* app data (favourites, collections, history, spaced
 * repetition progress, achievements). This is a completely separate database file from the
 * bundled read-only dictionary (see data.local.dictionary.DictionaryDatabaseProvider) - Room
 * creates and owns this one from scratch on every device, so its schema/identity-hash is
 * always self-consistent and plain version-number migrations work normally.
 *
 * ### Adding a migration in a future release
 * 1. Bump `version` below.
 * 2. Add a `Migration(oldVersion, newVersion) { database -> database.execSQL(...) }` object.
 * 3. Pass it to `.addMigrations(...)` in [buildDatabase]. Never enable
 *    `fallbackToDestructiveMigration()` for an upgrade path in production - it silently
 *    deletes the user's favourites/progress.
 */
@Database(
    entities = [
        FavoriteEntity::class,
        CollectionEntity::class,
        CollectionWordCrossRef::class,
        SearchHistoryEntity::class,
        WordProgressEntity::class,
        QuizAttemptEntity::class,
        AchievementEntity::class,
        AppStatsEntity::class,
        WordOfDayEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun favoriteDao(): FavoriteDao
    abstract fun collectionDao(): CollectionDao
    abstract fun historyDao(): HistoryDao
    abstract fun progressDao(): ProgressDao
    abstract fun statsDao(): StatsDao
    abstract fun achievementDao(): AchievementDao
    abstract fun wordOfDayDao(): WordOfDayDao

    companion object {
        private const val DB_NAME = "solpetti_user_data.db"

        @Volatile private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext).also { instance = it }
            }

        private fun buildDatabase(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, DB_NAME)
                // No destructive fallback: a genuine schema mismatch should surface as a loud
                // crash during development rather than silently wiping a user's data in the field.
                .build()
    }
}
