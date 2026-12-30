/**
 * Mesin gambar `Canvas` tunggal untuk ikon Baterai (0..5: Default, Kapsul, Garis tipis, Titik, Cincin, Mint).
 * Dipakai bersama oleh `StatusIconPreviewView` (aplikasi) dan `BatteryChipView` (SystemUI).
 * Disimpan sebagai properti kelas View agar `Paint`, `RectF`, dan `Path` tidak dialokasikan ulang di `onDraw()`.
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

data class BatteryRenderState(
    val level: Int = 85,
    val isCharging: Boolean = false,
    val isPowerSave: Boolean = false,
    val isLowBattery: Boolean = false,
    val isLightBg: Boolean = false
)

data class BatteryMeasuredSize(
    val widthPx: Int,
    val heightPx: Int
)

class BatteryCanvasRenderer {

    companion object {
        private val LOW_BATT_ON_DARK: Int = Color.parseColor("#FF5252")
        private val LOW_BATT_ON_LIGHT: Int = Color.parseColor("#D32F2F")
        private val LOW_BATT_BORDER_LIGHT: Int = Color.parseColor("#9A0007")
        private val SAVER_AMBER_FILL: Int = Color.parseColor("#FFB74D")
        private val SAVER_AMBER_ON_LIGHT: Int = Color.parseColor("#C26A00")
        private val SAVER_BORDER_LIGHT: Int = Color.parseColor("#B45309")
    }

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val tempRect = RectF()
    private val boltPath = Path()
    private val daviinciiiRenderer = DaviinciiiBatteryRenderer()
    private val extraRenderer = ExtraBatteryRenderer()
    private val extraDualClipRenderer = ExtraDualClipBatteryRenderer()

    // Ukuran teks berbasis dp (bukan sp) dan identik antara measureSize & draw
    private fun configurePercentTextPaint(context: Context) {
        textPaint.textSize = ClockStyleFactory.dpFloat(context, 8.5f)
        textPaint.isFakeBoldText = true
        textPaint.textAlign = Paint.Align.CENTER
    }

    fun measureSize(context: Context, styleId: Int, state: BatteryRenderState): BatteryMeasuredSize {
        if (StatusIconCatalog.isDaviinciiiBatteryStyle(styleId)) {
            return daviinciiiRenderer.measureSize(context, styleId)
        }
        if (ExtraDualClipBatteryRenderer.isDualClipStyle(styleId)) {
            return extraDualClipRenderer.measureSize(context, styleId, state)
        }
        if (StatusIconCatalog.isExtraBatteryStyle(styleId)) {
            return extraRenderer.measureSize(context, styleId, state)
        }
        val heightPx = ClockStyleFactory.dpInt(context, 18f)
        val clampedLevel = state.level.coerceIn(0, 100)

        val widthPx = when (styleId) {
            StatusIconCatalog.STYLE_CAPSULE, StatusIconCatalog.STYLE_MINT -> {
                configurePercentTextPaint(context)
                val textWidthPx = ceil(textPaint.measureText(clampedLevel.toString()).toDouble()).toInt()
                val boltExtraPx = if (state.isCharging) ClockStyleFactory.dpInt(context, 7.5f) else 0
                val horizontalPadPx = ClockStyleFactory.dpInt(context, 11f)
                max(ClockStyleFactory.dpInt(context, 32f), textWidthPx + boltExtraPx + horizontalPadPx)
            }
            StatusIconCatalog.STYLE_RING -> ClockStyleFactory.dpInt(context, 20f)
            StatusIconCatalog.STYLE_THIN_LINE, StatusIconCatalog.STYLE_DOTS ->
                ClockStyleFactory.dpInt(context, if (state.isCharging) 34f else 28f)
            else -> ClockStyleFactory.dpInt(context, 28f)
        }
        return BatteryMeasuredSize(widthPx, heightPx)
    }

    fun draw(
        canvas: Canvas,
        context: Context,
        width: Float,
        height: Float,
        styleId: Int,
        state: BatteryRenderState
    ) {
        if ((width <= 0f) || (height <= 0f)) return
        if (StatusIconCatalog.isDaviinciiiBatteryStyle(styleId)) {
            daviinciiiRenderer.draw(canvas, width, height, styleId, state)
            return
        }
        if (ExtraDualClipBatteryRenderer.isDualClipStyle(styleId)) {
            extraDualClipRenderer.draw(canvas, context, width, height, styleId, state)
            return
        }
        if (StatusIconCatalog.isExtraBatteryStyle(styleId)) {
            extraRenderer.draw(canvas, context, width, height, styleId, state)
            return
        }

        val level = state.level.coerceIn(0, 100)
        val ratio = level / 100f
        val baseFg = if (state.isLightBg) AppColors.ICON_ON_LIGHT else AppColors.ICON_ON_DARK
        val mutedColor = ColorUtils.setAlphaComponent(baseFg, if (state.isLightBg) 65 else 75)
        val activeColor = resolveNonMintActiveColor(state, baseFg)
        val boltAccent = if (state.isLightBg) AppColors.ACCENT_MINT_ON_LIGHT else AppColors.ACCENT_MINT

        when (styleId) {
            StatusIconCatalog.STYLE_CAPSULE ->
                drawCapsuleStyle(canvas, context, width, height, level, state.isCharging, activeColor, mutedColor, boltAccent)
            StatusIconCatalog.STYLE_THIN_LINE ->
                drawThinLineStyle(canvas, context, width, height, ratio, state.isCharging, baseFg, activeColor, boltAccent)
            StatusIconCatalog.STYLE_DOTS ->
                drawDotsStyle(canvas, context, width, height, level, state.isCharging, activeColor, mutedColor, boltAccent)
            StatusIconCatalog.STYLE_RING ->
                drawRingStyle(canvas, context, width, height, ratio, state.isCharging, activeColor, mutedColor, boltAccent)
            StatusIconCatalog.STYLE_MINT ->
                drawMintStyle(canvas, context, width, height, level, state)
            else ->
                drawDefaultPreviewStyle(canvas, context, width, height, ratio, state.isCharging, baseFg, activeColor, boltAccent)
        }
    }

    private fun resolveNonMintActiveColor(state: BatteryRenderState, baseFg: Int): Int = when {
        state.isLowBattery && !state.isCharging -> if (state.isLightBg) LOW_BATT_ON_LIGHT else LOW_BATT_ON_DARK
        state.isPowerSave && !state.isCharging -> if (state.isLightBg) SAVER_AMBER_ON_LIGHT else SAVER_AMBER_FILL
        else -> baseFg
    }

    private fun drawDefaultPreviewStyle(
        canvas: Canvas, context: Context, w: Float, h: Float, ratio: Float,
        isCharging: Boolean, frameColor: Int, fillColor: Int, boltColor: Int
    ) {
        val cy = h / 2f
        val bodyH = dp(context, 11.5f)
        val bodyW = dp(context, 21f)
        val tipW = dp(context, 2f)
        val left = (w - (bodyW + tipW + dp(context, 1f))) / 2f
        val top = cy - bodyH / 2f

        strokePaint.strokeWidth = dp(context, 1.4f)
        strokePaint.color = frameColor
        tempRect.set(left, top, left + bodyW, top + bodyH)
        canvas.drawRoundRect(tempRect, dp(context, 3f), dp(context, 3f), strokePaint)

        fillPaint.color = frameColor
        tempRect.set(left + bodyW + dp(context, 1f), cy - dp(context, 2.4f), left + bodyW + dp(context, 1f) + tipW, cy + dp(context, 2.4f))
        canvas.drawRoundRect(tempRect, dp(context, 1f), dp(context, 1f), fillPaint)

        val inset = dp(context, 2.2f)
        val maxInnerW = bodyW - inset * 2f
        val innerW = (maxInnerW * ratio).coerceIn(0f, maxInnerW)
        if (innerW > 0.5f) {
            fillPaint.color = fillColor
            tempRect.set(left + inset, top + inset, left + inset + innerW, top + bodyH - inset)
            canvas.drawRoundRect(tempRect, dp(context, 1.5f), dp(context, 1.5f), fillPaint)
        }
        if (isCharging) {
            drawChargingBolt(canvas, left + bodyW / 2f, cy, dp(context, 5.2f), dp(context, 8.6f), boltColor)
        }
    }

    private fun drawCapsuleStyle(
        canvas: Canvas, context: Context, w: Float, h: Float, level: Int,
        isCharging: Boolean, strokeAndTextColor: Int, mutedFillColor: Int, boltColor: Int
    ) {
        val cy = h / 2f
        val pillH = dp(context, 14f)
        val pillW = w - dp(context, 2f)
        val left = (w - pillW) / 2f
        val top = cy - pillH / 2f
        val radius = pillH / 2f

        fillPaint.color = mutedFillColor
        tempRect.set(left, top, left + pillW, top + pillH)
        canvas.drawRoundRect(tempRect, radius, radius, fillPaint)

        strokePaint.strokeWidth = dp(context, 1.3f)
        strokePaint.color = strokeAndTextColor
        canvas.drawRoundRect(tempRect, radius, radius, strokePaint)

        drawPillContentBoltAndNumber(canvas, context, w / 2f, cy, level, isCharging, strokeAndTextColor, boltColor)
    }

    private fun drawMintStyle(
        canvas: Canvas, context: Context, w: Float, h: Float, level: Int, state: BatteryRenderState
    ) {
        val cy = h / 2f
        val pillH = dp(context, 14f)
        val pillW = w - dp(context, 2f)
        val left = (w - pillW) / 2f
        val top = cy - pillH / 2f
        val radius = pillH / 2f

        val pillFillColor: Int
        val contentColor: Int
        val lightBgBorderColor: Int
        when {
            state.isLowBattery && !state.isCharging -> {
                if (state.isLightBg) {
                    pillFillColor = LOW_BATT_ON_LIGHT
                    contentColor = AppColors.TEXT_PRIMARY     // #F5F6FA di atas merah gelap #D32F2F
                } else {
                    pillFillColor = LOW_BATT_ON_DARK
                    contentColor = AppColors.TEXT_ON_MINT     // #121318 di atas merah cerah #FF5252
                }
                lightBgBorderColor = LOW_BATT_BORDER_LIGHT
            }
            state.isPowerSave && !state.isCharging -> {
                pillFillColor = SAVER_AMBER_FILL
                contentColor = AppColors.TEXT_ON_MINT         // #121318 di atas amber cerah #FFB74D
                lightBgBorderColor = SAVER_BORDER_LIGHT
            }
            else -> {
                pillFillColor = AppColors.ACCENT_MINT
                contentColor = AppColors.TEXT_ON_MINT         // #121318 di atas mint #63E0A6
                lightBgBorderColor = AppColors.ACCENT_MINT_ON_LIGHT
            }
        }

        fillPaint.color = pillFillColor
        tempRect.set(left, top, left + pillW, top + pillH)
        canvas.drawRoundRect(tempRect, radius, radius, fillPaint)

        if (state.isLightBg) {
            strokePaint.strokeWidth = dp(context, 1f)
            strokePaint.color = lightBgBorderColor
            canvas.drawRoundRect(tempRect, radius, radius, strokePaint)
        }
        drawPillContentBoltAndNumber(canvas, context, w / 2f, cy, level, state.isCharging, contentColor, contentColor)
    }

    private fun drawPillContentBoltAndNumber(
        canvas: Canvas, context: Context, centerX: Float, centerY: Float,
        level: Int, isCharging: Boolean, textColor: Int, boltColor: Int
    ) {
        configurePercentTextPaint(context)
        val levelText = level.toString()
        textPaint.color = textColor
        val textY = centerY - (textPaint.descent() + textPaint.ascent()) / 2f

        if (!isCharging) {
            canvas.drawText(levelText, centerX, textY, textPaint)
            return
        }
        val textW = textPaint.measureText(levelText)
        val boltW = dp(context, 4.8f)
        val boltH = dp(context, 8.2f)
        val gap = dp(context, 1.8f)
        val startX = centerX - (boltW + gap + textW) / 2f

        drawChargingBolt(canvas, startX + boltW / 2f, centerY, boltW, boltH, boltColor)
        canvas.drawText(levelText, startX + boltW + gap + textW / 2f, textY, textPaint)
    }

    private fun drawThinLineStyle(
        canvas: Canvas, context: Context, w: Float, h: Float, ratio: Float,
        isCharging: Boolean, frameColor: Int, barColor: Int, boltColor: Int
    ) {
        val cy = h / 2f
        val bodyH = dp(context, 10.5f)
        val bodyW = dp(context, 22f)
        val boltArea = if (isCharging) dp(context, 6.2f) else 0f
        val left = (w - (bodyW + boltArea)) / 2f
        val top = cy - bodyH / 2f

        strokePaint.strokeWidth = dp(context, 1f)
        strokePaint.color = frameColor
        tempRect.set(left, top, left + bodyW, top + bodyH)
        canvas.drawRoundRect(tempRect, dp(context, 2.5f), dp(context, 2.5f), strokePaint)

        val inset = dp(context, 3f)
        val activeLineW = ((bodyW - inset * 2f).coerceAtLeast(0f)) * ratio
        if (activeLineW > 0.5f) {
            strokePaint.strokeWidth = dp(context, 1.8f)
            strokePaint.color = barColor
            canvas.drawLine(left + inset, cy, left + inset + activeLineW, cy, strokePaint)
        }
        if (isCharging) {
            drawChargingBolt(canvas, left + bodyW + boltArea * 0.62f, cy, dp(context, 4.8f), dp(context, 8.6f), boltColor)
        }
    }

    private fun drawDotsStyle(
        canvas: Canvas, context: Context, w: Float, h: Float, level: Int,
        isCharging: Boolean, activeColor: Int, mutedColor: Int, boltColor: Int
    ) {
        val cy = h / 2f
        val count = 4
        val r = dp(context, 2.2f)
        val gap = dp(context, 2.6f)
        val dotsW = count * (r * 2f) + (count - 1) * gap
        val boltArea = if (isCharging) dp(context, 6.5f) else 0f
        val startLeft = (w - (dotsW + boltArea)) / 2f
        var cx = startLeft + r

        val litCount = when {
            level <= 0 -> 0
            level <= 25 -> 1
            level <= 55 -> 2
            level <= 88 -> 3
            else -> 4
        }
        for (i in 0 until count) {
            fillPaint.color = if (i < litCount) activeColor else mutedColor
            canvas.drawCircle(cx, cy, r, fillPaint)
            cx += r * 2f + gap
        }
        if (isCharging) {
            drawChargingBolt(canvas, startLeft + dotsW + boltArea * 0.62f, cy, dp(context, 4.8f), dp(context, 8.6f), boltColor)
        }
    }

    private fun drawRingStyle(
        canvas: Canvas, context: Context, w: Float, h: Float, ratio: Float,
        isCharging: Boolean, activeColor: Int, mutedColor: Int, boltColor: Int
    ) {
        val cx = w / 2f
        val cy = h / 2f
        val radius = min(w, h) / 2f - dp(context, 2.2f)
        strokePaint.strokeWidth = dp(context, 2f)
        strokePaint.color = mutedColor
        canvas.drawCircle(cx, cy, radius, strokePaint)

        val sweep = (ratio * 360f).coerceIn(0f, 360f)
        if (sweep > 0.5f) {
            strokePaint.color = activeColor
            tempRect.set(cx - radius, cy - radius, cx + radius, cy + radius)
            canvas.drawArc(tempRect, -90f, sweep, false, strokePaint)
        }
        if (isCharging) {
            drawChargingBolt(canvas, cx, cy, dp(context, 4.6f), dp(context, 7.8f), boltColor)
        }
    }

    // Simbol petir tajam memakai poligon Path (bukan karakter emoji)
    private fun drawChargingBolt(canvas: Canvas, cx: Float, cy: Float, boltW: Float, boltH: Float, color: Int) {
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
        canvas.drawPath(boltPath, fillPaint)
    }

    private fun dp(context: Context, value: Float): Float = ClockStyleFactory.dpFloat(context, value)
}
