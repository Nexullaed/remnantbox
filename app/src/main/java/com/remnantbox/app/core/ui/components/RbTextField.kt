package com.remnantbox.app.core.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.remnantbox.app.core.ui.theme.ErrorOnLight
import com.remnantbox.app.core.ui.theme.MidnightNavy
import com.remnantbox.app.core.ui.theme.RbWhite

/** Text field designed for powder blue cards: light fill, navy text, strong navy focus outline. */
@Composable
fun RbTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    errorText: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        leadingIcon = if (leadingIcon != null) {
            { Icon(imageVector = leadingIcon, contentDescription = null) }
        } else {
            null
        },
        trailingIcon = trailingIcon,
        supportingText = if (errorText != null) {
            { Text(errorText) }
        } else {
            null
        },
        isError = errorText != null,
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = MidnightNavy,
            unfocusedTextColor = MidnightNavy,
            errorTextColor = MidnightNavy,
            focusedContainerColor = RbWhite.copy(alpha = 0.75f),
            unfocusedContainerColor = RbWhite.copy(alpha = 0.55f),
            errorContainerColor = RbWhite.copy(alpha = 0.75f),
            cursorColor = MidnightNavy,
            errorCursorColor = ErrorOnLight,
            focusedBorderColor = MidnightNavy,
            unfocusedBorderColor = MidnightNavy.copy(alpha = 0.30f),
            errorBorderColor = ErrorOnLight,
            focusedLabelColor = MidnightNavy,
            unfocusedLabelColor = MidnightNavy.copy(alpha = 0.70f),
            errorLabelColor = ErrorOnLight,
            focusedLeadingIconColor = MidnightNavy,
            unfocusedLeadingIconColor = MidnightNavy.copy(alpha = 0.70f),
            errorLeadingIconColor = ErrorOnLight,
            focusedTrailingIconColor = MidnightNavy,
            unfocusedTrailingIconColor = MidnightNavy.copy(alpha = 0.70f),
            errorTrailingIconColor = ErrorOnLight,
            errorSupportingTextColor = ErrorOnLight,
        ),
    )
}
