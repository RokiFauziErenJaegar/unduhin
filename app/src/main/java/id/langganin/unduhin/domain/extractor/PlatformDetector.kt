package id.langganin.unduhin.domain.extractor

import id.langganin.unduhin.domain.model.MediaPlatform

/**
 * Pure, dependency-free URL classifier. Used both to gate the "Unduh" button and
 * to pick the right extraction strategy / icon. Kept as an object so it is trivially
 * unit-testable and callable from anywhere (UI, worker, share-intent handling).
 */
object PlatformDetector {

    private val YOUTUBE = Regex(
        """https?://(?:www\.|m\.|music\.)?(?:youtube\.com/(?:watch|shorts|live|embed|v)|youtu\.be/)\S*""",
        RegexOption.IGNORE_CASE,
    )
    private val FACEBOOK = Regex(
        """https?://(?:www\.|m\.|web\.|mbasic\.)?(?:facebook\.com|fb\.watch|fb\.com|facebook\.com/reel)\S*""",
        RegexOption.IGNORE_CASE,
    )
    private val INSTAGRAM = Regex(
        """https?://(?:www\.)?(?:instagram\.com|instagr\.am)/(?:p|reel|reels|tv|stories)?\S*""",
        RegexOption.IGNORE_CASE,
    )

    /** Best-effort classification of a raw string. Never throws. */
    fun detect(rawUrl: String?): MediaPlatform {
        val url = rawUrl?.trim().orEmpty()
        if (url.isEmpty()) return MediaPlatform.UNKNOWN
        return when {
            YOUTUBE.containsMatchIn(url) -> MediaPlatform.YOUTUBE
            FACEBOOK.containsMatchIn(url) -> MediaPlatform.FACEBOOK
            INSTAGRAM.containsMatchIn(url) -> MediaPlatform.INSTAGRAM
            else -> MediaPlatform.UNKNOWN
        }
    }

    fun isSupported(rawUrl: String?): Boolean = detect(rawUrl).isSupported

    /** Pulls the first http(s) URL out of arbitrary shared text (clipboard / share sheet). */
    fun extractFirstUrl(text: String?): String? {
        if (text.isNullOrBlank()) return null
        return Regex("""https?://\S+""").find(text)?.value?.trimEnd('.', ',', ')', '"', '\'')
    }
}
