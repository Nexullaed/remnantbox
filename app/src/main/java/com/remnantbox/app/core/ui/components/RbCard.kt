package com.remnantbox.app.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.remnantbox.app.core.ui.theme.MidnightNavy
import com.remnantbox.app.core.ui.theme.NavyRaised
import com.remnantbox.app.core.ui.theme.PowderBlue
import com.remnantbox.app.core.ui.theme.RbDimens
import com.remnantbox.app.core.ui.theme.RbWhite

/**
 * The elevated card: Powder Blue, rounded, with a soft shadow and a faint light edge.
 * Text inside defaults to Midnight Navy (white would not be readable on powder blue).
 */
@Composable
fun RbCard(
    modifier: Modifier = Modifier,
    containerColor: Color = PowderBlue,
    contentColor: Color = MidnightNavy,
    shape: Shape = RoundedCornerShape(RbDimens.CardRadius),
    elevation: Dp = 10.dp,
    border: BorderStroke? = BorderStroke(1.dp, RbWhite.copy(alpha = 0.45f)),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val cardModifier = modifier
        .shadow(elevation = elevation, shape = shape, clip = false)
        .clip(shape)
        .background(containerColor)
        .then(if (border != null) Modifier.border(border, shape) else Modifier)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Box(modifier = cardModifier, content = content)
    }
}

/** A layered navy surface that sits one step above the background. White text. */
@Composable
fun RbRaisedCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(RbDimens.CardRadius),
    elevation: Dp = 6.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    RbCard(
        modifier = modifier,
        containerColor = NavyRaised,
        contentColor = RbWhite,
        shape = shape,
        elevation = elevation,
        border = BorderStroke(1.dp, PowderBlue.copy(alpha = 0.14f)),
        onClick = onClick,
        content = content,
    )
}
