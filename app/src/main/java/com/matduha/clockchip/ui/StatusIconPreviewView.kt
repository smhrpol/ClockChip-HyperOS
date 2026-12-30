/**
 * View kustom berbasis `Canvas` untuk menggambar pratinjau ikon status bar sisi kanan
 * (Wi-Fi, Sinyal, dan Baterai) dalam 6 variasi gaya:
 * 0 = Default, 1 = Kapsul, 2 = Garis tipis, 3 = Titik, 4 = Cincin, 5 = Mint.
 *
 * Penggambaran ikon Baterai didelegasikan ke [BatteryCanvasRenderer] agar hasil pratinjau aplikasi
 * 100% identik dengan chip baterai di SystemUI tanpa duplikasi kode.
 */
package com.matduha.clockchip.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import androidx.core.graphics.ColorUtils
import com.matduha.clockchip.ClockStyleFactory
import com.matduha.clockchip.style.BatteryCanvasRenderer
import com.matduha.clockchip.style.BatteryRenderState
import com.matduha.clockchip.style.StatusIconCatalog
import com.matduha.clockchip.style.StatusIconType
import kotlin.math.min

@SuppressLint("ViewConstructor")
class StatusIconPreviewView(
    context: Context,
    iconType: StatusIconType = StatusIconType.BATERAI,
    styleId: Int = StatusIconCatalog.STYLE_DEFAULT,
    isLightBg: Boolean = false,
    previewLevel: Int = 85
) : View(context) {

    var iconType: StatusIconType = iconType
        private set

    var styleId: Int = styleId
        private set

    var isLightBg: Boolean = isLightBg
        private set

    // Disimpan sebagai properti kelas agar tidak pernah dibuat ulang di dalam onDraw()
    private val batteryRenderer = BatteryCanvasRenderer()
    private var previewBatteryState = BatteryRenderState(
        level = previewLevel.coerceIn(0, 100),
        isLightBg = isLightBg
    )

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val tempRect = RectF()

    /**
     * Memperbarui jenis ikon, gaya, atau tema latar, lalu memicu pengukuran/penggambaran ulang.
     */
    fun updateIcon(
        newType: StatusIconType = iconType,
        newStyleId: Int = styleId,
        newIsLightBg: Boolean = isLightBg
    ) {
        val sizeChanged = newType != iconType || newStyleId != styleId
        iconType = newType
        styleId = newStyleId
        isLightBg = newIsLightBg
        previewBatteryState = previewBatteryState.copy(isLightBg = newIsLightBg)
        if (sizeChanged) {
            requestLayout()
        }
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desiredW: Int
        val desiredH: Int

        if (iconType == StatusIconType.BATERAI) {
            val size = batteryRenderer.measureSize(context, styleId, previewBatteryState)
            desiredW = size.widthPx + paddingLeft + paddingRight
            desiredH = size.heightPx + paddingTop + paddingBottom
        } else {
            val widthDp = when (iconType) {
                StatusIconType.WIFI -> when (styleId) {
                    StatusIconCatalog.STYLE_CAPSULE, StatusIconCatalog.STYLE_MINT -> 26f
                    else -> 20f
                }
                StatusIconType.SINYAL -> when (styleId) {
                    StatusIconCatalog.STYLE_CAPSULE, StatusIconCatalog.STYLE_MINT -> 26f
                    else -> 20f
                }
                StatusIconType.BATERAI -> 28f
            }
            desiredW = ClockStyleFactory.dpInt(context, widthDp) + paddingLeft + paddingRight
            desiredH = ClockStyleFactory.dpInt(context, 18f) + paddingTop + paddingBottom
        }

        setMeasuredDimension(
            resolveSize(desiredW, widthMeasureSpec),
            resolveSize(desiredH, heightMeasureSpec)
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        if (iconType == StatusIconType.BATERAI) {
            batteryRenderer.draw(
                canvas = canvas,
                context = context,
                width = w,
                height = h,
                styleId = styleId,
                state = previewBatteryState
            )
            return
        }

        val baseFg = if (isLightBg) AppColors.ICON_ON_LIGHT else AppColors.ICON_ON_DARK
        val primaryColor = if (styleId == StatusIconCatalog.STYLE_MINT) {
            if (isLightBg) AppColors.ACCENT_MINT_ON_LIGHT else AppColors.ACCENT_MINT
        } else {
            baseFg
        }
        val mutedColor = ColorUtils.setAlphaComponent(baseFg, if (isLightBg) 65 else 75)

        when (iconType) {
            StatusIconType.WIFI -> drawWifi(canvas, w, h, primaryColor, mutedColor)
            StatusIconType.SINYAL -> drawSignal(canvas, w, h, primaryColor, mutedColor)
            StatusIconType.BATERAI -> Unit
        }
    }

    private fun drawWifi(
        canvas: Canvas,
        w: Float,
        h: Float,
        primaryColor: Int,
        mutedColor: Int
    ) {
        val cx = w / 2f
        val cy = h / 2f

        when (styleId) {
            StatusIconCatalog.STYLE_CAPSULE -> {
                drawCapsuleBackdrop(canvas, w, h, mutedColor, primaryColor, isMintFill = false)
                drawWifiArcs(canvas, cx, cy + dp(3.8f), primaryColor, strokeDp = 1.4f, maxRadiusDp = 7.5f)
            }

            StatusIconCatalog.STYLE_MINT -> {
                drawCapsuleBackdrop(canvas, w, h, AppColors.ACCENT_MINT, AppColors.ACCENT_MINT_ON_LIGHT, isMintFill = true)
                drawWifiArcs(canvas, cx, cy + dp(3.8f), AppColors.TEXT_ON_MINT, strokeDp = 1.5f, maxRadiusDp = 7.5f)
            }

            StatusIconCatalog.STYLE_THIN_LINE -> {
                drawWifiArcs(canvas, cx, cy + dp(4.5f), primaryColor, strokeDp = 1f, maxRadiusDp = 9.5f)
            }

            StatusIconCatalog.STYLE_DOTS -> {
                fillPaint.color = primaryColor
                val r = dp(1.5f)
                canvas.drawCircle(cx, cy + dp(4f), r * 1.15f, fillPaint)

                canvas.drawCircle(cx - dp(2.8f), cy + dp(0.5f), r, fillPaint)
                canvas.drawCircle(cx + dp(2.8f), cy + dp(0.5f), r, fillPaint)

                canvas.drawCircle(cx - dp(5.4f), cy - dp(2.8f), r, fillPaint)
                canvas.drawCircle(cx, cy - dp(4f), r, fillPaint)
                canvas.drawCircle(cx + dp(5.4f), cy - dp(2.8f), r, fillPaint)
            }

            StatusIconCatalog.STYLE_RING -> {
                val outerR = min(w, h) / 2f - dp(2.2f)
                strokePaint.strokeWidth = dp(1.3f)
                strokePaint.color = mutedColor
                canvas.drawCircle(cx, cy, outerR, strokePaint)

                strokePaint.color = primaryColor
                tempRect.set(cx - outerR, cy - outerR, cx + outerR, cy + outerR)
                canvas.drawArc(tempRect, -145f, 110f, false, strokePaint)

                val midR = outerR * 0.56f
                canvas.drawCircle(cx, cy, midR, strokePaint)

                fillPaint.color = primaryColor
                canvas.drawCircle(cx, cy, dp(1.5f), fillPaint)
            }

            else -> {
                drawWifiArcs(canvas, cx, cy + dp(4.5f), primaryColor, strokeDp = 1.65f, maxRadiusDp = 9.2f)
            }
        }
    }

    private fun drawWifiArcs(
        canvas: Canvas,
        cx: Float,
        baseY: Float,
        color: Int,
        strokeDp: Float,
        maxRadiusDp: Float
    ) {
        fillPaint.color = color
        canvas.drawCircle(cx, baseY, dp(strokeDp * 0.85f), fillPaint)

        strokePaint.color = color
        strokePaint.strokeWidth = dp(strokeDp)

        val r1 = dp(maxRadiusDp * 0.48f)
        tempRect.set(cx - r1, baseY - r1, cx + r1, baseY + r1)
        canvas.drawArc(tempRect, -135f, 90f, false, strokePaint)

        val r2 = dp(maxRadiusDp)
        tempRect.set(cx - r2, baseY - r2, cx + r2, baseY + r2)
        canvas.drawArc(tempRect, -135f, 90f, false, strokePaint)
    }

    private fun drawSignal(
        canvas: Canvas,
        w: Float,
        h: Float,
        primaryColor: Int,
        mutedColor: Int
    ) {
        val cx = w / 2f
        val cy = h / 2f

        when (styleId) {
            StatusIconCatalog.STYLE_CAPSULE -> {
                drawCapsuleBackdrop(canvas, w, h, mutedColor, primaryColor, isMintFill = false)
                drawSignalBars(canvas, w, cy + dp(3.8f), primaryColor, mutedColor, barWidthDp = 1.8f, maxHeightDp = 7.8f)
            }

            StatusIconCatalog.STYLE_MINT -> {
                drawCapsuleBackdrop(canvas, w, h, AppColors.ACCENT_MINT, AppColors.ACCENT_MINT_ON_LIGHT, isMintFill = true)
                val mutedOnMint = ColorUtils.setAlphaComponent(AppColors.TEXT_ON_MINT, 90)
                drawSignalBars(canvas, w, cy + dp(3.8f), AppColors.TEXT_ON_MINT, mutedOnMint, barWidthDp = 1.8f, maxHeightDp = 7.8f)
            }

            StatusIconCatalog.STYLE_THIN_LINE -> {
                drawSignalBars(canvas, w, cy + dp(5f), primaryColor, mutedColor, barWidthDp = 1.1f, maxHeightDp = 10f)
            }

            StatusIconCatalog.STYLE_DOTS -> {
                val count = 4
                val r = dp(1.9f)
                val gap = dp(2.2f)
                val totalW = count * (r * 2f) + (count - 1) * gap
                var dotX = (w - totalW) / 2f + r

                for (i in 0 until count) {
                    fillPaint.color = if (i < 3) primaryColor else mutedColor
                    val offsetY = (1.5f - i) * dp(0.9f)
                    canvas.drawCircle(dotX, cy + offsetY, r, fillPaint)
                    dotX += r * 2f + gap
                }
            }

            StatusIconCatalog.STYLE_RING -> {
                val radius = min(w, h) / 2f - dp(2.2f)
                strokePaint.strokeWidth = dp(2f)
                tempRect.set(cx - radius, cy - radius, cx + radius, cy + radius)

                for (i in 0 until 4) {
                    strokePaint.color = if (i < 3) primaryColor else mutedColor
                    val startAngle = -90f + i * 90f + 12f
                    canvas.drawArc(tempRect, startAngle, 66f, false, strokePaint)
                }
            }

            else -> {
                drawSignalBars(canvas, w, cy + dp(5f), primaryColor, mutedColor, barWidthDp = 2.2f, maxHeightDp = 10.5f)
            }
        }
    }

    private fun drawSignalBars(
        canvas: Canvas,
        w: Float,
        bottomY: Float,
        activeColor: Int,
        inactiveColor: Int,
        barWidthDp: Float,
        maxHeightDp: Float
    ) {
        val count = 4
        val barW = dp(barWidthDp)
        val gap = dp(1.8f)
        val totalW = count * barW + (count - 1) * gap
        var left = (w - totalW) / 2f

        for (i in 0 until count) {
            val ratio = (i + 1) / count.toFloat()
            val barH = dp(maxHeightDp) * (0.32f + 0.68f * ratio)
            fillPaint.color = if (i < 3) activeColor else inactiveColor
            tempRect.set(left, bottomY - barH, left + barW, bottomY)
            canvas.drawRoundRect(tempRect, barW / 2f, barW / 2f, fillPaint)
            left += barW + gap
        }
    }

    private fun drawCapsuleBackdrop(
        canvas: Canvas,
        w: Float,
        h: Float,
        bgColor: Int,
        borderColor: Int,
        isMintFill: Boolean
    ) {
        val pillH = dp(14f)
        val pillW = w - dp(2f)
        val left = (w - pillW) / 2f
        val top = (h - pillH) / 2f
        val radius = pillH / 2f

        fillPaint.color = bgColor
        tempRect.set(left, top, left + pillW, top + pillH)
        canvas.drawRoundRect(tempRect, radius, radius, fillPaint)

        if (!isMintFill || isLightBg) {
            strokePaint.strokeWidth = dp(if (isMintFill) 1f else 1.2f)
            strokePaint.color = if (isMintFill) borderColor else ColorUtils.setAlphaComponent(borderColor, 150)
            canvas.drawRoundRect(tempRect, radius, radius, strokePaint)
        }
    }

    private fun dp(value: Float): Float = ClockStyleFactory.dpFloat(context, value)
}
