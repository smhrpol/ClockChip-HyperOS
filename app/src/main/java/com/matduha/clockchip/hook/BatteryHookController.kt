/**
 * Pengendali hook khusus ikon Baterai di `com.android.systemui` untuk 4 lokasi resmi HyperOS:
 * 1. Status bar utama (`status_bar_contents` / `status_bar`)
 * 2. Layar Kunci (`keyguard_header`)
 * 3. Pusat Kontrol (`normal_control_center_status_bar`)
 * 4. Lapisan transisi Pusat Kontrol (`normal_fake_control_center_status_bar`)
 *
 * Tetap mengabaikan `battery_image`, `batteryRemainingIcon` (`split_shade_status_bar`), dan `qs_header_view`.
 * Menyimpan status `isLightBg` secara terpisah per instance `MiuiBatteryMeterView` agar Pusat Kontrol / Layar Kunci
 * tidak ikut berubah gelap saat aplikasi di belakang berlatar putih.
 */
package com.matduha.clockchip.hook

import android.content.res.Resources
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import io.github.libxposed.api.XposedModule
import java.lang.ref.WeakReference
import java.lang.reflect.Method
import java.util.WeakHashMap

class BatteryHookController(
    private val module: XposedModule,
    private val logTag: String,
    private val systemUiPkg: String
) {

    companion object {
        private const val BATTERY_CHIP_TAG = "matduha_battery_chip_view"
        private const val MAX_ANCESTOR_DEPTH = 8

        private val CANDIDATE_BATTERY_CLASSES = listOf(
            "com.android.systemui.statusbar.views.MiuiBatteryMeterView",
            "com.android.systemui.battery.BatteryMeterView",
            "com.android.systemui.BatteryMeterView"
        )
        private val EXCLUDED_ANCESTORS = setOf(
            "qs_header_view",
            "split_shade_status_bar"
        )
    }

    private enum class BatterySlot {
        MAIN_STATUS_BAR,
        KEYGUARD,
        CONTROL_CENTER,
        FAKE_CONTROL_CENTER
    }

    private data class SavedChildState(var desiredVisibility: Int)

    private data class SavedContainerMetrics(
        val width: Int,
        val padL: Int, val padT: Int, val padR: Int, val padB: Int,
        val clipChildren: Boolean, val clipToPadding: Boolean
    )

    // State per instance MiuiBatteryMeterView (tanpa referensi balik ke ViewGroup agar aman di WeakHashMap)
    private class ContainerInstanceState(
        val slot: BatterySlot,
        var isLightBg: Boolean,
        var hasReceivedDarkChanged: Boolean,
        var savedMetrics: SavedContainerMetrics? = null,
        var chipRef: WeakReference<BatteryChipView>? = null
    )

    private val mainHandler = Handler(Looper.getMainLooper())
    private val resolvedBatteryClasses = ArrayList<Class<*>>(CANDIDATE_BATTERY_CLASSES.size)
    private val stateLock = Any()

    private val trackedContainers = WeakHashMap<ViewGroup, ContainerInstanceState>()
    private val earlyDarkByView = WeakHashMap<ViewGroup, Boolean>()
    private val suppressedChildren = WeakHashMap<View, SavedChildState>()

    @Volatile private var suppressedCount: Int = 0
    private val internalVisibilityChange = ThreadLocal.withInitial { false }

    @Volatile private var currentBatteryStyle: Int = 0
    @Volatile private var fallbackMainStatusBarLightBg: Boolean = false

    fun onSystemUiReady(classLoader: ClassLoader, initialBatteryStyle: Int) {
        currentBatteryStyle = initialBatteryStyle
        resolvedBatteryClasses.clear()
        for (className in CANDIDATE_BATTERY_CLASSES) {
            try {
                resolvedBatteryClasses.add(Class.forName(className, false, classLoader))
            } catch (_: ClassNotFoundException) {
            } catch (t: Throwable) {
                module.log(Log.ERROR, logTag, "Gagal memuat kelas baterai $className", t)
            }
        }
        installVisibilityGuardHook()
        installBatteryDarkChangedHooks()
    }

    fun onViewAttached(view: View) {
        try {
            if (view !is ViewGroup || !isCandidateBatteryContainer(view)) return
            view.post {
                try {
                    if (!view.isAttachedToWindow) return@post
                    val slot = resolveBatterySlot(view) ?: return@post
                    val state = getOrCreateContainerState(view, slot)
                    applyBatteryStyle(view, state)
                } catch (t: Throwable) {
                    module.log(Log.ERROR, logTag, "BatteryChip attach error", t)
                }
            }
        } catch (t: Throwable) {
            module.log(Log.ERROR, logTag, "BatteryChip onViewAttached error", t)
        }
    }

    fun onBatteryStylePrefChanged(newStyleId: Int) {
        currentBatteryStyle = newStyleId
        mainHandler.post {
            val snapshot = synchronized(stateLock) {
                trackedContainers.entries.map { it.key to it.value }
            }
            for ((container, state) in snapshot) {
                try {
                    applyBatteryStyle(container, state)
                } catch (t: Throwable) {
                    module.log(Log.ERROR, logTag, "BatteryChip live style update error (${state.slot})", t)
                    safeRestoreDefault(container, state)
                }
            }
        }
    }

    /**
     * Fallback `isLightBg` dari `MainHook` (jam kiri), HANYA diterapkan ke instance
     * `MAIN_STATUS_BAR` yang belum pernah menerima `onDarkChanged` sendiri.
     * Layar Kunci dan Pusat Kontrol tidak pernah memakai fallback ini.
     */
    fun onFallbackLightBgChanged(isLightBg: Boolean) {
        fallbackMainStatusBarLightBg = isLightBg
        mainHandler.post {
            val chipsToUpdate = ArrayList<BatteryChipView>(1)
            synchronized(stateLock) {
                for ((_, state) in trackedContainers) {
                    if (state.slot == BatterySlot.MAIN_STATUS_BAR && !state.hasReceivedDarkChanged) {
                        if (state.isLightBg != isLightBg) {
                            state.isLightBg = isLightBg
                            state.chipRef?.get()?.let { chipsToUpdate.add(it) }
                        }
                    }
                }
            }
            for (chip in chipsToUpdate) {
                chip.setLightBackground(isLightBg)
            }
        }
    }

    private fun getOrCreateContainerState(container: ViewGroup, slot: BatterySlot): ContainerInstanceState {
        return synchronized(stateLock) {
            trackedContainers[container] ?: run {
                val earlyDark = earlyDarkByView.remove(container)
                val initialLightBg = when {
                    earlyDark != null -> earlyDark
                    slot == BatterySlot.MAIN_STATUS_BAR -> fallbackMainStatusBarLightBg
                    else -> false // Keyguard & Pusat Kontrol default ikon terang sampai onDarkChanged miliknya dipanggil
                }
                ContainerInstanceState(
                    slot = slot,
                    isLightBg = initialLightBg,
                    hasReceivedDarkChanged = (earlyDark != null)
                ).also { trackedContainers[container] = it }
            }
        }
    }

    private fun installVisibilityGuardHook() {
        try {
            val setVis = View::class.java.getDeclaredMethod("setVisibility", Int::class.javaPrimitiveType)
            module.hook(setVis).intercept { chain ->
                // Jalur keluar tercepat: belum ada child disembunyikan atau perubahan berasal dari kode kita sendiri
                if (suppressedCount == 0 || internalVisibilityChange.get() == true) {
                    return@intercept chain.proceed()
                }
                val view = chain.thisObject as? View ?: return@intercept chain.proceed()
                val requestedVis = chain.args.firstOrNull() as? Int ?: return@intercept chain.proceed()

                val isSuppressed = synchronized(stateLock) {
                    suppressedChildren[view]?.also { it.desiredVisibility = requestedVis } != null
                }
                if (!isSuppressed || requestedVis == View.GONE) {
                    return@intercept chain.proceed()
                }
                return@intercept chain.proceed(arrayOf<Any?>(View.GONE))
            }
        } catch (t: Throwable) {
            module.log(Log.ERROR, logTag, "BatteryChip hook View.setVisibility gagal", t)
        }
    }

    private fun installBatteryDarkChangedHooks() {
        val hookedMethods = HashSet<Method>()
        for (cls in resolvedBatteryClasses) {
            var current: Class<*>? = cls
            while (current != null && current != View::class.java && current != Any::class.java) {
                try {
                    current.declaredMethods
                        .filter { it.name == "onDarkChanged" && hookedMethods.add(it) }
                        .forEach { hookSingleDarkChangedMethod(it) }
                } catch (_: Throwable) {
                }
                current = current.superclass
            }
        }
    }

    private fun hookSingleDarkChangedMethod(method: Method) {
        try {
            module.hook(method).intercept { chain ->
                val result = chain.proceed()
                try {
                    val container = chain.thisObject as? ViewGroup
                    if (container != null && isCandidateBatteryContainer(container)) {
                        // Utamakan Float pertama (darkIntensity > 0.5f); baca Int pertama hanya bila tidak ada Float
                        val floatArg = chain.args.firstOrNull { it is Float } as? Float
                        val resolvedLightBg: Boolean? = if (floatArg != null) {
                            floatArg > 0.5f
                        } else {
                            (chain.args.firstOrNull { it is Int } as? Int)?.let { Color.luminance(it) < 0.5f }
                        }
                        if (resolvedLightBg != null) {
                            var chipToNotify: BatteryChipView? = null
                            synchronized(stateLock) {
                                val state = trackedContainers[container]
                                if (state != null) {
                                    state.hasReceivedDarkChanged = true
                                    if (state.isLightBg != resolvedLightBg) {
                                        state.isLightBg = resolvedLightBg
                                        chipToNotify = state.chipRef?.get()
                                    }
                                } else {
                                    earlyDarkByView[container] = resolvedLightBg
                                }
                            }
                            chipToNotify?.let { chip ->
                                chip.post { chip.setLightBackground(resolvedLightBg) }
                            }
                        }
                    }
                } catch (t: Throwable) {
                    module.log(Log.ERROR, logTag, "BatteryChip onDarkChanged error", t)
                }
                return@intercept result
            }
        } catch (t: Throwable) {
            module.log(Log.ERROR, logTag, "BatteryChip gagal meng-hook ${method.name}", t)
        }
    }

    private fun isCandidateBatteryContainer(view: ViewGroup): Boolean {
        val id = view.id
        if (id == View.NO_ID || safeResourceEntryName(view.resources, id) != "battery") return false
        return resolvedBatteryClasses.isEmpty() || resolvedBatteryClasses.any { it.isInstance(view) }
    }

    /**
     * Memetakan rantai ancestor (hingga 8 level) ke salah satu dari 4 slot resmi,
     * atau mengembalikan `null` jika berada di bawah container yang wajib diabaikan.
     */
    private fun resolveBatterySlot(view: ViewGroup): BatterySlot? {
        val res = view.resources
        var matchedSlot: BatterySlot? = null
        var currentParent = view.parent
        var depth = 0
        while (currentParent is View && depth < MAX_ANCESTOR_DEPTH) {
            val entryName = safeResourceEntryName(res, currentParent.id)
            if (entryName != null) {
                if (entryName in EXCLUDED_ANCESTORS) return null
                if (matchedSlot == null) {
                    matchedSlot = when (entryName) {
                        "keyguard_header" -> BatterySlot.KEYGUARD
                        "normal_control_center_status_bar" -> BatterySlot.CONTROL_CENTER
                        "normal_fake_control_center_status_bar" -> BatterySlot.FAKE_CONTROL_CENTER
                        "status_bar_contents", "status_bar" -> BatterySlot.MAIN_STATUS_BAR
                        else -> null
                    }
                }
            }
            currentParent = currentParent.parent
            depth++
        }
        return matchedSlot
    }

    private fun applyBatteryStyle(container: ViewGroup, state: ContainerInstanceState) {
        if (currentBatteryStyle == 0) {
            safeRestoreDefault(container, state)
            return
        }
        if (!container.isAttachedToWindow) return

        try {
            if (state.savedMetrics == null) {
                state.savedMetrics = SavedContainerMetrics(
                    width = container.layoutParams?.width ?: ViewGroup.LayoutParams.WRAP_CONTENT,
                    padL = container.paddingLeft, padT = container.paddingTop,
                    padR = container.paddingRight, padB = container.paddingBottom,
                    clipChildren = container.clipChildren, clipToPadding = container.clipToPadding
                )
            }
            container.clipChildren = false
            container.clipToPadding = false
            container.layoutParams?.let { lp ->
                if (lp.width > 0) {
                    lp.width = ViewGroup.LayoutParams.WRAP_CONTENT
                    container.layoutParams = lp
                }
            }

            for (i in 0 until container.childCount) {
                val child = container.getChildAt(i)
                if (child.tag != BATTERY_CHIP_TAG) suppressOriginalChild(child)
            }

            val existingChip = container.findViewWithTag<BatteryChipView>(BATTERY_CHIP_TAG)
            if (existingChip != null) {
                existingChip.setLightBackground(state.isLightBg)
                existingChip.setStyleId(currentBatteryStyle)
                state.chipRef = WeakReference(existingChip)
            } else {
                val newChip = BatteryChipView(container.context, currentBatteryStyle, state.isLightBg).apply {
                    tag = BATTERY_CHIP_TAG
                }
                // Gravity.CENTER_VERTICAL menjaga kesejajaran vertikal baik di tinggi 56px (status bar/keyguard) maupun 80px (Control Center)
                val lp = when (container) {
                    is LinearLayout -> LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { gravity = Gravity.CENTER_VERTICAL }
                    is FrameLayout -> FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                        Gravity.CENTER_VERTICAL or Gravity.CENTER_HORIZONTAL
                    )
                    else -> ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                }
                container.addView(newChip, lp)
                state.chipRef = WeakReference(newChip)
            }
            container.requestLayout()
        } catch (t: Throwable) {
            module.log(Log.ERROR, logTag, "BatteryChip gagal style=$currentBatteryStyle (${state.slot}), fallback Default", t)
            safeRestoreDefault(container, state)
        }
    }

    private fun suppressOriginalChild(child: View) {
        synchronized(stateLock) {
            if (!suppressedChildren.containsKey(child)) {
                suppressedChildren[child] = SavedChildState(desiredVisibility = child.visibility)
                suppressedCount = suppressedChildren.size
            }
        }
        if (child.visibility != View.GONE) setVisibilityInternally(child, View.GONE)
    }

    private fun safeRestoreDefault(container: ViewGroup, state: ContainerInstanceState) {
        try {
            container.findViewWithTag<View>(BATTERY_CHIP_TAG)?.let { container.removeView(it) }
            state.chipRef = null

            // Lepas child dari daftar sembunyi LEBIH DULU sebelum memulihkan visibility terbarunya
            for (i in 0 until container.childCount) {
                val child = container.getChildAt(i)
                if (child.tag == BATTERY_CHIP_TAG) continue
                val restoredVis = synchronized(stateLock) {
                    val saved = suppressedChildren.remove(child)
                    suppressedCount = suppressedChildren.size
                    saved?.desiredVisibility
                }
                if (restoredVis != null) setVisibilityInternally(child, restoredVis)
            }

            val orig = state.savedMetrics
            if (orig != null) {
                state.savedMetrics = null
                container.clipChildren = orig.clipChildren
                container.clipToPadding = orig.clipToPadding
                container.setPadding(orig.padL, orig.padT, orig.padR, orig.padB)
                container.layoutParams?.let { lp ->
                    lp.width = orig.width
                    container.layoutParams = lp
                }
            }
            container.requestLayout()
        } catch (t: Throwable) {
            module.log(Log.ERROR, logTag, "BatteryChip restore Default error", t)
        }
    }

    private fun setVisibilityInternally(view: View, visibility: Int) {
        internalVisibilityChange.set(true)
        try {
            view.visibility = visibility
        } finally {
            internalVisibilityChange.set(false)
        }
    }

    private fun safeResourceEntryName(res: Resources, id: Int): String? {
        if (id == View.NO_ID) return null
        return try {
            if (res.getResourcePackageName(id) == systemUiPkg) res.getResourceEntryName(id) else null
        } catch (_: Throwable) {
            null
        }
    }
}
