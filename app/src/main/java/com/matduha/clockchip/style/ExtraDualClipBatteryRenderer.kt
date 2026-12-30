/**
 * Mesin gambar `Canvas` zero-allocation khusus 3 gaya baterai ekstra berbasis Dual-Clip Split Text:
 * 7 = Heksagon, 10 = Daun, 12 = Baterai isi.
 * Menyediakan pula konstanta warna dan helper `internal` (warna aksen, border terang, dan petir Path)
 * yang dipakai bersama oleh [ExtraBatteryRenderer] agar tidak ada duplikasi logika maupun alokasi objek.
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

class ExtraDualClipBatteryRenderer {

    companion object {
        internal val LOW_ON_DARK: Int = Color.parseColor("#FF5252")
        internal val LOW_ON_LIGHT: Int = Color.parseColor("#D32F2F")
        internal val LOW_BORDER_LIGHT: Int = Color.parseColor("#9A0007")
        internal val SAVER_ON_DARK: Int = Color.parseColor("#FFB74D")
        internal val SAVER_ON_LIGHT: Int = Color.parseColor("#D97706")
        internal val SAVER_BORDER_LIGHT: Int = Color.parseColor("#92400E")
        internal val MINT_BORDER_LIGHT: Int = Color.parseColor("#065F46")

        internal fun isDualClipStyle(styleId: Int): Boolean =
            (styleId == StatusIconCatalog.STYLE_EXTRA_HEXAGON) ||
                (styleId == StatusIconCatalog.STYLE_EXTRA_LEAF) ||
                (styleId == StatusIconCatalog.STYLE_EXTRA_FILLED_BATTERY)

        internal fun resolveAccentColor(state: BatteryRenderState): Int = when {
            state.isCharging -> if (state.isLightBg) AppColors.ACCENT_MINT_ON_LIGHT else AppColors.ACCENT_MINT
            state.isLowBattery -> if (state.isLightBg) LOW_ON_LIGHT else LOW_ON_DARK
            state.isPowerSave -> if (state.isLightBg) SAVER_ON_LIGHT else SAVER_ON_DARK
            else -> if (state.isLightBg) AppColors.ACCENT_MINT_ON_LIGHT else AppColors.ACCENT_MINT
        }

        internal fun resolveLightBorder(state: BatteryRenderState, fallbackFg: Int): Int = when {
            state.isCharging -> MINT_BORDER_LIGHT
            state.isLowBattery -> LOW_BORDER_LIGHT
            state.isPowerSave -> SAVER_BORDER_LIGHT
            else -> ColorUtils.setAlphaComponent(fallbackFg, 195)
        }

        internal fun drawBolt(
            canvas: Canvas,
            boltPath: Path,
            fillPaint: Paint,
            cx: Float,
            cy: Float,
            boltW: Float,
            boltH: Float,
            color: Int
        ) {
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
            fillPaint.color = color
            fillPaint.alpha = Color.alpha(color)
            canvas.drawPath(boltPath, fillPaint)
            fillPaint.alpha = 255
        }
    }

    // Seluruh objek grafis disimpan sekali sebagai properti kelas (zero-allocation di onDraw)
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
    private val shapePath = Path()
    private val clipAreaPath = Path()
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
            StatusIconCatalog.STYLE_EXTRA_HEXAGON, StatusIconCatalog.STYLE_EXTRA_LEAF ->
                max(
                    ClockStyleFactory.dpInt(context, 27f),
                    measureTextCeilPx(context, numText, 8.0f) + ClockStyleFactory.dpInt(context, 12f)
                ) + chgSidePx
            StatusIconCatalog.STYLE_EXTRA_FILLED_BATTERY -> {
                val bodyW = max(
                    ClockStyleFactory.dpInt(context, 23.5f),
                    measureTextCeilPx(context, numText, 8.0f) + ClockStyleFactory.dpInt(context, 8f)
                )
                bodyW + ClockStyleFactory.dpInt(context, 4.5f) + chgSidePx
            }
            else -> ClockStyleFactory.dpInt(context, 28f)
        }
        return BatteryMeasuredSize(widthPx, heightPx)
    }

    fun draw(canvas: Canvas, context: Context, width: Float, height: Float, styleId: Int, state: BatteryRenderState) {
        if ((width <= 0f) || (height <= 0f)) return
        resetPaintAlphas()

        val level = state.level.coerceIn(0, 100)
        val ratio = level / 100f
        val baseFg = if (state.isLightBg) AppColors.ICON_ON_LIGHT else AppColors.ICON_ON_DARK
        val muted = ColorUtils.setAlphaComponent(baseFg, if (state.isLightBg) 58 else 72)
        val accent = resolveAccentColor(state)
        val textOnFill = if (state.isLightBg) AppColors.TEXT_PRIMARY else AppColors.TEXT_ON_MINT
        val boltAccent = if (state.isLightBg) AppColors.ACCENT_MINT_ON_LIGHT else AppColors.ACCENT_MINT

        when (styleId) {
            StatusIconCatalog.STYLE_EXTRA_HEXAGON ->
                drawShapedDualClip(canvas, context, width, height, level, ratio, state, accent, muted, baseFg, textOnFill, boltAccent, isLeaf = false, hasNub = false)
            StatusIconCatalog.STYLE_EXTRA_LEAF ->
                drawShapedDualClip(canvas, context, width, height, level, ratio, state, accent, muted, baseFg, textOnFill, boltAccent, isLeaf = true, hasNub = false)
            StatusIconCatalog.STYLE_EXTRA_FILLED_BATTERY ->
                drawShapedDualClip(canvas, context, width, height, level, ratio, state, accent, muted, baseFg, textOnFill, boltAccent, isLeaf = false, hasNub = true)
        }
        resetPaintAlphas()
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

        shapePath.reset()
        when {
            hasNub -> {
                rect.set(shapeL, shapeT, shapeR, shapeB)
                val corner = dp(context, 3.8f)
                shapePath.addRoundRect(rect, corner, corner, Path.Direction.CW)
            }
            isLeaf -> buildLeafPath(shapePath, shapeL, shapeT, shapeR, shapeB)
            else -> buildHexagonPath(shapePath, shapeL, shapeT, shapeR, shapeB, dp(context, 4.0f))
        }
        clipAreaPath.set(shapePath)

        setFillColor(muted)
        canvas.drawPath(shapePath, fillPaint)
        fillPaint.alpha = 255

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
                fillPaint.alpha = 255
            }
        }

        val frameColor = when {
            state.isLightBg -> resolveLightBorder(state, baseFg)
            hasNub -> ColorUtils.setAlphaComponent(baseFg, 195)
            else -> ColorUtils.setAlphaComponent(accent, 225)
        }
        setStroke(dp(context, if (hasNub) 1.2f else 1.25f), frameColor)
        canvas.drawPath(shapePath, strokePaint)
        strokePaint.alpha = 255

        if (hasNub) {
            setFillColor(frameColor)
            val nubL = shapeR + nubGap
            rect.set(nubL, cy - dp(context, 2.5f), nubL + nubW, cy + dp(context, 2.5f))
            canvas.drawRoundRect(rect, dp(context, 1f), dp(context, 1f), fillPaint)
            fillPaint.alpha = 255
        }

        drawDualClipCenteredText(
            canvas, context, w, h, centerX = (shapeL + shapeR) / 2f, centerY = cy,
            label = level.toString(), level = level,
            fillRightX = fillRightX, textOnFill = textOnFill, textOnEmpty = baseFg
        )
        if (state.isCharging) {
            drawBolt(canvas, boltPath, fillPaint, availW + boltArea * 0.55f, cy, dp(context, 4.6f), dp(context, 8.4f), boltColor)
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
                textPaint.alpha = Color.alpha(textOnFill)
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
                textPaint.alpha = Color.alpha(textOnEmpty)
                canvas.drawText(label, centerX, baselineY, textPaint)
            } finally {
                canvas.restoreToCount(s2)
            }
        }
        textPaint.alpha = 255
    }

    private fun resetPaintAlphas() {
        fillPaint.alpha = 255
        strokePaint.alpha = 255
        textPaint.alpha = 255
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
