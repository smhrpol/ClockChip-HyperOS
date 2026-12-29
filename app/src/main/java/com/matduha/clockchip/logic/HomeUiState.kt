/**
 * Menyimpan state (keadaan data) layar utama ClockChip: tab bawah yang sedang aktif,
 * pilihan gaya untuk keempat tab (Jam, Baterai, Wi-Fi, Sinyal), serta pengaturan
 * border adaptif dan latar pratinjau putih/gelap.
 */
package com.matduha.clockchip.logic

/**
 * Daftar 4 tab navigasi bawah sesuai urutan desain layar utama.
 */
enum class HomeTab(val label: String) {
    JAM("Jam"),
    BATERAI("Baterai"),
    WIFI("Wi-Fi"),
    SINYAL("Sinyal")
}

/**
 * State tampilan layar utama.
 * - [clockStyleId] dan [adaptiveBorder] disinkronkan ke RemotePreferences LSPosed.
 * - [batteryStyleId], [wifiStyleId], dan [signalStyleId] pada Tahap 1 disimpan sebagai
 *   state UI sementara untuk pratinjau gabungan (mulai dari 0 = Default).
 */
data class HomeUiState(
    var activeTab: HomeTab = HomeTab.JAM,
    var clockStyleId: Int = 3,
    var batteryStyleId: Int = 0,
    var wifiStyleId: Int = 0,
    var signalStyleId: Int = 0,
    var adaptiveBorder: Boolean = true,
    var previewLightBg: Boolean = false
) {
    /**
     * Mengambil ID gaya yang sedang terpilih pada [tab] tertentu.
     */
    fun selectedStyleFor(tab: HomeTab): Int = when (tab) {
        HomeTab.JAM -> clockStyleId
        HomeTab.BATERAI -> batteryStyleId
        HomeTab.WIFI -> wifiStyleId
        HomeTab.SINYAL -> signalStyleId
    }

    /**
     * Memperbarui ID gaya yang dipilih pada [tab] tertentu.
     */
    fun updateSelectedStyle(tab: HomeTab, styleId: Int) {
        when (tab) {
            HomeTab.JAM -> clockStyleId = styleId
            HomeTab.BATERAI -> batteryStyleId = styleId
            HomeTab.WIFI -> wifiStyleId = styleId
            HomeTab.SINYAL -> signalStyleId = styleId
        }
    }
}
