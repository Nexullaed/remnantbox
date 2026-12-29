package com.remnantbox.app.core.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.remnantbox.app.core.ui.components.RbButton
import com.remnantbox.app.core.ui.components.RbDialog
import com.remnantbox.app.core.ui.components.RbTextButton
import com.remnantbox.app.core.ui.theme.MidnightNavy

/** Shown when a guest tries to do something that needs an account. */
@Composable
fun GuestGateDialog(
    onSignUp: () -> Unit,
    onLogIn: () -> Unit,
    onDismiss: () -> Unit,
) {
    RbDialog(title = "Create a free account", onDismiss = onDismiss) {
        Text(
            text = "You're looking around as a guest. To add courses, plan sessions and keep your progress, " +
                "sign up or log in.",
            style = MaterialTheme.typography.bodyMedium,
            color = MidnightNavy.copy(alpha = 0.85f),
        )
        Spacer(Modifier.height(20.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            RbButton(text = "Sign up", onClick = onSignUp, modifier = Modifier.fillMaxWidth())
            RbTextButton(text = "I already have an account", onClick = onLogIn, contentColor = MidnightNavy)
            RbTextButton(
                text = "Not now",
                onClick = onDismiss,
                contentColor = MidnightNavy.copy(alpha = 0.7f),
            )
        }
    }
}
