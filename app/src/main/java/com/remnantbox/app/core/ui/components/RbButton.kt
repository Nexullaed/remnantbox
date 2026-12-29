package com.remnantbox.app.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.remnantbox.app.core.ui.theme.MidnightNavy
import com.remnantbox.app.core.ui.theme.PowderBlue
import com.remnantbox.app.core.ui.theme.RbWhite
import com.remnantbox.app.core.ui.theme.SkyBlue

private val ButtonShape = RoundedCornerShape(28.dp)
private val ButtonPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp)

/** Primary action: Sky Blue with navy text (navy keeps the label readable on light blue). */
@Composable
fun RbButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    isLoading: Boolean = false,
) {
    Button(
        // While loading the button keeps its colour but ignores taps, so a double tap can't send twice.
        onClick = { if (!isLoading) onClick() },
        modifier = modifier.heightIn(min = 56.dp),
        enabled = enabled,
        shape = ButtonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = SkyBlue,
            contentColor = MidnightNavy,
            disabledContainerColor = SkyBlue.copy(alpha = 0.35f),
            disabledContentColor = MidnightNavy.copy(alpha = 0.6f),
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp, pressedElevation = 2.dp),
        contentPadding = ButtonPadding,
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = MidnightNavy,
                strokeWidth = 2.5.dp,
            )
        } else {
            if (leadingIcon != null) {
                Icon(imageVector = leadingIcon, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text = text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Secondary action on navy: outlined in powder blue with white text. */
@Composable
fun RbOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 56.dp),
        enabled = enabled,
        shape = ButtonShape,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = RbWhite),
        border = BorderStroke(1.5.dp, PowderBlue.copy(alpha = 0.55f)),
        contentPadding = ButtonPadding,
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

/** Low-emphasis action. Pass a navy [contentColor] when placing it on a powder blue card. */
@Composable
fun RbTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentColor: Color = PowderBlue,
    enabled: Boolean = true,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(
            contentColor = contentColor,
            disabledContentColor = contentColor.copy(alpha = 0.5f),
        ),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}
