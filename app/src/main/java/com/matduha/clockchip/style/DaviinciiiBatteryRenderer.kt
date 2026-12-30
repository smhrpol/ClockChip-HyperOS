/**
 * Mesin gambar `Canvas` zero-allocation khusus paket 12 gaya "Daviinciii Baterai" (ID 101..112,
 * Request dari @DaViinciii). Dipanggil oleh [BatteryCanvasRenderer] untuk pratinjau aplikasi
 * maupun `BatteryChipView` di SystemUI.
 */
package com.matduha.clockchip.style

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.matduha.clockchip.ClockStyleFactory
import com.matduha.clockchip.ui.AppColors
import kotlin.math.max
import kotlin.math.min

class DaviinciiiBatteryRenderer {

    companion object {
        private val LOW_ON_DARK: Int = Color.parseColor("#FF5252")
        private val LOW_ON_LIGHT: Int = Color.parseColor("#D32F2F")
        private val SAVER_ON_DARK: Int = Color.parseColor("#FFB74D")
        private val SAVER_ON_LIGHT: Int = Color.parseColor("#D97706")
        private const val BOLT_FILL_WHITE: Int = 0xFFFFFFFF.toInt()
        private const val BOLT_OUTLINE_DARK: Int = 0x8C000000.toInt()
        private const val HATCH_STRIPE_WHITE: Int = 0x59FFFFFF
        private val SEGMENT_XS = floatArrayOf(10f, 16.9f, 23.8f, 30.7f, 37.6f)
    }

    // Properti grafis disimpan sekali (zero-allocation di onDraw)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shapePath = Path()
    private val clipAreaPath = Path()
    private val rect = RectF()

    fun measureSize(context: Context, styleId: Int): BatteryMeasuredSize {
        val heightPx = ClockStyleFactory.dpInt(context, 18f)
        val widthDp = when (styleId) {
            StatusIconCatalog.STYLE_DAV_VERTICAL, StatusIconCatalog.STYLE_DAV_VERT_CAPSULE -> 18f
            StatusIconCatalog.STYLE_DAV_RING, StatusIconCatalog.STYLE_DAV_DUAL_RING -> 20f
            else -> 34f
        }
        return BatteryMeasuredSize(ClockStyleFactory.dpInt(context, widthDp), heightPx)
    }

    fun draw(canvas: Canvas, width: Float, height: Float, styleId: Int, state: BatteryRenderState) {
        if ((width <= 0f) || (height <= 0f)) return

        val lv = state.level.coerceIn(0, 100) / 100f
        val fg = if (state.isLightBg) AppColors.ICON_ON_LIGHT else AppColors.ICON_ON_DARK
        val fill = when {
            state.isCharging -> if (state.isLightBg) AppColors.ACCENT_MINT_ON_LIGHT else AppColors.ACCENT_MINT
            state.isLowBattery -> if (state.isLightBg) LOW_ON_LIGHT else LOW_ON_DARK
            state.isPowerSave -> if (state.isLightBg) SAVER_ON_LIGHT else SAVER_ON_DARK
            else -> fg
        }

        // Viewport virtual berpusat di (29, 16) dengan ruang napas aman di tinggi 18dp
        val virtualW = when (styleId) {
            StatusIconCatalog.STYLE_DAV_VERTICAL, StatusIconCatalog.STYLE_DAV_VERT_CAPSULE -> 20f
            StatusIconCatalog.STYLE_DAV_RING, StatusIconCatalog.STYLE_DAV_DUAL_RING -> 22f
            else -> 52f
        }
        val scale = min(width / virtualW, height / 22f)

        val rootSave = canvas.save()
        try {
            canvas.translate(width / 2f, height / 2f)
            canvas.scale(scale, scale)
            canvas.translate(-29f, -16f)

            when (styleId) {
                StatusIconCatalog.STYLE_DAV_CLASSIC -> drawClassic101(canvas, lv, fg, fill, state.isCharging)
                StatusIconCatalog.STYLE_DAV_PILL -> drawPill102(canvas, lv, fg, fill, state.isCharging)
                StatusIconCatalog.STYLE_DAV_SPLIT -> drawSplit103(canvas, lv, fg, fill, state.isCharging)
                StatusIconCatalog.STYLE_DAV_DUAL_BAR -> drawDualBar104(canvas, lv, fg, fill, state.isCharging)
                StatusIconCatalog.STYLE_DAV_HATCH -> drawHatch105(canvas, lv, fg, fill, state.isCharging)
                StatusIconCatalog.STYLE_DAV_SEGMENTS -> drawSegments106(canvas, lv, fg, fill, state.isCharging)
                StatusIconCatalog.STYLE_DAV_SOLID -> drawSolid107(canvas, lv, fg, fill, state.isCharging)
                StatusIconCatalog.STYLE_DAV_CHAMFER -> drawChamfer108(canvas, lv, fg, fill, state.isCharging)
                StatusIconCatalog.STYLE_DAV_RING -> drawRing109(canvas, lv, fg, fill, state.isCharging)
                StatusIconCatalog.STYLE_DAV_VERTICAL -> drawVertical110(canvas, lv, fg, fill, state.isCharging)
                StatusIconCatalog.STYLE_DAV_VERT_CAPSULE -> drawVertCapsule111(canvas, lv, fg, fill, state.isCharging)
                StatusIconCatalog.STYLE_DAV_DUAL_RING -> drawDualRing112(canvas, lv, fg, fill, state.isCharging)
            }
        } finally {
            canvas.restoreToCount(rootSave)
        }
    }

    // Helper Paint: selalu menyetel ulang style & alpha agar tidak bocor antar gaya
    private fun useColor(color: Int) {
        paint.style = Paint.Style.FILL
        paint.color = color
    }

    private fun useColorAlpha(color: Int, alpha: Int) {
        paint.style = Paint.Style.FILL
        paint.color = color
        paint.alpha = ((color ushr 24) * alpha) / 255
    }

    private fun useStroke(width: Float, color: Int, alpha: Int) {
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.BUTT
        paint.strokeJoin = Paint.Join.MITER
        paint.strokeWidth = width
        paint.color = color
        paint.alpha = ((color ushr 24) * alpha) / 255
    }

    private fun useFillRoundStroke(width: Float, fillColor: Int) {
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        paint.strokeWidth = width
        paint.color = fillColor
    }

    private fun drawBox(c: Canvas, x: Float, y: Float, w: Float, h: Float, r: Float) {
        rect.set(x, y, x + w, y + h)
        c.drawRoundRect(rect, r, r, paint)
    }

    private fun drawBody(c: Canvas, fg: Int) {
        useStroke(1.5f, fg, 0xE6)
        drawBox(c, 8f, 8f, 38f, 16f, 4f)
    }

    private fun drawNub(c: Canvas, fg: Int) {
        useColor(fg)
        drawBox(c, 47f, 13f, 3f, 6f, 1.5f)
    }

    private fun drawRing(c: Canvas, sweep: Float, r: Float) {
        rect.set(29f - r, 16f - r, 29f + r, 16f + r)
        c.drawArc(rect, -90f, sweep, false, paint)
    }

    private fun drawBolt(c: Canvas, x: Float, y: Float, s: Float, isCharging: Boolean) {
        if (!isCharging) return
        shapePath.reset()
        shapePath.moveTo(x + 1.5f * s, y - 6f * s)
        shapePath.lineTo(x - 3f * s, y + 1f * s)
        shapePath.lineTo(x, y + 1f * s)
        shapePath.lineTo(x - 1.5f * s, y + 6f * s)
        shapePath.lineTo(x + 3f * s, y - 1.5f * s)
        shapePath.lineTo(x, y - 1.5f * s)
        shapePath.close()
        useColor(BOLT_FILL_WHITE)
        c.drawPath(shapePath, paint)
        useStroke(0.8f, BOLT_OUTLINE_DARK, 255)
        c.drawPath(shapePath, paint)
    }

    private fun setChamferOctagon(target: Path, l: Float, t: Float, r: Float, b: Float, cut: Float) {
        target.reset()
        target.moveTo(l + cut, t)
        target.lineTo(r - cut, t)
        target.lineTo(r, t + cut)
        target.lineTo(r, b - cut)
        target.lineTo(r - cut, b)
        target.lineTo(l + cut, b)
        target.lineTo(l, b - cut)
        target.lineTo(l, t + cut)
        target.close()
    }

    private fun drawClassic101(c: Canvas, lv: Float, fg: Int, fill: Int, isCharging: Boolean) {
        drawBody(c, fg)
        drawNub(c, fg)
        if (lv > 0f) {
            useColor(fill)
            drawBox(c, 10f, 10f, lv * 34f, 12f, 2.5f)
        }
        drawBolt(c, 27f, 16f, 1.1f, isCharging)
    }

    private fun drawPill102(c: Canvas, lv: Float, fg: Int, fill: Int, isCharging: Boolean) {
        useStroke(1.5f, fg, 0xE6)
        drawBox(c, 6f, 9f, 44f, 14f, 7f)
        if (lv > 0f) {
            useColor(fill)
            drawBox(c, 8f, 11f, max(lv * 40f, 10f), 10f, 5f)
        }
        drawBolt(c, 28f, 16f, 1.0f, isCharging)
    }

    private fun drawSplit103(c: Canvas, lv: Float, fg: Int, fill: Int, isCharging: Boolean) {
        drawBody(c, fg)
        drawNub(c, fg)
        useColorAlpha(fg, 0xB2)
        drawBox(c, 26.4f, 9f, 1.2f, 14f, 0.3f)
        val leftW = min(lv * 2f, 1f) * 15.5f
        val rightW = max(lv * 2f - 1f, 0f) * 15.5f
        if (leftW > 0f) {
            useColor(fill)
            drawBox(c, 10f, 10.5f, leftW, 11f, 2f)
        }
        if (rightW > 0f) {
            useColor(fill)
            drawBox(c, 28.5f, 10.5f, rightW, 11f, 2f)
        }
        drawBolt(c, 27f, 16f, 1.0f, isCharging)
    }

    private fun drawDualBar104(c: Canvas, lv: Float, fg: Int, fill: Int, isCharging: Boolean) {
        drawBody(c, fg)
        drawNub(c, fg)
        if (lv > 0f) {
            val barW = lv * 33f
            useColor(fill)
            drawBox(c, 10.5f, 10.5f, barW, 4.6f, 2.2f)
            useColorAlpha(fill, 0x99)
            drawBox(c, 10.5f, 17f, barW, 4.6f, 2.2f)
        }
        drawBolt(c, 27f, 16f, 0.9f, isCharging)
    }

    private fun drawHatch105(c: Canvas, lv: Float, fg: Int, fill: Int, isCharging: Boolean) {
        drawBody(c, fg)
        drawNub(c, fg)
        if (lv > 0f) {
            val fillW = lv * 34f
            useColor(fill)
            drawBox(c, 10f, 10f, fillW, 12f, 2.5f)
            clipAreaPath.reset()
            rect.set(10f, 10f, 10f + fillW, 22f)
            clipAreaPath.addRoundRect(rect, 2.5f, 2.5f, Path.Direction.CW)
            val clipSave = c.save()
            try {
                c.clipPath(clipAreaPath)
                useColor(HATCH_STRIPE_WHITE)
                var x = -10f
                while (x < 60f) {
                    shapePath.reset()
                    shapePath.moveTo(x, 22f)
                    shapePath.lineTo(x + 4.5f, 22f)
                    shapePath.lineTo(x + 10f, 10f)
                    shapePath.lineTo(x + 5.5f, 10f)
                    shapePath.close()
                    c.drawPath(shapePath, paint)
                    x += 9f
                }
            } finally {
                c.restoreToCount(clipSave)
            }
        }
        drawBolt(c, 27f, 16f, 1.1f, isCharging)
    }

    private fun drawSegments106(c: Canvas, lv: Float, fg: Int, fill: Int, isCharging: Boolean) {
        drawBody(c, fg)
        drawNub(c, fg)
        for (i in SEGMENT_XS.indices) {
            if (lv * 5f > i) useColor(fill) else useColorAlpha(fg, 0x33)
            drawBox(c, SEGMENT_XS[i], 10.4f, 5.6f, 11.2f, 1.4f)
        }
        drawBolt(c, 27f, 16f, 1.0f, isCharging)
    }

    private fun drawSolid107(c: Canvas, lv: Float, fg: Int, fill: Int, isCharging: Boolean) {
        useColorAlpha(fg, 0x3D)
        drawBox(c, 8f, 8f, 38f, 16f, 5f)
        drawNub(c, fg)
        if (lv > 0f) {
            useColor(fill)
            drawBox(c, 8f, 8f, max(lv * 38f, 8f), 16f, 5f)
        }
        drawBolt(c, 27f, 16f, 1.1f, isCharging)
    }

    private fun drawChamfer108(c: Canvas, lv: Float, fg: Int, fill: Int, isCharging: Boolean) {
        useStroke(1.5f, fg, 0xE6)
        setChamferOctagon(shapePath, l = 8f, t = 8f, r = 46f, b = 24f, cut = 3f)
        c.drawPath(shapePath, paint)
        drawNub(c, fg)
        if (lv > 0f) {
            setChamferOctagon(clipAreaPath, l = 10f, t = 10f, r = 44f, b = 22f, cut = 2f)
            val clipSave = c.save()
            try {
                c.clipPath(clipAreaPath)
                useColor(fill)
                rect.set(10f, 10f, 10f + lv * 34f, 22f)
                c.drawRect(rect, paint)
            } finally {
                c.restoreToCount(clipSave)
            }
        }
        drawBolt(c, 27f, 16f, 1.1f, isCharging)
    }

    private fun drawRing109(c: Canvas, lv: Float, fg: Int, fill: Int, isCharging: Boolean) {
        useStroke(2.6f, fg, 0x38)
        drawRing(c, 360f, 8.6f)
        if (lv > 0f) {
            useFillRoundStroke(2.6f, fill)
            drawRing(c, lv * 360f, 8.6f)
        }
        drawBolt(c, 29f, 16f, 0.9f, isCharging)
    }

    private fun drawVertical110(c: Canvas, lv: Float, fg: Int, fill: Int, isCharging: Boolean) {
        useStroke(1.5f, fg, 0xE6)
        drawBox(c, 22f, 8.4f, 14f, 17f, 3.5f)
        useColor(fg)
        drawBox(c, 26f, 6.4f, 6f, 2.2f, 1f)
        if (lv > 0f) {
            val fillH = lv * 12.8f
            useColor(fill)
            drawBox(c, 24.2f, 23.2f - fillH, 9.6f, fillH, 1.8f)
        }
        drawBolt(c, 29f, 17f, 0.8f, isCharging)
    }

    private fun drawVertCapsule111(c: Canvas, lv: Float, fg: Int, fill: Int, isCharging: Boolean) {
        useStroke(1.5f, fg, 0xE6)
        drawBox(c, 22f, 6.8f, 14f, 18.6f, 7f)
        if (lv > 0f) {
            clipAreaPath.reset()
            rect.set(23.6f, 8.4f, 34.4f, 24.2f)
            clipAreaPath.addRoundRect(rect, 5.4f, 5.4f, Path.Direction.CW)
            val clipSave = c.save()
            try {
                c.clipPath(clipAreaPath)
                useColor(fill)
                rect.set(23.6f, 24.2f - lv * 15.8f, 34.4f, 24.2f)
                c.drawRect(rect, paint)
            } finally {
                c.restoreToCount(clipSave)
            }
        }
        drawBolt(c, 29f, 16f, 0.8f, isCharging)
    }

    private fun drawDualRing112(c: Canvas, lv: Float, fg: Int, fill: Int, isCharging: Boolean) {
        useStroke(1.1f, fg, 0x5A)
        drawRing(c, 360f, 9.6f)
        useStroke(3.0f, fg, 0x33)
        drawRing(c, 360f, 6.2f)
        if (lv > 0f) {
            val sweep = lv * 360f
            useFillRoundStroke(3.0f, fill)
            drawRing(c, sweep, 6.2f)
            useFillRoundStroke(1.1f, fill)
            drawRing(c, sweep, 9.6f)
        }
        drawBolt(c, 29f, 16f, 0.8f, isCharging)
    }
}
