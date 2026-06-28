package id.langganin.unduhin.data.settings

import kotlinx.coroutines.flow.Flow

/** Reactive access to [AppSettings], persisted via Jetpack DataStore. */
interface SettingsRepository {
    val settings: Flow<AppSettings>

    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setDynamicColor(enabled: Boolean)
    suspend fun setDefaultVideoQuality(label: String)
    suspend fun setSaveToGallery(enabled: Boolean)
    suspend fun setWifiOnly(enabled: Boolean)
    suspend fun setMaxConcurrentDownloads(count: Int)
    suspend fun setAskFormatEveryTime(enabled: Boolean)
    suspend fun setAutoPasteFromClipboard(enabled: Boolean)
}
