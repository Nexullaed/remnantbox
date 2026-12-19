package com.remnantbox.app.core.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.remnantbox.app.core.ui.theme.RbDimens

/**
 * Vertical padding for scrolling screens: clears the status bar at the top and the floating bottom
 * bar at the bottom, while letting content scroll underneath both.
 */
@Composable
fun rbScreenContentPadding(): PaddingValues {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return PaddingValues(top = top + 20.dp, bottom = bottom + RbDimens.BottomBarClearance)
}
