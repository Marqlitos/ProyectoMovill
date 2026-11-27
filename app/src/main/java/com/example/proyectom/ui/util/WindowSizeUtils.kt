package com.example.proyectom.ui.util

import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass

object WindowSizeUtils {

    fun getGridColumns(windowWidthSizeClass: WindowWidthSizeClass): Int {
        return when (windowWidthSizeClass) {
            WindowWidthSizeClass.Compact -> 1
            WindowWidthSizeClass.Medium -> 2
            WindowWidthSizeClass.Expanded -> 3
            else -> 1
        }
    }

    fun isTabletOrExpanded(windowWidthSizeClass: WindowWidthSizeClass): Boolean {
        return windowWidthSizeClass != WindowWidthSizeClass.Compact
    }
}
