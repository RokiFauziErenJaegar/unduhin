package id.langganin.unduhin.ui.home

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.LaunchedEffect
import coil.compose.AsyncImage
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import id.langganin.unduhin.domain.model.MediaFormat
import id.langganin.unduhin.domain.model.MediaInfo
import id.langganin.unduhin.ui.components.PlatformBadge
import id.langganin.unduhin.ui.components.ScreenPadding
import id.langganin.unduhin.ui.components.formatDuration
import id.langganin.unduhin.ui.formats.FormatSelectionSheet

/**
 * Layar utama: tempel tautan → "Lihat Media" → pratinjau → "Unduh".
 * Memilih format lewat [FormatSelectionSheet] bila diperlukan.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    initialUrl: String?,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Tautan yang masuk via share sheet hanya diterapkan sekali.
    LaunchedEffect(initialUrl) { viewModel.applySharedUrl(initialUrl) }

    // Minta izin notifikasi pada Android 13+ saat layar pertama tampil.
    NotificationPermissionRequester()

    // Tampilkan toast satu-kali lalu konsumsi agar tidak berulang.
    LaunchedEffect(state.toastMessage) {
        state.toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeToast()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Unduhin") },
                actions = {
                    IconButton(onClick = onOpenDownloads) {
                        Icon(Icons.Filled.Download, contentDescription = "Unduhan")
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "Pengaturan")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Tempel tautan video atau gambar, lalu unduh dalam sekali ketuk.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            UrlInput(
                url = state.url,
                onUrlChange = viewModel::onUrlChange,
            )

            if (state.platform.isSupported) {
                PlatformBadge(state.platform)
            }

            ResolveButton(
                enabled = state.canResolve,
                loading = state.phase == HomePhase.FETCHING,
                onClick = viewModel::resolve,
            )

            state.errorMessage?.let { message ->
                ErrorCard(message = message, onDismiss = viewModel::dismissError)
            }

            if (state.phase == HomePhase.READY && state.mediaInfo != null) {
                MediaPreview(
                    info = state.mediaInfo!!,
                    askFormat = state.askFormat,
                    defaultQuality = state.defaultQuality,
                    onDownload = viewModel::download,
                )
            }
        }
    }
}

/** Field URL dengan tombol Tempel (dari clipboard) & Clear. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UrlInput(
    url: String,
    onUrlChange: (String) -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    OutlinedTextField(
        value = url,
        onValueChange = onUrlChange,
        label = { Text("Tempel tautan di sini") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        trailingIcon = {
            Row {
                if (url.isNotEmpty()) {
                    IconButton(onClick = { onUrlChange("") }) {
                        Icon(Icons.Filled.Clear, contentDescription = "Hapus")
                    }
                }
                IconButton(onClick = {
                    clipboard.getText()?.text?.let { onUrlChange(it) }
                }) {
                    Icon(Icons.Filled.ContentPaste, contentDescription = "Tempel")
                }
            }
        },
    )
}

/** Tombol utama "Lihat Media" dengan indikator loading saat FETCHING. */
@Composable
private fun ResolveButton(
    enabled: Boolean,
    loading: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(Modifier.size(8.dp))
        }
        Text("Lihat Media")
    }
}

/** Kartu peringatan untuk pesan kesalahan, dengan tombol "Tutup". */
@Composable
private fun ErrorCard(
    message: String,
    onDismiss: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(4.dp))
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.End),
            ) {
                Text("Tutup")
            }
        }
    }
}

/**
 * Kartu pratinjau media siap unduh. Menentukan apakah perlu menampilkan
 * [FormatSelectionSheet] atau langsung mengunduh format default.
 */
@Composable
private fun MediaPreview(
    info: MediaInfo,
    askFormat: Boolean,
    defaultQuality: String,
    onDownload: (MediaFormat) -> Unit,
) {
    var showSheet by remember { mutableStateOf(false) }
    val needsPicker = askFormat || info.formats.size > 1

    Card(modifier = Modifier.fillMaxWidth()) {
        Column {
            // Thumbnail rasio 16:9 dengan fallback ikon.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f),
                contentAlignment = Alignment.Center,
            ) {
                if (info.thumbnailUrl != null) {
                    AsyncImage(
                        model = info.thumbnailUrl,
                        contentDescription = info.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Movie,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(48.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = info.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val subtitle = buildList {
                    info.uploader?.takeIf { it.isNotBlank() }?.let { add(it) }
                    formatDuration(info.durationSeconds).takeIf { it.isNotBlank() }?.let { add(it) }
                }.joinToString(" · ")
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        if (needsPicker) {
                            showSheet = true
                        } else {
                            // Pilih format default sesuai kualitas tersimpan, fallback ke yang pertama.
                            val chosen = info.formats.firstOrNull { it.label == defaultQuality }
                                ?: info.formats.firstOrNull()
                            chosen?.let(onDownload)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("Unduh")
                }
            }
        }
    }

    if (showSheet) {
        FormatSelectionSheet(
            info = info,
            onSelect = { format ->
                showSheet = false
                onDownload(format)
            },
            onDismiss = { showSheet = false },
        )
    }
}

/**
 * Minta izin POST_NOTIFICATIONS (Android 13+) saat layar pertama kali tampil.
 * Di bawah API 33 izin ini implisit, jadi tidak ada yang perlu diminta.
 */
@OptIn(ExperimentalPermissionsApi::class)
@Composable
private fun NotificationPermissionRequester() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val permission = rememberPermissionState(android.Manifest.permission.POST_NOTIFICATIONS)
        LaunchedEffect(Unit) {
            if (!permission.status.isGranted) {
                permission.launchPermissionRequest()
            }
        }
    }
}
