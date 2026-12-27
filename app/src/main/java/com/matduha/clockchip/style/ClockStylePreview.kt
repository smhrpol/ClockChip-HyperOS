/**
 * Builder khusus pratinjau di layar pengaturan (`MainActivity`) untuk seluruh Style 0 sampai Style 25,
 * termasuk simulasi teks jam untuk Style 0 (Default) dan grup bg-only (Style 1, 2, 16, 19–23).
 * Dipisahkan agar kode tampilan pratinjau aplikasi tidak tercampur dengan builder status bar SystemUI.
 */
package com.matduha.clockchip.style

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.util.TypedValue
import android.view.View
import android.widget.TextClock
import com.matduha.clockchip.ClockStyleFactory
import com.matduha.clockchip.style.ClockDrawableHelper.dpInt

object ClockStylePreview {

    // Preview untuk semua style (Default, bg-only, dan custom chip) di dalam MainActivity
    fun buildPreviewView(
        context: Context,
        styleId: Int,
        isLightBg: Boolean,
        adaptiveBorder: Boolean
    ): View {
        val textColor = if (isLightBg) Color.parseColor("#1A1A1A") else Color.WHITE
        if (styleId == 0) {
            return TextClock(context).apply {
                format12Hour = "hh:mm"
                format24Hour = "HH:mm"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(textColor)
                includeFontPadding = false
            }
        }
        if (ClockStyleCatalog.isBgOnlyStyle(styleId)) {
            return TextClock(context).apply {
                format12Hour = "hh:mm"
                format24Hour = "HH:mm"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(if (styleId in listOf(21, 23)) Color.WHITE else textColor)
                background = BgOnlyClockStyles.buildBgOnlyDrawable(context, styleId)
                setPadding(dpInt(context, 7f), dpInt(context, 1.5f), dpInt(context, 7f), dpInt(context, 1.5f))
                includeFontPadding = false
            }
        }
        return ClockStyleFactory.buildCustomChip(context, styleId, isLightBg, adaptiveBorder).view
    }
}
