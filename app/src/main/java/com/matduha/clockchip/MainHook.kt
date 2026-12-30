package com.matduha.clockchip

import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import com.matduha.clockchip.hook.BatteryHookController
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.ModuleLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam
import java.lang.ref.WeakReference

class MainHook : XposedModule() {

    companion object {
        const val PREF_NAME = "clock_chip_prefs"
        const val KEY_STYLE = "style_id"
        const val KEY_ADAPTIVE_BORDER = "adaptive_border"
        const val KEY_BATTERY_STYLE = "battery_style_id"

        private const val TAG = "ClockChip"
        private const val SYSTEMUI_PKG = "com.android.systemui"
        private const val MIUI_CLOCK_CLASS = "com.android.systemui.statusbar.views.MiuiClock"
        private const val CHIP_TAG = "matduha_clock_chip_view"
    }

    private data class SavedClockMetrics(
        val width: Int,
        val height: Int,
        val marginStart: Int,
        val marginEnd: Int,
        val padL: Int,
        val padT: Int,
        val padR: Int,
        val padB: Int
    )

    private var miuiClockClass: Class<*>? = null
    private val batteryHookController = BatteryHookController(
        module = this,
        logTag = TAG,
        systemUiPkg = SYSTEMUI_PKG
    )

    private var remotePrefs: SharedPreferences? = null
    private var currentStyle: Int = 3
    private var adaptiveBorder: Boolean = true
    private var isLightBg: Boolean = false

    private var clockRef: WeakReference<View>? = null
    private var chipViewRef: WeakReference<View>? = null
    private var borderDrawableRef: WeakReference<GradientDrawable>? = null
    private var borderWidthPx: Int = 0
    private var savedMetrics: SavedClockMetrics? = null

    // Simpan sebagai properti agar tidak ter-GC oleh WeakHashMap SharedPreferences
    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { prefs, key ->
        if (key == null || key == KEY_STYLE || key == KEY_ADAPTIVE_BORDER) {
            currentStyle = prefs.getInt(KEY_STYLE, 3)
            adaptiveBorder = prefs.getBoolean(KEY_ADAPTIVE_BORDER, true)

            val clock = clockRef?.get()
            clock?.post {
                try {
                    applyStyleToClock(clock)
                } catch (t: Throwable) {
                    log(Log.ERROR, TAG, "ClockChip live update error", t)
                }
            }
        }

        if (key == null || key == KEY_BATTERY_STYLE) {
            val newBatteryStyle = prefs.getInt(KEY_BATTERY_STYLE, 0)
            batteryHookController.onBatteryStylePrefChanged(newBatteryStyle)
        }
    }

    override fun onModuleLoaded(param: ModuleLoadedParam) {
        if (param.isSystemServer || param.processName != SYSTEMUI_PKG) {
            detach()
        }
    }

    override fun onPackageReady(param: PackageReadyParam) {
        if (!param.isFirstPackage || param.packageName != SYSTEMUI_PKG) return

        var initialBatteryStyle = 0
        try {
            if ((frameworkProperties and XposedInterface.PROP_CAP_REMOTE) != 0L) {
                val prefs = getRemotePreferences(PREF_NAME)
                remotePrefs = prefs
                currentStyle = prefs.getInt(KEY_STYLE, 3)
                adaptiveBorder = prefs.getBoolean(KEY_ADAPTIVE_BORDER, true)
                initialBatteryStyle = prefs.getInt(KEY_BATTERY_STYLE, 0)
                prefs.registerOnSharedPreferenceChangeListener(prefListener)
            } else {
                log(Log.INFO, TAG, "Remote preferences tidak didukung oleh framework")
            }
        } catch (t: Throwable) {
            log(Log.ERROR, TAG, "ClockChip remote pref fallback", t)
        }

        // Siapkan kontroler baterai (tetap jalan meski seandainya MiuiClock tidak ditemukan di ROM tertentu)
        try {
            batteryHookController.onSystemUiReady(param.classLoader, initialBatteryStyle)
        } catch (t: Throwable) {
            log(Log.ERROR, TAG, "ClockChip battery controller init gagal", t)
        }

        val clockClass = try {
            Class.forName(MIUI_CLOCK_CLASS, false, param.classLoader)
        } catch (_: ClassNotFoundException) {
            null
        }
        if (clockClass == null) {
            log(Log.INFO, TAG, "Class $MIUI_CLOCK_CLASS tidak ditemukan di ROM ini")
        }
        miuiClockClass = clockClass

        // 1. Hook View.onAttachedToWindow() (dipakai bersama oleh MiuiClock dan observasi Baterai)
        try {
            val onAttach = View::class.java.getDeclaredMethod("onAttachedToWindow")
            hook(onAttach).intercept { chain ->
                val result = chain.proceed()
                try {
                    val view = chain.thisObject as? View
                    if (view != null) {
                        val cls = miuiClockClass
                        if (cls != null && cls.isInstance(view)) {
                            view.post {
                                try {
                                    handleClockAttached(view)
                                } catch (t: Throwable) {
                                    log(Log.ERROR, TAG, "ClockChip attach error", t)
                                }
                            }
                        }
                        batteryHookController.onViewAttached(view)
                    }
                } catch (t: Throwable) {
                    log(Log.ERROR, TAG, "ClockChip onAttachedToWindow intercept error", t)
                }
                return@intercept result
            }
        } catch (t: Throwable) {
            log(Log.ERROR, TAG, "ClockChip hook onAttachedToWindow gagal", t)
        }

        // 2. Hook TextView.setTextColor(int) khusus MiuiClock
        if (clockClass != null) {
            try {
                val setTextColor = TextView::class.java.getDeclaredMethod(
                    "setTextColor",
                    Int::class.javaPrimitiveType
                )
                hook(setTextColor).intercept { chain ->
                    val result = chain.proceed()
                    try {
                        if (isTargetClock(chain.thisObject)) {
                            val color = chain.args.firstOrNull() as? Int
                            if (color != null) {
                                updateLightBgState(Color.luminance(color) < 0.5f)
                            }
                        }
                    } catch (t: Throwable) {
                        log(Log.ERROR, TAG, "ClockChip setTextColor intercept error", t)
                    }
                    return@intercept result
                }
            } catch (t: Throwable) {
                log(Log.ERROR, TAG, "ClockChip hook setTextColor gagal", t)
            }

            // 3. Hook semua overload MiuiClock.onDarkChanged(...) jika tersedia
            try {
                clockClass.declaredMethods
                    .filter { it.name == "onDarkChanged" }
                    .forEach { method ->
                        hook(method).intercept { chain ->
                            val result = chain.proceed()
                            try {
                                if (isTargetClock(chain.thisObject)) {
                                    val intensity = chain.args.firstOrNull { it is Float } as? Float
                                    if (intensity != null) {
                                        updateLightBgState(intensity > 0.5f)
                                    }
                                }
                            } catch (t: Throwable) {
                                log(Log.ERROR, TAG, "ClockChip onDarkChanged intercept error", t)
                            }
                            return@intercept result
                        }
                    }
            } catch (t: Throwable) {
                log(Log.ERROR, TAG, "ClockChip hook onDarkChanged gagal", t)
            }
        }

        log(
            Log.INFO,
            TAG,
            "ClockChip API 102 aktif (clockStyle=$currentStyle, adaptive=$adaptiveBorder, batteryStyle=$initialBatteryStyle)"
        )
    }

    private fun handleClockAttached(clock: View) {
        if (!clock.isAttachedToWindow) return
        val parent = clock.parent as? ViewGroup ?: return

        val res = clock.resources
        val clockId = res.getIdentifier("clock", "id", SYSTEMUI_PKG)
        val leftContainerId = res.getIdentifier("phone_status_bar_left_container", "id", SYSTEMUI_PKG)

        if (clockId != 0 && clock.id != clockId) return
        if (leftContainerId != 0 && parent.id != leftContainerId) return

        if (clockRef?.get() !== clock || savedMetrics == null) {
            val lp = clock.layoutParams
            val mlp = lp as? ViewGroup.MarginLayoutParams
            savedMetrics = SavedClockMetrics(
                width = lp.width,
                height = lp.height,
                marginStart = mlp?.marginStart ?: 0,
                marginEnd = mlp?.marginEnd ?: 0,
                padL = clock.paddingLeft,
                padT = clock.paddingTop,
                padR = clock.paddingRight,
                padB = clock.paddingBottom
            )
        }

        clockRef = WeakReference(clock)
        (clock as? TextView)?.let {
            isLightBg = Color.luminance(it.currentTextColor) < 0.5f
            batteryHookController.onFallbackLightBgChanged(isLightBg)
        }

        reloadPrefs()
        applyStyleToClock(clock)
    }

    private fun isTargetClock(obj: Any?): Boolean {
        val target = clockRef?.get() ?: return false
        return obj === target
    }

    private fun updateLightBgState(lightBg: Boolean) {
        if (isLightBg == lightBg) return
        isLightBg = lightBg
        batteryHookController.onFallbackLightBgChanged(lightBg)
        val chip = chipViewRef?.get() ?: return
        val border = borderDrawableRef?.get() ?: return
        chip.post {
            ClockStyleFactory.applyBorderColor(border, borderWidthPx, isLightBg, adaptiveBorder)
            chip.invalidate()
        }
    }

    private fun reloadPrefs() {
        try {
            val prefs = remotePrefs ?: return
            currentStyle = prefs.getInt(KEY_STYLE, 3)
            adaptiveBorder = prefs.getBoolean(KEY_ADAPTIVE_BORDER, true)
        } catch (t: Throwable) {
            log(Log.ERROR, TAG, "ClockChip pref read error", t)
        }
    }

    private fun applyStyleToClock(originalClock: View) {
        val parent = originalClock.parent as? ViewGroup ?: return
        val context = originalClock.context

        parent.findViewWithTag<View>(CHIP_TAG)?.let { parent.removeView(it) }
        chipViewRef = null
        borderDrawableRef = null
        borderWidthPx = 0

        val orig = savedMetrics

        if (currentStyle == 0) {
            restoreOriginalClock(originalClock, orig)
            return
        }

        if (ClockStyleFactory.isBgOnlyStyle(currentStyle)) {
            originalClock.layoutParams = originalClock.layoutParams.apply {
                width = ViewGroup.LayoutParams.WRAP_CONTENT
                height = ViewGroup.LayoutParams.WRAP_CONTENT
                if (this is ViewGroup.MarginLayoutParams) {
                    marginStart = orig?.marginStart ?: 0
                    marginEnd = ClockStyleFactory.dpInt(context, 4f)
                }
                if (this is LinearLayout.LayoutParams) {
                    gravity = Gravity.CENTER_VERTICAL
                }
            }
            originalClock.background = ClockStyleFactory.buildBgOnlyDrawable(context, currentStyle)
            originalClock.setPadding(
                ClockStyleFactory.dpInt(context, 6.5f),
                ClockStyleFactory.dpInt(context, 1.5f),
                ClockStyleFactory.dpInt(context, 6.5f),
                ClockStyleFactory.dpInt(context, 1.5f)
            )
            originalClock.requestLayout()
            return
        }

        originalClock.background = null
        originalClock.setPadding(0, 0, 0, 0)
        originalClock.layoutParams = originalClock.layoutParams.apply {
            width = 0
            height = 0
            if (this is ViewGroup.MarginLayoutParams) {
                marginStart = 0
                marginEnd = 0
            }
        }

        val result = ClockStyleFactory.buildCustomChip(
            context = context,
            styleId = currentStyle,
            isLightBg = isLightBg,
            adaptiveBorder = adaptiveBorder
        )

        result.view.tag = CHIP_TAG
        chipViewRef = WeakReference(result.view)
        borderDrawableRef = result.adaptiveBorderDrawable?.let { WeakReference(it) }
        borderWidthPx = result.borderWidthPx

        val insertIndex = parent.indexOfChild(originalClock).coerceAtLeast(0)
        parent.addView(
            result.view,
            insertIndex + 1,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.CENTER_VERTICAL or Gravity.START
                marginEnd = ClockStyleFactory.dpInt(context, 4.5f)
            }
        )
    }

    private fun restoreOriginalClock(clock: View, orig: SavedClockMetrics?) {
        clock.background = null
        if (orig != null) {
            clock.setPadding(orig.padL, orig.padT, orig.padR, orig.padB)
            clock.layoutParams = clock.layoutParams.apply {
                width = orig.width
                height = orig.height
                if (this is ViewGroup.MarginLayoutParams) {
                    marginStart = orig.marginStart
                    marginEnd = orig.marginEnd
                }
            }
        }
        clock.requestLayout()
    }
}
