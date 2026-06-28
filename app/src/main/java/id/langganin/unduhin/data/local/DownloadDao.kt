package id.langganin.unduhin.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadDao {

    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Query(
        "SELECT * FROM downloads WHERE status IN ('QUEUED','EXTRACTING','DOWNLOADING','PROCESSING') " +
            "ORDER BY createdAt ASC",
    )
    fun observeActive(): Flow<List<DownloadEntity>>

    @Query(
        "SELECT * FROM downloads WHERE status IN ('COMPLETED','FAILED','CANCELED') " +
            "ORDER BY COALESCE(completedAt, createdAt) DESC",
    )
    fun observeHistory(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE id = :id")
    suspend fun get(id: String): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DownloadEntity)

    @Query(
        "UPDATE downloads SET status = :status, progress = :progress, " +
            "etaSeconds = :eta, speedText = :speed WHERE id = :id",
    )
    suspend fun updateProgress(
        id: String,
        status: String,
        progress: Float,
        eta: Long?,
        speed: String?,
    )

    @Query("UPDATE downloads SET status = :status WHERE id = :id")
    suspend fun setStatus(id: String, status: String)

    @Query(
        "UPDATE downloads SET status = 'COMPLETED', progress = 1.0, fileUri = :uri, " +
            "fileName = :name, fileSizeBytes = :size, completedAt = :now WHERE id = :id",
    )
    suspend fun markCompleted(id: String, uri: String, name: String, size: Long?, now: Long)

    @Query(
        "UPDATE downloads SET status = 'FAILED', errorMessage = :error, completedAt = :now WHERE id = :id",
    )
    suspend fun markFailed(id: String, error: String, now: Long)

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM downloads WHERE status IN ('COMPLETED','FAILED','CANCELED')")
    suspend fun clearHistory()
}
