/**
 * Menyimpan state (keadaan data) layar utama ClockChip: tab bawah yang sedang aktif,
 * pilihan gaya untuk keempat tab (Jam, Baterai, Wi-Fi, Sinyal), serta pengaturan
 * border adaptif dan latar pratinjau putih/gelap.
 */
package com.matduha.clockchip.logic

import com.matduha.clockchip.style.StatusIconCatalog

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
 * - [clockStyleId], [adaptiveBorder], dan [batteryStyleId] disinkronkan ke RemotePreferences LSPosed.
 * - [wifiStyleId] dan [signalStyleId] disimpan sebagai state pratinjau UI sementara.
 * - [daviinciiiExpanded] mengatur status buka/lipat accordion "Daviinciii Baterai".
 */
data class HomeUiState(
    var activeTab: HomeTab = HomeTab.JAM,
    var clockStyleId: Int = 3,
    var batteryStyleId: Int = 0,
    var wifiStyleId: Int = 0,
    var signalStyleId: Int = 0,
    var adaptiveBorder: Boolean = true,
    var previewLightBg: Boolean = false,
    var daviinciiiExpanded: Boolean = false,
    var daviinciiiManualToggled: Boolean = false
) {
    /**
     * Menyinkronkan gaya baterai dari preferensi awal/LSPosed:
     * otomatis membuka accordion Daviinciii saat pertama kali dimuat bila ID 101..112 sedang aktif,
     * tanpa menimpa lipatan manual yang sudah dilakukan pengguna.
     */
    fun syncBatteryStyleFromPrefs(savedBatteryStyleId: Int) {
        batteryStyleId = savedBatteryStyleId
        if (!daviinciiiManualToggled && StatusIconCatalog.isDaviinciiiBatteryStyle(savedBatteryStyleId)) {
            daviinciiiExpanded = true
        }
    }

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
            HomeTab.BATERAI -> {
                batteryStyleId = styleId
                if (StatusIconCatalog.isDaviinciiiBatteryStyle(styleId)) {
                    daviinciiiExpanded = true
                }
            }
            HomeTab.WIFI -> wifiStyleId = styleId
            HomeTab.SINYAL -> signalStyleId = styleId
        }
    }
}
