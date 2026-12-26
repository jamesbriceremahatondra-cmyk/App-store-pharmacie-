package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Équivalent Jetpack Compose des requêtes CSS `@media` pour adapter l'interface
 * entre téléphone, tablette portrait et tablette paysage / grand écran.
 */
enum class AppWindowSize {
    /** Téléphone (< 600dp) */
    COMPACT,

    /** Tablette portrait ou pliable déplié (600dp .. 839dp) */
    MEDIUM,

    /** Tablette paysage ou grand écran (>= 840dp) */
    EXPANDED
}

object MediaBreakpoints {
    val TABLET_MIN_WIDTH: Dp = 600.dp
    val SUPPORTING_PANE_MIN_WIDTH: Dp = 720.dp
    val EXPANDED_MIN_WIDTH: Dp = 840.dp
    val THREE_COLUMN_MIN_WIDTH: Dp = 900.dp
    val TWO_COLUMN_POS_LEFT_MIN_WIDTH: Dp = 880.dp
    val SHORT_HEIGHT_MAX: Dp = 620.dp
}

@Immutable
data class AdaptiveLayoutInfo(
    val width: Dp,
    val height: Dp
) {
    val windowSize: AppWindowSize
        get() = when {
            width >= MediaBreakpoints.EXPANDED_MIN_WIDTH -> AppWindowSize.EXPANDED
            width >= MediaBreakpoints.TABLET_MIN_WIDTH -> AppWindowSize.MEDIUM
            else -> AppWindowSize.COMPACT
        }

    val isCompact: Boolean get() = windowSize == AppWindowSize.COMPACT
    val isMedium: Boolean get() = windowSize == AppWindowSize.MEDIUM
    val isExpanded: Boolean get() = windowSize == AppWindowSize.EXPANDED
    val isTablet: Boolean get() = width >= MediaBreakpoints.TABLET_MIN_WIDTH
    val isShortHeight: Boolean get() = height < MediaBreakpoints.SHORT_HEIGHT_MAX

    val gridColumns: Int
        get() = when {
            width >= MediaBreakpoints.THREE_COLUMN_MIN_WIDTH -> 3
            width >= MediaBreakpoints.TABLET_MIN_WIDTH -> 2
            else -> 1
        }

    val horizontalPadding: Dp
        get() = when (windowSize) {
            AppWindowSize.EXPANDED -> 20.dp
            AppWindowSize.MEDIUM -> 16.dp
            AppWindowSize.COMPACT -> 12.dp
        }
}

fun windowSizeFromWidth(width: Dp): AppWindowSize = when {
    width >= MediaBreakpoints.EXPANDED_MIN_WIDTH -> AppWindowSize.EXPANDED
    width >= MediaBreakpoints.TABLET_MIN_WIDTH -> AppWindowSize.MEDIUM
    else -> AppWindowSize.COMPACT
}
