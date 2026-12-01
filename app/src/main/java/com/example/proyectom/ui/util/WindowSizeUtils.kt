package com.example.proyectom.ui.util

import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Modo de diseño derivado del ancho de la ventana.
 *
 * Compact  -> teléfono en vertical: una sola columna, sin navegación lateral.
 * Medium   -> teléfono en horizontal o tablet en vertical: dos columnas y NavigationRail.
 * Expanded -> tablet en horizontal o escritorio: tres columnas y NavigationDrawer permanente.
 */
enum class LayoutMode {
    Compact,
    Medium,
    Expanded;

    companion object {
        fun from(widthSizeClass: WindowWidthSizeClass?): LayoutMode = when (widthSizeClass) {
            WindowWidthSizeClass.Medium -> Medium
            WindowWidthSizeClass.Expanded -> Expanded
            else -> Compact
        }
    }
}

object WindowSizeUtils {

    fun getGridColumns(windowWidthSizeClass: WindowWidthSizeClass): Int {
        return when (windowWidthSizeClass) {
            WindowWidthSizeClass.Compact -> 1
            WindowWidthSizeClass.Medium -> 2
            WindowWidthSizeClass.Expanded -> 3
            else -> 1
        }
    }

    fun getGridColumns(layoutMode: LayoutMode): Int = when (layoutMode) {
        LayoutMode.Compact -> 1
        LayoutMode.Medium -> 2
        LayoutMode.Expanded -> 3
    }

    fun isTabletOrExpanded(windowWidthSizeClass: WindowWidthSizeClass): Boolean {
        return windowWidthSizeClass != WindowWidthSizeClass.Compact
    }

    /**
     * Ancho máximo del contenido. En pantallas grandes evita que las tarjetas se estiren
     * de lado a lado y mantiene una medida de lectura cómoda.
     */
    fun getContentMaxWidth(layoutMode: LayoutMode): Dp = when (layoutMode) {
        LayoutMode.Compact -> Dp.Unspecified
        LayoutMode.Medium -> 720.dp
        LayoutMode.Expanded -> 1120.dp
    }
}
