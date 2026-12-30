/**
 * Layar utama ClockChip dengan susunan desain baru:
 * 1. Header atas: judul "ClockChip", status LSPosed, dan pratinjau status bar gabungan
 *    (chip Jam di kiri; ikon Wi-Fi, Sinyal, Baterai di kanan + sakelar latar putih).
 * 2. Daftar pilihan gaya sesuai tab aktif (dibangun oleh [StyleOptionListBuilder]).
 * 3. Navigasi tab bawah: Jam, Baterai, Wi-Fi, dan Sinyal.
 */
package com.matduha.clockchip

import android.annotation.SuppressLint
import android.graphics.Typeface
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.matduha.clockchip.logic.HomeTab
import com.matduha.clockchip.logic.HomeUiState
import com.matduha.clockchip.logic.LsposedConnectionState
import com.matduha.clockchip.logic.PrefsRepository
import com.matduha.clockchip.style.StatusIconCatalog
import com.matduha.clockchip.ui.AppColors
import com.matduha.clockchip.ui.BottomTabBarView
import com.matduha.clockchip.ui.StatusBarPreviewCard
import com.matduha.clockchip.ui.StyleOptionListBuilder

@SuppressLint("SetTextI18n")
class MainActivity : AppCompatActivity() {

    private lateinit var prefsRepository: PrefsRepository
    private val uiState = HomeUiState()

    private lateinit var statusLabel: TextView
    private lateinit var previewCard: StatusBarPreviewCard
    private lateinit var contentScroll: ScrollView
    private lateinit var listContainer: LinearLayout
    private lateinit var bottomTabBar: BottomTabBarView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Muat nilai awal preferensi Jam & Baterai sebelum koneksi asinkron LSPosed selesai
        prefsRepository = PrefsRepository(this) { connectionState, savedPrefs ->
            uiState.clockStyleId = savedPrefs.clockStyleId
            uiState.adaptiveBorder = savedPrefs.adaptiveBorder
            uiState.syncBatteryStyleFromPrefs(savedPrefs.batteryStyleId)
            updateLsposedStatusText(connectionState)
            refreshPreviewAndList()
        }
        val initialPrefs = prefsRepository.readCurrentPrefs()
        uiState.clockStyleId = initialPrefs.clockStyleId
        uiState.adaptiveBorder = initialPrefs.adaptiveBorder
        uiState.syncBatteryStyleFromPrefs(initialPrefs.batteryStyleId)

        configureSystemBars()
        setContentView(buildRootLayout())

        updateLsposedStatusText(prefsRepository.connectionState)
        refreshPreviewAndList()
        prefsRepository.attach()
    }

    override fun onDestroy() {
        prefsRepository.detach()
        super.onDestroy()
    }

    private fun configureSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.decorView.setBackgroundColor(AppColors.BG_SCREEN)
        @Suppress("DEPRECATION")
        window.statusBarColor = AppColors.BG_SCREEN
        @Suppress("DEPRECATION")
        window.navigationBarColor = AppColors.BG_CARD
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
    }

    private fun buildRootLayout(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(AppColors.BG_SCREEN)
        }

        // 1. Header tetap di bagian atas (menerima WindowInsets sisi top saja)
        val basePadH = dp(20f)
        val basePadTop = dp(16f)
        val basePadBottom = dp(8f)
        val headerContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(basePadH, basePadTop, basePadH, basePadBottom)
        }
        ViewCompat.setOnApplyWindowInsetsListener(headerContainer) { view, insets ->
            val topInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top
            view.setPadding(basePadH, basePadTop + topInset, basePadH, basePadBottom)
            // Jangan mengembalikan CONSUMED agar BottomTabBarView di bawah tetap menerima insets
            insets
        }

        headerContainer.addView(
            TextView(this).apply {
                text = "ClockChip"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(AppColors.TEXT_PRIMARY)
            }
        )

        statusLabel = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setPadding(0, dp(2f), 0, dp(12f))
        }
        headerContainer.addView(statusLabel)

        previewCard = StatusBarPreviewCard(this) { isLightBg ->
            uiState.previewLightBg = isLightBg
            refreshPreviewAndList()
        }
        headerContainer.addView(previewCard)

        root.addView(
            headerContainer,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        // 2. Daftar gaya yang dapat digulung di bagian tengah
        contentScroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
        }
        listContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20f), dp(6f), dp(20f), dp(20f))
        }
        contentScroll.addView(listContainer)
        root.addView(
            contentScroll,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        )

        // 3. Navigasi tab bawah (Jam, Baterai, Wi-Fi, Sinyal)
        bottomTabBar = BottomTabBarView(this) { selectedTab ->
            if (uiState.activeTab == selectedTab) return@BottomTabBarView
            uiState.activeTab = selectedTab
            bottomTabBar.setActiveTab(selectedTab)
            rebuildActiveTabList()
            contentScroll.post { contentScroll.scrollTo(0, 0) }
        }
        root.addView(
            bottomTabBar,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        return root
    }

    private fun refreshPreviewAndList() {
        previewCard.render(uiState)
        bottomTabBar.setActiveTab(uiState.activeTab)
        rebuildActiveTabList()
    }

    private fun rebuildActiveTabList() {
        StyleOptionListBuilder.populateActiveTab(
            context = this,
            container = listContainer,
            uiState = uiState,
            onAdaptiveBorderChanged = { isChecked ->
                uiState.adaptiveBorder = isChecked
                prefsRepository.saveClockPrefs(uiState.clockStyleId, uiState.adaptiveBorder)
                refreshPreviewAndList()
            },
            onClockStyleSelected = { style ->
                uiState.clockStyleId = style.id
                prefsRepository.saveClockPrefs(uiState.clockStyleId, uiState.adaptiveBorder)
                refreshPreviewAndList()
                showLiveStyleSavedToast(style.title)
            },
            onToggleDaviinciiiAccordion = {
                val savedScrollY = contentScroll.scrollY
                uiState.daviinciiiManualToggled = true
                uiState.daviinciiiExpanded = !uiState.daviinciiiExpanded
                rebuildActiveTabList()
                contentScroll.post { contentScroll.scrollTo(0, savedScrollY) }
            },
            onStatusIconStyleSelected = { tab, style ->
                uiState.updateSelectedStyle(tab, style.id)
                if (tab == HomeTab.BATERAI) {
                    prefsRepository.saveBatteryStylePref(style.id)
                    refreshPreviewAndList()
                    val toastLabel = if (StatusIconCatalog.isDaviinciiiBatteryStyle(style.id)) {
                        "Daviinciii · ${style.title}"
                    } else {
                        "Baterai ${style.title}"
                    }
                    showLiveStyleSavedToast(toastLabel)
                } else {
                    refreshPreviewAndList()
                    Toast.makeText(
                        this,
                        "${tab.label}: ${style.title} (pratinjau UI)",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    private fun updateLsposedStatusText(state: LsposedConnectionState) {
        when (state) {
            LsposedConnectionState.REMOTE_PREFS_UNSUPPORTED -> {
                statusLabel.text = "LSPosed: Terhubung, namun Remote Preferences tidak didukung"
                statusLabel.setTextColor(AppColors.STATUS_ERROR)
            }
            LsposedConnectionState.CONNECTED_ACTIVE -> {
                statusLabel.text = "LSPosed: Aktif — ketuk gaya Jam atau Baterai untuk menerapkan"
                statusLabel.setTextColor(AppColors.ACCENT_MINT)
            }
            LsposedConnectionState.DISCONNECTED -> {
                statusLabel.text = "LSPosed: Belum terhubung (aktifkan modul + centang System UI)"
                statusLabel.setTextColor(AppColors.STATUS_WARNING)
            }
        }
    }

    private fun showLiveStyleSavedToast(styleLabel: String) {
        val msg = when (prefsRepository.connectionState) {
            LsposedConnectionState.REMOTE_PREFS_UNSUPPORTED ->
                "$styleLabel tersimpan lokal (Remote Preferences tidak didukung)"
            LsposedConnectionState.CONNECTED_ACTIVE ->
                "$styleLabel diterapkan"
            LsposedConnectionState.DISCONNECTED ->
                "$styleLabel tersimpan (LSPosed belum aktif)"
        }
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    private fun dp(value: Float): Int = ClockStyleFactory.dpInt(this, value)
}
