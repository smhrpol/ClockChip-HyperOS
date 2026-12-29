/**
 * Pembuat (builder) daftar kartu pilihan gaya untuk keempat tab di layar utama:
 * - Tab Jam: kartu sakelar Border Adaptif + daftar Default (Style 0) & 25 gaya chip jam.
 * - Tab Baterai / Wi-Fi / Sinyal: banner info pratinjau UI + daftar Default & 5 variasi gaya ikon.
 *
 * Dipisahkan dari `MainActivity` agar kelas Activity fokus mengatur siklus hidup layar,
 * header pratinjau atas, dan navigasi tab bawah.
 */
package com.matduha.clockchip.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import com.matduha.clockchip.ClockStyleFactory
import com.matduha.clockchip.StyleInfo
import com.matduha.clockchip.logic.HomeTab
import com.matduha.clockchip.logic.HomeUiState
import com.matduha.clockchip.style.ClockStylePreview
import com.matduha.clockchip.style.StatusIconCatalog
import com.matduha.clockchip.style.StatusIconStyleInfo
import com.matduha.clockchip.style.StatusIconType

@SuppressLint("SetTextI18n", "UseSwitchCompatOrMaterialCode")
object StyleOptionListBuilder {

    /**
     * Mengisi ulang [container] sesuai tab aktif pada [uiState].
     */
    fun populateActiveTab(
        context: Context,
        container: LinearLayout,
        uiState: HomeUiState,
        onAdaptiveBorderChanged: (Boolean) -> Unit,
        onClockStyleSelected: (StyleInfo) -> Unit,
        onStatusIconStyleSelected: (HomeTab, StatusIconStyleInfo) -> Unit
    ) {
        container.removeAllViews()
        when (uiState.activeTab) {
            HomeTab.JAM -> populateClockTab(
                context = context,
                container = container,
                uiState = uiState,
                onAdaptiveBorderChanged = onAdaptiveBorderChanged,
                onClockStyleSelected = onClockStyleSelected
            )
            HomeTab.BATERAI -> populateStatusIconTab(
                context = context,
                container = container,
                tab = HomeTab.BATERAI,
                iconType = StatusIconType.BATERAI,
                uiState = uiState,
                onStatusIconStyleSelected = onStatusIconStyleSelected
            )
            HomeTab.WIFI -> populateStatusIconTab(
                context = context,
                container = container,
                tab = HomeTab.WIFI,
                iconType = StatusIconType.WIFI,
                uiState = uiState,
                onStatusIconStyleSelected = onStatusIconStyleSelected
            )
            HomeTab.SINYAL -> populateStatusIconTab(
                context = context,
                container = container,
                tab = HomeTab.SINYAL,
                iconType = StatusIconType.SINYAL,
                uiState = uiState,
                onStatusIconStyleSelected = onStatusIconStyleSelected
            )
        }
    }

    private fun populateClockTab(
        context: Context,
        container: LinearLayout,
        uiState: HomeUiState,
        onAdaptiveBorderChanged: (Boolean) -> Unit,
        onClockStyleSelected: (StyleInfo) -> Unit
    ) {
        // Kartu sakelar Border Adaptif khusus tab Jam
        val adaptiveCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = AppColors.neutralCardBg(context, radiusDp = 16f)
            setPadding(dp(context, 16f), dp(context, 10f), dp(context, 16f), dp(context, 10f))
        }
        val adaptiveSwitch = Switch(context).apply {
            text = "Border Adaptif (gelap di wallpaper putih)"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(AppColors.TEXT_PRIMARY)
            isChecked = uiState.adaptiveBorder
            setOnCheckedChangeListener { _, isChecked ->
                onAdaptiveBorderChanged(isChecked)
            }
        }
        adaptiveCard.addView(adaptiveSwitch)
        container.addView(
            adaptiveCard,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(context, 12f) }
        )

        // Daftar Default (Style 0) + 25 gaya Jam
        for (style in ClockStyleFactory.ALL_STYLES) {
            val isSelected = style.id == uiState.clockStyleId
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                background = AppColors.styleOptionCardBg(context, isSelected)
                setPadding(dp(context, 16f), dp(context, 12f), dp(context, 16f), dp(context, 12f))
                setOnClickListener {
                    onClockStyleSelected(style)
                }
            }

            card.addView(buildTitleBadgeRow(context, style.title, isSelected))
            card.addView(TextView(context).apply {
                text = style.desc
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setTextColor(AppColors.TEXT_SECONDARY)
                setPadding(0, dp(context, 2f), 0, dp(context, 8f))
            })

            // Strip pratinjau mini chip jam
            val chipStrip = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = AppColors.previewBarBg(
                    context = context,
                    isLightBg = uiState.previewLightBg,
                    radiusDp = 10f
                )
                setPadding(dp(context, 10f), dp(context, 6f), dp(context, 10f), dp(context, 6f))
            }
            chipStrip.addView(
                ClockStylePreview.buildPreviewView(
                    context = context,
                    styleId = style.id,
                    isLightBg = uiState.previewLightBg,
                    adaptiveBorder = uiState.adaptiveBorder
                )
            )
            card.addView(chipStrip)

            container.addView(
                card,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(context, 10f) }
            )
        }
    }

    private fun populateStatusIconTab(
        context: Context,
        container: LinearLayout,
        tab: HomeTab,
        iconType: StatusIconType,
        uiState: HomeUiState,
        onStatusIconStyleSelected: (HomeTab, StatusIconStyleInfo) -> Unit
    ) {
        // Keterangan bahwa tab Baterai/Wi-Fi/Sinyal masih berupa state UI pratinjau pada Tahap 1
        val infoBanner = TextView(context).apply {
            text = "Mode Pratinjau UI — pilihan ${tab.label} tampil di bar pratinjau atas " +
                "(hook ke System UI menyusul di tahap berikutnya)."
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(AppColors.ACCENT_BLUE)
            background = AppColors.neutralCardBg(context, radiusDp = 14f)
            setPadding(dp(context, 14f), dp(context, 10f), dp(context, 14f), dp(context, 10f))
        }
        container.addView(
            infoBanner,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(context, 12f) }
        )

        val currentSelectedId = uiState.selectedStyleFor(tab)
        val styles: List<StatusIconStyleInfo> = StatusIconCatalog.stylesFor(iconType)

        for (style in styles) {
            val isSelected = style.id == currentSelectedId
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = dp(context, 58f)
                background = AppColors.styleOptionCardBg(context, isSelected)
                setPadding(dp(context, 16f), dp(context, 12f), dp(context, 16f), dp(context, 12f))
                setOnClickListener {
                    onStatusIconStyleSelected(tab, style)
                }
            }

            // Kotak pratinjau ikon kecil di sisi kiri kartu
            val iconBadge = LinearLayout(context).apply {
                gravity = Gravity.CENTER
                background = AppColors.previewBarBg(
                    context = context,
                    isLightBg = uiState.previewLightBg,
                    radiusDp = 10f
                )
                setPadding(dp(context, 10f), dp(context, 8f), dp(context, 10f), dp(context, 8f))
                addView(
                    StatusIconPreviewView(
                        context = context,
                        iconType = iconType,
                        styleId = style.id,
                        isLightBg = uiState.previewLightBg
                    )
                )
            }
            card.addView(
                iconBadge,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = dp(context, 14f) }
            )

            // Kolom teks judul + deskripsi + badge ✓ AKTIF
            val textCol = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
            }
            textCol.addView(buildTitleBadgeRow(context, style.title, isSelected))
            textCol.addView(TextView(context).apply {
                text = style.desc
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setTextColor(AppColors.TEXT_SECONDARY)
                setPadding(0, dp(context, 2f), 0, 0)
            })

            card.addView(
                textCol,
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            )

            container.addView(
                card,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(context, 10f) }
            )
        }
    }

    private fun buildTitleBadgeRow(
        context: Context,
        title: String,
        isSelected: Boolean
    ): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(
                TextView(context).apply {
                    text = title
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(AppColors.TEXT_PRIMARY)
                },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            )
            if (isSelected) {
                addView(TextView(context).apply {
                    text = "✓ AKTIF"
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(AppColors.ACCENT_MINT)
                })
            }
        }
    }

    private fun dp(context: Context, value: Float): Int = ClockStyleFactory.dpInt(context, value)
}
