package id.langganin.unduhin.domain.extractor

import android.content.Context
import com.yausername.aria2c.Aria2c
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import com.yausername.youtubedl_android.mapper.VideoFormat
import com.yausername.youtubedl_android.mapper.VideoInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import id.langganin.unduhin.domain.model.DownloadRequest
import id.langganin.unduhin.domain.model.DownloadResult
import id.langganin.unduhin.domain.model.MediaFormat
import id.langganin.unduhin.domain.model.MediaInfo
import id.langganin.unduhin.domain.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The production [MediaExtractor], backed by yt-dlp + ffmpeg via youtubedl-android.
 *
 * Design notes:
 *  - We expose *quality presets* (Best / 1080p / 720p / …) mapped to yt-dlp format
 *    selector expressions rather than raw DASH format-ids. Selectors let yt-dlp pick
 *    the best video+audio pair and ffmpeg merge them, which is far more robust across
 *    YouTube/FB/IG than pinning a single fragile format id.
 *  - Each download writes into a caller-supplied, per-item staging dir; afterwards we
 *    simply enumerate that dir to discover the produced file(s) (carousels → many).
 */
@Singleton
class YtDlpExtractor @Inject constructor(
    @ApplicationContext private val context: Context,
) : MediaExtractor {

    private val initMutex = Mutex()
    @Volatile private var initialised = false

    private val imageExts = setOf("jpg", "jpeg", "png", "webp", "heic", "heif")
    // Presets are only offered when the source actually has a frame that tall.
    private val presetHeights = listOf(2160, 1440, 1080, 720, 480, 360, 240)

    override suspend fun ensureReady() {
        if (initialised) return
        initMutex.withLock {
            if (initialised) return
            withContext(Dispatchers.IO) {
                YoutubeDL.getInstance().init(context)
                FFmpeg.getInstance().init(context)
                Aria2c.getInstance().init(context)
            }
            initialised = true
        }
    }

    override suspend fun fetchInfo(url: String): MediaInfo = withContext(Dispatchers.IO) {
        ensureReady()
        val info: VideoInfo = YoutubeDL.getInstance().getInfo(buildInfoRequest(url))
        info.toMediaInfo(url)
    }

    override suspend fun download(
        request: DownloadRequest,
        onProgress: (progress: Float, etaSeconds: Long, line: String) -> Unit,
    ): DownloadResult = withContext(Dispatchers.IO) {
        ensureReady()
        request.stagingDir.mkdirs()

        val ytRequest = YoutubeDLRequest(request.url).apply {
            // Output template: keep the human title (capped) but restrict to filesystem-safe chars.
            addOption("-o", File(request.stagingDir, "%(title).80s.%(ext)s").absolutePath)
            addOption("--no-mtime")
            addOption("--restrict-filenames")
            addOption("--no-warnings")
            if (request.platform.name == "INSTAGRAM" || request.platform.name == "FACEBOOK") {
                // Single post, never crawl an entire profile/playlist.
                addOption("--no-playlist")
            }
            applyCookiesIfPresent()

            when (request.type) {
                MediaType.AUDIO -> {
                    addOption("-x")
                    addOption("--audio-format", "mp3")
                    addOption("--audio-quality", "0")
                }
                MediaType.VIDEO -> {
                    addOption("-f", request.formatId ?: DEFAULT_VIDEO_SELECTOR)
                    addOption("--merge-output-format", "mp4")
                }
                MediaType.IMAGE -> {
                    // yt-dlp pulls the still(s) directly; nothing extra needed.
                }
            }
        }

        YoutubeDL.getInstance().execute(ytRequest, request.id) { progress, etaSeconds, line ->
            onProgress(progress / 100f, etaSeconds, line)
        }

        val produced = request.stagingDir.listFiles()
            ?.filter { it.isFile && it.length() > 0 }
            ?.sortedBy { it.name }
            .orEmpty()

        if (produced.isEmpty()) {
            throw IllegalStateException("Engine selesai tetapi tidak ada berkas yang dihasilkan.")
        }
        DownloadResult(outputFiles = produced, type = request.type)
    }

    override fun cancel(id: String) {
        runCatching { YoutubeDL.getInstance().destroyProcessById(id) }
    }

    override suspend fun updateEngine(): String = withContext(Dispatchers.IO) {
        ensureReady()
        // Rely on the library's default UpdateChannel.STABLE and inspect the result via
        // .name, so we don't hard-depend on the enum's exact nesting/constants per version.
        val status = YoutubeDL.getInstance().updateYoutubeDL(context)
        val version = engineVersion() ?: "tidak diketahui"
        when (status?.name) {
            "DONE" -> "Mesin diperbarui ke versi $version"
            "ALREADY_UP_TO_DATE" -> "Mesin sudah versi terbaru ($version)"
            else -> "Status pembaruan: ${status?.name ?: "tidak diketahui"} (versi $version)"
        }
    }

    override suspend fun engineVersion(): String? = withContext(Dispatchers.IO) {
        runCatching {
            ensureReady()
            YoutubeDL.getInstance().version(context)
        }.getOrNull()
    }

    // ---- internals ----------------------------------------------------------

    private fun buildInfoRequest(url: String) = YoutubeDLRequest(url).apply {
        addOption("--no-warnings")
        addOption("--no-playlist")
        applyCookiesIfPresent()
    }

    /** If the user imported a cookies.txt (for private IG/age-gated YT), pass it through. */
    private fun YoutubeDLRequest.applyCookiesIfPresent() {
        val cookies = File(context.filesDir, COOKIES_FILE)
        if (cookies.exists() && cookies.length() > 0) {
            addOption("--cookies", cookies.absolutePath)
        }
    }

    private fun VideoInfo.toMediaInfo(sourceUrl: String): MediaInfo {
        val platform = PlatformDetector.detect(sourceUrl)
        val allFormats = formats.orEmpty()

        val videoFormats = allFormats.filter {
            !it.vcodec.isNullOrEmpty() && it.vcodec != "none" && it.height > 0
        }
        val isImagePost = videoFormats.isEmpty() &&
            (allFormats.any { (it.ext ?: "") in imageExts } || (ext ?: "") in imageExts || platform.supportsImages)

        val mediaFormats = if (isImagePost) {
            listOf(
                MediaFormat(
                    formatId = "image",
                    label = "Gambar kualitas asli",
                    ext = (ext?.takeIf { it in imageExts }) ?: "jpg",
                    type = MediaType.IMAGE,
                ),
            )
        } else {
            buildVideoPresets(videoFormats)
        }

        return MediaInfo(
            sourceUrl = sourceUrl,
            platform = platform,
            id = id ?: title.orEmpty().hashCode().toString(),
            title = title?.takeIf { it.isNotBlank() } ?: "Media $platform",
            uploader = uploader,
            thumbnailUrl = thumbnail,
            durationSeconds = duration.toLong().takeIf { it > 0 },
            isImagePost = isImagePost,
            formats = mediaFormats,
        )
    }

    /** Turn the raw available heights into a tidy preset list + an audio option. */
    private fun buildVideoPresets(videoFormats: List<VideoFormat>): List<MediaFormat> {
        val maxHeight = videoFormats.maxOfOrNull { it.height } ?: 0
        val sizeByHeight: Map<Int, Long> = videoFormats
            .filter { it.height > 0 && it.fileSize > 0 }
            .groupBy { it.height }
            .mapValues { (_, fs) -> fs.maxOf { it.fileSize } }

        val heights = when {
            maxHeight <= 0 -> emptyList()
            else -> presetHeights.filter { it <= maxHeight }.ifEmpty { listOf(maxHeight) }
        }

        val presets = buildList {
            add(
                MediaFormat(
                    formatId = DEFAULT_VIDEO_SELECTOR,
                    label = "Terbaik (otomatis)",
                    ext = "mp4",
                    type = MediaType.VIDEO,
                    height = maxHeight.takeIf { it > 0 },
                    note = "Resolusi tertinggi yang tersedia",
                ),
            )
            heights.forEach { h ->
                add(
                    MediaFormat(
                        formatId = "bv*[height<=$h]+ba/b[height<=$h]/best",
                        label = "${h}p",
                        ext = "mp4",
                        type = MediaType.VIDEO,
                        resolution = "${(h * 16) / 9}x$h",
                        height = h,
                        fileSizeBytes = sizeByHeight[h],
                    ),
                )
            }
            add(
                MediaFormat(
                    formatId = "audio-mp3",
                    label = "Audio saja · MP3",
                    ext = "mp3",
                    type = MediaType.AUDIO,
                    isAudioOnly = true,
                    note = "Ekstrak audio 320 kbps",
                ),
            )
        }
        return presets
    }

    companion object {
        const val COOKIES_FILE = "cookies.txt"
        /** bestvideo+bestaudio, falling back to best muxed — merged to mp4 by ffmpeg. */
        const val DEFAULT_VIDEO_SELECTOR = "bv*+ba/b"
    }
}
