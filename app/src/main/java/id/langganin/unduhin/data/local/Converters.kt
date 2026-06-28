package id.langganin.unduhin.data.local

import androidx.room.TypeConverter
import id.langganin.unduhin.domain.model.DownloadStatus
import id.langganin.unduhin.domain.model.MediaPlatform
import id.langganin.unduhin.domain.model.MediaType

/** Persist our enums as their stable names so reordering never corrupts old rows. */
class Converters {
    @TypeConverter fun platformToString(p: MediaPlatform): String = p.name
    @TypeConverter fun stringToPlatform(s: String): MediaPlatform =
        runCatching { MediaPlatform.valueOf(s) }.getOrDefault(MediaPlatform.UNKNOWN)

    @TypeConverter fun typeToString(t: MediaType): String = t.name
    @TypeConverter fun stringToType(s: String): MediaType =
        runCatching { MediaType.valueOf(s) }.getOrDefault(MediaType.VIDEO)

    @TypeConverter fun statusToString(s: DownloadStatus): String = s.name
    @TypeConverter fun stringToStatus(s: String): DownloadStatus =
        runCatching { DownloadStatus.valueOf(s) }.getOrDefault(DownloadStatus.FAILED)
}
