package com.matduha.clockchip

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import com.matduha.clockchip.style.ClockStylePreview
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import java.lang.ref.WeakReference

class MainActivity : AppCompatActivity() {

    companion object {
        private val serviceLock = Any()
        private var activityRef: WeakReference<MainActivity>? = null
        private var cachedService: XposedService? = null
        private var listenerRegistered: Boolean = false

        private val staticServiceListener = object : XposedServiceHelper.OnServiceListener {
            override fun onServiceBind(service: XposedService) {
                val activity: MainActivity?
                synchronized(serviceLock) {
                    cachedService = service
                    activity = activityRef?.get()
                }
                activity?.handleServiceBound(service)
            }

            override fun onServiceDied(service: XposedService) {
                val activity: MainActivity?
                synchronized(serviceLock) {
                    if (cachedService === service) {
                        cachedService = null
                    }
                    activity = activityRef?.get()
                }
                activity?.handleServiceDied()
            }
        }

        private fun attachActivity(activity: MainActivity) {
            val existingService: XposedService?
            val shouldRegister: Boolean
            synchronized(serviceLock) {
                activityRef = WeakReference(activity)
                existingService = cachedService
                shouldRegister = !listenerRegistered
                if (shouldRegister) {
                    listenerRegistered = true
                }
            }

            if (shouldRegister) {
                XposedServiceHelper.registerListener(staticServiceListener)
            } else if (existingService != null) {
                activity.handleServiceBound(existingService)
            }
        }
    }

    private lateinit var prefs: SharedPreferences
    private var lsposedActive: Boolean = false
    private var remotePrefsUnsupported: Boolean = false
    private var isBindingPrefs: Boolean = false
    private var selectedStyle: Int = 3
    private var adaptiveBorder: Boolean = true
    private var previewLightBg: Boolean = false

    private lateinit var statusLabel: TextView
    private lateinit var adaptiveSwitch: Switch
    private lateinit var listContainer: LinearLayout

    private fun handleServiceBound(service: XposedService) {
        runOnUiThread {
            if (isFinishing || isDestroyed) return@runOnUiThread
            isBindingPrefs = true
            try {
                val supportsRemote =
                    (service.frameworkProperties and XposedService.PROP_CAP_REMOTE) != 0L
                if (!supportsRemote) {
                    lsposedActive = false
                    remotePrefsUnsupported = true
                    updateStatusText()
                    return@runOnUiThread
                }

                prefs = service.getRemotePreferences(MainHook.PREF_NAME)
                lsposedActive = true
                remotePrefsUnsupported = false
                selectedStyle = prefs.getInt(MainHook.KEY_STYLE, 3)
                adaptiveBorder = prefs.getBoolean(MainHook.KEY_ADAPTIVE_BORDER, true)
                adaptiveSwitch.isChecked = adaptiveBorder
                updateStatusText()
                rebuildStyleList()
            } catch (_: Throwable) {
                lsposedActive = false
                remotePrefsUnsupported = false
                updateStatusText()
            } finally {
                isBindingPrefs = false
            }
        }
    }

    private fun handleServiceDied() {
        runOnUiThread {
            if (isFinishing || isDestroyed) return@runOnUiThread
            lsposedActive = false
            remotePrefsUnsupported = false
            prefs = getSharedPreferences(MainHook.PREF_NAME, Context.MODE_PRIVATE)
            updateStatusText()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Fallback awal sambil menunggu binding asinkron dari LSPosed Manager
        prefs = getSharedPreferences(MainHook.PREF_NAME, Context.MODE_PRIVATE)
        selectedStyle = prefs.getInt(MainHook.KEY_STYLE, 3)
        adaptiveBorder = prefs.getBoolean(MainHook.KEY_ADAPTIVE_BORDER, true)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#FF101218"))
            isFillViewport = true
            fitsSystemWindows = true
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val p = dp(16f)
            setPadding(p, dp(16f), p, dp(28f))
        }

        root.addView(TextView(this).apply {
            text = "ClockChip HyperOS"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        })

        statusLabel = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setPadding(0, dp(4f), 0, dp(14f))
        }
        root.addView(statusLabel)
        updateStatusText()

        val controlsCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBg(selected = false)
            setPadding(dp(14f), dp(10f), dp(14f), dp(10f))
        }

        adaptiveSwitch = Switch(this).apply {
            text = "Border Adaptif (gelap di wallpaper putih)"
            setTextColor(Color.WHITE)
            isChecked = adaptiveBorder
            setOnCheckedChangeListener { _, isChecked ->
                if (isBindingPrefs) return@setOnCheckedChangeListener
                adaptiveBorder = isChecked
                savePrefs()
                rebuildStyleList()
            }
        }

        val previewBgSwitch = Switch(this).apply {
            text = "Pratinjau di Latar Putih"
            setTextColor(Color.parseColor("#FFC5CBD8"))
            isChecked = previewLightBg
            setPadding(0, dp(8f), 0, 0)
            setOnCheckedChangeListener { _, isChecked ->
                previewLightBg = isChecked
                rebuildStyleList()
            }
        }

        controlsCard.addView(adaptiveSwitch)
        controlsCard.addView(previewBgSwitch)
        root.addView(
            controlsCard,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(14f) }
        )

        listContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        root.addView(listContainer)

        scroll.addView(root)

        window.decorView.setBackgroundColor(Color.parseColor("#FF101218"))
        @Suppress("DEPRECATION")
        window.statusBarColor = Color.parseColor("#FF101218")
        @Suppress("DEPRECATION")
        window.navigationBarColor = Color.parseColor("#FF101218")
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        setContentView(scroll)
        rebuildStyleList()

        attachActivity(this)
    }

    override fun onDestroy() {
        synchronized(serviceLock) {
            if (activityRef?.get() === this) {
                activityRef = null
            }
        }
        super.onDestroy()
    }

    private fun updateStatusText() {
        when {
            remotePrefsUnsupported -> {
                statusLabel.text =
                    "Status LSPosed: Terhubung, tetapi Remote Preferences tidak didukung oleh framework ini"
                statusLabel.setTextColor(Color.parseColor("#FFFF8A65"))
            }
            lsposedActive -> {
                statusLabel.text =
                    "Status LSPosed: Aktif (Modern API) — ketuk style untuk menerapkan"
                statusLabel.setTextColor(Color.parseColor("#FF66E3A4"))
            }
            else -> {
                statusLabel.text =
                    "Status LSPosed: Belum terhubung (aktifkan modul + centang System UI lalu reboot)"
                statusLabel.setTextColor(Color.parseColor("#FFFFB74D"))
            }
        }
    }

    private fun rebuildStyleList() {
        listContainer.removeAllViews()

        for (style in ClockStyleFactory.ALL_STYLES) {
            val isSelected = style.id == selectedStyle

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = cardBg(isSelected)
                setPadding(dp(14f), dp(12f), dp(14f), dp(12f))
                setOnClickListener {
                    selectedStyle = style.id
                    savePrefs()
                    rebuildStyleList()
                    val msg = when {
                        remotePrefsUnsupported -> "${style.title} tersimpan lokal (Remote Preferences tidak didukung)"
                        lsposedActive -> "${style.title} diterapkan"
                        else -> "${style.title} tersimpan (LSPosed belum aktif)"
                    }
                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                }
            }

            val titleRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            titleRow.addView(
                TextView(this).apply {
                    text = style.title
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.WHITE)
                },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            )
            if (isSelected) {
                titleRow.addView(TextView(this).apply {
                    text = "AKTIF"
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.parseColor("#FF66E3A4"))
                })
            }

            card.addView(titleRow)
            card.addView(TextView(this).apply {
                text = style.desc
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setTextColor(Color.parseColor("#FF9BA3B5"))
                setPadding(0, dp(2f), 0, dp(8f))
            })

            val previewStrip = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    setColor(
                        if (previewLightBg) Color.parseColor("#FFF4F5F7")
                        else Color.parseColor("#FF0A2E3D")
                    )
                    cornerRadius = dp(8f).toFloat()
                }
                setPadding(dp(10f), dp(6f), dp(10f), dp(6f))
            }

            previewStrip.addView(
                ClockStylePreview.buildPreviewView(
                    context = this,
                    styleId = style.id,
                    isLightBg = previewLightBg,
                    adaptiveBorder = adaptiveBorder
                )
            )

            previewStrip.addView(
                TextView(this).apply {
                    text = "  Wi-Fi  50%"
                    gravity = Gravity.END
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10f)
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(if (previewLightBg) Color.parseColor("#FF222222") else Color.WHITE)
                },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            )

            card.addView(previewStrip)

            listContainer.addView(
                card,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(10f) }
            )
        }
    }

    private fun savePrefs() {
        prefs.edit()
            .putInt(MainHook.KEY_STYLE, selectedStyle)
            .putBoolean(MainHook.KEY_ADAPTIVE_BORDER, adaptiveBorder)
            .apply()
    }

    private fun cardBg(selected: Boolean): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(Color.parseColor("#FF1B1F2A"))
            cornerRadius = dp(12f).toFloat()
            setStroke(
                dp(if (selected) 1.5f else 1f),
                if (selected) Color.parseColor("#FF66E3A4") else Color.parseColor("#FF2B3142")
            )
        }

    private fun dp(value: Float): Int = ClockStyleFactory.dpInt(this, value)
}
