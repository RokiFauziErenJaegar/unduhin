package id.langganin.unduhin.domain.model

/**
 * The social platforms Unduhin can extract media from.
 *
 * [supportsImages] flags platforms where a single link can resolve to one or more
 * still images (Instagram posts / carousels) in addition to — or instead of — video.
 */
enum class MediaPlatform(
    val displayName: String,
    val supportsImages: Boolean,
) {
    YOUTUBE("YouTube", supportsImages = false),
    FACEBOOK("Facebook", supportsImages = false),
    INSTAGRAM("Instagram", supportsImages = true),
    UNKNOWN("Tautan", supportsImages = true);

    val isSupported: Boolean get() = this != UNKNOWN
}
