# Unduhin — Pengunduh Video & Gambar (YouTube · Facebook · Instagram)

> Tempel sebuah tautan, pilih kualitas, lalu simpan ke galeri. Sesederhana itu.

**Unduhin** adalah aplikasi Android untuk mengunduh media dari sebuah link:
**video** dari YouTube, Facebook, dan Instagram, serta **gambar** (foto / carousel)
dari Instagram. Cukup tempel URL — atau bagikan langsung dari aplikasi sumber lewat
*share sheet* — dan Unduhin akan mengurai tautan tersebut, menampilkan thumbnail,
durasi, serta daftar kualitas yang tersedia, lalu mengunduhnya di latar belakang.

Mesin pengunduh di baliknya adalah **yt-dlp + ffmpeg** (via
[`youtubedl-android`](https://github.com/yausername/youtubedl-android)), sehingga
dukungan format mengikuti kemampuan yt-dlp yang sesungguhnya.

---

## ✨ Fitur

| Fitur | Keterangan |
|------|------------|
| **Tempel tautan** | Tempel URL secara manual di layar Beranda. |
| **Share sheet** | Bagikan tautan dari YouTube / Facebook / Instagram langsung ke Unduhin; tautan otomatis terisi & diuraikan. |
| **Auto-clipboard** | Bila tersedia tautan media di papan klip, Unduhin menawarkannya otomatis saat dibuka *(dapat dimatikan)*. |
| **Pilih kualitas** | Pilih resolusi/format video (mis. 1080p, 720p) atau biarkan **"Terbaik (otomatis)"**. |
| **Audio MP3** | Ekstrak audio saja menjadi berkas MP3. |
| **Gambar Instagram** | Unduh foto tunggal maupun *carousel* dari postingan Instagram. |
| **Antrian + progres** | Beberapa unduhan berjalan paralel; progres tampil di notifikasi & layar Unduhan. |
| **Riwayat** | Daftar unduhan tersimpan (Room) lengkap dengan status & waktu relatif ("3 menit lalu"). |
| **Simpan ke galeri** | Hasil unduhan dimasukkan ke galeri/Foto via **MediaStore** *(dapat dimatikan)*. |
| **Tema gelap/terang + Material You** | Mengikuti sistem, atau paksa terang/gelap; warna dinamis **Material You** di Android 12+. |
| **Multi-bahasa** | UI Bahasa Indonesia (default) dengan sumber daya `values-en/` untuk Inggris. |
| **Perbarui mesin** | Perbarui biner **yt-dlp** dari dalam aplikasi tanpa menunggu rilis baru. |
| **Wi-Fi only** | Batasi unduhan hanya saat terhubung Wi-Fi untuk menghemat kuota. |

---

## 🏗️ Arsitektur

Unduhin memakai **MVVM** di atas Jetpack Compose, dengan lapisan *domain* yang
bersih dan mesin unduhan yang dipisah ke `WorkManager`.

```
┌─────────────────────────────────────────────────────────────┐
│  UI  ·  Jetpack Compose (Material 3) + MVVM                  │
│  ui.home · ui.downloads · ui.settings · ui.formats          │
│  ui.components · ui.navigation · ui.theme                   │
│                  │  StateFlow (collectAsStateWithLifecycle)  │
│                  ▼                                           │
│  ViewModel  ·  HomeViewModel / DownloadsViewModel /         │
│                SettingsViewModel   (Hilt + hiltViewModel())  │
└──────────────────────────┬──────────────────────────────────┘
                           │
┌──────────────────────────▼──────────────────────────────────┐
│  DOMAIN  ·  domain.extractor + domain.model                 │
│  PlatformDetector → MediaExtractor (YtDlpExtractor)         │
│  MediaInfo · MediaFormat · DownloadRequest · MediaPlatform  │
└──────────────────────────┬──────────────────────────────────┘
                           │
┌──────────────────────────▼──────────────────────────────────┐
│  ENGINE  ·  youtubedl-android  (yt-dlp + ffmpeg + aria2c)    │
│  download.DownloadCoordinator → DownloadWorker (WorkManager) │
│  DownloadNotifier (progres notifikasi)                      │
└──────────────────────────┬──────────────────────────────────┘
                           │
┌──────────────────────────▼──────────────────────────────────┐
│  DATA / PLATFORM                                            │
│  MediaStoreSaver → MediaStore (galeri)                      │
│  Room (data.local: AppDatabase/DownloadDao) → riwayat       │
│  DataStore (data.settings) → preferensi                     │
│  Hilt (di.DataModule / di.BindingsModule) → DI keseluruhan  │
└─────────────────────────────────────────────────────────────┘
```

**Paket utama** di `id.langganin.unduhin`:

| Paket | Isi |
|-------|-----|
| `ui.home` / `ui.downloads` / `ui.settings` / `ui.formats` | Layar Compose + ViewModel-nya. |
| `ui.components` | `PlatformBadge`, `EmptyState`, `platformColor`, `formatBytes`, `formatDuration`, `formatRelativeTime`. |
| `ui.navigation` | `AppNavHost`, `Routes`. |
| `ui.theme` | `UnduhinTheme`, palet warna & tipografi. |
| `domain.extractor` | `PlatformDetector`, `MediaExtractor`, `YtDlpExtractor`. |
| `domain.model` | `MediaPlatform`, `MediaType`, `MediaFormat`, `MediaInfo`, `DownloadItem`, `DownloadRequest`, `DownloadStatus`. |
| `data.repository` | `DownloadRepository(Impl)`. |
| `data.local` | Room: `AppDatabase`, `DownloadDao`, `DownloadEntity`, `Converters`. |
| `data.settings` | `AppSettings`, `SettingsRepository(Impl)` (DataStore). |
| `download` | `DownloadCoordinator`, `DownloadWorker`, `DownloadNotifier`, `MediaStoreSaver`. |
| `di` | Modul Hilt (`DataModule`, `BindingsModule`). |

---

## 🧱 Tech stack

| Kategori | Teknologi |
|----------|-----------|
| Bahasa | Kotlin 2.0.20 |
| UI | Jetpack Compose + Material 3 (Compose BOM 2024.09), Material You |
| Pola | MVVM + StateFlow |
| Navigasi | Navigation Compose |
| DI | Hilt (Dagger) + `hilt-navigation-compose` + `hilt-work` |
| Persistensi | Room (riwayat) · DataStore Preferences (setelan) |
| Background | WorkManager (unduhan + notifikasi progres) |
| Penyimpanan media | MediaStore (galeri / scoped storage) |
| Gambar | Coil (`AsyncImage`) |
| Izin | Accompanist Permissions |
| Serialisasi/async | kotlinx.serialization · Coroutines |
| **Mesin unduh** | **youtubedl-android 0.17.4** (yt-dlp + ffmpeg + aria2c) |
| Build | AGP 8.5.2 · KSP · Gradle 8.9 |
| SDK | minSdk 24 · targetSdk/compileSdk 34 · Java 17 |

---

## 🔨 Cara build (lokal)

### A. Android Studio (paling mudah)

1. Buka proyek di **Android Studio Hedgehog (2023.1.1) atau lebih baru**.
2. Tunggu **Gradle Sync** selesai (dependensi & wrapper diunduh otomatis).
3. Pilih konfigurasi **app**, lalu **Run** ke emulator/perangkat.

> Saat pertama dibuka, Android Studio otomatis membuat berkas
> `gradle/wrapper/gradle-wrapper.jar`, sehingga `./gradlew` siap dipakai.

### B. Command line

```bash
# Jika gradle-wrapper.jar belum ada, buat wrapper-nya dulu
# (butuh Gradle 8.9 terpasang di sistem):
gradle wrapper --gradle-version 8.9

# Build APK debug:
./gradlew assembleDebug          # Windows: gradlew.bat assembleDebug
```

APK hasil build ada di:

```
app/build/outputs/apk/debug/        # build debug (per-ABI + universal)
app/build/outputs/apk/release/      # build release
```

> **Catatan ukuran APK:** karena memaketkan Python + ffmpeg native,
> APK universal cukup besar (**±80–150 MB**). Proyek ini sudah mengaktifkan
> **ABI split** (`armeabi-v7a`, `arm64-v8a`, `x86_64`), jadi APK per-ABI jauh
> lebih kecil — pilih yang sesuai perangkatmu.

---

## 🤖 Dapatkan APK lewat GitHub Actions

Tak ingin build lokal? Setiap `push` akan memicu workflow
[`.github/workflows/build.yml`](.github/workflows/build.yml) yang membangun APK
debug yang siap dipasang.

1. Buka tab **Actions** di repositori GitHub.
2. Pilih jalannya workflow **"Build APK"** (atau jalankan manual via
   **Run workflow** — tersedia berkat `workflow_dispatch`).
3. Setelah hijau, unduh artifact bernama **`unduhin-apk`** di bagian bawah
   ringkasan run, lalu *extract* dan pasang `.apk`-nya di perangkat.

> Build pertama agak lama karena mengunduh dependensi besar
> (terutama youtubedl-android beserta biner yt-dlp/ffmpeg).
> Workflow memakai Gradle 8.9 yang disediakan langsung di PATH, jadi
> **tidak butuh** `gradle-wrapper.jar` di repo.

---

## 🍪 Konten privat / dibatasi usia (lanjutan)

Untuk postingan **Instagram privat** atau video **YouTube yang dibatasi usia**,
yt-dlp memerlukan cookies sesi login. Impor berkas **`cookies.txt`** (format
Netscape) ke `filesDir` aplikasi; ekstraktor akan menggunakannya secara otomatis.
Ini fitur lanjutan — gunakan hanya untuk akun milikmu sendiri.

---

## ⚖️ Disclaimer hukum

Unduhin disediakan **hanya** untuk mengunduh konten yang **berhak** kamu unduh —
misalnya karya milikmu sendiri, konten berlisensi terbuka, atau materi yang
diizinkan pembuatnya. **Hormati hak cipta serta Ketentuan Layanan (ToS)** YouTube,
Facebook, dan Instagram. Kamu sepenuhnya bertanggung jawab atas cara penggunaan
aplikasi ini. Pengembang tidak bertanggung jawab atas penyalahgunaan atau
pelanggaran hukum/ToS yang dilakukan pengguna.

---

## 🗺️ Roadmap

- [ ] Unduhan playlist / batch banyak tautan sekaligus.
- [ ] Subtitle/CC dan pemilihan bahasa audio.
- [ ] Pemangkasan (trim) video sebelum disimpan.
- [ ] Dukungan platform tambahan (TikTok, X/Twitter).
- [ ] Pengaturan folder tujuan kustom.
- [ ] Impor `cookies.txt` lewat UI (bukan manual ke filesDir).

---

*Unduhin · `id.langganin.unduhin` · dibuat dengan Kotlin + Jetpack Compose.*
