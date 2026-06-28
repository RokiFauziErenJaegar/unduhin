package id.langganin.unduhin.domain.model

/**
 * The fully-resolved description of what sits behind a pasted link, produced by
 * [id.langganin.unduhin.domain.extractor.MediaExtractor.fetchInfo].
 *
 * For an Instagram photo / carousel, [isImagePost] is true and [imageUrls] holds
 * the direct image URLs; [formats] then contains synthetic IMAGE formats.
 */
data class MediaInfo(
    val sourceUrl: String,
    val platform: MediaPlatform,
    /** Stable upstream id (yt-dlp `id`) — used to de-dupe & name files. */
    val id: String,
    val title: String,
    val uploader: String? = null,
    val thumbnailUrl: String? = null,
    val durationSeconds: Long? = null,
    val isImagePost: Boolean = false,
    /** Selectable download options, pre-sorted best → worst. */
    val formats: List<MediaFormat> = emptyList(),
    /** Direct image URLs for Instagram photo posts / carousels. */
    val imageUrls: List<String> = emptyList(),
) {
    val bestVideoFormat: MediaFormat?
        get() = formats.filter { it.type == MediaType.VIDEO }.maxByOrNull { it.height ?: 0 }

    val hasVideo: Boolean get() = formats.any { it.type == MediaType.VIDEO }
}
