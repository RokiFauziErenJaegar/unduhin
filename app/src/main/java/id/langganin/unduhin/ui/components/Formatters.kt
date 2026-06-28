package id.langganin.unduhin.ui.components

import java.util.Locale
import kotlin.math.abs

/** Human-readable byte size, e.g. 12.4 MB. Returns "—" when unknown. */
fun formatBytes(bytes: Long?): String {
    if (bytes == null || bytes <= 0) return "—"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var i = 0
    while (value >= 1024 && i < units.lastIndex) {
        value /= 1024; i++
    }
    return String.format(Locale.US, if (i == 0) "%.0f %s" else "%.1f %s", value, units[i])
}

/** Seconds → "1:02:03" / "4:05". Returns "" when unknown. */
fun formatDuration(seconds: Long?): String {
    if (seconds == null || seconds <= 0) return ""
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%d:%02d", m, s)
}

/** Coarse "x menit lalu" style relative time in Indonesian. */
fun formatRelativeTime(epochMillis: Long, now: Long = System.currentTimeMillis()): String {
    val diff = abs(now - epochMillis)
    val minutes = diff / 60_000
    val hours = diff / 3_600_000
    val days = diff / 86_400_000
    return when {
        minutes < 1 -> "baru saja"
        minutes < 60 -> "$minutes menit lalu"
        hours < 24 -> "$hours jam lalu"
        days < 7 -> "$days hari lalu"
        else -> "${days / 7} minggu lalu"
    }
}
