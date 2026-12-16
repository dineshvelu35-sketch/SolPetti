package com.solpetti.app.data.local.dictionary

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import java.io.File
import java.util.zip.GZIPInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Prepares and opens the bundled, read-only dictionary database.
 *
 * The dictionary ships as a gzip-compressed SQLite file in assets/ (not through Room's
 * createFromAsset/identity-hash mechanism, which requires an exact compile-time schema hash
 * we cannot reliably reproduce by hand). Instead this copies+decompresses the asset into
 * internal storage once, then opens it as a plain, fully app-controlled read-only SQLite
 * database. User-generated data (favourites, history, progress) lives in a *separate* Room
 * database (see data.local.db) that Room owns completely from its very first version, so its
 * schema/identity-hash is always correct.
 */
object DictionaryDatabaseProvider {
    private const val TAG = "DictionaryDbProvider"
    // gzip-compressed SQLite. Deliberately NOT named *.gz: the Android asset packager strips/
    // unpacks .gz assets, which made the bundled dictionary missing at runtime.
    private const val ASSET_NAME = "solpetti_dictionary.bin"
    private const val DB_FILE_NAME = "solpetti_dictionary.db"
    private const val VERSION_FILE_NAME = "solpetti_dictionary.version"

    /** Bump when a future release ships an updated assets/solpetti_dictionary.bin. */
    const val EXPECTED_BUILD_VERSION = "1"

    @Volatile
    private var cached: SQLiteDatabase? = null

    suspend fun getDatabase(context: Context): SQLiteDatabase = withContext(Dispatchers.IO) {
        cached?.let { if (it.isOpen) return@withContext it }
        synchronized(this) {
            cached?.let { if (it.isOpen) return@synchronized it }
            val db = openOrPrepare(context.applicationContext)
            cached = db
            db
        }
    }

    private fun openOrPrepare(context: Context): SQLiteDatabase {
        val dbFile = File(context.filesDir, DB_FILE_NAME)
        val versionFile = File(context.filesDir, VERSION_FILE_NAME)
        val needsCopy = !dbFile.exists() ||
            !versionFile.exists() ||
            versionFile.readText().trim() != EXPECTED_BUILD_VERSION

        if (needsCopy) {
            runCatching { copyAsset(context, dbFile) }
                .onSuccess { versionFile.writeText(EXPECTED_BUILD_VERSION) }
                .onFailure { e -> Log.e(TAG, "Failed to prepare dictionary asset", e) }
        }

        return openSafely(context, dbFile, versionFile)
    }

    private fun openSafely(context: Context, dbFile: File, versionFile: File): SQLiteDatabase {
        return try {
            SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY)
        } catch (e: Exception) {
            // The copied file is corrupt/truncated (e.g. interrupted first run). Re-copy once.
            Log.e(TAG, "Dictionary DB open failed, re-copying once", e)
            runCatching {
                dbFile.delete()
                copyAsset(context, dbFile)
                versionFile.writeText(EXPECTED_BUILD_VERSION)
            }
            try {
                SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY)
            } catch (e2: Exception) {
                Log.e(TAG, "Dictionary DB still unreadable after retry; opening empty in-memory db", e2)
                // Never crash the app over this: fall back to an empty in-memory database so
                // search simply returns no results instead of the app being unusable.
                SQLiteDatabase.create(null)
            }
        }
    }

    private fun copyAsset(context: Context, destination: File) {
        context.assets.open(ASSET_NAME).use { assetStream ->
            GZIPInputStream(assetStream).use { gzipStream ->
                val tmp = File(destination.parentFile, destination.name + ".tmp")
                tmp.outputStream().use { out -> gzipStream.copyTo(out) }
                val renamed = tmp.renameTo(destination)
                // renameTo can report false even though the file moved; only fall back to a copy
                // when the temp file is genuinely still there.
                if (!renamed && tmp.exists()) {
                    tmp.copyTo(destination, overwrite = true)
                    tmp.delete()
                }
                check(destination.exists() && destination.length() > 0) { "dictionary copy missing" }
            }
        }
    }
}
