package id.langganin.unduhin.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.langganin.unduhin.data.settings.SettingsRepository
import id.langganin.unduhin.domain.extractor.MediaExtractor
import id.langganin.unduhin.domain.extractor.PlatformDetector
import id.langganin.unduhin.domain.model.MediaFormat
import id.langganin.unduhin.domain.model.MediaInfo
import id.langganin.unduhin.domain.model.MediaPlatform
import id.langganin.unduhin.download.DownloadCoordinator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class HomePhase { IDLE, FETCHING, READY, ERROR }

data class HomeUiState(
    val url: String = "",
    val platform: MediaPlatform = MediaPlatform.UNKNOWN,
    val phase: HomePhase = HomePhase.IDLE,
    val mediaInfo: MediaInfo? = null,
    val errorMessage: String? = null,
    /** One-shot success message (e.g. "ditambahkan ke antrian"). UI clears via [consumeToast]. */
    val toastMessage: String? = null,
    val askFormat: Boolean = true,
    val autoPaste: Boolean = true,
    val defaultQuality: String = "Terbaik (otomatis)",
) {
    val canResolve: Boolean get() = platform.isSupported && phase != HomePhase.FETCHING
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val extractor: MediaExtractor,
    private val coordinator: DownloadCoordinator,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state = _state.asStateFlow()

    private var sharePrefilled = false

    init {
        viewModelScope.launch {
            settings.settings.collect { s ->
                _state.update {
                    it.copy(
                        askFormat = s.askFormatEveryTime,
                        autoPaste = s.autoPasteFromClipboard,
                        defaultQuality = s.defaultVideoQuality,
                    )
                }
            }
        }
    }

    fun onUrlChange(url: String) {
        _state.update {
            it.copy(
                url = url,
                platform = PlatformDetector.detect(url),
                phase = HomePhase.IDLE,
                mediaInfo = null,
                errorMessage = null,
            )
        }
    }

    /** Called once when a link arrives via the share sheet: prefill + auto-resolve. */
    fun applySharedUrl(url: String?) {
        if (sharePrefilled || url.isNullOrBlank()) return
        sharePrefilled = true
        onUrlChange(url)
        resolve()
    }

    fun resolve() {
        val url = _state.value.url.trim()
        if (!PlatformDetector.isSupported(url)) {
            _state.update {
                it.copy(
                    phase = HomePhase.ERROR,
                    errorMessage = "Tautan tidak dikenali. Tempel link YouTube, Facebook, atau Instagram.",
                )
            }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(phase = HomePhase.FETCHING, errorMessage = null) }
            runCatching { extractor.fetchInfo(url) }
                .onSuccess { info -> _state.update { it.copy(phase = HomePhase.READY, mediaInfo = info) } }
                .onFailure { e ->
                    _state.update { it.copy(phase = HomePhase.ERROR, errorMessage = humanError(e)) }
                }
        }
    }

    /** Queue a download for the chosen format and reset the input for the next link. */
    fun download(format: MediaFormat) {
        val info = _state.value.mediaInfo ?: return
        viewModelScope.launch {
            coordinator.enqueue(info, format)
            _state.update {
                HomeUiState(
                    toastMessage = "“${info.title}” ditambahkan ke antrian unduhan",
                    askFormat = it.askFormat,
                    autoPaste = it.autoPaste,
                    defaultQuality = it.defaultQuality,
                )
            }
        }
    }

    fun consumeToast() = _state.update { it.copy(toastMessage = null) }

    fun dismissError() = _state.update { it.copy(errorMessage = null, phase = HomePhase.IDLE) }

    /** Translate raw yt-dlp errors into something a non-technical user understands. */
    private fun humanError(e: Throwable): String {
        val raw = e.message?.lowercase().orEmpty()
        return when {
            "login" in raw || "private" in raw || "cookies" in raw ->
                "Konten privat / butuh login. Impor cookies.txt di Pengaturan untuk akun yang punya akses."
            "unavailable" in raw || "removed" in raw || "not exist" in raw ->
                "Media tidak tersedia atau sudah dihapus."
            "unsupported url" in raw ->
                "Tautan ini belum didukung oleh mesin unduh."
            "network" in raw || "timed out" in raw || "connection" in raw ->
                "Masalah jaringan. Periksa koneksi internet lalu coba lagi."
            else -> e.message?.takeIf { it.isNotBlank() } ?: "Gagal mengambil informasi media."
        }
    }
}
