package id.langganin.unduhin.domain.model

import java.io.File

/** Everything the extractor needs to actually pull bytes for one queued item. */
data class DownloadRequest(
    val id: String,
    val url: String,
    /** yt-dlp format id; null means "let the engine pick the best muxed stream". */
    val formatId: String?,
    val type: MediaType,
    val title: String,
    val platform: MediaPlatform,
    /** App-private staging dir the engine writes into before we copy to MediaStore. */
    val stagingDir: File,
)

/** Result of a successful download: the file(s) staged in app storage. */
data class DownloadResult(
    /** One or more output files (carousels yield several images). */
    val outputFiles: List<File>,
    val type: MediaType,
)
