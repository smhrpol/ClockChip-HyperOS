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

    /**
     * Mengembalikan daftar 6 opsi gaya (Default + 5 variasi) sesuai [type].
     */
    fun stylesFor(type: StatusIconType): List<StatusIconStyleInfo> = when (type) {
        StatusIconType.BATERAI -> BATTERY_STYLES
        StatusIconType.WIFI -> WIFI_STYLES
        StatusIconType.SINYAL -> SIGNAL_STYLES
    }
}
