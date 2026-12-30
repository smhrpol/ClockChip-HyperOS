/**
 * Mesin gambar `Canvas` zero-allocation untuk 9 gaya baterai tambahan karya sendiri (ID 6..14):
 * 6 = Segmen, 7 = Heksagon, 8 = Setengah cincin, 9 = Garis bawah, 10 = Daun,
 * 11 = Kotak angka, 12 = Baterai isi, 13 = Lingkaran isi, 14 = Kilat.
 */
package com.matduha.clockchip.style

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.core.graphics.ColorUtils
import com.matduha.clockchip.ClockStyleFactory
import com.matduha.clockchip.ui.AppColors
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

class ExtraBatteryRenderer {

    companion object {
        private val LOW_ON_DARK: Int = Color.parseColor("#FF5252")
        private val LOW_ON_LIGHT: Int = Color.parseColor("#D32F2F")
        private val LOW_BORDER_LIGHT: Int = Color.parseColor("#9A0007")
        private val SAVER_ON_DARK: Int = Color.parseColor("#FFB74D")
        private val SAVER_ON_LIGHT: Int = Color.parseColor("#D97706")
        private val SAVER_BORDER_LIGHT: Int = Color.parseColor("#92400E")
        private val MINT_BORDER_LIGHT: Int = Color.parseColor("#065F46")
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val clipAreaPath = Path()
    private val boltPath = Path()
    private val rect = RectF()

    private fun configureTextPaint(context: Context, sizeDp: Float) {
        textPaint.textSize = dp(context, sizeDp)
        textPaint.isFakeBoldText = true
        textPaint.textAlign = Paint.Align.CENTER
    }

    private fun measureTextCeilPx(context: Context, text: String, sizeDp: Float): Int {
        configureTextPaint(context, sizeDp)
        return ceil(textPaint.measureText(text).toDouble()).toInt()
    }

    fun measureSize(context: Context, styleId: Int, state: BatteryRenderState): BatteryMeasuredSize {
        val heightPx = ClockStyleFactory.dpInt(context, 18f)
        val numText = state.level.coerceIn(0, 100).toString()
        val chgSidePx = if (state.isCharging) ClockStyleFactory.dpInt(context, 6.2f) else 0

        val widthPx = when (styleId) {
            StatusIconCatalog.STYLE_EXTRA_SEGMENTS ->
                ClockStyleFactory.dpInt(context, 25f) + chgSidePx
            StatusIconCatalog.STYLE_EXTRA_HEXAGON, StatusIconCatalog.STYLE_EXTRA_LEAF ->
                max(ClockStyleFactory.dpInt(context, 27f), measureTextCeilPx(context, numText, 8.0f) + ClockStyleFactory.dpInt(context, 12f)) + chgSidePx
            StatusIconCatalog.STYLE_EXTRA_HALF_RING ->
                max(ClockStyleFactory.dpInt(context, 21f), measureTextCeilPx(context, numText, 7.3f) + ClockStyleFactory.dpInt(context, 6f)) + chgSidePx
            StatusIconCatalog.STYLE_EXTRA_UNDERLINE -> {
                val boltInPx = if (state.isCharging) ClockStyleFactory.dpInt(context, 6.0f) else 0
                max(ClockStyleFactory.dpInt(context, 25f), measureTextCeilPx(context, "$numText%", 8.0f) + boltInPx + ClockStyleFactory.dpInt(context, 4f))
            }
            StatusIconCatalog.STYLE_EXTRA_NUMBER_BOX -> {
                val boltInPx = if (state.isCharging) ClockStyleFactory.dpInt(context, 6.2f) else 0
                val bodyW = max(ClockStyleFactory.dpInt(context, 24f), measureTextCeilPx(context, numText, 8.2f) + boltInPx + ClockStyleFactory.dpInt(context, 8.5f))
                bodyW + ClockStyleFactory.dpInt(context, 4.5f)
            }
            StatusIconCatalog.STYLE_EXTRA_FILLED_BATTERY -> {
                val bodyW = max(ClockStyleFactory.dpInt(context, 23.5f), measureTextCeilPx(context, numText, 8.0f) + ClockStyleFactory.dpInt(context, 8f))
                bodyW + ClockStyleFactory.dpInt(context, 4.5f) + chgSidePx
            }
            StatusIconCatalog.STYLE_EXTRA_FILLED_CIRCLE ->
                ClockStyleFactory.dpInt(context, 19f) + chgSidePx
            StatusIconCatalog.STYLE_EXTRA_FLASH -> {
                val boltInPx = if (state.isCharging) ClockStyleFactory.dpInt(context, 6.6f) else 0
                max(ClockStyleFactory.dpInt(context, 28f), measureTextCeilPx(context, numText, 8.4f) + boltInPx + ClockStyleFactory.dpInt(context, 10.5f))
            }
            else -> ClockStyleFactory.dpInt(context, 28f)
        }
        return BatteryMeasuredSize(widthPx, heightPx)
    }

    fun draw(canvas: Canvas, context: Context, width: Float, height: Float, styleId: Int, state: BatteryRenderState) {
        if ((width <= 0f) || (height <= 0f)) return
        fillPaint.alpha = 255
        strokePaint.alpha = 255
        textPaint.alpha = 255

        val level = state.level.coerceIn(0, 100)
        val ratio = level / 100f
        val baseFg = if (state.isLightBg) AppColors.ICON_ON_LIGHT else AppColors.ICON_ON_DARK
        val muted = ColorUtils.setAlphaComponent(baseFg, if (state.isLightBg) 58 else 72)
        val accent = resolveAccentColor(state)
        val textOnFill = if (state.isLightBg) AppColors.TEXT_PRIMARY else AppColors.TEXT_ON_MINT
        val boltAccent = if (state.isLightBg) AppColors.ACCENT_MINT_ON_LIGHT else AppColors.ACCENT_MINT

        when (styleId) {
            StatusIconCatalog.STYLE_EXTRA_SEGMENTS ->
                drawSegments6(canvas, context, width, height, level, state, accent, muted, baseFg, boltAccent)
            StatusIconCatalog.STYLE_EXTRA_HEXAGON ->
                drawShapedDualClip(canvas, context, width, height, level, ratio, state, accent, muted, baseFg, textOnFill, boltAccent, isLeaf = false, hasNub = false)
            StatusIconCatalog.STYLE_EXTRA_HALF_RING ->
                drawHalfRing8(canvas, context, width, height, level, ratio, state.isCharging, accent, muted, baseFg, boltAccent)
            StatusIconCatalog.STYLE_EXTRA_UNDERLINE ->
                drawUnderline9(canvas, context, width, height, level, ratio, state, accent, muted, baseFg, boltAccent)
            StatusIconCatalog.STYLE_EXTRA_LEAF ->
                drawShapedDualClip(canvas, context, width, height, level, ratio, state, accent, muted, baseFg, textOnFill, boltAccent, isLeaf = true, hasNub = false)
            StatusIconCatalog.STYLE_EXTRA_NUMBER_BOX ->
                drawNumberBox11(canvas, context, width, height, level, state, accent, baseFg, boltAccent)
            StatusIconCatalog.STYLE_EXTRA_FILLED_BATTERY ->
                drawShapedDualClip(canvas, context, width, height, level, ratio, state, accent, muted, baseFg, textOnFill, boltAccent, isLeaf = false, hasNub = true)
            StatusIconCatalog.STYLE_EXTRA_FILLED_CIRCLE ->
                drawFilledCircle13(canvas, context, width, height, level, ratio, state.isCharging, accent, muted, baseFg, boltAccent)
            StatusIconCatalog.STYLE_EXTRA_FLASH ->
                drawFlash14(canvas, context, width, height, level, state)
        }
    }

    private fun resolveAccentColor(state: BatteryRenderState): Int = when {
        state.isCharging -> if (state.isLightBg) AppColors.ACCENT_MINT_ON_LIGHT else AppColors.ACCENT_MINT
        state.isLowBattery -> if (state.isLightBg) LOW_ON_LIGHT else LOW_ON_DARK
        state.isPowerSave -> if (state.isLightBg) SAVER_ON_LIGHT else SAVER_ON_DARK
        else -> if (state.isLightBg) AppColors.ACCENT_MINT_ON_LIGHT else AppColors.ACCENT_MINT
    }

    private fun resolveLightBorder(state: BatteryRenderState, fallbackFg: Int): Int = when {
        state.isCharging -> MINT_BORDER_LIGHT
        state.isLowBattery -> LOW_BORDER_LIGHT
        state.isPowerSave -> SAVER_BORDER_LIGHT
        else -> ColorUtils.setAlphaComponent(fallbackFg, 195)
    }

    // ID 6: Segmen (5 balok kapsul vertikal tanpa bingkai & tanpa nub)
    private fun drawSegments6(
        canvas: Canvas, context: Context, w: Float, h: Float, level: Int,
        state: BatteryRenderState, accent: Int, muted: Int, baseFg: Int, boltColor: Int
    ) {
        val count = 5
        val barW = dp(context, 3.2f)
        val barH = dp(context, 11.4f)
        val gap = dp(context, 1.7f)
        val barsTotalW = (count * barW) + ((count - 1) * gap)
        val boltArea = if (state.isCharging) dp(context, 6.2f) else 0f
        var left = (w - (barsTotalW + boltArea)) / 2f
        val top = (h - barH) / 2f
        val litCount = if (level <= 0) 0 else ceil(level / 20.0).toInt().coerceIn(1, count)
        val lightBorder = resolveLightBorder(state, baseFg)

        for (i in 0 until count) {
            val isLit = i < litCount
            setFillColor(if (isLit) accent else muted)
            rect.set(left, top, left + barW, top + barH)
            canvas.drawRoundRect(rect, barW / 2f, barW / 2f, fillPaint)
            if (state.isLightBg && isLit) {
                setStroke(dp(context, 0.65f), lightBorder)
                canvas.drawRoundRect(rect, barW / 2f, barW / 2f, strokePaint)
            }
            left += barW + gap
        }
        if (state.isCharging) {
            val boltCx = (w + barsTotalW - boltArea) / 2f + boltArea * 0.58f
            drawBolt(canvas, boltCx, h / 2f, dp(context, 4.6f), dp(context, 8.4f), boltColor)
        }
    }

    // ID 7 (Heksagon), ID 10 (Daun), dan ID 12 (Baterai isi): klip bentuk + Dual-Clip Split Text + petir kanan luar
    private fun drawShapedDualClip(
        canvas: Canvas, context: Context, w: Float, h: Float, level: Int, ratio: Float,
        state: BatteryRenderState, accent: Int, muted: Int, baseFg: Int,
        textOnFill: Int, boltColor: Int, isLeaf: Boolean, hasNub: Boolean
    ) {
        val cy = h / 2f
        val boltArea = if (state.isCharging) dp(context, 6.2f) else 0f
        val availW = w - boltArea
        val padH = dp(context, 1.0f)
        val nubW = if (hasNub) dp(context, 2.0f) else 0f
        val nubGap = if (hasNub) dp(context, 0.9f) else 0f
        val shapeL = padH
        val shapeR = availW - padH - nubGap - nubW
        val shapeH = dp(context, if (hasNub) 12.8f else 13.0f)
        val shapeT = cy - shapeH / 2f
        val shapeB = shapeT + shapeH

        clipAreaPath.reset()
        when {
            hasNub -> {
                rect.set(shapeL, shapeT, shapeR, shapeB)
                val corner = dp(context, 3.8f)
                clipAreaPath.addRoundRect(rect, corner, corner, Path.Direction.CW)
            }
            isLeaf -> buildLeafPath(clipAreaPath, shapeL, shapeT, shapeR, shapeB)
            else -> buildHexagonPath(clipAreaPath, shapeL, shapeT, shapeR, shapeB, dp(context, 4.0f))
        }

        setFillColor(muted)
        canvas.drawPath(clipAreaPath, fillPaint)

        // fillRightX dihitung tepat dari shapeL + lebarAreaIsi * ratio agar peralihan warna angka sejajar tepi isi
        val fillRightX = shapeL + (shapeR - shapeL) * ratio
        if (level > 0) {
            val s = canvas.save()
            try {
                canvas.clipPath(clipAreaPath)
                setFillColor(accent)
                rect.set(shapeL, shapeT - dp(context, 2f), fillRightX, shapeB + dp(context, 2f))
                canvas.drawRect(rect, fillPaint)
            } finally {
                canvas.restoreToCount(s)
            }
        }

        val frameColor = when {
            state.isLightBg -> resolveLightBorder(state, baseFg)
            hasNub -> ColorUtils.setAlphaComponent(baseFg, 195)
            else -> ColorUtils.setAlphaComponent(accent, 225)
        }
        setStroke(dp(context, if (hasNub) 1.2f else 1.25f), frameColor)
        canvas.drawPath(clipAreaPath, strokePaint)

        if (hasNub) {
            setFillColor(frameColor)
            val nubL = shapeR + nubGap
            rect.set(nubL, cy - dp(context, 2.5f), nubL + nubW, cy + dp(context, 2.5f))
            canvas.drawRoundRect(rect, dp(context, 1f), dp(context, 1f), fillPaint)
        }

        drawDualClipCenteredText(
            canvas, context, w, h, centerX = (shapeL + shapeR) / 2f, centerY = cy,
            label = level.toString(), level = level,
            fillRightX = fillRightX, textOnFill = textOnFill, textOnEmpty = baseFg
        )
        if (state.isCharging) {
            drawBolt(canvas, availW + boltArea * 0.55f, cy, dp(context, 4.6f), dp(context, 8.4f), boltColor)
        }
    }

    private fun buildHexagonPath(target: Path, l: Float, t: Float, r: Float, b: Float, tip: Float) {
        val cy = (t + b) / 2f
        val safeTip = min(tip, (r - l) * 0.35f)
        target.moveTo(l, cy)
        target.lineTo(l + safeTip, t)
        target.lineTo(r - safeTip, t)
        target.lineTo(r, cy)
        target.lineTo(r - safeTip, b)
        target.lineTo(l + safeTip, b)
        target.close()
    }

    private fun buildLeafPath(target: Path, l: Float, t: Float, r: Float, b: Float) {
        val w = r - l
        val h = b - t
        val cy = (t + b) / 2f
        val leftY = cy + h * 0.14f
        val rightTipY = cy - h * 0.18f
        target.moveTo(l, leftY)
        target.cubicTo(l + w * 0.12f, t - h * 0.08f, l + w * 0.68f, t - h * 0.06f, r, rightTipY)
        target.cubicTo(l + w * 0.78f, b + h * 0.10f, l + w * 0.18f, b + h * 0.08f, l, leftY)
        target.close()
    }

    // ID 8: Setengah cincin (margin atas 2.1dp menjaga ujung Cap.ROUND aman di tinggi 18dp)
    private fun drawHalfRing8(
        canvas: Canvas, context: Context, w: Float, h: Float, level: Int, ratio: Float,
        isCharging: Boolean, accent: Int, muted: Int, baseFg: Int, boltColor: Int
    ) {
        val boltArea = if (isCharging) dp(context, 6.2f) else 0f
        val availW = w - boltArea
        val cx = availW / 2f
        val strokeW = dp(context, 2.0f)
        val radius = min(dp(context, 7.6f), (availW - strokeW * 2f) / 2f)
        val arcCenterY = dp(context, 2.1f) + radius

        rect.set(cx - radius, arcCenterY - radius, cx + radius, arcCenterY + radius)
        setStroke(strokeW, muted)
        canvas.drawArc(rect, 180f, 180f, false, strokePaint)
        if (level > 0) {
            setStroke(strokeW, accent)
            canvas.drawArc(rect, 180f, (180f * ratio).coerceIn(0f, 180f), false, strokePaint)
        }

        configureTextPaint(context, 7.3f)
        textPaint.color = if (level <= 20 && !isCharging) accent else baseFg
        val textY = dp(context, 13.1f) - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(level.toString(), cx, textY, textPaint)
        if (isCharging) {
            drawBolt(canvas, availW + boltArea * 0.55f, h / 2f, dp(context, 4.6f), dp(context, 8.4f), boltColor)
        }
    }

    // ID 9: Garis bawah (teks persen + petir saat cas di atas bilah progres horizontal tipis)
    private fun drawUnderline9(
        canvas: Canvas, context: Context, w: Float, h: Float, level: Int, ratio: Float,
        state: BatteryRenderState, accent: Int, muted: Int, baseFg: Int, boltColor: Int
    ) {
        configureTextPaint(context, 8.0f)
        val label = "$level%"
        val textW = textPaint.measureText(label)
        val boltW = if (state.isCharging) dp(context, 4.4f) else 0f
        val gap = if (state.isCharging) dp(context, 1.5f) else 0f
        val startX = (w - (boltW + gap + textW)) / 2f
        val topRowCy = h * 0.38f

        if (state.isCharging) {
            drawBolt(canvas, startX + boltW / 2f, topRowCy, boltW, dp(context, 7.6f), boltColor)
        }
        textPaint.color = if (state.isLowBattery && !state.isCharging) accent else baseFg
        val textBaseline = topRowCy - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(label, startX + boltW + gap + textW / 2f, textBaseline, textPaint)

        val barPad = dp(context, 1.5f)
        val barR = w - barPad
        val barH = dp(context, 2.4f)
        val barT = h - dp(context, 4.6f)
        val barRadius = barH / 2f
        setFillColor(muted)
        rect.set(barPad, barT, barR, barT + barH)
        canvas.drawRoundRect(rect, barRadius, barRadius, fillPaint)

        if (level > 0) {
            val fillW = max(barH, (barR - barPad) * ratio)
            setFillColor(accent)
            rect.set(barPad, barT, min(barR, barPad + fillW), barT + barH)
            canvas.drawRoundRect(rect, barRadius, barRadius, fillPaint)
            if (state.isLightBg) {
                setStroke(dp(context, 0.55f), resolveLightBorder(state, baseFg))
                canvas.drawRoundRect(rect, barRadius, barRadius, strokePaint)
            }
        }
    }

    // ID 11: Kotak angka (bingkai tebal + nub kanan + isian tipis ~18% dengan reset alpha 255)
    private fun drawNumberBox11(
        canvas: Canvas, context: Context, w: Float, h: Float, level: Int,
        state: BatteryRenderState, accent: Int, baseFg: Int, boltColor: Int
    ) {
        val cy = h / 2f
        val nubW = dp(context, 2.0f)
        val nubGap = dp(context, 0.9f)
        val bodyL = dp(context, 1.0f)
        val bodyR = w - bodyL - nubGap - nubW
        val bodyH = dp(context, 12.8f)
        val bodyT = cy - bodyH / 2f
        val corner = dp(context, 3.8f)

        fillPaint.color = accent
        fillPaint.alpha = 46
        rect.set(bodyL, bodyT, bodyR, bodyT + bodyH)
        canvas.drawRoundRect(rect, corner, corner, fillPaint)
        fillPaint.alpha = 255

        setStroke(dp(context, 1.65f), accent)
        canvas.drawRoundRect(rect, corner, corner, strokePaint)

        setFillColor(accent)
        val nubL = bodyR + nubGap
        rect.set(nubL, cy - dp(context, 2.5f), nubL + nubW, cy + dp(context, 2.5f))
        canvas.drawRoundRect(rect, dp(context, 1f), dp(context, 1f), fillPaint)

        val textColor = if (state.isLowBattery && !state.isCharging) accent else baseFg
        drawInlineBoltAndNumber(canvas, context, (bodyL + bodyR) / 2f, cy, level, 8.2f, state.isCharging, textColor, boltColor)
    }

    // ID 13: Lingkaran isi (cincin 360° Cap.ROUND + angka rapat di tengah + petir kanan luar saat cas)
    private fun drawFilledCircle13(
        canvas: Canvas, context: Context, w: Float, h: Float, level: Int, ratio: Float,
        isCharging: Boolean, accent: Int, muted: Int, baseFg: Int, boltColor: Int
    ) {
        val boltArea = if (isCharging) dp(context, 6.2f) else 0f
        val availW = w - boltArea
        val cx = availW / 2f
        val cy = h / 2f
        val strokeW = dp(context, 1.85f)
        val radius = min(availW, h) / 2f - dp(context, 1.5f)

        setStroke(strokeW, muted)
        canvas.drawCircle(cx, cy, radius, strokePaint)
        if (level > 0) {
            setStroke(strokeW, accent)
            rect.set(cx - radius, cy - radius, cx + radius, cy + radius)
            canvas.drawArc(rect, -90f, (ratio * 360f).coerceIn(0f, 360f), false, strokePaint)
        }

        configureTextPaint(context, if (level >= 100) 5.8f else 6.8f)
        textPaint.color = if (level <= 20 && !isCharging) accent else baseFg
        val textY = cy - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(level.toString(), cx, textY, textPaint)
        if (isCharging) {
            drawBolt(canvas, availW + boltArea * 0.55f, cy, dp(context, 4.6f), dp(context, 8.4f), boltColor)
        }
    }

    // ID 14: Kilat (pil solid kontras tinggi; petir hanya tampil saat isCharging = true)
    private fun drawFlash14(canvas: Canvas, context: Context, w: Float, h: Float, level: Int, state: BatteryRenderState) {
        val cy = h / 2f
        val pillH = dp(context, 13.8f)
        val pillW = w - dp(context, 2.0f)
        val left = (w - pillW) / 2f
        val top = cy - pillH / 2f
        val radius = pillH / 2f

        var pillFill: Int
        var contentColor: Int
        var borderColor = Color.TRANSPARENT
        when {
            state.isCharging -> if (state.isLightBg) {
                pillFill = AppColors.ACCENT_MINT_ON_LIGHT; contentColor = AppColors.TEXT_PRIMARY; borderColor = MINT_BORDER_LIGHT
            } else {
                pillFill = AppColors.ACCENT_MINT; contentColor = AppColors.TEXT_ON_MINT
            }
            state.isLowBattery -> if (state.isLightBg) {
                pillFill = LOW_ON_LIGHT; contentColor = AppColors.TEXT_PRIMARY; borderColor = LOW_BORDER_LIGHT
            } else {
                pillFill = LOW_ON_DARK; contentColor = AppColors.TEXT_ON_MINT
            }
            state.isPowerSave -> if (state.isLightBg) {
                pillFill = SAVER_ON_LIGHT; contentColor = AppColors.TEXT_PRIMARY; borderColor = SAVER_BORDER_LIGHT
            } else {
                pillFill = SAVER_ON_DARK; contentColor = AppColors.TEXT_ON_MINT
            }
            else -> if (state.isLightBg) {
                pillFill = Color.WHITE; contentColor = AppColors.ICON_ON_LIGHT; borderColor = AppColors.ICON_ON_LIGHT
            } else {
                pillFill = AppColors.ICON_ON_DARK; contentColor = AppColors.TEXT_ON_MINT
            }
        }

        setFillColor(pillFill)
        rect.set(left, top, left + pillW, top + pillH)
        canvas.drawRoundRect(rect, radius, radius, fillPaint)
        if (borderColor != Color.TRANSPARENT) {
            setStroke(dp(context, 1.15f), borderColor)
            canvas.drawRoundRect(rect, radius, radius, strokePaint)
        }
        drawInlineBoltAndNumber(canvas, context, w / 2f, cy, level, 8.4f, state.isCharging, contentColor, contentColor)
    }

    private fun drawDualClipCenteredText(
        canvas: Canvas, context: Context, w: Float, h: Float,
        centerX: Float, centerY: Float, label: String,
        level: Int, fillRightX: Float, textOnFill: Int, textOnEmpty: Int
    ) {
        configureTextPaint(context, 8.0f)
        val baselineY = centerY - (textPaint.descent() + textPaint.ascent()) / 2f
        if (level > 0) {
            val s1 = canvas.save()
            try {
                canvas.clipRect(0f, 0f, fillRightX, h)
                textPaint.color = textOnFill
                canvas.drawText(label, centerX, baselineY, textPaint)
            } finally {
                canvas.restoreToCount(s1)
            }
        }
        if (level < 100) {
            val s2 = canvas.save()
            try {
                canvas.clipRect(fillRightX, 0f, w, h)
                textPaint.color = textOnEmpty
                canvas.drawText(label, centerX, baselineY, textPaint)
            } finally {
                canvas.restoreToCount(s2)
            }
        }
    }

    private fun drawInlineBoltAndNumber(
        canvas: Canvas, context: Context, centerX: Float, centerY: Float,
        level: Int, sizeDp: Float, showBolt: Boolean, textColor: Int, boltColor: Int
    ) {
        configureTextPaint(context, sizeDp)
        val label = level.toString()
        textPaint.color = textColor
        val baselineY = centerY - (textPaint.descent() + textPaint.ascent()) / 2f
        if (!showBolt) {
            canvas.drawText(label, centerX, baselineY, textPaint)
            return
        }
        val textW = textPaint.measureText(label)
        val boltW = dp(context, 4.6f)
        val gap = dp(context, 1.6f)
        val startX = centerX - (boltW + gap + textW) / 2f
        drawBolt(canvas, startX + boltW / 2f, centerY, boltW, dp(context, 8.0f), boltColor)
        canvas.drawText(label, startX + boltW + gap + textW / 2f, baselineY, textPaint)
    }

    private fun drawBolt(canvas: Canvas, cx: Float, cy: Float, boltW: Float, boltH: Float, color: Int) {
        val hw = boltW / 2f
        val hh = boltH / 2f
        boltPath.reset()
        boltPath.moveTo(cx + hw * 0.22f, cy - hh)
        boltPath.lineTo(cx - hw, cy + hh * 0.10f)
        boltPath.lineTo(cx - hw * 0.08f, cy + hh * 0.10f)
        boltPath.lineTo(cx - hw * 0.26f, cy + hh)
        boltPath.lineTo(cx + hw, cy - hh * 0.10f)
        boltPath.lineTo(cx + hw * 0.08f, cy - hh * 0.10f)
        boltPath.close()
        setFillColor(color)
        canvas.drawPath(boltPath, fillPaint)
    }

    private fun setFillColor(color: Int) {
        fillPaint.color = color
        fillPaint.alpha = Color.alpha(color)
    }

    private fun setStroke(widthPx: Float, color: Int) {
        strokePaint.strokeWidth = widthPx
        strokePaint.color = color
        strokePaint.alpha = Color.alpha(color)
    }

    private fun dp(context: Context, value: Float): Float = ClockStyleFactory.dpFloat(context, value)
}
