package id.langganin.unduhin.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import id.langganin.unduhin.domain.model.DownloadItem
import id.langganin.unduhin.domain.model.DownloadStatus
import id.langganin.unduhin.domain.model.MediaPlatform
import id.langganin.unduhin.domain.model.MediaType

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val id: String,
    val sourceUrl: String,
    val platform: MediaPlatform,
    val title: String,
    val thumbnailUrl: String?,
    val formatId: String?,
    val formatLabel: String?,
    val type: MediaType,
    val status: DownloadStatus,
    val progress: Float,
    val etaSeconds: Long?,
    val speedText: String?,
    val fileName: String?,
    val fileUri: String?,
    val fileSizeBytes: Long?,
    val errorMessage: String?,
    val createdAt: Long,
    val completedAt: Long?,
)

fun DownloadEntity.toDomain() = DownloadItem(
    id = id,
    sourceUrl = sourceUrl,
    platform = platform,
    title = title,
    thumbnailUrl = thumbnailUrl,
    formatId = formatId,
    formatLabel = formatLabel,
    type = type,
    status = status,
    progress = progress,
    etaSeconds = etaSeconds,
    speedText = speedText,
    fileName = fileName,
    fileUri = fileUri,
    fileSizeBytes = fileSizeBytes,
    errorMessage = errorMessage,
    createdAt = createdAt,
    completedAt = completedAt,
)

fun DownloadItem.toEntity() = DownloadEntity(
    id = id,
    sourceUrl = sourceUrl,
    platform = platform,
    title = title,
    thumbnailUrl = thumbnailUrl,
    formatId = formatId,
    formatLabel = formatLabel,
    type = type,
    status = status,
    progress = progress,
    etaSeconds = etaSeconds,
    speedText = speedText,
    fileName = fileName,
    fileUri = fileUri,
    fileSizeBytes = fileSizeBytes,
    errorMessage = errorMessage,
    createdAt = createdAt,
    completedAt = completedAt,
)
