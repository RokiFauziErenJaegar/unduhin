package id.langganin.unduhin.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val DYNAMIC = booleanPreferencesKey("dynamic_color")
        val QUALITY = stringPreferencesKey("default_quality")
        val GALLERY = booleanPreferencesKey("save_to_gallery")
        val WIFI_ONLY = booleanPreferencesKey("wifi_only")
        val MAX_CONCURRENT = intPreferencesKey("max_concurrent")
        val ASK_FORMAT = booleanPreferencesKey("ask_format")
        val AUTO_PASTE = booleanPreferencesKey("auto_paste")
    }

    override val settings: Flow<AppSettings> = dataStore.data.map { p ->
        val default = AppSettings()
        AppSettings(
            themeMode = p[Keys.THEME]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: default.themeMode,
            dynamicColor = p[Keys.DYNAMIC] ?: default.dynamicColor,
            defaultVideoQuality = p[Keys.QUALITY] ?: default.defaultVideoQuality,
            saveToGallery = p[Keys.GALLERY] ?: default.saveToGallery,
            wifiOnly = p[Keys.WIFI_ONLY] ?: default.wifiOnly,
            maxConcurrentDownloads = p[Keys.MAX_CONCURRENT] ?: default.maxConcurrentDownloads,
            askFormatEveryTime = p[Keys.ASK_FORMAT] ?: default.askFormatEveryTime,
            autoPasteFromClipboard = p[Keys.AUTO_PASTE] ?: default.autoPasteFromClipboard,
        )
    }

    override suspend fun setThemeMode(mode: ThemeMode) = edit { it[Keys.THEME] = mode.name }
    override suspend fun setDynamicColor(enabled: Boolean) = edit { it[Keys.DYNAMIC] = enabled }
    override suspend fun setDefaultVideoQuality(label: String) = edit { it[Keys.QUALITY] = label }
    override suspend fun setSaveToGallery(enabled: Boolean) = edit { it[Keys.GALLERY] = enabled }
    override suspend fun setWifiOnly(enabled: Boolean) = edit { it[Keys.WIFI_ONLY] = enabled }
    override suspend fun setMaxConcurrentDownloads(count: Int) =
        edit { it[Keys.MAX_CONCURRENT] = count.coerceIn(1, 5) }
    override suspend fun setAskFormatEveryTime(enabled: Boolean) = edit { it[Keys.ASK_FORMAT] = enabled }
    override suspend fun setAutoPasteFromClipboard(enabled: Boolean) = edit { it[Keys.AUTO_PASTE] = enabled }

    private suspend inline fun edit(crossinline block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        dataStore.edit { block(it) }
    }
}
