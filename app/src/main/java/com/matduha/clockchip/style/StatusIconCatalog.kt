/**
 * Katalog metadata gaya untuk ikon status bar sisi kanan (Baterai, Wi-Fi, dan Sinyal).
 * Setiap kategori memiliki opsi `Default` (id = 0) di urutan pertama, diikuti 5 variasi
 * gaya sesuai rancangan UI (Kapsul, Garis tipis, Titik, Cincin, Mint).
 */
package com.matduha.clockchip.style

/**
 * Jenis ikon status bar sisi kanan yang memiliki pratinjau tersendiri.
 */
enum class StatusIconType {
    BATERAI,
    WIFI,
    SINYAL
}

/**
 * Model metadata satu opsi gaya ikon status bar.
 */
data class StatusIconStyleInfo(
    val id: Int,
    val title: String,
    val desc: String
)

object StatusIconCatalog {

    const val STYLE_DEFAULT = 0
    const val STYLE_CAPSULE = 1
    const val STYLE_THIN_LINE = 2
    const val STYLE_DOTS = 3
    const val STYLE_RING = 4
    const val STYLE_MINT = 5

    // 9 gaya baterai tambahan karya sendiri (ID 6..14)
    const val STYLE_EXTRA_SEGMENTS = 6
    const val STYLE_EXTRA_HEXAGON = 7
    const val STYLE_EXTRA_HALF_RING = 8
    const val STYLE_EXTRA_UNDERLINE = 9
    const val STYLE_EXTRA_LEAF = 10
    const val STYLE_EXTRA_NUMBER_BOX = 11
    const val STYLE_EXTRA_FILLED_BATTERY = 12
    const val STYLE_EXTRA_FILLED_CIRCLE = 13
    const val STYLE_EXTRA_FLASH = 14

    // Paket 12 gaya "Daviinciii Baterai" (Request dari @DaViinciii)
    const val STYLE_DAV_CLASSIC = 101
    const val STYLE_DAV_PILL = 102
    const val STYLE_DAV_SPLIT = 103
    const val STYLE_DAV_DUAL_BAR = 104
    const val STYLE_DAV_HATCH = 105
    const val STYLE_DAV_SEGMENTS = 106
    const val STYLE_DAV_SOLID = 107
    const val STYLE_DAV_CHAMFER = 108
    const val STYLE_DAV_RING = 109
    const val STYLE_DAV_VERTICAL = 110
    const val STYLE_DAV_VERT_CAPSULE = 111
    const val STYLE_DAV_DUAL_RING = 112

    val DAVIINCIII_BATTERY_STYLES: List<StatusIconStyleInfo> = listOf(
        StatusIconStyleInfo(STYLE_DAV_CLASSIC, "Klasik", "Bodi klasik sudut membulat"),
        StatusIconStyleInfo(STYLE_DAV_PILL, "Pil", "Kapsul membulat tanpa tonjolan"),
        StatusIconStyleInfo(STYLE_DAV_SPLIT, "Belah", "Dua bilik daya kiri dan kanan"),
        StatusIconStyleInfo(STYLE_DAV_DUAL_BAR, "Dua garis", "Dua bilah horizontal bertingkat"),
        StatusIconStyleInfo(STYLE_DAV_HATCH, "Arsir", "Isi baterai berarsir diagonal"),
        StatusIconStyleInfo(STYLE_DAV_SEGMENTS, "Ruas", "Lima balok indikator vertikal"),
        StatusIconStyleInfo(STYLE_DAV_SOLID, "Padat", "Bodi penuh berlatar transparan"),
        StatusIconStyleInfo(STYLE_DAV_CHAMFER, "Potong", "Bodi bersudut potong miring"),
        StatusIconStyleInfo(STYLE_DAV_RING, "Cincin", "Lingkaran cincin progres daya"),
        StatusIconStyleInfo(STYLE_DAV_VERTICAL, "Tegak", "Baterai berdiri vertikal"),
        StatusIconStyleInfo(STYLE_DAV_VERT_CAPSULE, "Kapsul tegak", "Kapsul berdiri vertikal"),
        StatusIconStyleInfo(STYLE_DAV_DUAL_RING, "Cincin ganda", "Dua cincin konsentris ganda")
    )

    fun isDaviinciiiBatteryStyle(styleId: Int): Boolean =
        styleId in STYLE_DAV_CLASSIC..STYLE_DAV_DUAL_RING

    private val BATTERY_STYLES: List<StatusIconStyleInfo> = listOf(
        StatusIconStyleInfo(STYLE_DEFAULT, "Default", "Baterai bawaan HyperOS standar"),
        StatusIconStyleInfo(STYLE_CAPSULE, "Kapsul", "Pil kapsul membulat dengan indikator isi"),
        StatusIconStyleInfo(STYLE_THIN_LINE, "Garis tipis", "Kerangka garis tipis minimalis"),
        StatusIconStyleInfo(STYLE_DOTS, "Titik", "Deretan titik indikator daya"),
        StatusIconStyleInfo(STYLE_RING, "Cincin", "Lingkaran cincin progres daya"),
        StatusIconStyleInfo(STYLE_MINT, "Mint", "Kapsul aksen hijau mint #63E0A6")
    )

    private val WIFI_STYLES: List<StatusIconStyleInfo> = listOf(
        StatusIconStyleInfo(STYLE_DEFAULT, "Default", "Ikon Wi-Fi bawaan HyperOS standar"),
        StatusIconStyleInfo(STYLE_CAPSULE, "Kapsul", "Ikon Wi-Fi di dalam kapsul lembut"),
        StatusIconStyleInfo(STYLE_THIN_LINE, "Garis tipis", "Busur gelombang Wi-Fi bergaris tipis"),
        StatusIconStyleInfo(STYLE_DOTS, "Titik", "Indikator kekuatan Wi-Fi bertitik"),
        StatusIconStyleInfo(STYLE_RING, "Cincin", "Cincin konsentris sinyal Wi-Fi"),
        StatusIconStyleInfo(STYLE_MINT, "Mint", "Gelombang Wi-Fi aksen hijau mint #63E0A6")
    )

    private val SIGNAL_STYLES: List<StatusIconStyleInfo> = listOf(
        StatusIconStyleInfo(STYLE_DEFAULT, "Default", "Batang sinyal bawaan HyperOS standar"),
        StatusIconStyleInfo(STYLE_CAPSULE, "Kapsul", "Batang sinyal di dalam kapsul lembut"),
        StatusIconStyleInfo(STYLE_THIN_LINE, "Garis tipis", "Batang sinyal vertikal bergaris tipis"),
        StatusIconStyleInfo(STYLE_DOTS, "Titik", "Deretan titik kekuatan sinyal seluler"),
        StatusIconStyleInfo(STYLE_RING, "Cincin", "Indikator cincin sinyal seluler"),
        StatusIconStyleInfo(STYLE_MINT, "Mint", "Batang sinyal aksen hijau mint #63E0A6")
    )

    val EXTRA_BATTERY_STYLES: List<StatusIconStyleInfo> = listOf(
        StatusIconStyleInfo(STYLE_EXTRA_SEGMENTS, "Segmen", "Lima balok kapsul vertikal tanpa bingkai"),
        StatusIconStyleInfo(STYLE_EXTRA_HEXAGON, "Heksagon", "Segi enam mendatar dengan angka tengah"),
        StatusIconStyleInfo(STYLE_EXTRA_HALF_RING, "Setengah cincin", "Busur kubah 180° dengan angka di bawah"),
        StatusIconStyleInfo(STYLE_EXTRA_UNDERLINE, "Garis bawah", "Teks persen di atas bilah progres tipis"),
        StatusIconStyleInfo(STYLE_EXTRA_LEAF, "Daun", "Siluet daun organik dengan angka tengah"),
        StatusIconStyleInfo(STYLE_EXTRA_NUMBER_BOX, "Kotak angka", "Kotak baterai bertepi tebal dengan angka"),
        StatusIconStyleInfo(STYLE_EXTRA_FILLED_BATTERY, "Baterai isi", "Baterai horizontal berisi penuh dengan angka"),
        StatusIconStyleInfo(STYLE_EXTRA_FILLED_CIRCLE, "Lingkaran isi", "Cincin progres melingkar dengan angka rapat"),
        StatusIconStyleInfo(STYLE_EXTRA_FLASH, "Kilat", "Pil solid kontras tinggi dengan petir saat cas")
    )

    fun isExtraBatteryStyle(styleId: Int): Boolean =
        styleId in STYLE_EXTRA_SEGMENTS..STYLE_EXTRA_FLASH

    /**
     * Mengembalikan daftar 6 opsi gaya utama (Default + 5 variasi) sesuai [type].
     */
    fun stylesFor(type: StatusIconType): List<StatusIconStyleInfo> = when (type) {
        StatusIconType.BATERAI -> BATTERY_STYLES
        StatusIconType.WIFI -> WIFI_STYLES
        StatusIconType.SINYAL -> SIGNAL_STYLES
    }

    /**
     * Mencari metadata gaya berdasarkan [type] dan [styleId] (mencakup 0..5, 6..14, dan 101..112 untuk Baterai).
     */
    fun findStyleById(type: StatusIconType, styleId: Int): StatusIconStyleInfo? {
        stylesFor(type).firstOrNull { it.id == styleId }?.let { return it }
        if (type == StatusIconType.BATERAI) {
            EXTRA_BATTERY_STYLES.firstOrNull { it.id == styleId }?.let { return it }
            DAVIINCIII_BATTERY_STYLES.firstOrNull { it.id == styleId }?.let { return it }
        }
        return null
    }
}
