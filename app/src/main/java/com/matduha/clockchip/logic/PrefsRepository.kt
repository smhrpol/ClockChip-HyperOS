/**
 * Pengelola koneksi `XposedServiceHelper` dan penyimpanan preferensi (`RemotePreferences`
 * dengan cadangan `SharedPreferences` lokal).
 *
 * Catatan penting: `XposedServiceHelper.registerListener` hanya boleh didaftarkan satu kali
 * seumur hidup proses aplikasi, sehingga listener disimpan secara statis di companion object
 * dan dihubungkan ke instance aktif memakai [WeakReference] agar tidak memicu kebocoran memori.
 */
package com.matduha.clockchip.logic

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import com.matduha.clockchip.MainHook
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import java.lang.ref.WeakReference

/**
 * Status koneksi modul ke layanan LSPosed Manager.
 */
enum class LsposedConnectionState {
    DISCONNECTED,
    CONNECTED_ACTIVE,
    REMOTE_PREFS_UNSUPPORTED
}

/**
 * Data preferensi aplikasi yang tersimpan (Jam + Baterai).
 */
data class SavedAppPrefs(
    val clockStyleId: Int,
    val adaptiveBorder: Boolean,
    val batteryStyleId: Int
)

class PrefsRepository(
    private val activity: Activity,
    private val onStateSynced: (LsposedConnectionState, SavedAppPrefs) -> Unit
) {

    companion object {
        private val serviceLock = Any()
        private var repoRef: WeakReference<PrefsRepository>? = null
        private var cachedService: XposedService? = null
        private var listenerRegistered: Boolean = false

        private val staticServiceListener = object : XposedServiceHelper.OnServiceListener {
            override fun onServiceBind(service: XposedService) {
                val repo: PrefsRepository?
                synchronized(serviceLock) {
                    cachedService = service
                    repo = repoRef?.get()
                }
                repo?.handleServiceBound(service)
            }

            override fun onServiceDied(service: XposedService) {
                val repo: PrefsRepository?
                synchronized(serviceLock) {
                    if (cachedService === service) {
                        cachedService = null
                    }
                    repo = repoRef?.get()
                }
                repo?.handleServiceDied()
            }
        }
    }

    private var prefs: SharedPreferences =
        activity.getSharedPreferences(MainHook.PREF_NAME, Context.MODE_PRIVATE)

    var connectionState: LsposedConnectionState = LsposedConnectionState.DISCONNECTED
        private set

    /**
     * Membaca nilai preferensi saat ini (Jam, Border Adaptif, dan Baterai).
     */
    fun readCurrentPrefs(): SavedAppPrefs = SavedAppPrefs(
        clockStyleId = prefs.getInt(MainHook.KEY_STYLE, 3),
        adaptiveBorder = prefs.getBoolean(MainHook.KEY_ADAPTIVE_BORDER, true),
        batteryStyleId = prefs.getInt(MainHook.KEY_BATTERY_STYLE, 0)
    )

    /**
     * Menyimpan pilihan gaya Jam dan opsi Border Adaptif ke preferensi aktif.
     */
    fun saveClockPrefs(styleId: Int, adaptiveBorder: Boolean) {
        prefs.edit()
            .putInt(MainHook.KEY_STYLE, styleId)
            .putBoolean(MainHook.KEY_ADAPTIVE_BORDER, adaptiveBorder)
            .apply()
    }

    /**
     * Menyimpan pilihan gaya Baterai ke preferensi aktif (`KEY_BATTERY_STYLE`).
     */
    fun saveBatteryStylePref(batteryStyleId: Int) {
        prefs.edit()
            .putInt(MainHook.KEY_BATTERY_STYLE, batteryStyleId)
            .apply()
    }

    /**
     * Menghubungkan repository ini ke listener statis `XposedServiceHelper`.
     * Panggil satu kali di `Activity.onCreate()`.
     */
    fun attach() {
        val existingService: XposedService?
        val shouldRegister: Boolean
        synchronized(serviceLock) {
            repoRef = WeakReference(this)
            existingService = cachedService
            shouldRegister = !listenerRegistered
            if (shouldRegister) {
                listenerRegistered = true
            }
        }

        if (shouldRegister) {
            XposedServiceHelper.registerListener(staticServiceListener)
        } else if (existingService != null) {
            handleServiceBound(existingService)
        }
    }

    /**
     * Melepas referensi repository saat `Activity.onDestroy()` agar Activity lama bisa dibersihkan GC.
     */
    fun detach() {
        synchronized(serviceLock) {
            if (repoRef?.get() === this) {
                repoRef = null
            }
        }
    }

    private fun handleServiceBound(service: XposedService) {
        activity.runOnUiThread {
            if (activity.isFinishing || activity.isDestroyed) return@runOnUiThread
            try {
                val supportsRemote =
                    (service.frameworkProperties and XposedService.PROP_CAP_REMOTE) != 0L
                if (!supportsRemote) {
                    connectionState = LsposedConnectionState.REMOTE_PREFS_UNSUPPORTED
                    onStateSynced(connectionState, readCurrentPrefs())
                    return@runOnUiThread
                }

                prefs = service.getRemotePreferences(MainHook.PREF_NAME)
                connectionState = LsposedConnectionState.CONNECTED_ACTIVE
                onStateSynced(connectionState, readCurrentPrefs())
            } catch (_: Throwable) {
                connectionState = LsposedConnectionState.DISCONNECTED
                onStateSynced(connectionState, readCurrentPrefs())
            }
        }
    }

    private fun handleServiceDied() {
        activity.runOnUiThread {
            if (activity.isFinishing || activity.isDestroyed) return@runOnUiThread
            connectionState = LsposedConnectionState.DISCONNECTED
            prefs = activity.getSharedPreferences(MainHook.PREF_NAME, Context.MODE_PRIVATE)
            onStateSynced(connectionState, readCurrentPrefs())
        }
    }
}
