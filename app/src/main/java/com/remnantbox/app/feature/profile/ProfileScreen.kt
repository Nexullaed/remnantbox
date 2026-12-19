package com.remnantbox.app.feature.profile

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.remnantbox.app.core.ui.components.RbOutlinedButton
import com.remnantbox.app.core.ui.components.RbPlaceholderScreen
import com.remnantbox.app.core.ui.theme.RbDimens

/** Profile placeholder, with a working sign-out that returns to the landing screen. */
@Composable
fun ProfileScreen(
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RbPlaceholderScreen(
        title = "Profile",
        subtitle = "Your account and preferences.",
        icon = Icons.Rounded.Person,
        headline = "Your profile is on the way",
        message = "Soon you'll manage your details, reminders and privacy settings here.",
        plannedItems = listOf(
            "Display name and study preferences",
            "Notification, sound and theme settings",
            "Privacy, data export and account deletion",
        ),
        modifier = modifier,
        footer = {
            RbOutlinedButton(
                text = "Sign out",
                onClick = onSignOut,
                modifier = Modifier
                    .padding(horizontal = RbDimens.ScreenPadding)
                    .fillMaxWidth(),
            )
        },
    )
}
