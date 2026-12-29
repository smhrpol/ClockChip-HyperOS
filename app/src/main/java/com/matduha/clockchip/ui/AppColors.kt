/**
 * Palet warna desain UI ClockChip beserta helper pembuat `GradientDrawable`
 * untuk kartu pilihan gaya, bar pratinjau status bar, dan tombol tab bawah.
 * Dipusatkan di satu file agar kode warna konsisten dan mudah dirawat.
 */
package com.matduha.clockchip.ui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import com.matduha.clockchip.ClockStyleFactory

object AppColors {

    // Warna utama sesuai DESAIN-UI.md & desain-clockchip.html
    val BG_SCREEN: Int = Color.parseColor("#121318")
    val BG_CARD: Int = Color.parseColor("#1C1F2A")
    val BORDER_INACTIVE: Int = Color.parseColor("#2A2E3D")
    val ACCENT_MINT: Int = Color.parseColor("#63E0A6")
    val ACCENT_MINT_ON_LIGHT: Int = Color.parseColor("#0E9F6E")
    val ACCENT_BLUE: Int = Color.parseColor("#8FD0F5")

    // Warna pratinjau status bar (gelap & terang)
    val PREVIEW_BAR_DARK: Int = Color.parseColor("#0B2D3F")
    val PREVIEW_BAR_LIGHT: Int = Color.parseColor("#F4F5F7")
    val PREVIEW_BORDER_LIGHT: Int = Color.parseColor("#D6DCE8")

    // Warna teks & ikon
    val TEXT_PRIMARY: Int = Color.parseColor("#F5F6FA")
    val TEXT_SECONDARY: Int = Color.parseColor("#9BA3B5")
    val TEXT_ON_MINT: Int = Color.parseColor("#121318")
    val ICON_ON_DARK: Int = Color.parseColor("#F5F6FA")
    val ICON_ON_LIGHT: Int = Color.parseColor("#1A2130")

    // Warna status LSPosed
    val STATUS_WARNING: Int = Color.parseColor("#FFB74D")
    val STATUS_ERROR: Int = Color.parseColor("#FF8A65")

    /**
     * Latar kartu pilihan gaya: sudut membulat 16dp, border 2dp (#63E0A6 saat aktif, #2A2E3D saat biasa).
     */
    fun styleOptionCardBg(context: Context, selected: Boolean): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(BG_CARD)
            cornerRadius = ClockStyleFactory.dpInt(context, 16f).toFloat()
            setStroke(
                ClockStyleFactory.dpInt(context, 2f),
                if (selected) ACCENT_MINT else BORDER_INACTIVE
            )
        }

    /**
     * Latar kartu informasi/pengaturan biasa (tanpa sorotan aktif).
     */
    fun neutralCardBg(context: Context, radiusDp: Float = 16f): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(BG_CARD)
            cornerRadius = ClockStyleFactory.dpInt(context, radiusDp).toFloat()
            setStroke(ClockStyleFactory.dpInt(context, 1f), BORDER_INACTIVE)
        }

    /**
     * Latar bar pratinjau status bar (gelap #0B2D3F atau putih #F4F5F7).
     */
    fun previewBarBg(context: Context, isLightBg: Boolean, radiusDp: Float = 18f): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(if (isLightBg) PREVIEW_BAR_LIGHT else PREVIEW_BAR_DARK)
            cornerRadius = ClockStyleFactory.dpInt(context, radiusDp).toFloat()
            if (isLightBg) {
                setStroke(ClockStyleFactory.dpInt(context, 1f), PREVIEW_BORDER_LIGHT)
            }
        }

    /**
     * Latar pil tombol navigasi tab bawah (radius 24dp, hijau mint saat aktif).
     */
    fun bottomTabPillBg(context: Context, selected: Boolean): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = ClockStyleFactory.dpInt(context, 24f).toFloat()
            setColor(if (selected) ACCENT_MINT else Color.TRANSPARENT)
        }
}
