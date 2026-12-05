package cn.satinau.bilitanuki.core.database

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "download_tasks")
data class DownloadTaskEntity(
    @PrimaryKey val cid: Long,
    val aid: Long,
    val bvid: String,
    val title: String,
    val partName: String,
    val coverUrl: String,
    val qualityQn: Int,
    val downloadType: String, // "video" or "audio_only"
    val status: String, // "QUEUED", "DOWNLOADING", "COMPLETED", "FAILED"
    val progress: Int = 0,
    val localMediaPath: String = "",
    val localDanmakuPath: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val keyword: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_accounts")
data class SavedAccountEntity(
    @PrimaryKey val mid: Long,
    val name: String,
    val avatar: String,
    val cookies: String,
    val csrf: String,
    val accessKey: String = "",
    val refreshToken: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "playback_progress")
data class PlaybackProgressEntity(
    @PrimaryKey val cid: Long,
    val aid: Long,
    val bvid: String,
    val title: String,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface DownloadTaskDao {
    @Query("SELECT * FROM download_tasks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadTaskEntity>>

    @Query("SELECT * FROM download_tasks WHERE status = 'COMPLETED' ORDER BY createdAt DESC")
    fun observeCompleted(): Flow<List<DownloadTaskEntity>>

    @Query("SELECT * FROM download_tasks WHERE aid = :aid ORDER BY createdAt ASC")
    fun observeByAid(aid: Long): Flow<List<DownloadTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: DownloadTaskEntity)

    @Query("UPDATE download_tasks SET status = :status, progress = :progress WHERE cid = :cid")
    suspend fun updateProgress(cid: Long, status: String, progress: Int)

    @Query("UPDATE download_tasks SET status = 'COMPLETED', progress = 100, localMediaPath = :mediaPath, localDanmakuPath = :danmakuPath WHERE cid = :cid")
    suspend fun markCompleted(cid: Long, mediaPath: String, danmakuPath: String)

    @Query("DELETE FROM download_tasks WHERE cid = :cid")
    suspend fun deleteByCid(cid: Long)
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY updatedAt DESC LIMIT 20")
    fun observeRecent(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: SearchHistoryEntity)

    @Query("DELETE FROM search_history")
    suspend fun clearAll()
}

@Dao
interface SavedAccountDao {
    @Query("SELECT * FROM saved_accounts ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<SavedAccountEntity>>

    @Query("SELECT * FROM saved_accounts WHERE mid = :mid LIMIT 1")
    suspend fun getByMid(mid: Long): SavedAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(account: SavedAccountEntity)

    @Query("DELETE FROM saved_accounts WHERE mid = :mid")
    suspend fun deleteByMid(mid: Long)
}

@Dao
interface PlaybackProgressDao {
    @Query("SELECT * FROM playback_progress WHERE cid = :cid LIMIT 1")
    suspend fun getByCid(cid: Long): PlaybackProgressEntity?

    @Query("SELECT * FROM playback_progress ORDER BY updatedAt DESC LIMIT 50")
    fun observeRecent(): Flow<List<PlaybackProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(progress: PlaybackProgressEntity)

    @Query("DELETE FROM playback_progress WHERE cid = :cid")
    suspend fun deleteByCid(cid: Long)
}

@Database(
    entities = [
        DownloadTaskEntity::class,
        SearchHistoryEntity::class,
        SavedAccountEntity::class,
        PlaybackProgressEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class BiliWearDatabase : RoomDatabase() {
    abstract fun downloadTaskDao(): DownloadTaskDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun savedAccountDao(): SavedAccountDao
    abstract fun playbackProgressDao(): PlaybackProgressDao
}
