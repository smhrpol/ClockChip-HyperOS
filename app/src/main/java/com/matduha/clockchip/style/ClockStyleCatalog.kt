/**
 * Katalog metadata seluruh pilihan tampilan jam dari Style 0 (Default) sampai Style 25
 * beserta helper pengecekan tipe background-only ([ClockStyleCatalog.isBgOnlyStyle]).
 * Dipisahkan dari logika pembuatan View agar daftar style mudah dibaca, diurutkan, dan dirawat.
 */
package com.matduha.clockchip.style

object ClockStyleCatalog {

    val ALL_STYLES: List<StyleInfo> = listOf(
        StyleInfo(0, "Default", "Jam bawaan HyperOS tanpa chip"),
        StyleInfo(1, "Style 1", "Pill gradasi Accent 45°", isBgOnly = true),
        StyleInfo(2, "Style 2", "Leaf pill gradasi Accent", isBgOnly = true),
        StyleInfo(3, "Style 3 (SmoothOS)", "Jam bertumpuk HH/mm + Hari & Tanggal (Presisi)"),
        StyleInfo(4, "Style 4", "Pill gelap: HH:mm | dd MMMM"),
        StyleInfo(5, "Style 5", "Pill ganda Accent: HH:mm + EEE MMM dd"),
        StyleInfo(6, "Style 6", "Pill merah: HH:mm | dd MMMM"),
        StyleInfo(7, "Style 7", "Leaf Accent + sub-pill Mint: HH:mm + tanggal"),
        StyleInfo(8, "Style 8", "Leaf Hitam + sub-pill Accent: HH:mm + tanggal"),
        StyleInfo(9, "Style 9", "Leaf Accent + sub-pill Hitam: HH:mm + tanggal"),
        StyleInfo(10, "Style 10", "Pill Gelap + sub-pill Mint: HH:mm + tanggal"),
        StyleInfo(11, "Style 11", "Pill Putih + sub-pill Gelap: HH:mm + tanggal"),
        StyleInfo(12, "Style 12", "Pill Gelap + sub-pill Oranye: HH:mm + tanggal"),
        StyleInfo(13, "Style 13", "Pill Hijau + sub-pill Mint: HH:mm + tanggal"),
        StyleInfo(14, "Style 14", "Pill Gelap + sub-pill Putih: HH:mm + tanggal"),
        StyleInfo(15, "Style 15", "Pill Mint + sub-pill Oranye: HH:mm + tanggal"),
        StyleInfo(16, "Style 16", "Pill solid Accent 400", isBgOnly = true),
        StyleInfo(17, "Style 17", "Pill Accent + sub-pill Putih: HH:mm + tanggal"),
        StyleInfo(18, "Style 18 (Style 3 Dark)", "Varian gelap jam bertumpuk HH/mm + Tanggal"),
        StyleInfo(19, "Style 19", "Pill solid Accent 300", isBgOnly = true),
        StyleInfo(20, "Style 20", "Outline tipis Accent 300", isBgOnly = true),
        StyleInfo(21, "Style 21", "Kotak gradasi Ungu–Hitam", isBgOnly = true),
        StyleInfo(22, "Style 22", "Outline tipis Magenta", isBgOnly = true),
        StyleInfo(23, "Style 23", "Pill solid Biru", isBgOnly = true),
        StyleInfo(24, "Style 24", "Pill ganda Accent + Detik (HH:mm:ss) + Tanggal"),
        StyleInfo(25, "Style 25", "Pill ganda Accent + Detik saja (HH:mm:ss)")
    )

    fun isBgOnlyStyle(styleId: Int): Boolean =
        ALL_STYLES.firstOrNull { it.id == styleId }?.isBgOnly == true
}
