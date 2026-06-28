package id.langganin.unduhin.ui.formats

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.langganin.unduhin.domain.model.MediaFormat
import id.langganin.unduhin.domain.model.MediaInfo
import id.langganin.unduhin.domain.model.MediaType
import id.langganin.unduhin.ui.components.formatBytes

/**
 * Bottom sheet untuk memilih kualitas/format unduhan. Format dikelompokkan
 * berdasarkan [MediaType] (Video, Audio, Gambar) sesuai urutan terbaik → terburuk
 * yang sudah disiapkan oleh ekstraktor.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormatSelectionSheet(
    info: MediaInfo,
    onSelect: (MediaFormat) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        // Kelompokkan format sambil mempertahankan urutan: Video → Audio → Gambar.
        val grouped: List<Pair<MediaType, List<MediaFormat>>> =
            listOf(MediaType.VIDEO, MediaType.AUDIO, MediaType.IMAGE)
                .map { type -> type to info.formats.filter { it.type == type } }
                .filter { (_, list) -> list.isNotEmpty() }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            Text(
                text = "Pilih kualitas",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(8.dp))

            LazyColumn {
                grouped.forEachIndexed { index, (type, formats) ->
                    item(key = "header-$type") {
                        if (index > 0) {
                            Spacer(Modifier.height(8.dp))
                            HorizontalDivider()
                        }
                        Text(
                            text = groupTitle(type),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                        )
                    }
                    items(formats, key = { it.formatId }) { format ->
                        FormatRow(format = format, onClick = { onSelect(format) })
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Satu baris pilihan format: ikon + label tebal + detail kecil (resolusi · ukuran · catatan). */
@Composable
private fun FormatRow(
    format: MediaFormat,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = iconFor(format.type),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
        )
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = format.label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
            )
            val detail = buildFormatDetail(format)
            if (detail.isNotBlank()) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Susun baris detail kecil dari resolusi, ukuran berkas, dan catatan yt-dlp. */
private fun buildFormatDetail(format: MediaFormat): String {
    val parts = buildList {
        format.resolution?.takeIf { it.isNotBlank() }?.let { add(it) }
        formatBytes(format.fileSizeBytes).takeIf { it != "—" }?.let { add(it) }
        format.note?.takeIf { it.isNotBlank() }?.let { add(it) }
    }
    return parts.joinToString(" · ")
}

private fun groupTitle(type: MediaType): String = when (type) {
    MediaType.VIDEO -> "Video"
    MediaType.AUDIO -> "Audio"
    MediaType.IMAGE -> "Gambar"
}

private fun iconFor(type: MediaType): ImageVector = when (type) {
    MediaType.VIDEO -> Icons.Filled.Videocam
    MediaType.AUDIO -> Icons.Filled.MusicNote
    MediaType.IMAGE -> Icons.Filled.Image
}
