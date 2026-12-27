# ClockChip

Modul **LSPosed (Modern Xposed API 102)** untuk menghadirkan **25 gaya *status bar clock chip*** dengan *border* adaptif di HyperOS, lengkap dengan aplikasi pemilih dan pratinjau langsung.

## Tangkapan Layar
<p align="center">
<img src="docs/screenshots/daftar-style.jpg" width="250" alt="Daftar gaya">
<img src="docs/screenshots/status-bar.jpg" width="250" alt="Chip di status bar">
</p>

## Fitur Utama

- **25 gaya *clock chip* + Default (`Style 0`)** yang terbagi ke dalam beberapa keluarga layout: *bg-only*, jam bertumpuk (*stacked*), *pipe*, *dual accent* (dengan/tanpa detik), dan *split date*.
- **Border Adaptif otomatis:** Garis tepi chip berubah dari putih (saat latar gelap) menjadi gelap semi-transparan (saat membuka aplikasi/wallpaper putih) mengikuti perubahan `setTextColor` maupun `onDarkChanged`.
- **Live Apply tanpa reboot:** Pilihan gaya disimpan melalui `RemotePreferences` (`libxposed` API 102) dan langsung diterapkan di status bar saat diketuk dari aplikasi.
- **Pratinjau dalam aplikasi:** Termasuk sakelar pratinjau latar gelap dan latar putih sebelum memilih gaya.
- **Ringan & modern:** Dibangun dengan Android Views klasik (tanpa Jetpack Compose), memakai `staticScope=true` dan `exceptionMode=protective` tanpa peringatan *legacy* di LSPosed modern.

## Daftar Gaya Chip

| Kelompok | Nomor Style | Deskripsi Singkat |
| :--- | :--- | :--- |
| **Default** | `0` | Jam bawaan HyperOS tanpa chip |
| **Bg-Only** | `1, 2, 16, 19–23` | Background gradasi/solid/outline yang menempel langsung pada `MiuiClock` |
| **Stacked (`HH`/`mm`)** | `3, 18` | Jam bertumpuk presisi (`tnum`) + Hari & Tanggal (*SmoothOS* & varian *Dark*) |
| **Pipe** | `4, 6` | Pill gelap/merah dengan format `HH:mm \| dd MMM` |
| **Dual Accent** | `5, 24, 25` | Pill ganda *Material You Accent*; Style `24` & `25` menampilkan detik (`HH:mm:ss`) |
| **Split Date** | `7–15, 17` | Kombinasi pill/leaf jam + tanggal `EEE MMM dd` |

## Kebutuhan & Kompatibilitas

- **Android:** Minimal **Android 12 (API 31)** untuk dukungan warna dinamis `system_accent1` / `system_accent2`.
- **Framework:** LSPosed modern yang mendukung **`libxposed` API 102** (contoh teruji: **LSPosed 2.2.3 (7982)**). Versi LSPosed lawas belum dapat memuat modul ini karena `minApiVersion=102`.
- **Perangkat teruji:** **POCO F4** — **HyperOS 2 (Android 15 / API 35)**.
- **Versi HyperOS lain:** HyperOS 1, 3, atau 4 berpotensi tetap berjalan selama class `com.android.systemui.statusbar.views.MiuiClock` dan container `phone_status_bar_left_container` masih digunakan. Jika tidak cocok pada ROM tertentu, chip tidak akan tampil tanpa menyebabkan System UI *crash* (`exceptionMode=protective`).

## Cara Pasang

1. Unduh **`ClockChip-HyperOS`** terbaru dari tab **Releases** di repositori ini.
2. Instal APK, lalu buka **LSPosed Manager → Modul → ClockChip**.
3. Aktifkan modul dan pastikan scope **`System UI` (`com.android.systemui`)** tercentang.
4. *Reboot* perangkat (atau *restart* System UI).
5. Buka aplikasi **ClockChip** untuk memilih gaya chip dan mengatur fitur **Border Adaptif**.

## Cara Build dari Source

```bash
git clone https://github.com/smhrpol/ClockChip-HyperOS.git
cd ClockChip-HyperOS
./gradlew assembleDebug
```

Pada Windows, gunakan `gradlew.bat assembleDebug`. Untuk membuat APK rilis bertanda tangan, gunakan menu **Build → Generate Signed App Bundle or APK** di Android Studio dengan *keystore* sendiri.

## Struktur Ringkas Project

- `MainHook.kt` — Hook `libxposed` API 102 ke `MiuiClock` dan sinkronisasi `RemotePreferences`.
- `MainActivity.kt` — Antarmuka pemilih gaya, pratinjau langsung, dan koneksi `XposedServiceHelper`.
- `ClockStyleFactory.kt` — *Facade* pengarah `styleId` ke masing-masing builder.
- `style/` — Modul terpisah untuk model (`ClockStyleModels.kt`), katalog (`ClockStyleCatalog.kt`), helper drawable (`ClockDrawableHelper.kt`), kelompok layout (`BgOnlyClockStyles.kt`, `StackedClockStyles.kt`, `HorizontalClockStyles.kt`), dan renderer pratinjau (`ClockStylePreview.kt`).
- `META-INF/xposed/` — Metadata modul modern (`module.prop`, `java_init.list`, `scope.list`).

## Kredit & Referensi

- **SpiderMooon (`Clock_Style_HyperOS_A15.zip`)** — Inspirasi desain dan tata letak visual untuk variasi 25 gaya *clock chip*.
- Seluruh kode sumber Kotlin, integrasi `libxposed` API 102, UI aplikasi, fitur *border* adaptif, serta penyesuaian presisi dan warna ditulis ulang secara mandiri di repositori ini tanpa menyertakan file XML maupun `smali` asli dari paket referensi tersebut.
- Jika Anda merupakan pemilik karya referensi dan memiliki keberatan terhadap gaya tertentu, silakan buka *Issue* di repositori ini agar dapat disesuaikan atau dihapus.

## Lisensi

Proyek ini dirilis di bawah lisensi **GNU General Public License v3.0 (GPL-3.0)**. Lihat file [`LICENSE`](LICENSE) untuk ketentuan lengkap.

Copyright © 2026 **matduha** (`smhrpol`)