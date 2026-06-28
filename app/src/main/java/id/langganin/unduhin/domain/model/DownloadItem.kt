package id.langganin.unduhin.domain.model

/**
 * One row in the download queue / history. This is the domain-level shape used by
 * ViewModels and the UI; the Room layer mirrors it with a `DownloadEntity`.
 *
 * [progress] is 0f..1f, or -1f when indeterminate (e.g. while extracting).
 */
data class DownloadItem(
    val id: String,
    val sourceUrl: String,
    val platform: MediaPlatform,
    val title: String,
    val thumbnailUrl: String? = null,
    val formatId: String? = null,
    val formatLabel: String? = null,
    val type: MediaType = MediaType.VIDEO,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val progress: Float = -1f,
    val etaSeconds: Long? = null,
    val speedText: String? = null,
    val fileName: String? = null,
    /** MediaStore content:// uri (API 29+) or absolute path once completed. */
    val fileUri: String? = null,
    val fileSizeBytes: Long? = null,
    val errorMessage: String? = null,
    val createdAt: Long = 0L,
    val completedAt: Long? = null,
) {
    val isIndeterminate: Boolean get() = progress < 0f
    val progressPercent: Int get() = (progress.coerceIn(0f, 1f) * 100).toInt()
}
