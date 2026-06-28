package id.langganin.unduhin.download

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.ForegroundInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Owns the two notification channels and builds the worker's foreground/result notices. */
@Singleton
class DownloadNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    init { createChannels() }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_PROGRESS,
                "Proses unduhan",
                NotificationManager.IMPORTANCE_LOW,
            ).apply { description = "Menampilkan progres unduhan yang sedang berjalan" },
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_DONE,
                "Unduhan selesai",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply { description = "Memberi tahu saat unduhan selesai atau gagal" },
        )
    }

    /** Foreground notification for an in-flight download. progress = 0..100, or null = indeterminate. */
    fun buildForegroundInfo(title: String, progress: Int?, contentText: String): ForegroundInfo {
        val notification = NotificationCompat.Builder(context, CHANNEL_PROGRESS)
            .setContentTitle(title)
            .setContentText(contentText)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(launchIntent())
            .apply {
                if (progress == null) setProgress(0, 0, true)
                else setProgress(100, progress.coerceIn(0, 100), false)
            }
            .build()

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(notificationIdFor(title), notification, foregroundType())
        } else {
            ForegroundInfo(notificationIdFor(title), notification)
        }
    }

    fun notifyComplete(id: String, title: String, success: Boolean, detail: String) {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        val n = NotificationCompat.Builder(context, CHANNEL_DONE)
            .setContentTitle(if (success) "✓ $title" else "✗ Gagal: $title")
            .setContentText(detail)
            .setStyle(NotificationCompat.BigTextStyle().bigText(detail))
            .setSmallIcon(
                if (success) android.R.drawable.stat_sys_download_done
                else android.R.drawable.stat_notify_error,
            )
            .setAutoCancel(true)
            .setContentIntent(launchIntent())
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(id.hashCode(), n)
        }
    }

    private fun launchIntent(): PendingIntent {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP }
        return PendingIntent.getActivity(
            context, 0, intent ?: Intent(),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun foregroundType(): Int =
        android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC

    private fun notificationIdFor(title: String): Int = 1000 + (title.hashCode() and 0xFFFF)

    companion object {
        const val CHANNEL_PROGRESS = "downloads_progress"
        const val CHANNEL_DONE = "downloads_done"
    }
}
