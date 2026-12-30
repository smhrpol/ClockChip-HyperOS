/**
 * Mesin gambar `Canvas` zero-allocation untuk 6 gaya baterai tambahan non-Dual-Clip:
 * 6 = Segmen, 8 = Setengah cincin, 9 = Garis bawah, 11 = Kotak angka,
 * 13 = Lingkaran isi, 14 = Kilat.
 * Untuk 3 gaya Dual-Clip (7 = Heksagon, 10 = Daun, 12 = Baterai isi), lihat [ExtraDualClipBatteryRenderer].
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
    private val boltPath = Path()
    private val rect = RectF()

    private fun configureTextPaint(context: Context, sizeDp: Float) {
        textPaint.textSize = dp(context, sizeDp)
        textPaint.isFakeBoldText = true
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.alpha = 255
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
        val accent = ExtraDualClipBatteryRenderer.resolveAccentColor(state)
        val boltAccent = if (state.isLightBg) AppColors.ACCENT_MINT_ON_LIGHT else AppColors.ACCENT_MINT

        when (styleId) {
            StatusIconCatalog.STYLE_EXTRA_SEGMENTS ->
                drawSegments6(canvas, context, width, height, level, state, accent, muted, baseFg, boltAccent)
            StatusIconCatalog.STYLE_EXTRA_HALF_RING ->
                drawHalfRing8(canvas, context, width, height, level, ratio, state.isCharging, accent, muted, baseFg, boltAccent)
            StatusIconCatalog.STYLE_EXTRA_UNDERLINE ->
                drawUnderline9(canvas, context, width, height, level, ratio, state, accent, muted, baseFg, boltAccent)
            StatusIconCatalog.STYLE_EXTRA_NUMBER_BOX ->
                drawNumberBox11(canvas, context, width, height, level, state, accent, baseFg, boltAccent)
            StatusIconCatalog.STYLE_EXTRA_FILLED_CIRCLE ->
                drawFilledCircle13(canvas, context, width, height, level, ratio, state.isCharging, accent, muted, baseFg, boltAccent)
            StatusIconCatalog.STYLE_EXTRA_FLASH ->
                drawFlash14(canvas, context, width, height, level, state)
        }
        fillPaint.alpha = 255
        strokePaint.alpha = 255
        textPaint.alpha = 255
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
        val lightBorder = ExtraDualClipBatteryRenderer.resolveLightBorder(state, baseFg)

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
            ExtraDualClipBatteryRenderer.drawBolt(canvas, boltPath, fillPaint, boltCx, h / 2f, dp(context, 4.6f), dp(context, 8.4f), boltColor)
        }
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
            ExtraDualClipBatteryRenderer.drawBolt(canvas, boltPath, fillPaint, availW + boltArea * 0.55f, h / 2f, dp(context, 4.6f), dp(context, 8.4f), boltColor)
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
            ExtraDualClipBatteryRenderer.drawBolt(canvas, boltPath, fillPaint, startX + boltW / 2f, topRowCy, boltW, dp(context, 7.6f), boltColor)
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
                setStroke(dp(context, 0.55f), ExtraDualClipBatteryRenderer.resolveLightBorder(state, baseFg))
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
            ExtraDualClipBatteryRenderer.drawBolt(canvas, boltPath, fillPaint, availW + boltArea * 0.55f, cy, dp(context, 4.6f), dp(context, 8.4f), boltColor)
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
                pillFill = AppColors.ACCENT_MINT_ON_LIGHT; contentColor = AppColors.TEXT_PRIMARY; borderColor = ExtraDualClipBatteryRenderer.MINT_BORDER_LIGHT
            } else {
                pillFill = AppColors.ACCENT_MINT; contentColor = AppColors.TEXT_ON_MINT
            }
            state.isLowBattery -> if (state.isLightBg) {
                pillFill = ExtraDualClipBatteryRenderer.LOW_ON_LIGHT; contentColor = AppColors.TEXT_PRIMARY; borderColor = ExtraDualClipBatteryRenderer.LOW_BORDER_LIGHT
            } else {
                pillFill = ExtraDualClipBatteryRenderer.LOW_ON_DARK; contentColor = AppColors.TEXT_ON_MINT
            }
            state.isPowerSave -> if (state.isLightBg) {
                pillFill = ExtraDualClipBatteryRenderer.SAVER_ON_LIGHT; contentColor = AppColors.TEXT_PRIMARY; borderColor = ExtraDualClipBatteryRenderer.SAVER_BORDER_LIGHT
            } else {
                pillFill = ExtraDualClipBatteryRenderer.SAVER_ON_DARK; contentColor = AppColors.TEXT_ON_MINT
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
        ExtraDualClipBatteryRenderer.drawBolt(canvas, boltPath, fillPaint, startX + boltW / 2f, centerY, boltW, dp(context, 8.0f), boltColor)
        canvas.drawText(label, startX + boltW + gap + textW / 2f, baselineY, textPaint)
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
