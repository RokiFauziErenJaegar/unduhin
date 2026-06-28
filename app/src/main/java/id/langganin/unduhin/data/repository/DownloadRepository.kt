package id.langganin.unduhin.data.repository

import id.langganin.unduhin.domain.model.DownloadItem
import id.langganin.unduhin.domain.model.DownloadStatus
import kotlinx.coroutines.flow.Flow

/**
 * Single source of truth for the download queue & history. Backed by Room so the
 * list survives process death and the UI observes it reactively.
 */
interface DownloadRepository {

    fun observeAll(): Flow<List<DownloadItem>>

    /** Items still in flight (queued / extracting / downloading / processing). */
    fun observeActive(): Flow<List<DownloadItem>>

    /** Finished items (completed / failed / canceled), newest first. */
    fun observeHistory(): Flow<List<DownloadItem>>

    suspend fun get(id: String): DownloadItem?

    suspend fun upsert(item: DownloadItem)

    suspend fun updateProgress(
        id: String,
        status: DownloadStatus,
        progress: Float,
        etaSeconds: Long?,
        speedText: String?,
    )

    suspend fun markCompleted(id: String, fileUri: String, fileName: String, sizeBytes: Long?)

    suspend fun markFailed(id: String, error: String)

    suspend fun setStatus(id: String, status: DownloadStatus)

    suspend fun delete(id: String)

    suspend fun clearHistory()
}
