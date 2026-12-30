/**
 * Pembuat kartu accordion "Daviinciii Baterai" (Request dari @DaViinciii) pada tab Baterai.
 * Menampilkan header lipat/buka beserta grid 3 kolom berisi 12 kartu pratinjau gaya (ID 101..112)
 * yang seluruhnya mengikuti sakelar pratinjau latar gelap/putih.
 */
package com.matduha.clockchip.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import com.matduha.clockchip.ClockStyleFactory
import com.matduha.clockchip.logic.HomeUiState
import com.matduha.clockchip.style.StatusIconCatalog
import com.matduha.clockchip.style.StatusIconStyleInfo
import com.matduha.clockchip.style.StatusIconType

@SuppressLint("SetTextI18n")
object DaviinciiiBatterySectionBuilder {

    private const val GRID_COLUMNS = 3
    // Level 60% membuat gaya Ruas (106) menyalakan 3 dari 5 ruas dan memperjelas proporsi isi gaya lainnya
    private const val GRID_PREVIEW_LEVEL = 60
    private val CELL_BG_COLOR: Int = Color.parseColor("#151821")

    fun buildSectionCard(
        context: Context,
        uiState: HomeUiState,
        onToggleExpanded: () -> Unit,
        onStyleSelected: (StatusIconStyleInfo) -> Unit
    ): View {
        val styles = StatusIconCatalog.DAVIINCIII_BATTERY_STYLES
        val activeDavStyle = styles.firstOrNull { it.id == uiState.batteryStyleId }
        val isAnySelected = activeDavStyle != null

        val rootCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = AppColors.styleOptionCardBg(context, selected = isAnySelected)
            setPadding(dp(context, 14f), dp(context, 12f), dp(context, 14f), dp(context, 12f))
        }

        // 1. Header accordion (selalu tampil; ketuk untuk membuka atau melipat)
        val headerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(context, 46f)
            setOnClickListener { onToggleExpanded() }
        }

        // Ikon sampul di kiri header: menampilkan gaya aktif (bila 101..112) atau Klasik (101)
        val coverStyleId = activeDavStyle?.id ?: StatusIconCatalog.STYLE_DAV_CLASSIC
        val coverBadge = LinearLayout(context).apply {
            gravity = Gravity.CENTER
            background = AppColors.previewBarBg(
                context = context,
                isLightBg = uiState.previewLightBg,
                radiusDp = 10f
            )
            setPadding(dp(context, 8f), dp(context, 8f), dp(context, 8f), dp(context, 8f))
            addView(
                StatusIconPreviewView(
                    context = context,
                    iconType = StatusIconType.BATERAI,
                    styleId = coverStyleId,
                    isLightBg = uiState.previewLightBg,
                    previewLevel = GRID_PREVIEW_LEVEL
                )
            )
        }
        headerRow.addView(
            coverBadge,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(context, 12f) }
        )

        // Kolom judul + kredit
        val textCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        val titleRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        titleRow.addView(
            TextView(context).apply {
                text = "Daviinciii Baterai"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(AppColors.TEXT_PRIMARY)
            },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        if (activeDavStyle != null) {
            titleRow.addView(
                TextView(context).apply {
                    text = "✓ ${activeDavStyle.title}"
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(AppColors.ACCENT_MINT)
                    setPadding(dp(context, 6f), 0, dp(context, 6f), 0)
                }
            )
        }
        textCol.addView(titleRow)

        textCol.addView(
            TextView(context).apply {
                text = "Request dari @DaViinciii · 12 gaya"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setTextColor(AppColors.TEXT_SECONDARY)
                setPadding(0, dp(context, 2f), 0, 0)
            }
        )

        headerRow.addView(
            textCol,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )

        // Penanda panah buka/lipat di sisi kanan header
        headerRow.addView(
            TextView(context).apply {
                text = if (uiState.daviinciiiExpanded) "▴" else "▾"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(if (isAnySelected) AppColors.ACCENT_MINT else AppColors.TEXT_SECONDARY)
                setPadding(dp(context, 8f), dp(context, 4f), dp(context, 4f), dp(context, 4f))
            }
        )

        rootCard.addView(
            headerRow,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        // 2. Isi grid 3 kolom x 4 baris saat accordion terbuka
        if (uiState.daviinciiiExpanded) {
            val gridContainer = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, dp(context, 12f), 0, dp(context, 2f))
            }

            val rowCount = (styles.size + GRID_COLUMNS - 1) / GRID_COLUMNS
            for (rowIndex in 0 until rowCount) {
                val rowLayout = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    weightSum = GRID_COLUMNS.toFloat()
                }

                for (colIndex in 0 until GRID_COLUMNS) {
                    val itemIndex = rowIndex * GRID_COLUMNS + colIndex
                    val cellLp = LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                    ).apply {
                        if (colIndex < GRID_COLUMNS - 1) {
                            marginEnd = dp(context, 8f)
                        }
                    }

                    if (itemIndex < styles.size) {
                        val style = styles[itemIndex]
                        rowLayout.addView(
                            buildGridItemCard(
                                context = context,
                                style = style,
                                isSelected = (style.id == uiState.batteryStyleId),
                                isLightBg = uiState.previewLightBg,
                                onStyleSelected = onStyleSelected
                            ),
                            cellLp
                        )
                    } else {
                        rowLayout.addView(View(context), cellLp)
                    }
                }

                gridContainer.addView(
                    rowLayout,
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        if (rowIndex < rowCount - 1) {
                            bottomMargin = dp(context, 8f)
                        }
                    }
                )
            }

            rootCard.addView(
                gridContainer,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }

        return rootCard
    }

    private fun buildGridItemCard(
        context: Context,
        style: StatusIconStyleInfo,
        isSelected: Boolean,
        isLightBg: Boolean,
        onStyleSelected: (StatusIconStyleInfo) -> Unit
    ): View {
        val cellCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = gridCellBg(context, isSelected)
            setPadding(dp(context, 6f), dp(context, 8f), dp(context, 6f), dp(context, 8f))
            setOnClickListener { onStyleSelected(style) }
        }

        // Wadah pratinjau mengikuti isLightBg agar ikon gelap #1A2130 kontras jelas di latar terang
        val previewBox = LinearLayout(context).apply {
            gravity = Gravity.CENTER
            minimumHeight = dp(context, 34f)
            background = AppColors.previewBarBg(
                context = context,
                isLightBg = isLightBg,
                radiusDp = 9f
            )
            setPadding(dp(context, 6f), dp(context, 6f), dp(context, 6f), dp(context, 6f))
            addView(
                StatusIconPreviewView(
                    context = context,
                    iconType = StatusIconType.BATERAI,
                    styleId = style.id,
                    isLightBg = isLightBg,
                    previewLevel = GRID_PREVIEW_LEVEL
                ),
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }
        cellCard.addView(
            previewBox,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        cellCard.addView(
            TextView(context).apply {
                text = style.title
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                typeface = if (isSelected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setTextColor(if (isSelected) AppColors.ACCENT_MINT else AppColors.TEXT_PRIMARY)
                setPadding(0, dp(context, 6f), 0, 0)
            },
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        return cellCard
    }

    private fun gridCellBg(context: Context, selected: Boolean): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(CELL_BG_COLOR)
            cornerRadius = ClockStyleFactory.dpFloat(context, 12f)
            setStroke(
                dp(context, if (selected) 2f else 1f),
                if (selected) AppColors.ACCENT_MINT else AppColors.BORDER_INACTIVE
            )
        }

    private fun dp(context: Context, value: Float): Int = ClockStyleFactory.dpInt(context, value)
}
