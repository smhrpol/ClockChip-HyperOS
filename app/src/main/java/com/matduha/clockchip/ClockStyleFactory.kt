/**
 * Facade dan router tipis untuk seluruh modul style di package `com.matduha.clockchip.style` (Style 0..25).
 * Dipertahankan di package utama agar `MainHook` dan pemanggil lain tetap kompatibel tanpa perubahan import atau kode.
 */
package com.matduha.clockchip

import android.content.Context
import android.graphics.drawable.GradientDrawable
import com.matduha.clockchip.style.BgOnlyClockStyles
import com.matduha.clockchip.style.ClockDrawableHelper
import com.matduha.clockchip.style.ClockStyleCatalog
import com.matduha.clockchip.style.HorizontalClockStyles
import com.matduha.clockchip.style.StackedClockStyles

typealias StyleInfo = com.matduha.clockchip.style.StyleInfo
typealias ChipResult = com.matduha.clockchip.style.ChipResult

object ClockStyleFactory {

    val ALL_STYLES: List<StyleInfo>
        get() = ClockStyleCatalog.ALL_STYLES

    fun isBgOnlyStyle(styleId: Int): Boolean =
        ClockStyleCatalog.isBgOnlyStyle(styleId)

    @Suppress("unused")
    fun resolveBorderColor(isLightBg: Boolean, adaptiveBorder: Boolean): Int =
        ClockDrawableHelper.resolveBorderColor(isLightBg, adaptiveBorder)

    fun applyBorderColor(
        drawable: GradientDrawable?,
        strokePx: Int,
        isLightBg: Boolean,
        adaptiveBorder: Boolean
    ) {
        ClockDrawableHelper.applyBorderColor(drawable, strokePx, isLightBg, adaptiveBorder)
    }

    fun buildBgOnlyDrawable(context: Context, styleId: Int): GradientDrawable =
        BgOnlyClockStyles.buildBgOnlyDrawable(context, styleId)

    fun buildCustomChip(
        context: Context,
        styleId: Int,
        isLightBg: Boolean,
        adaptiveBorder: Boolean
    ): ChipResult {
        return when (styleId) {
            3 -> StackedClockStyles.buildStackedStyle3(
                context = context,
                darkVariant = false,
                isLightBg = isLightBg,
                adaptiveBorder = adaptiveBorder
            )
            18 -> StackedClockStyles.buildStackedStyle3(
                context = context,
                darkVariant = true,
                isLightBg = isLightBg,
                adaptiveBorder = adaptiveBorder
            )
            else -> HorizontalClockStyles.buildHorizontalOrSplit(
                context = context,
                styleId = styleId,
                isLightBg = isLightBg,
                adaptiveBorder = adaptiveBorder
            ) ?: StackedClockStyles.buildStackedStyle3(
                context = context,
                darkVariant = false,
                isLightBg = isLightBg,
                adaptiveBorder = adaptiveBorder
            )
        }
    }

    @Suppress("unused")
    fun dpFloat(context: Context, dp: Float): Float =
        ClockDrawableHelper.dpFloat(context, dp)

    fun dpInt(context: Context, dp: Float): Int =
        ClockDrawableHelper.dpInt(context, dp)
}
