package id.langganin.unduhin.data.repository

import id.langganin.unduhin.data.local.DownloadDao
import id.langganin.unduhin.data.local.toDomain
import id.langganin.unduhin.data.local.toEntity
import id.langganin.unduhin.domain.model.DownloadItem
import id.langganin.unduhin.domain.model.DownloadStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DownloadRepositoryImpl @Inject constructor(
    private val dao: DownloadDao,
) : DownloadRepository {

    private fun now() = System.currentTimeMillis()

    override fun observeAll(): Flow<List<DownloadItem>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeActive(): Flow<List<DownloadItem>> =
        dao.observeActive().map { list -> list.map { it.toDomain() } }

    override fun observeHistory(): Flow<List<DownloadItem>> =
        dao.observeHistory().map { list -> list.map { it.toDomain() } }

    override suspend fun get(id: String): DownloadItem? = dao.get(id)?.toDomain()

    override suspend fun upsert(item: DownloadItem) = dao.upsert(item.toEntity())

    override suspend fun updateProgress(
        id: String,
        status: DownloadStatus,
        progress: Float,
        etaSeconds: Long?,
        speedText: String?,
    ) = dao.updateProgress(id, status.name, progress, etaSeconds, speedText)

    override suspend fun markCompleted(id: String, fileUri: String, fileName: String, sizeBytes: Long?) =
        dao.markCompleted(id, fileUri, fileName, sizeBytes, now())

    override suspend fun markFailed(id: String, error: String) =
        dao.markFailed(id, error, now())

    override suspend fun setStatus(id: String, status: DownloadStatus) =
        dao.setStatus(id, status.name)

    override suspend fun delete(id: String) = dao.delete(id)

    override suspend fun clearHistory() = dao.clearHistory()
}
