package id.langganin.unduhin.data.settings

/** User-facing app preferences, surfaced on the Settings screen. */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val defaultVideoQuality: String = "Terbaik (otomatis)",
    val saveToGallery: Boolean = true,
    val wifiOnly: Boolean = false,
    val maxConcurrentDownloads: Int = 2,
    val askFormatEveryTime: Boolean = true,
    val autoPasteFromClipboard: Boolean = true,
)

enum class ThemeMode { SYSTEM, LIGHT, DARK }
