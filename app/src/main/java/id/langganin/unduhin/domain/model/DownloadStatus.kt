package id.langganin.unduhin.domain.model

/** Lifecycle of a single download as it moves through the queue. */
enum class DownloadStatus {
    QUEUED,       // accepted, waiting for a worker slot
    EXTRACTING,   // resolving stream URLs via yt-dlp
    DOWNLOADING,  // bytes flowing
    PROCESSING,   // ffmpeg mux / remux / transcode
    COMPLETED,    // file written to MediaStore
    FAILED,
    CANCELED;

    val isTerminal: Boolean get() = this == COMPLETED || this == FAILED || this == CANCELED
    val isActive: Boolean get() = this == EXTRACTING || this == DOWNLOADING || this == PROCESSING
}
