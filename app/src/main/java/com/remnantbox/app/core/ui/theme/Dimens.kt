package com.remnantbox.app.core.ui.theme

import androidx.compose.ui.unit.dp

/** Shared spacing and sizing so every screen uses the same rhythm. */
object RbDimens {
    val ScreenPadding = 20.dp
    val CardRadius = 28.dp

    val BottomBarHeight = 72.dp
    val BottomBarMargin = 14.dp

    /** Space scrolling content must leave at the bottom so nothing hides behind the floating bar. */
    val BottomBarClearance = BottomBarHeight + BottomBarMargin + 28.dp
}
