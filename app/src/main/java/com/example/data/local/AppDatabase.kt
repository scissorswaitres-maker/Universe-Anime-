package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "watchlist")
data class WatchlistEntity(
    @PrimaryKey val animeId: Int,
    val title: String,
    val posterUrl: String?,
    val localPosterKey: String?,
    val score: Double,
    val year: Int,
    val type: String,
    val totalEpisodes: Int,
    val statusKey: String,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "watch_history")
data class WatchHistoryEntity(
    @PrimaryKey val animeId: Int,
    val title: String,
    val posterUrl: String?,
    val localPosterKey: String?,
    val episodeNumber: Int,
    val episodeTitle: String,
    val streamUrl: String,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "cached_anime")
data class CachedAnimeEntity(
    @PrimaryKey val id: Int,
    val category: String,
    val title: String,
    val japaneseTitle: String,
    val synopsis: String,
    val score: Double,
    val year: Int,
    val status: String,
    val type: String,
    val totalEpisodes: Int,
    val studio: String,
    val genresCsv: String,
    val posterUrl: String?,
    val bannerUrl: String?,
    val isOngoing: Boolean,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "uploaded_videos")
data class UploadedVideoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val episodeNumber: Int,
    val episodeTitle: String,
    val synopsis: String,
    val genre: String,
    val year: Int,
    val status: String, // "Sedang Tayang" or "Tamat"
    val videoUri: String,
    val posterUri: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Dao
interface AnimeDao {
    @Query("SELECT * FROM watchlist ORDER BY addedAt DESC")
    fun observeWatchlist(): Flow<List<WatchlistEntity>>

    @Query("SELECT * FROM watchlist WHERE animeId = :animeId LIMIT 1")
    fun observeWatchlistItem(animeId: Int): Flow<WatchlistEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWatchlist(item: WatchlistEntity)

    @Query("DELETE FROM watchlist WHERE animeId = :animeId")
    suspend fun removeFromWatchlist(animeId: Int)

    @Query("SELECT * FROM watch_history ORDER BY updatedAt DESC LIMIT 30")
    fun observeWatchHistory(): Flow<List<WatchHistoryEntity>>

    @Query("SELECT * FROM watch_history WHERE animeId = :animeId LIMIT 1")
    suspend fun getHistoryForAnime(animeId: Int): WatchHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(item: WatchHistoryEntity)

    @Query("DELETE FROM watch_history WHERE animeId = :animeId")
    suspend fun deleteHistoryItem(animeId: Int)

    @Query("DELETE FROM watch_history")
    suspend fun clearHistory()

    @Query("SELECT * FROM cached_anime WHERE category = :category ORDER BY score DESC")
    suspend fun getCachedByCategory(category: String): List<CachedAnimeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedAnime(items: List<CachedAnimeEntity>)

    @Query("DELETE FROM cached_anime")
    suspend fun clearAnimeCache()

    // Admin uploaded videos (parameterized queries)
    @Query("SELECT * FROM uploaded_videos ORDER BY createdAt DESC")
    fun observeUploadedVideos(): Flow<List<UploadedVideoEntity>>

    @Query("SELECT * FROM uploaded_videos WHERE id = :id LIMIT 1")
    suspend fun getUploadedVideoById(id: Int): UploadedVideoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUploadedVideo(video: UploadedVideoEntity): Long

    @Query("DELETE FROM uploaded_videos WHERE id = :id")
    suspend fun deleteUploadedVideo(id: Int)
}

@Database(
    entities = [
        WatchlistEntity::class,
        WatchHistoryEntity::class,
        CachedAnimeEntity::class,
        UploadedVideoEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun animeDao(): AnimeDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `uploaded_videos` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `episodeNumber` INTEGER NOT NULL,
                        `episodeTitle` TEXT NOT NULL,
                        `synopsis` TEXT NOT NULL,
                        `genre` TEXT NOT NULL,
                        `year` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `videoUri` TEXT NOT NULL,
                        `posterUri` TEXT,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "kiroanime.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
