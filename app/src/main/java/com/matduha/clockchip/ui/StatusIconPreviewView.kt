/**
 * View kustom berbasis `Canvas` untuk menggambar pratinjau ikon status bar sisi kanan
 * (Wi-Fi, Sinyal, dan Baterai) dalam 6 variasi gaya:
 * 0 = Default, 1 = Kapsul, 2 = Garis tipis, 3 = Titik, 4 = Cincin, 5 = Mint.
 *
 * Perhatian khusus:
 * - `onMeasure` menetapkan dimensi dp yang konsisten agar sejajar rapi di bar pratinjau maupun kartu daftar.
 * - Kontras warna otomatis menyesuaikan latar gelap (#0B2D3F) dan latar putih (#F4F5F7),
 *   termasuk penggelapan aksen Mint di latar putih agar tetap tajam terbaca.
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
import com.matduha.clockchip.style.StatusIconCatalog
import com.matduha.clockchip.style.StatusIconType
import kotlin.math.min

@SuppressLint("ViewConstructor")
class StatusIconPreviewView(
    context: Context,
    iconType: StatusIconType = StatusIconType.BATERAI,
    styleId: Int = StatusIconCatalog.STYLE_DEFAULT,
    isLightBg: Boolean = false
) : View(context) {

    var iconType: StatusIconType = iconType
        private set

    var styleId: Int = styleId
        private set

    var isLightBg: Boolean = isLightBg
        private set

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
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
        if (sizeChanged) {
            requestLayout()
        }
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val widthDp = when (iconType) {
            StatusIconType.BATERAI -> when (styleId) {
                StatusIconCatalog.STYLE_RING -> 20f
                StatusIconCatalog.STYLE_CAPSULE, StatusIconCatalog.STYLE_MINT -> 32f
                else -> 28f
            }
            StatusIconType.WIFI -> when (styleId) {
                StatusIconCatalog.STYLE_CAPSULE, StatusIconCatalog.STYLE_MINT -> 26f
                else -> 20f
            }
            StatusIconType.SINYAL -> when (styleId) {
                StatusIconCatalog.STYLE_CAPSULE, StatusIconCatalog.STYLE_MINT -> 26f
                StatusIconCatalog.STYLE_RING -> 20f
                else -> 20f
            }
        }
        val heightDp = 18f

        val desiredW = ClockStyleFactory.dpInt(context, widthDp) + paddingLeft + paddingRight
        val desiredH = ClockStyleFactory.dpInt(context, heightDp) + paddingTop + paddingBottom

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

        // Warna utama dan warna redup (track/background) dengan kontras terjaga di gelap & putih
        val baseFg = if (isLightBg) AppColors.ICON_ON_LIGHT else AppColors.ICON_ON_DARK
        val primaryColor = if (styleId == StatusIconCatalog.STYLE_MINT) {
            if (isLightBg) AppColors.ACCENT_MINT_ON_LIGHT else AppColors.ACCENT_MINT
        } else {
            baseFg
        }
        val mutedColor = ColorUtils.setAlphaComponent(baseFg, if (isLightBg) 65 else 75)

        when (iconType) {
            StatusIconType.BATERAI -> drawBattery(canvas, w, h, primaryColor, mutedColor)
            StatusIconType.WIFI -> drawWifi(canvas, w, h, primaryColor, mutedColor)
            StatusIconType.SINYAL -> drawSignal(canvas, w, h, primaryColor, mutedColor)
        }
    }

    private fun drawBattery(
        canvas: Canvas,
        w: Float,
        h: Float,
        primaryColor: Int,
        mutedColor: Int
    ) {
        val cy = h / 2f
        when (styleId) {
            StatusIconCatalog.STYLE_DEFAULT -> {
                // Baterai standar HyperOS: kotak membulat + kepala kutub + isi 75%
                val bodyH = dp(11.5f)
                val bodyW = dp(21f)
                val tipW = dp(2f)
                val left = (w - (bodyW + tipW + dp(1f))) / 2f
                val top = cy - bodyH / 2f

                strokePaint.strokeWidth = dp(1.4f)
                strokePaint.color = primaryColor
                tempRect.set(left, top, left + bodyW, top + bodyH)
                canvas.drawRoundRect(tempRect, dp(3f), dp(3f), strokePaint)

                // Kutub kanan
                fillPaint.color = primaryColor
                tempRect.set(
                    left + bodyW + dp(1f),
                    cy - dp(2.4f),
                    left + bodyW + dp(1f) + tipW,
                    cy + dp(2.4f)
                )
                canvas.drawRoundRect(tempRect, dp(1f), dp(1f), fillPaint)

                // Isi daya ~75%
                val inset = dp(2.2f)
                val innerW = (bodyW - inset * 2f) * 0.75f
                tempRect.set(left + inset, top + inset, left + inset + innerW, top + bodyH - inset)
                canvas.drawRoundRect(tempRect, dp(1.5f), dp(1.5f), fillPaint)
            }

            StatusIconCatalog.STYLE_CAPSULE -> {
                // Kapsul penuh dengan angka persentase kontras di tengah
                val pillH = dp(14f)
                val pillW = w - dp(2f)
                val left = (w - pillW) / 2f
                val top = cy - pillH / 2f
                val radius = pillH / 2f

                fillPaint.color = mutedColor
                tempRect.set(left, top, left + pillW, top + pillH)
                canvas.drawRoundRect(tempRect, radius, radius, fillPaint)

                strokePaint.strokeWidth = dp(1.3f)
                strokePaint.color = primaryColor
                canvas.drawRoundRect(tempRect, radius, radius, strokePaint)

                textPaint.color = primaryColor
                textPaint.textSize = dp(8.5f)
                val textY = cy - (textPaint.descent() + textPaint.ascent()) / 2f
                canvas.drawText("85", w / 2f, textY, textPaint)
            }

            StatusIconCatalog.STYLE_THIN_LINE -> {
                // Kerangka garis sangat tipis + garis progres horizontal ramping
                val bodyH = dp(10.5f)
                val bodyW = dp(22f)
                val left = (w - bodyW) / 2f
                val top = cy - bodyH / 2f

                strokePaint.strokeWidth = dp(1f)
                strokePaint.color = primaryColor
                tempRect.set(left, top, left + bodyW, top + bodyH)
                canvas.drawRoundRect(tempRect, dp(2.5f), dp(2.5f), strokePaint)

                strokePaint.strokeWidth = dp(1.8f)
                canvas.drawLine(
                    left + dp(3f),
                    cy,
                    left + bodyW * 0.76f,
                    cy,
                    strokePaint
                )
            }

            StatusIconCatalog.STYLE_DOTS -> {
                // 4 titik indikator baterai (3 menyala, 1 redup)
                val count = 4
                val r = dp(2.2f)
                val gap = dp(2.6f)
                val totalW = count * (r * 2f) + (count - 1) * gap
                var cx = (w - totalW) / 2f + r

                for (i in 0 until count) {
                    fillPaint.color = if (i < 3) primaryColor else mutedColor
                    canvas.drawCircle(cx, cy, r, fillPaint)
                    cx += r * 2f + gap
                }
            }

            StatusIconCatalog.STYLE_RING -> {
                // Cincin progres melingkar (270 derajat terisi)
                val radius = min(w, h) / 2f - dp(2.2f)
                val cx = w / 2f
                strokePaint.strokeWidth = dp(2f)

                strokePaint.color = mutedColor
                canvas.drawCircle(cx, cy, radius, strokePaint)

                strokePaint.color = primaryColor
                tempRect.set(cx - radius, cy - radius, cx + radius, cy + radius)
                canvas.drawArc(tempRect, -90f, 275f, false, strokePaint)
            }

            StatusIconCatalog.STYLE_MINT -> {
                // Kapsul solid hijau mint (#63E0A6) dengan teks gelap #121318 + border tipis di latar putih
                val pillH = dp(14f)
                val pillW = w - dp(2f)
                val left = (w - pillW) / 2f
                val top = cy - pillH / 2f
                val radius = pillH / 2f

                fillPaint.color = AppColors.ACCENT_MINT
                tempRect.set(left, top, left + pillW, top + pillH)
                canvas.drawRoundRect(tempRect, radius, radius, fillPaint)

                if (isLightBg) {
                    strokePaint.strokeWidth = dp(1f)
                    strokePaint.color = AppColors.ACCENT_MINT_ON_LIGHT
                    canvas.drawRoundRect(tempRect, radius, radius, strokePaint)
                }

                textPaint.color = AppColors.TEXT_ON_MINT
                textPaint.textSize = dp(8.5f)
                val textY = cy - (textPaint.descent() + textPaint.ascent()) / 2f
                canvas.drawText("85", w / 2f, textY, textPaint)
            }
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
                // Piramida titik Wi-Fi: 1 titik bawah, 2 tengah, 3 atas melengkung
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
                // Dua cincin konsentris + titik pusat Wi-Fi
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
                // STYLE_DEFAULT: busur Wi-Fi standar tebal proporsional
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
                // 4 titik sinyal mendatar (3 aktif, 1 redup) sedikit menanjak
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
                // Cincin terputus 4 segmen (3 segmen aktif, 1 redup)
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
                // STYLE_DEFAULT: 4 batang sinyal standar (3 penuh, batang ke-4 redup)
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
