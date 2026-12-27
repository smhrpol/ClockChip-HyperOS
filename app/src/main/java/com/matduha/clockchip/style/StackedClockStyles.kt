/**
 * Builder chip jam bertumpuk dua baris (jam di atas menit + hari di atas tanggal) untuk Style 3 (SmoothOS)
 * dan Style 18 (Style 3 Dark) lengkap dengan border adaptif.
 * Dipisahkan agar pengaturan layout presisi untuk chip vertikal dua kolom mudah dipelajari dan disetel.
 */
package com.matduha.clockchip.style

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextClock
import com.matduha.clockchip.style.ClockDrawableHelper.dpFloat
import com.matduha.clockchip.style.ClockDrawableHelper.dpInt
import com.matduha.clockchip.style.ClockDrawableHelper.resolveBorderColor

object StackedClockStyles {

    // Style 3 & Style 18 (Dark) — presisi, tinggi ringkas (~18.5dp) supaya tidak menabrak border
    fun buildStackedStyle3(
        context: Context,
        darkVariant: Boolean,
        isLightBg: Boolean,
        adaptiveBorder: Boolean
    ): ChipResult {
        val pillFill = if (darkVariant) Color.parseColor("#FF20222A")
        else context.getColor(android.R.color.system_accent2_300)

        val timeBoxFill = if (darkVariant) Color.parseColor("#FF111217") else Color.WHITE
        val minuteColor = if (darkVariant) Color.WHITE else Color.parseColor("#EE000000")
        val dateTextColor = if (darkVariant) Color.parseColor("#FFE8ECF2")
        else context.getColor(android.R.color.system_accent1_800)

        val radius5 = dpFloat(context, 5f)
        val stroke1 = dpInt(context, 1f)
        val innerRadius = (radius5 - stroke1).coerceAtLeast(0f)

        val rootBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(pillFill)
            setStroke(stroke1, resolveBorderColor(isLightBg, adaptiveBorder))
            cornerRadius = radius5
        }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rootBg
            setPadding(stroke1, stroke1, stroke1 + dpInt(context, 4.5f), stroke1)
        }

        val timeBox = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(timeBoxFill)
                cornerRadii = floatArrayOf(
                    innerRadius, innerRadius,
                    0f, 0f,
                    0f, 0f,
                    innerRadius, innerRadius
                )
            }
            setPadding(dpInt(context, 4.5f), dpInt(context, 1f), dpInt(context, 4.5f), dpInt(context, 1.5f))
        }

        val hourView = TextClock(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 8.2f)
            typeface = Typeface.DEFAULT_BOLD
            fontFeatureSettings = "tnum"
            setTextColor(Color.parseColor("#FFFF1A1A"))
            gravity = Gravity.CENTER
            includeFontPadding = false
            format12Hour = "hh"
            format24Hour = "HH"
        }

        val minuteView = TextClock(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 8.2f)
            typeface = Typeface.DEFAULT_BOLD
            fontFeatureSettings = "tnum"
            setTextColor(minuteColor)
            gravity = Gravity.CENTER
            includeFontPadding = false
            format12Hour = "mm"
            format24Hour = "mm"
        }

        timeBox.addView(hourView)
        timeBox.addView(
            minuteView,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dpInt(context, -1.5f)
            }
        )

        val dateBox = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dpInt(context, 1f), 0, dpInt(context, 1.5f))
        }

        val dayView = TextClock(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 8.2f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(dateTextColor)
            maxEms = 6
            isSingleLine = true
            includeFontPadding = false
            format12Hour = "EEEE"
            format24Hour = "EEEE"
        }

        val dateView = TextClock(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 7f)
            typeface = Typeface.DEFAULT_BOLD
            fontFeatureSettings = "tnum"
            setTextColor(dateTextColor)
            includeFontPadding = false
            format12Hour = "dd/MM/yyyy"
            format24Hour = "dd/MM/yyyy"
        }

        dateBox.addView(dayView)
        dateBox.addView(
            dateView,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dpInt(context, -1f)
            }
        )

        root.addView(timeBox)
        root.addView(
            dateBox,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                leftMargin = dpInt(context, 3.5f)
            }
        )

        return ChipResult(root, rootBg, stroke1)
    }
}
