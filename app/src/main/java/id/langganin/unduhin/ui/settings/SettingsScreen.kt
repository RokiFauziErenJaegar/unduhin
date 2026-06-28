package id.langganin.unduhin.ui.settings

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.langganin.unduhin.data.settings.ThemeMode

/** Daftar pilihan kualitas default unduhan. */
private val QUALITY_OPTIONS = listOf(
    "Terbaik (otomatis)",
    "1080p",
    "720p",
    "480p",
    "360p",
    "Audio saja · MP3",
)

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.state.collectAsStateWithLifecycle()
    val engineVersion by viewModel.engineVersion.collectAsStateWithLifecycle()
    val updating by viewModel.isUpdatingEngine.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    // Tampilkan pesan satu kali lalu konsumsi agar tidak berulang.
    LaunchedEffect(message) {
        val msg = message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeMessage()
    }

    Scaffold(
        topBar = { SettingsTopBar(onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            // ---------- Grup Tampilan ----------
            item { SettingsGroup(title = "Tampilan") }
            item {
                ThemeChooser(
                    current = settings.themeMode,
                    onSelect = viewModel::setTheme,
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                item {
                    SettingsSwitch(
                        title = "Warna dinamis (Material You)",
                        subtitle = "Selaraskan warna aplikasi dengan wallpaper sistem.",
                        checked = settings.dynamicColor,
                        onCheckedChange = viewModel::setDynamicColor,
                    )
                }
            }

            // ---------- Grup Unduhan ----------
            item { SettingsGroup(title = "Unduhan") }
            item {
                QualityDropdown(
                    selected = settings.defaultVideoQuality,
                    onSelect = viewModel::setDefaultQuality,
                )
            }
            item {
                SettingsSwitch(
                    title = "Selalu tanya format",
                    subtitle = "Tampilkan pilihan format setiap kali mengunduh.",
                    checked = settings.askFormatEveryTime,
                    onCheckedChange = viewModel::setAskFormat,
                )
            }
            item {
                SettingsSwitch(
                    title = "Simpan ke Galeri",
                    subtitle = "Hasil unduhan muncul di galeri foto/video.",
                    checked = settings.saveToGallery,
                    onCheckedChange = viewModel::setSaveToGallery,
                )
            }
            item {
                SettingsSwitch(
                    title = "Hanya unduh via Wi-Fi",
                    subtitle = "Hindari penggunaan kuota data seluler.",
                    checked = settings.wifiOnly,
                    onCheckedChange = viewModel::setWifiOnly,
                )
            }
            item {
                SettingsSwitch(
                    title = "Tempel otomatis dari clipboard",
                    subtitle = "Isi tautan otomatis saat membuka aplikasi.",
                    checked = settings.autoPasteFromClipboard,
                    onCheckedChange = viewModel::setAutoPaste,
                )
            }
            item {
                ConcurrentStepper(
                    value = settings.maxConcurrentDownloads,
                    onValueChange = viewModel::setMaxConcurrent,
                )
            }

            // ---------- Grup Mesin Unduh ----------
            item { SettingsGroup(title = "Mesin Unduh") }
            item {
                EngineSection(
                    engineVersion = engineVersion,
                    updating = updating,
                    onUpdate = viewModel::updateEngine,
                )
            }

            // ---------- Grup Tentang ----------
            item { SettingsGroup(title = "Tentang") }
            item { AboutSection() }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsTopBar(onBack: () -> Unit) {
    TopAppBar(
        title = { Text("Pengaturan") },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                )
            }
        },
    )
}

/** Judul kelompok pengaturan. */
@Composable
private fun SettingsGroup(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 4.dp),
    )
}

/** Baris pengaturan dengan judul, subjudul, dan switch. */
@Composable
private fun SettingsSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** Pemilih tema dengan 3 opsi tersegmentasi. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeChooser(
    current: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
) {
    val options = listOf(
        ThemeMode.SYSTEM to "Sistem",
        ThemeMode.LIGHT to "Terang",
        ThemeMode.DARK to "Gelap",
    )
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        options.forEachIndexed { index, (mode, label) ->
            SegmentedButton(
                selected = current == mode,
                onClick = { onSelect(mode) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
            ) {
                Text(label)
            }
        }
    }
}

/** Dropdown untuk memilih kualitas default unduhan. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QualityDropdown(
    selected: String,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text("Kualitas default") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            QUALITY_OPTIONS.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                )
            }
        }
    }
}

/** Stepper -/+ untuk jumlah maksimum unduhan paralel (1..5). */
@Composable
private fun ConcurrentStepper(
    value: Int,
    onValueChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = "Maks unduhan paralel", style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Jumlah berkas yang diunduh bersamaan.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        FilledTonalIconButton(
            onClick = { if (value > 1) onValueChange(value - 1) },
            enabled = value > 1,
        ) {
            Icon(Icons.Filled.Remove, contentDescription = "Kurangi")
        }
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier
                .width(40.dp)
                .padding(horizontal = 4.dp),
            textAlign = TextAlign.Center,
        )
        FilledTonalIconButton(
            onClick = { if (value < 5) onValueChange(value + 1) },
            enabled = value < 5,
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Tambah")
        }
    }
}

/** Bagian versi mesin yt-dlp & tombol perbarui. */
@Composable
private fun EngineSection(
    engineVersion: String?,
    updating: Boolean,
    onUpdate: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            text = "Versi yt-dlp: ${engineVersion ?: "memuat…"}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onUpdate,
            enabled = !updating,
        ) {
            if (updating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(Modifier.width(10.dp))
                Text("Memperbarui…")
            } else {
                Text("Perbarui mesin")
            }
        }
    }
}

/** Bagian tentang aplikasi & disclaimer hak cipta. */
@Composable
private fun AboutSection() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "Unduhin v1.0.0",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "Pengunduh video & gambar dari YouTube, Facebook, dan Instagram lewat tautan.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        Text(
            text = "Gunakan hanya untuk konten yang Anda miliki haknya atau yang diizinkan. " +
                "Hormati hak cipta & ketentuan layanan tiap platform.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
