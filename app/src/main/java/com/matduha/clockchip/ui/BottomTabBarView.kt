/**
 * Komponen navigasi tab bawah berisi 4 tombol kapsul: Jam, Baterai, Wi-Fi, dan Sinyal.
 * - Tab aktif menggunakan latar hijau mint (#63E0A6) dan teks gelap tebal (#121318).
 * - Dilengkapi penangan `WindowInsetsCompat` untuk padding bawah agar tombol tab tidak
 *   tertutup bilah navigasi/gestur pada Android 15+ (edge-to-edge).
 */
package com.matduha.clockchip.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.matduha.clockchip.ClockStyleFactory
import com.matduha.clockchip.logic.HomeTab

@SuppressLint("ViewConstructor")
class BottomTabBarView(
    context: Context,
    private val onTabSelected: (HomeTab) -> Unit
) : LinearLayout(context) {

    private val tabButtons = LinkedHashMap<HomeTab, TextView>()

    init {
        orientation = VERTICAL
        setBackgroundColor(AppColors.BG_CARD)

        // Garis pemisah tipis di sisi atas bar navigasi
        addView(
            View(context).apply {
                setBackgroundColor(AppColors.BORDER_INACTIVE)
            },
            LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1f))
        )

        val tabsRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val pad = dp(8f)
            setPadding(pad, pad, pad, pad)
        }

        for (tab in HomeTab.entries) {
            val btn = TextView(context).apply {
                text = tab.label
                gravity = Gravity.CENTER
                minHeight = dp(48f)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    onTabSelected(tab)
                }
            }
            tabButtons[tab] = btn
            tabsRow.addView(
                btn,
                LayoutParams(0, dp(48f), 1f).apply {
                    marginStart = dp(2f)
                    marginEnd = dp(2f)
                }
            )
        }

        addView(
            tabsRow,
            LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        // Ruang aman bawah memakai base padding tetap (0) + inset bawah saja
        // agar tidak bertambah ganda saat listener terpanggil ulang, serta meneruskan insets apa adanya
        val basePadL = 0
        val basePadT = 0
        val basePadR = 0
        val basePadB = 0
        ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
            val navInsets = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(basePadL, basePadT, basePadR, basePadB + navInsets.bottom)
            insets
        }

        setActiveTab(HomeTab.JAM)
    }

    /**
     * Memperbarui tampilan visual tombol tab yang sedang aktif.
     */
    fun setActiveTab(activeTab: HomeTab) {
        for ((tab, button) in tabButtons) {
            val isSelected = tab == activeTab
            button.background = AppColors.bottomTabPillBg(context, isSelected)
            button.setTextColor(if (isSelected) AppColors.TEXT_ON_MINT else AppColors.TEXT_PRIMARY)
            button.typeface = if (isSelected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            button.isSelected = isSelected
        }
    }

    private fun dp(value: Float): Int = ClockStyleFactory.dpInt(context, value)
}
