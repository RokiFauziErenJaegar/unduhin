package id.langganin.unduhin.domain.extractor

import id.langganin.unduhin.domain.model.DownloadRequest
import id.langganin.unduhin.domain.model.DownloadResult
import id.langganin.unduhin.domain.model.MediaInfo

/**
 * The boundary between Unduhin and whatever engine actually understands YouTube /
 * Facebook / Instagram. The rest of the app depends ONLY on this interface, so the
 * engine (currently yt-dlp via youtubedl-android) can be swapped or mocked freely.
 */
interface MediaExtractor {

    /** Extract & cache the python/ffmpeg binaries. Cheap to call repeatedly; idempotent. */
    suspend fun ensureReady()

    /** Resolve a link into a rich [MediaInfo] (title, thumbnail, selectable formats). */
    suspend fun fetchInfo(url: String): MediaInfo

    /**
     * Download one request, reporting progress via [onProgress].
     *
     * @param onProgress (fraction 0f..1f or -1f indeterminate, etaSeconds, rawLine)
     */
    suspend fun download(
        request: DownloadRequest,
        onProgress: (progress: Float, etaSeconds: Long, line: String) -> Unit,
    ): DownloadResult

    /** Abort an in-flight download identified by its process tag (the item id). */
    fun cancel(id: String)

    /** Self-update the yt-dlp engine. Returns a human-readable status string. */
    suspend fun updateEngine(): String

    /** The engine's reported yt-dlp version, or null if not yet initialised. */
    suspend fun engineVersion(): String?
}
