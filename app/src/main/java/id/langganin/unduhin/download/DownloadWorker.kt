package id.langganin.unduhin.download

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import id.langganin.unduhin.data.repository.DownloadRepository
import id.langganin.unduhin.data.settings.SettingsRepository
import id.langganin.unduhin.domain.extractor.MediaExtractor
import id.langganin.unduhin.domain.model.DownloadRequest
import id.langganin.unduhin.domain.model.DownloadStatus
import id.langganin.unduhin.domain.model.MediaType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File

/**
 * Runs exactly one download to completion as foreground work, streaming progress into
 * Room (for the UI) and the notification shade. Concurrency / retry / persistence are
 * delegated to WorkManager via [DownloadCoordinator].
 */
@HiltWorker
class DownloadWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val extractor: MediaExtractor,
    private val repo: DownloadRepository,
    private val saver: MediaStoreSaver,
    private val notifier: DownloadNotifier,
    private val settings: SettingsRepository,
) : CoroutineWorker(appContext, params) {

    override suspend fun getForegroundInfo(): ForegroundInfo {
        val title = inputData.getString(KEY_TITLE) ?: "Mengunduh"
        return notifier.buildForegroundInfo(title, null, "Mempersiapkan…")
    }

    override suspend fun doWork(): Result {
        val id = inputData.getString(KEY_ID) ?: return Result.failure()
        val item = repo.get(id) ?: return Result.failure()
        val staging = File(applicationContext.cacheDir, "downloads/$id").apply {
            deleteRecursively(); mkdirs()
        }

        return try {
            safeSetForeground(notifier.buildForegroundInfo(item.title, null, "Mengambil informasi…"))
            repo.updateProgress(id, DownloadStatus.EXTRACTING, -1f, null, null)

            val request = DownloadRequest(
                id = id,
                url = item.sourceUrl,
                formatId = item.formatId,
                type = item.type,
                title = item.title,
                platform = item.platform,
                stagingDir = staging,
            )

            val result = coroutineScope {
                val progress = Channel<ProgressTick>(Channel.CONFLATED)
                val pump = launch {
                    var lastPct = -1
                    for (tick in progress) {
                        val pct = (tick.fraction * 100).toInt()
                        if (pct == lastPct) continue
                        lastPct = pct
                        val speed = SPEED_REGEX.find(tick.line)?.groupValues?.get(1)
                        repo.updateProgress(id, DownloadStatus.DOWNLOADING, tick.fraction, tick.eta, speed)
                        safeSetForeground(
                            notifier.buildForegroundInfo(
                                title = item.title,
                                progress = if (tick.fraction < 0) null else pct,
                                contentText = buildString {
                                    append("$pct%")
                                    speed?.let { append(" • $it") }
                                    if (tick.eta > 0) append(" • sisa ${formatEta(tick.eta)}")
                                },
                            ),
                        )
                    }
                }

                val r = extractor.download(request) { fraction, eta, line ->
                    progress.trySend(ProgressTick(fraction, eta, line))
                }
                progress.close()
                pump.join()
                r
            }

            repo.updateProgress(id, DownloadStatus.PROCESSING, 1f, null, null)
            safeSetForeground(notifier.buildForegroundInfo(item.title, 100, "Menyimpan…"))

            val saveToGallery = settings.settings.first().saveToGallery
            val saved = persist(result.outputFiles, result.type, saveToGallery)

            repo.markCompleted(
                id = id,
                fileUri = saved.uri,
                fileName = saved.displayName,
                sizeBytes = saved.sizeBytes,
            )
            notifier.notifyComplete(
                id = id,
                title = item.title,
                success = true,
                detail = "Tersimpan: ${saved.displayName}",
            )
            Result.success()
        } catch (c: CancellationException) {
            repo.setStatus(id, DownloadStatus.CANCELED)
            extractor.cancel(id)
            throw c
        } catch (t: Throwable) {
            val message = t.message?.takeIf { it.isNotBlank() } ?: "Terjadi kesalahan tak terduga"
            repo.markFailed(id, message)
            notifier.notifyComplete(id, item.title, success = false, detail = message)
            Result.failure()
        } finally {
            staging.deleteRecursively()
        }
    }

    /** Save one-or-more produced files; returns a single representative descriptor. */
    private suspend fun persist(
        files: List<File>,
        type: MediaType,
        toGallery: Boolean,
    ): MediaStoreSaver.SavedFile {
        require(files.isNotEmpty()) { "Tidak ada berkas untuk disimpan" }
        val saved = files.map { file ->
            if (toGallery) {
                saver.save(file, type)
            } else {
                val dir = File(applicationContext.getExternalFilesDir(null), "Unduhin").apply { mkdirs() }
                val dest = File(dir, file.name)
                file.copyTo(dest, overwrite = true)
                MediaStoreSaver.SavedFile(android.net.Uri.fromFile(dest).toString(), dest.name, dest.length())
            }
        }
        val totalSize = saved.sumOf { it.sizeBytes }
        val name = if (saved.size == 1) saved.first().displayName
        else "${saved.first().displayName} (+${saved.size - 1} lainnya)"
        return MediaStoreSaver.SavedFile(saved.first().uri, name, totalSize)
    }

    /**
     * Promote to a foreground service, but never let a denial kill the download.
     * On Android 12+ `startForegroundService()` can be refused when the OS considers
     * the app to be in the background (ForegroundServiceStartNotAllowedException);
     * in that case we simply keep downloading without the ongoing notification.
     */
    private suspend fun safeSetForeground(info: ForegroundInfo) {
        runCatching { setForeground(info) }
    }

    private data class ProgressTick(val fraction: Float, val eta: Long, val line: String)

    private fun formatEta(seconds: Long): String {
        if (seconds <= 0) return "—"
        val m = seconds / 60
        val s = seconds % 60
        return if (m > 0) "${m}m ${s}s" else "${s}s"
    }

    companion object {
        const val KEY_ID = "download_id"
        const val KEY_TITLE = "download_title"
        private val SPEED_REGEX = Regex("""at\s+([\d.]+\s?[KMG]?i?B/s)""")
    }
}
