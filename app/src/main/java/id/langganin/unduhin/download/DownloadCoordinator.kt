package id.langganin.unduhin.download

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.workDataOf
import dagger.hilt.android.qualifiers.ApplicationContext
import id.langganin.unduhin.data.repository.DownloadRepository
import id.langganin.unduhin.data.settings.SettingsRepository
import id.langganin.unduhin.domain.extractor.MediaExtractor
import id.langganin.unduhin.domain.model.DownloadItem
import id.langganin.unduhin.domain.model.DownloadStatus
import id.langganin.unduhin.domain.model.MediaFormat
import id.langganin.unduhin.domain.model.MediaInfo
import kotlinx.coroutines.flow.first
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The public entry point the UI uses to start / stop downloads. Creates the Room row,
 * then hands the actual work to WorkManager so it survives the app being swiped away.
 */
@Singleton
class DownloadCoordinator @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repo: DownloadRepository,
    private val extractor: MediaExtractor,
    private val settings: SettingsRepository,
) {
    private val workManager = WorkManager.getInstance(context)

    /** Queue a brand-new download for the chosen [format]; returns its id. */
    suspend fun enqueue(info: MediaInfo, format: MediaFormat): String {
        val id = UUID.randomUUID().toString()
        repo.upsert(
            DownloadItem(
                id = id,
                sourceUrl = info.sourceUrl,
                platform = info.platform,
                title = info.title,
                thumbnailUrl = info.thumbnailUrl,
                formatId = format.formatId,
                formatLabel = format.label,
                type = format.type,
                status = DownloadStatus.QUEUED,
                progress = -1f,
                createdAt = System.currentTimeMillis(),
            ),
        )
        enqueueWork(id, info.title)
        return id
    }

    /** Re-run a failed / canceled item using the format it was created with. */
    suspend fun retry(id: String) {
        val item = repo.get(id) ?: return
        repo.updateProgress(id, DownloadStatus.QUEUED, -1f, null, null)
        enqueueWork(id, item.title)
    }

    fun cancel(id: String) {
        workManager.cancelUniqueWork(workName(id))
        extractor.cancel(id)
    }

    private suspend fun enqueueWork(id: String, title: String) {
        val prefs = settings.settings.first()
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (prefs.wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<DownloadWorker>()
            .setInputData(
                workDataOf(
                    DownloadWorker.KEY_ID to id,
                    DownloadWorker.KEY_TITLE to title,
                ),
            )
            .setConstraints(constraints)
            // Expedited work is granted the short-lived exemption needed to start a
            // foreground service on Android 12+, even moments after the user leaves the
            // app. Falls back to a normal job if the expedited quota is exhausted.
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .addTag(TAG)
            .build()

        // KEEP: tapping "unduh" twice on the same id won't spawn a duplicate worker.
        workManager.enqueueUniqueWork(workName(id), ExistingWorkPolicy.KEEP, request)
    }

    private fun workName(id: String) = "download_$id"

    companion object {
        const val TAG = "unduhin_download"
    }
}
