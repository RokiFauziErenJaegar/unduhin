package id.langganin.unduhin.ui.downloads

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Downloading
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import id.langganin.unduhin.domain.model.DownloadItem
import id.langganin.unduhin.domain.model.DownloadStatus
import id.langganin.unduhin.domain.model.MediaType
import id.langganin.unduhin.ui.components.EmptyState
import id.langganin.unduhin.ui.components.PlatformBadge
import id.langganin.unduhin.ui.components.formatBytes
import id.langganin.unduhin.ui.components.formatRelativeTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
    onBack: () -> Unit,
    viewModel: DownloadsViewModel = hiltViewModel(),
) {
    val active by viewModel.active.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()

    // Tab terpilih: 0 = Aktif, 1 = Riwayat.
    var selectedTab by remember { mutableIntStateOf(0) }
    // Dialog konfirmasi hapus seluruh riwayat.
    var showClearDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Unduhan") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showClearDialog = true }) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = "Hapus riwayat",
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Aktif (${active.size})") },
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Riwayat") },
                )
            }

            when (selectedTab) {
                0 -> ActiveTab(items = active, onCancel = viewModel::cancel)
                else -> HistoryTab(
                    items = history,
                    onRetry = viewModel::retry,
                    onDelete = viewModel::delete,
                )
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Hapus riwayat?") },
            text = { Text("Semua unduhan yang sudah selesai akan dihapus dari daftar. File yang sudah tersimpan tidak ikut terhapus.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearHistory()
                        showClearDialog = false
                    },
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Batal") }
            },
        )
    }
}

/* ----------------------------- Tab Aktif ----------------------------- */

@Composable
private fun ActiveTab(
    items: List<DownloadItem>,
    onCancel: (String) -> Unit,
) {
    if (items.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyState(
                title = "Belum ada unduhan aktif",
                subtitle = "Tempel tautan di Beranda untuk mulai",
                icon = Icons.Outlined.Downloading,
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(items, key = { it.id }) { item ->
            ActiveItemCard(item = item, onCancel = onCancel)
        }
    }
}

@Composable
private fun ActiveItemCard(
    item: DownloadItem,
    onCancel: (String) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        ),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Thumbnail(url = item.thumbnailUrl)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    PlatformBadge(platform = item.platform)
                }
                IconButton(onClick = { onCancel(item.id) }) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Batalkan",
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = activeStatusLabel(item.status),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(6.dp))

            if (item.isIndeterminate) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else {
                LinearProgressIndicator(
                    progress = { item.progress },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "${item.progressPercent}% • ${item.speedText ?: ""}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/* ---------------------------- Tab Riwayat ---------------------------- */

@Composable
private fun HistoryTab(
    items: List<DownloadItem>,
    onRetry: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    if (items.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyState(
                title = "Riwayat kosong",
                subtitle = "Unduhan yang selesai akan muncul di sini",
                icon = Icons.Outlined.History,
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(items, key = { it.id }) { item ->
            HistoryItemCard(item = item, onRetry = onRetry, onDelete = onDelete)
        }
    }
}

@Composable
private fun HistoryItemCard(
    item: DownloadItem,
    onRetry: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        ),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Thumbnail(url = item.thumbnailUrl)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    PlatformBadge(platform = item.platform)
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = historyStatusLabel(item.status),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = historyStatusColor(item.status),
                        )
                        Text(
                            text = " • ${formatBytes(item.fileSizeBytes)} • " +
                                formatRelativeTime(item.completedAt ?: item.createdAt),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = { onDelete(item.id) }) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Hapus",
                    )
                }
            }

            // Pesan kesalahan untuk unduhan yang gagal.
            if (item.status == DownloadStatus.FAILED && item.errorMessage != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = item.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when (item.status) {
                    DownloadStatus.COMPLETED -> {
                        FilledTonalButton(
                            onClick = { openFile(context, item) },
                            enabled = item.fileUri != null,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Buka")
                        }
                        OutlinedButton(
                            onClick = { shareFile(context, item) },
                            enabled = item.fileUri != null,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Bagikan")
                        }
                    }

                    DownloadStatus.FAILED, DownloadStatus.CANCELED -> {
                        FilledTonalButton(onClick = { onRetry(item.id) }) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Coba lagi")
                        }
                    }

                    else -> Unit
                }
            }
        }
    }
}

/* ----------------------------- Helpers ------------------------------ */

/** Thumbnail kecil dengan sudut membulat. */
@Composable
private fun Thumbnail(url: String?) {
    AsyncImage(
        model = url,
        contentDescription = null,
        modifier = Modifier
            .size(width = 96.dp, height = 64.dp)
            .clip(RoundedCornerShape(8.dp)),
        contentScale = ContentScale.Crop,
    )
}

/** Teks status Indonesia untuk unduhan aktif. */
private fun activeStatusLabel(status: DownloadStatus): String = when (status) {
    DownloadStatus.QUEUED -> "Antri"
    DownloadStatus.EXTRACTING -> "Menyiapkan…"
    DownloadStatus.DOWNLOADING -> "Mengunduh"
    DownloadStatus.PROCESSING -> "Memproses…"
    else -> ""
}

/** Teks status Indonesia untuk riwayat. */
private fun historyStatusLabel(status: DownloadStatus): String = when (status) {
    DownloadStatus.COMPLETED -> "Selesai"
    DownloadStatus.FAILED -> "Gagal"
    DownloadStatus.CANCELED -> "Dibatalkan"
    else -> ""
}

/** Warna sesuai status riwayat. */
@Composable
private fun historyStatusColor(status: DownloadStatus): Color = when (status) {
    DownloadStatus.COMPLETED -> MaterialTheme.colorScheme.primary
    DownloadStatus.FAILED -> MaterialTheme.colorScheme.error
    DownloadStatus.CANCELED -> MaterialTheme.colorScheme.onSurfaceVariant
    else -> MaterialTheme.colorScheme.onSurface
}

/** MIME type sesuai jenis media. */
private fun mimeForType(type: MediaType): String = when (type) {
    MediaType.VIDEO -> "video/*"
    MediaType.AUDIO -> "audio/*"
    MediaType.IMAGE -> "image/*"
}

/** Buka file hasil unduhan dengan aplikasi pemutar/penampil. */
private fun openFile(context: android.content.Context, item: DownloadItem) {
    val uri = item.fileUri ?: return
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(uri), mimeForType(item.type))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

/** Bagikan file hasil unduhan via sheet berbagi. */
private fun shareFile(context: android.content.Context, item: DownloadItem) {
    val uri = item.fileUri ?: return
    runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeForType(item.type)
            putExtra(Intent.EXTRA_STREAM, Uri.parse(uri))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, "Bagikan via").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }
}
