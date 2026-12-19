package com.remnantbox.app.core.ui.theme

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

private val RbColorScheme = darkColorScheme(
    primary = SkyBlue,
    onPrimary = MidnightNavy,
    primaryContainer = NavyLayer,
    onPrimaryContainer = RbWhite,
    secondary = PowderBlue,
    onSecondary = MidnightNavy,
    secondaryContainer = PowderBlue,
    onSecondaryContainer = MidnightNavy,
    tertiary = SkyBlue,
    onTertiary = MidnightNavy,
    background = MidnightNavy,
    onBackground = RbWhite,
    surface = MidnightNavy,
    onSurface = RbWhite,
    surfaceVariant = NavyRaised,
    onSurfaceVariant = PowderBlue,
    outline = PowderBlue,
    outlineVariant = NavyLayer,
    error = ErrorOnDark,
    onError = MidnightNavy,
)

/**
 * Remnant Box is always Midnight Navy, so the theme is dark by design (it does not follow the system setting).
 * The root Surface makes white the default text colour; cards switch it where they need to.
 */
@Composable
fun RemnantBoxTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RbColorScheme,
        typography = RbTypography,
        shapes = RbShapes,
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            content = content,
        )
    }
}
