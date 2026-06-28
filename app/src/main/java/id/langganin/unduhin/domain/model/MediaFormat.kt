package id.langganin.unduhin.domain.model

/**
 * A single user-selectable download option for a piece of media — e.g.
 * "1080p MP4", "720p MP4", "Audio MP3", or "Gambar JPG".
 *
 * Maps closely onto a yt-dlp format entry, but pre-digested for the UI so the
 * presentation layer never has to know about yt-dlp internals.
 */
data class MediaFormat(
    /** yt-dlp format id, or a synthetic id for audio-extraction / image presets. */
    val formatId: String,
    /** Human label shown in the picker, already localized-ish, e.g. "1080p · MP4". */
    val label: String,
    /** Container extension without the dot: mp4, webm, m4a, mp3, jpg. */
    val ext: String,
    val type: MediaType,
    /** "1920x1080" when known, else null (audio/image). */
    val resolution: String? = null,
    /** Vertical pixels, used purely for sorting best→worst. */
    val height: Int? = null,
    /** Estimated final size in bytes when yt-dlp could compute it. */
    val fileSizeBytes: Long? = null,
    /** Total bitrate (kbps) — fallback sort key when [height] is absent. */
    val tbr: Double? = null,
    val vcodec: String? = null,
    val acodec: String? = null,
    val isAudioOnly: Boolean = false,
    /** Free-form yt-dlp note, e.g. "video only", "DASH audio". */
    val note: String? = null,
)
