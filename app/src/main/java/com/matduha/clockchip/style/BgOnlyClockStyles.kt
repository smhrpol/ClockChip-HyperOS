/**
 * Builder background drawable untuk kelompok jam background-only: Style 1, 2, 16, 19, 20, 21, 22, dan 23.
 * Style ini ditempel langsung sebagai latar pada view `MiuiClock` bawaan tanpa membuat chip kustom terpisah,
 * sehingga dipisahkan agar logika drawable murni tidak bercampur dengan penyusunan hierarki View.
 */
package com.matduha.clockchip.style

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import com.matduha.clockchip.style.ClockDrawableHelper.dpFloat
import com.matduha.clockchip.style.ClockDrawableHelper.dpInt
import com.matduha.clockchip.style.ClockDrawableHelper.solidShape

object BgOnlyClockStyles {

    // Background untuk style 1, 2, 16, 19, 20, 21, 22, 23 (langsung nempel ke MiuiClock)
    fun buildBgOnlyDrawable(context: Context, styleId: Int): GradientDrawable {
        val acc300 = context.getColor(android.R.color.system_accent1_300)
        val acc400 = context.getColor(android.R.color.system_accent1_400)
        val s1 = dpInt(context, 1f)

        return when (styleId) {
            1 -> GradientDrawable(
                GradientDrawable.Orientation.BL_TR,
                intArrayOf(acc300, Color.TRANSPARENT)
            ).apply { cornerRadius = dpFloat(context, 15f) }

            2 -> GradientDrawable(
                GradientDrawable.Orientation.BL_TR,
                intArrayOf(acc300, Color.TRANSPARENT)
            ).apply {
                val r20 = dpFloat(context, 20f)
                val r8 = dpFloat(context, 8f)
                cornerRadii = floatArrayOf(r20, r20, r8, r8, r20, r20, r8, r8)
            }

            16 -> solidShape(acc400, dpFloat(context, 20f))
            19 -> solidShape(acc300, dpFloat(context, 20f))

            20 -> GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(Color.TRANSPARENT)
                setStroke(s1, acc300)
                cornerRadius = dpFloat(context, 15f)
            }

            21 -> GradientDrawable(
                GradientDrawable.Orientation.BOTTOM_TOP,
                intArrayOf(Color.parseColor("#F3433EFF"), Color.parseColor("#FF000000"))
            ).apply { cornerRadius = dpFloat(context, 6f) }

            22 -> GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(Color.TRANSPARENT)
                setStroke(s1, Color.parseColor("#FFF000FF"))
                cornerRadius = dpFloat(context, 15f)
            }

            23 -> GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(Color.parseColor("#FF1E65EB"))
                setStroke(s1, Color.parseColor("#FF1E65EB"))
                cornerRadius = dpFloat(context, 15f)
            }

            else -> solidShape(acc300, dpFloat(context, 15f))
        }
    }
}
