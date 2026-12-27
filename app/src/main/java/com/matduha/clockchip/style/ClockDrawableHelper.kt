/**
 * Kumpulan helper ukuran dp, pembuat shape & gradien drawable (solid, leaf, mint, oranye, hijau),
 * serta logika pewarnaan border adaptif berdasarkan kontras latar status bar.
 * Dipisahkan agar utilitas grafis yang dipakai bersama oleh seluruh builder style tidak terduplikasi.
 */
package com.matduha.clockchip.style

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue

object ClockDrawableHelper {

    fun dpFloat(context: Context, dp: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, context.resources.displayMetrics)

    fun dpInt(context: Context, dp: Float): Int =
        dpFloat(context, dp).toInt()

    fun resolveBorderColor(isLightBg: Boolean, adaptiveBorder: Boolean): Int {
        return if (adaptiveBorder && isLightBg) {
            Color.parseColor("#66000000")
        } else {
            Color.WHITE
        }
    }

    fun applyBorderColor(
        drawable: GradientDrawable?,
        strokePx: Int,
        isLightBg: Boolean,
        adaptiveBorder: Boolean
    ) {
        if (drawable == null || strokePx <= 0) return
        drawable.setStroke(strokePx, resolveBorderColor(isLightBg, adaptiveBorder))
    }

    fun solidShape(color: Int, radiusPx: Float): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(color)
            cornerRadius = radiusPx
        }

    fun leafShape(context: Context, color: Int): GradientDrawable {
        val r8 = dpFloat(context, 8f)
        val r20 = dpFloat(context, 20f)
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(color)
            cornerRadii = floatArrayOf(r8, r8, r20, r20, r8, r8, r20, r20)
        }
    }

    fun mintGrad(radiusPx: Float): GradientDrawable =
        GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor("#FF66CA96"), Color.parseColor("#4466CA96"))
        ).apply { cornerRadius = radiusPx }

    fun orangeGrad(radiusPx: Float): GradientDrawable =
        GradientDrawable(
            GradientDrawable.Orientation.BOTTOM_TOP,
            intArrayOf(Color.parseColor("#FFFFBB33"), Color.parseColor("#55FFBB33"))
        ).apply { cornerRadius = radiusPx }

    fun greenGrad(radiusPx: Float): GradientDrawable =
        GradientDrawable(
            GradientDrawable.Orientation.BOTTOM_TOP,
            intArrayOf(Color.parseColor("#FF99CC00"), Color.parseColor("#5599CC00"))
        ).apply { cornerRadius = radiusPx }
}
