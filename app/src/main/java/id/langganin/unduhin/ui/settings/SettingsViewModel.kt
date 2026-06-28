package id.langganin.unduhin.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.langganin.unduhin.data.settings.AppSettings
import id.langganin.unduhin.data.settings.SettingsRepository
import id.langganin.unduhin.data.settings.ThemeMode
import id.langganin.unduhin.domain.extractor.MediaExtractor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val extractor: MediaExtractor,
) : ViewModel() {

    val state: StateFlow<AppSettings> = settings.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    private val _engineVersion = MutableStateFlow<String?>(null)
    val engineVersion = _engineVersion.asStateFlow()

    private val _isUpdatingEngine = MutableStateFlow(false)
    val isUpdatingEngine = _isUpdatingEngine.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    init {
        viewModelScope.launch { _engineVersion.value = extractor.engineVersion() }
    }

    fun setTheme(mode: ThemeMode) = launch { settings.setThemeMode(mode) }
    fun setDynamicColor(enabled: Boolean) = launch { settings.setDynamicColor(enabled) }
    fun setDefaultQuality(label: String) = launch { settings.setDefaultVideoQuality(label) }
    fun setSaveToGallery(enabled: Boolean) = launch { settings.setSaveToGallery(enabled) }
    fun setWifiOnly(enabled: Boolean) = launch { settings.setWifiOnly(enabled) }
    fun setMaxConcurrent(count: Int) = launch { settings.setMaxConcurrentDownloads(count) }
    fun setAskFormat(enabled: Boolean) = launch { settings.setAskFormatEveryTime(enabled) }
    fun setAutoPaste(enabled: Boolean) = launch { settings.setAutoPasteFromClipboard(enabled) }

    fun updateEngine() {
        if (_isUpdatingEngine.value) return
        viewModelScope.launch {
            _isUpdatingEngine.value = true
            runCatching { extractor.updateEngine() }
                .onSuccess { msg ->
                    _message.value = msg
                    _engineVersion.value = extractor.engineVersion()
                }
                .onFailure { _message.value = "Gagal memperbarui mesin: ${it.message}" }
            _isUpdatingEngine.value = false
        }
    }

    fun consumeMessage() { _message.value = null }

    private fun launch(block: suspend () -> Unit) = viewModelScope.launch { block() }
}
