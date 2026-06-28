package id.langganin.unduhin.domain.model

/** What kind of file a download ultimately produces. Drives where it is stored. */
enum class MediaType {
    /** Muxed video+audio (mp4/webm) — saved to Movies/. */
    VIDEO,

    /** Audio-only extraction (mp3/m4a) — saved to Music/. */
    AUDIO,

    /** A still image (jpg/webp), e.g. an Instagram photo — saved to Pictures/. */
    IMAGE,
}
