/**
 * Custom `View` ringan yang ditempelkan ke container baterai `com.android.systemui`
 * untuk menggambar gaya baterai kustom (1..5: Kapsul, Garis tipis, Titik, Cincin, Mint)
 * secara real-time memakai [BatteryCanvasRenderer].
 *
 * Fitur keamanan & efisiensi di SystemUI:
 * - Status awal dibaca terpisah lewat sticky `registerReceiver(null, IntentFilter(ACTION_BATTERY_CHANGED))`
 *   dan `PowerManager.isPowerSaveMode` agar frame pertama langsung akurat.
 * - Pendaftaran `BroadcastReceiver` memakai `Context.RECEIVER_NOT_EXPORTED` pada SDK >= TIRAMISU,
 *   dilindungi flag `receiverRegistered` dan `try/catch` saat register maupun unregister.
 * - Membandingkan `newState == renderState` agar broadcast baterai berulang (mis. perubahan suhu/tegangan)
 *   tidak memicu `requestLayout()` atau `invalidate()` yang sia-sia di UI thread SystemUI.
 */
package com.matduha.clockchip.hook

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Canvas
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.view.View
import com.matduha.clockchip.style.BatteryCanvasRenderer
import com.matduha.clockchip.style.BatteryRenderState
import com.matduha.clockchip.style.StatusIconCatalog

@SuppressLint("ViewConstructor")
class BatteryChipView(
    context: Context,
    initialStyleId: Int = StatusIconCatalog.STYLE_CAPSULE,
    initialLightBg: Boolean = false
) : View(context) {

    companion object {
        // Standar peringatan baterai lemah HyperOS (<= 20%)
        const val HYPEROS_LOW_BATTERY_THRESHOLD = 20
    }

    private val renderer = BatteryCanvasRenderer()
    private val powerManager: PowerManager? =
        context.getSystemService(Context.POWER_SERVICE) as? PowerManager

    var styleId: Int = initialStyleId
        private set

    var renderState: BatteryRenderState = BatteryRenderState(
        level = 85,
        isCharging = false,
        isPowerSave = false,
        isLowBattery = false,
        isLightBg = initialLightBg
    )
        private set

    private var lastMeasuredWidthPx: Int = -1
    private var lastMeasuredHeightPx: Int = -1
    private var receiverRegistered: Boolean = false
    private var lastBatteryIntent: Intent? = null

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> {
                    lastBatteryIntent = intent
                    syncStateFromSystem(intent)
                }
                PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> {
                    // Saat mode penghemat baterai berubah, hitung ulang memakai intent baterai terakhir / sticky
                    val battIntent = lastBatteryIntent ?: fetchStickyBatteryIntent()
                    syncStateFromSystem(battIntent)
                }
            }
        }
    }

    /**
     * Mengubah gaya ikon baterai aktif (1..5).
     */
    fun setStyleId(newStyleId: Int) {
        if (styleId == newStyleId) return
        styleId = newStyleId
        applyStateOrStyleChange(newState = renderState, forceRedraw = true)
    }

    /**
     * Memperbarui kontras warna saat latar status bar berubah terang/gelap.
     */
    fun setLightBackground(isLightBg: Boolean) {
        if (renderState.isLightBg == isLightBg) return
        applyStateOrStyleChange(newState = renderState.copy(isLightBg = isLightBg), forceRedraw = false)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        // 1. Baca status awal secara eksplisit (sticky battery intent + PowerManager langsung)
        val stickyBattery = fetchStickyBatteryIntent()
        lastBatteryIntent = stickyBattery
        syncStateFromSystem(stickyBattery)

        // 2. Daftarkan receiver dinamis untuk perubahan berikutnya (cegah pendaftaran ganda)
        registerDynamicReceiverSafely()
    }

    override fun onDetachedFromWindow() {
        unregisterDynamicReceiverSafely()
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = renderer.measureSize(context, styleId, renderState)
        lastMeasuredWidthPx = size.widthPx
        lastMeasuredHeightPx = size.heightPx

        val desiredW = size.widthPx + paddingLeft + paddingRight
        val desiredH = size.heightPx + paddingTop + paddingBottom

        setMeasuredDimension(
            resolveSize(desiredW, widthMeasureSpec),
            resolveSize(desiredH, heightMeasureSpec)
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if ((w <= 0f) || (h <= 0f)) return

        renderer.draw(
            canvas = canvas,
            context = context,
            width = w,
            height = h,
            styleId = styleId,
            state = renderState
        )
    }

    private fun fetchStickyBatteryIntent(): Intent? {
        return try {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        } catch (_: Throwable) {
            null
        }
    }

    private fun registerDynamicReceiverSafely() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(batteryReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                context.registerReceiver(batteryReceiver, filter)
            }
            receiverRegistered = true
        } catch (_: Throwable) {
            receiverRegistered = false
        }
    }

    private fun unregisterDynamicReceiverSafely() {
        if (!receiverRegistered) return
        try {
            context.unregisterReceiver(batteryReceiver)
        } catch (_: Throwable) {
            // Aman diabaikan bila SystemUI sudah melepas konteks lebih dulu
        } finally {
            receiverRegistered = false
        }
    }

    private fun syncStateFromSystem(batteryIntent: Intent?) {
        val percent = if (batteryIntent != null) {
            val level = batteryIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = batteryIntent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            if (level >= 0 && scale > 0) {
                ((level * 100) / scale).coerceIn(0, 100)
            } else {
                renderState.level
            }
        } else {
            renderState.level
        }

        val isCharging = if (batteryIntent != null) {
            val status = batteryIntent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val plugged = batteryIntent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
            (status == BatteryManager.BATTERY_STATUS_CHARGING) ||
                ((status == BatteryManager.BATTERY_STATUS_FULL) && (plugged != 0))
        } else {
            renderState.isCharging
        }

        val isPowerSave = try {
            powerManager?.isPowerSaveMode == true
        } catch (_: Throwable) {
            false
        }

        // Di BatteryCanvasRenderer, prioritas warna mengecek (isLowBattery && !isCharging) lebih dulu
        // sebelum (isPowerSave && !isCharging), sehingga merah <= 20% selalu mendahului amber Power Save.
        val isLowBattery = !isCharging && (percent <= HYPEROS_LOW_BATTERY_THRESHOLD)

        val computedState = BatteryRenderState(
            level = percent,
            isCharging = isCharging,
            isPowerSave = isPowerSave,
            isLowBattery = isLowBattery,
            isLightBg = renderState.isLightBg
        )
        applyStateOrStyleChange(newState = computedState, forceRedraw = false)
    }

    private fun applyStateOrStyleChange(newState: BatteryRenderState, forceRedraw: Boolean) {
        // Abaikan jika state maupun gaya sama persis (hemat CPU UI thread SystemUI)
        if (!forceRedraw && newState == renderState) return

        renderState = newState
        val neededSize = renderer.measureSize(context, styleId, newState)
        if ((neededSize.widthPx != lastMeasuredWidthPx) || (neededSize.heightPx != lastMeasuredHeightPx)) {
            requestLayout()
        }
        invalidate()
    }
}
