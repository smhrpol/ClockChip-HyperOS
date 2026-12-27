/**
 * Builder chip jam berlayout horizontal: Style 4 & 6 (pemisah pipe), Style 5, 24, 25 (pill ganda Accent),
 * serta Style 7–15 & 17 (split pill jam + tanggal).
 * Dipisahkan agar variasi layout horizontal dan sub-pill terkelompok rapi terpisah dari style bertumpuk dan bg-only.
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
import android.widget.TextView
import com.matduha.clockchip.style.ClockDrawableHelper.dpFloat
import com.matduha.clockchip.style.ClockDrawableHelper.dpInt
import com.matduha.clockchip.style.ClockDrawableHelper.greenGrad
import com.matduha.clockchip.style.ClockDrawableHelper.leafShape
import com.matduha.clockchip.style.ClockDrawableHelper.mintGrad
import com.matduha.clockchip.style.ClockDrawableHelper.orangeGrad
import com.matduha.clockchip.style.ClockDrawableHelper.resolveBorderColor
import com.matduha.clockchip.style.ClockDrawableHelper.solidShape

object HorizontalClockStyles {

    internal fun buildHorizontalOrSplit(
        context: Context,
        styleId: Int,
        isLightBg: Boolean,
        adaptiveBorder: Boolean
    ): ChipResult? {
        val acc1200 = context.getColor(android.R.color.system_accent1_200)
        val acc1300 = context.getColor(android.R.color.system_accent1_300)
        val acc1500 = context.getColor(android.R.color.system_accent1_500)
        val acc1600 = context.getColor(android.R.color.system_accent1_600)

        val darkPill = Color.parseColor("#FF1D1E26")
        val offWhite = Color.parseColor("#FFFBFAF7")

        return when (styleId) {
            4 -> buildPipeDateChip(context, darkPill, offWhite, acc1200)
            6 -> buildPipeDateChip(context, Color.parseColor("#FFE53935"), Color.WHITE, acc1200)

            5 -> buildAccentDualChip(
                context, acc1300, acc1500, acc1600,
                showSeconds = false, showDate = true, isLightBg, adaptiveBorder
            )
            24 -> buildAccentDualChip(
                context, acc1300, acc1500, acc1600,
                showSeconds = true, showDate = true, isLightBg, adaptiveBorder
            )
            25 -> buildAccentDualChip(
                context, acc1300, acc1500, acc1600,
                showSeconds = true, showDate = false, isLightBg, adaptiveBorder
            )

            7 -> buildSplitDateChip(
                context,
                outerBg = leafShape(context, acc1200),
                innerBg = mintGrad(dpFloat(context, 10f)),
                timeColor = Color.BLACK,
                dateColor = Color.BLACK
            )
            8 -> buildSplitDateChip(
                context,
                outerBg = leafShape(context, darkPill),
                innerBg = leafShape(context, acc1200),
                timeColor = Color.BLACK,
                dateColor = offWhite
            )
            9 -> buildSplitDateChip(
                context,
                outerBg = leafShape(context, acc1200),
                innerBg = leafShape(context, darkPill),
                timeColor = offWhite,
                dateColor = Color.BLACK
            )
            10 -> buildSplitDateChip(
                context,
                outerBg = solidShape(darkPill, dpFloat(context, 20f)),
                innerBg = mintGrad(dpFloat(context, 12f)),
                timeColor = offWhite,
                dateColor = offWhite
            )
            11 -> buildSplitDateChip(
                context,
                outerBg = solidShape(Color.WHITE, dpFloat(context, 20f)),
                innerBg = solidShape(darkPill, dpFloat(context, 20f)),
                timeColor = offWhite,
                dateColor = Color.BLACK
            )
            12 -> buildSplitDateChip(
                context,
                outerBg = solidShape(darkPill, dpFloat(context, 20f)),
                innerBg = orangeGrad(dpFloat(context, 20f)),
                timeColor = offWhite,
                dateColor = offWhite
            )
            13 -> buildSplitDateChip(
                context,
                outerBg = greenGrad(dpFloat(context, 20f)),
                innerBg = mintGrad(dpFloat(context, 12f)),
                timeColor = offWhite,
                dateColor = offWhite
            )
            14 -> buildSplitDateChip(
                context,
                outerBg = solidShape(darkPill, dpFloat(context, 20f)),
                innerBg = solidShape(Color.WHITE, dpFloat(context, 20f)),
                timeColor = Color.BLACK,
                dateColor = offWhite
            )
            15 -> buildSplitDateChip(
                context,
                outerBg = mintGrad(dpFloat(context, 12f)),
                innerBg = orangeGrad(dpFloat(context, 20f)),
                timeColor = Color.WHITE,
                dateColor = Color.WHITE
            )
            17 -> buildSplitDateChip(
                context,
                outerBg = solidShape(acc1300, dpFloat(context, 20f)),
                innerBg = solidShape(Color.WHITE, dpFloat(context, 20f)),
                timeColor = acc1300,
                dateColor = Color.WHITE
            )

            else -> null
        }
    }

    // Style 4 & 6: [ HH:mm | dd MMMM ]
    fun buildPipeDateChip(
        context: Context,
        bgColor: Int,
        textColor: Int,
        pipeColor: Int
    ): ChipResult {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = solidShape(bgColor, dpFloat(context, 20f))
            setPadding(dpInt(context, 6f), dpInt(context, 1.5f), dpInt(context, 6f), dpInt(context, 1.5f))
        }

        val timeClock = TextClock(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f)
            typeface = Typeface.DEFAULT_BOLD
            fontFeatureSettings = "tnum"
            setTextColor(textColor)
            includeFontPadding = false
            format12Hour = "hh:mm"
            format24Hour = "HH:mm"
        }

        val amPm = TextClock(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 6.5f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(textColor)
            includeFontPadding = false
            format12Hour = " a"
            format24Hour = ""
        }

        val sep = TextView(context).apply {
            text = " | "
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 9f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(pipeColor)
            includeFontPadding = false
        }

        val dateClock = TextClock(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(textColor)
            includeFontPadding = false
            format12Hour = "dd MMM"
            format24Hour = "dd MMM"
        }

        root.addView(timeClock)
        root.addView(amPm)
        root.addView(sep)
        root.addView(dateClock)
        return ChipResult(root)
    }

    // Style 5, 24, 25: Pill ganda Accent + HH:mm(:ss) + EEE MMM dd
    fun buildAccentDualChip(
        context: Context,
        outerColor: Int,
        innerColor: Int,
        dateColor: Int,
        showSeconds: Boolean,
        showDate: Boolean,
        isLightBg: Boolean,
        adaptiveBorder: Boolean
    ): ChipResult {
        val stroke1 = dpInt(context, 1f)
        val r15 = dpFloat(context, 15f)
        val innerR = (r15 - stroke1).coerceAtLeast(0f)

        val outerBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(outerColor)
            setStroke(stroke1, resolveBorderColor(isLightBg, adaptiveBorder))
            cornerRadius = r15
        }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = outerBg
            val rightPad = if (showDate) stroke1 + dpInt(context, 5f) else stroke1
            setPadding(stroke1, stroke1, rightPad, stroke1)
        }

        val inner = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = solidShape(innerColor, innerR)
            setPadding(dpInt(context, 5.5f), dpInt(context, 1f), dpInt(context, 5.5f), dpInt(context, 1.5f))
        }

        val timeClock = TextClock(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            fontFeatureSettings = "tnum"
            setTextColor(Color.WHITE)
            includeFontPadding = false
            format12Hour = if (showSeconds) "hh:mm:ss" else "hh:mm"
            format24Hour = if (showSeconds) "HH:mm:ss" else "HH:mm"
        }
        inner.addView(timeClock)
        root.addView(inner)

        if (showDate) {
            val dayMonth = TextClock(context).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 6.2f)
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(dateColor)
                maxEms = 3
                isSingleLine = false
                setLineSpacing(0f, 0.85f)
                includeFontPadding = false
                format12Hour = "EEE\nMMM"
                format24Hour = "EEE\nMMM"
            }
            val dayNum = TextClock(context).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f)
                typeface = Typeface.DEFAULT_BOLD
                fontFeatureSettings = "tnum"
                setTextColor(dateColor)
                includeFontPadding = false
                format12Hour = "dd"
                format24Hour = "dd"
            }

            root.addView(
                dayMonth,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { leftMargin = dpInt(context, 3.5f) }
            )
            root.addView(
                dayNum,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { leftMargin = dpInt(context, 2f) }
            )
        }

        return ChipResult(root, outerBg, stroke1)
    }

    // Style 7..15 & 17: [ (HH:mm) EEE/MMM dd ]
    fun buildSplitDateChip(
        context: Context,
        outerBg: GradientDrawable,
        innerBg: GradientDrawable,
        timeColor: Int,
        dateColor: Int
    ): ChipResult {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = outerBg
            setPadding(dpInt(context, 1.5f), dpInt(context, 1f), dpInt(context, 5f), dpInt(context, 1f))
        }

        val timeView = TextClock(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f)
            typeface = Typeface.DEFAULT_BOLD
            fontFeatureSettings = "tnum"
            setTextColor(timeColor)
            background = innerBg
            setPadding(dpInt(context, 5f), dpInt(context, 1f), dpInt(context, 5f), dpInt(context, 1f))
            includeFontPadding = false
            format12Hour = "h:mm"
            format24Hour = "HH:mm"
        }

        val dayMonth = TextClock(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 6.2f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(dateColor)
            maxEms = 3
            isSingleLine = false
            setLineSpacing(0f, 0.85f)
            includeFontPadding = false
            format12Hour = "EEE\nMMM"
            format24Hour = "EEE\nMMM"
        }

        val dayNum = TextClock(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f)
            typeface = Typeface.DEFAULT_BOLD
            fontFeatureSettings = "tnum"
            setTextColor(dateColor)
            includeFontPadding = false
            format12Hour = "dd"
            format24Hour = "dd"
        }

        root.addView(timeView)
        root.addView(
            dayMonth,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { leftMargin = dpInt(context, 3f) }
        )
        root.addView(
            dayNum,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { leftMargin = dpInt(context, 2f) }
        )

        return ChipResult(root)
    }
}
