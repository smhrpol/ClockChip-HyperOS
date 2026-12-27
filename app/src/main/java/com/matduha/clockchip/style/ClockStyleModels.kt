/**
 * Menyimpan model data utama untuk katalog dan hasil pembuatan chip jam ([StyleInfo] dan [ChipResult]).
 * Dipisahkan ke file tersendiri agar definisi kontrak data dapat dipakai lintas modul style
 * tanpa menimbulkan ketergantungan melingkar antar-builder.
 */
package com.matduha.clockchip.style

import android.graphics.drawable.GradientDrawable
import android.view.View

data class StyleInfo(
    val id: Int,
    val title: String,
    val desc: String,
    val isBgOnly: Boolean = false
)

data class ChipResult(
    val view: View,
    val adaptiveBorderDrawable: GradientDrawable? = null,
    val borderWidthPx: Int = 0
)
