/**
 * Komponen pratinjau status bar gabungan di bagian atas layar utama ClockChip:
 * - Bar simulasi status bar: chip Jam di sisi kiri, serta deretan ikon Wi-Fi, Sinyal, dan Baterai di sisi kanan.
 * - Baris sakelar "Pratinjau di Latar Putih" di bawahnya agar bisa diakses dari keempat tab
 *   untuk menguji keterbacaan jam maupun ikon di latar gelap (#0B2D3F) dan putih (#F4F5F7).
 */
package com.matduha.clockchip.ui

import android.annotation.SuppressLint
import android.content.Context
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Switch
import com.matduha.clockchip.ClockStyleFactory
import com.matduha.clockchip.logic.HomeUiState
import com.matduha.clockchip.style.ClockStylePreview
import com.matduha.clockchip.style.StatusIconType

@SuppressLint("ViewConstructor", "UseSwitchCompatOrMaterialCode", "SetTextI18n")
class StatusBarPreviewCard(
    context: Context,
    private val onLightBgToggled: (Boolean) -> Unit
) : LinearLayout(context) {

    private val barRow: LinearLayout
    private val clockSlot: FrameLayout
    private val wifiIcon: StatusIconPreviewView
    private val signalIcon: StatusIconPreviewView
    private val batteryIcon: StatusIconPreviewView
    private val lightBgSwitch: Switch
    private var isUpdatingSwitch: Boolean = false

    init {
        orientation = VERTICAL

        // 1. Bar pratinjau status bar gabungan (#0B2D3F atau #F4F5F7)
        barRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = AppColors.previewBarBg(context, isLightBg = false, radiusDp = 18f)
            setPadding(dp(16f), dp(14f), dp(16f), dp(14f))
        }

        // Slot kiri: pratinjau chip Jam
        clockSlot = FrameLayout(context)
        barRow.addView(
            clockSlot,
            LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )

        // Slot kanan: Wi-Fi, Sinyal, Baterai
        val rightIconsRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        wifiIcon = StatusIconPreviewView(context, iconType = StatusIconType.WIFI)
        signalIcon = StatusIconPreviewView(context, iconType = StatusIconType.SINYAL)
        batteryIcon = StatusIconPreviewView(context, iconType = StatusIconType.BATERAI)

        rightIconsRow.addView(
            wifiIcon,
            LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(6f)
            }
        )
        rightIconsRow.addView(
            signalIcon,
            LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(6f)
            }
        )
        rightIconsRow.addView(
            batteryIcon,
            LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        barRow.addView(
            rightIconsRow,
            LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        addView(
            barRow,
            LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        // 2. Sakelar pratinjau latar putih yang selalu tampil di semua tab
        lightBgSwitch = Switch(context).apply {
            text = "Pratinjau di Latar Putih"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setTextColor(AppColors.TEXT_SECONDARY)
            setPadding(dp(4f), dp(8f), dp(4f), dp(2f))
            setOnCheckedChangeListener { _, isChecked ->
                if (isUpdatingSwitch) return@setOnCheckedChangeListener
                onLightBgToggled(isChecked)
            }
        }
        addView(
            lightBgSwitch,
            LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
    }

    /**
     * Menyegarkan tampilan gabungan (Jam + Wi-Fi + Sinyal + Baterai + latar gelap/putih)
     * berdasarkan [state] terbaru.
     */
    fun render(state: HomeUiState) {
        barRow.background = AppColors.previewBarBg(context, isLightBg = state.previewLightBg, radiusDp = 18f)

        clockSlot.removeAllViews()
        clockSlot.addView(
            ClockStylePreview.buildPreviewView(
                context = context,
                styleId = state.clockStyleId,
                isLightBg = state.previewLightBg,
                adaptiveBorder = state.adaptiveBorder
            ),
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.START or Gravity.CENTER_VERTICAL
            )
        )

        wifiIcon.updateIcon(
            newType = StatusIconType.WIFI,
            newStyleId = state.wifiStyleId,
            newIsLightBg = state.previewLightBg
        )
        signalIcon.updateIcon(
            newType = StatusIconType.SINYAL,
            newStyleId = state.signalStyleId,
            newIsLightBg = state.previewLightBg
        )
        batteryIcon.updateIcon(
            newType = StatusIconType.BATERAI,
            newStyleId = state.batteryStyleId,
            newIsLightBg = state.previewLightBg
        )

        if (lightBgSwitch.isChecked != state.previewLightBg) {
            isUpdatingSwitch = true
            lightBgSwitch.isChecked = state.previewLightBg
            isUpdatingSwitch = false
        }
    }

    private fun dp(value: Float): Int = ClockStyleFactory.dpInt(context, value)
}
