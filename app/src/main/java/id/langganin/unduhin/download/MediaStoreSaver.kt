package id.langganin.unduhin.download

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import dagger.hilt.android.qualifiers.ApplicationContext
import id.langganin.unduhin.domain.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Publishes a staged file into the system MediaStore so it appears in Gallery / Music.
 *
 * Uses the modern, permission-free MediaStore insert on API 29+, and falls back to the
 * legacy public-directory + media-scan path on API 24-28 (which is why those API levels
 * still request WRITE_EXTERNAL_STORAGE in the manifest).
 */
@Singleton
class MediaStoreSaver @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    data class SavedFile(val uri: String, val displayName: String, val sizeBytes: Long)

    private val subDir = "Unduhin"

    suspend fun save(file: File, type: MediaType): SavedFile = withContext(Dispatchers.IO) {
        val displayName = file.name
        val mime = mimeFor(file.extension.lowercase())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveScoped(file, type, displayName, mime)
        } else {
            saveLegacy(file, type, displayName, mime)
        }
    }

    private fun saveScoped(file: File, type: MediaType, name: String, mime: String): SavedFile {
        val collection = when (type) {
            MediaType.VIDEO -> MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            MediaType.AUDIO -> MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            MediaType.IMAGE -> MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        }
        val relPath = "${relativeRoot(type)}/$subDir"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri: Uri = resolver.insert(collection, values)
            ?: error("Gagal membuat entri MediaStore")

        resolver.openOutputStream(uri).use { out ->
            requireNotNull(out) { "OutputStream null untuk $uri" }
            file.inputStream().use { it.copyTo(out) }
        }
        values.clear()
        values.put(MediaStore.MediaColumns.IS_PENDING, 0)
        resolver.update(uri, values, null, null)

        return SavedFile(uri.toString(), name, file.length())
    }

    private fun saveLegacy(file: File, type: MediaType, name: String, mime: String): SavedFile {
        @Suppress("DEPRECATION")
        val root = Environment.getExternalStoragePublicDirectory(legacyRoot(type))
        val dir = File(root, subDir).apply { mkdirs() }
        val dest = File(dir, name)
        file.inputStream().use { input -> dest.outputStream().use { input.copyTo(it) } }
        MediaScannerConnection.scanFile(context, arrayOf(dest.absolutePath), arrayOf(mime), null)
        return SavedFile(Uri.fromFile(dest).toString(), name, dest.length())
    }

    private fun relativeRoot(type: MediaType): String = when (type) {
        MediaType.VIDEO -> Environment.DIRECTORY_MOVIES
        MediaType.AUDIO -> Environment.DIRECTORY_MUSIC
        MediaType.IMAGE -> Environment.DIRECTORY_PICTURES
    }

    private fun legacyRoot(type: MediaType): String = relativeRoot(type)

    private fun mimeFor(ext: String): String = when (ext) {
        "mp4" -> "video/mp4"
        "webm" -> "video/webm"
        "mkv" -> "video/x-matroska"
        "mov" -> "video/quicktime"
        "mp3" -> "audio/mpeg"
        "m4a" -> "audio/mp4"
        "opus", "ogg" -> "audio/ogg"
        "aac" -> "audio/aac"
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "heic", "heif" -> "image/heif"
        else -> "application/octet-stream"
    }
}
