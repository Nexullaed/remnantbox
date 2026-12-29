package com.remnantbox.app.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.remnantbox.app.core.di.rememberAppViewModelFactory
import com.remnantbox.app.core.session.SessionState
import com.remnantbox.app.core.session.UserProfile
import com.remnantbox.app.core.ui.components.RbBlobs
import com.remnantbox.app.core.ui.components.RbButton
import com.remnantbox.app.core.ui.components.RbCard
import com.remnantbox.app.core.ui.components.RbConfirmDialog
import com.remnantbox.app.core.ui.components.RbOutlinedButton
import com.remnantbox.app.core.ui.components.RbRaisedCard
import com.remnantbox.app.core.ui.components.RbScreenHeader
import com.remnantbox.app.core.ui.components.RbTextButton
import com.remnantbox.app.core.ui.components.rbScreenContentPadding
import com.remnantbox.app.core.ui.theme.MidnightNavy
import com.remnantbox.app.core.ui.theme.PowderBlue
import com.remnantbox.app.core.ui.theme.RbDimens
import com.remnantbox.app.core.ui.theme.RbWhite
import com.remnantbox.app.core.ui.theme.SkyBlue

private val PlannedItems = listOf(
    "Display name and study preferences",
    "Notification, sound and theme settings",
    "Privacy, data export and account deletion",
)

/** Profile: who is signed in (or a prompt to sign up for guests), and Log out. */
@Composable
fun ProfileScreen(
    onOpenAuth: (register: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: ProfileViewModel = viewModel(factory = rememberAppViewModelFactory())
    val session by viewModel.session.collectAsStateWithLifecycle()
    var confirmLogout by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(rbScreenContentPadding()),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        RbScreenHeader(title = "Profile", subtitle = "Your account and preferences.")

        val current = session
        if (current is SessionState.SignedIn) {
            SignedInCard(user = current.user)
        } else {
            GuestCard(onSignUp = { onOpenAuth(true) }, onLogIn = { onOpenAuth(false) })
        }

        RbRaisedCard(modifier = Modifier.padding(horizontal = RbDimens.ScreenPadding).fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(text = "Planned for this section", style = MaterialTheme.typography.titleMedium)
                PlannedItems.forEach { item ->
                    Row(verticalAlignment = Alignment.Top) {
                        Box(
                            modifier = Modifier
                                .padding(top = 7.dp)
                                .size(8.dp)
                                .background(SkyBlue, CircleShape),
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = item,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PowderBlue.copy(alpha = 0.9f),
                        )
                    }
                }
            }
        }

        if (current is SessionState.SignedIn) {
            RbOutlinedButton(
                text = "Log out",
                onClick = { confirmLogout = true },
                modifier = Modifier
                    .padding(horizontal = RbDimens.ScreenPadding)
                    .fillMaxWidth(),
            )
        }
    }

    if (confirmLogout) {
        RbConfirmDialog(
            title = "Log out?",
            message = "Your courses and sessions stay saved on this phone and will be here when you log back in.",
            confirmLabel = "Log out",
            onConfirm = {
                confirmLogout = false
                viewModel.logout()
            },
            onDismiss = { confirmLogout = false },
        )
    }
}

@Composable
private fun SignedInCard(user: UserProfile) {
    RbCard(modifier = Modifier.padding(horizontal = RbDimens.ScreenPadding).fillMaxWidth()) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 50.dp, y = (-50).dp)
                .size(150.dp)
                .background(SkyBlue.copy(alpha = 0.45f), RbBlobs.Large),
        )
        Row(
            modifier = Modifier.padding(24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .background(SkyBlue, RbBlobs.Medium),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = user.username.take(1).uppercase().ifEmpty { "?" },
                    style = MaterialTheme.typography.headlineSmall,
                    color = MidnightNavy,
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f).padding(end = 48.dp)) {
                Text(
                    text = user.username,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (user.email.isNotEmpty()) {
                    Text(
                        text = user.email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MidnightNavy.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun GuestCard(onSignUp: () -> Unit, onLogIn: () -> Unit) {
    RbCard(modifier = Modifier.padding(horizontal = RbDimens.ScreenPadding).fillMaxWidth()) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 50.dp, y = (-50).dp)
                .size(150.dp)
                .background(SkyBlue.copy(alpha = 0.45f), RbBlobs.Large),
        )
        Column(modifier = Modifier.padding(24.dp)) {
            Text(
                text = "You're browsing as a guest",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(end = 56.dp),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Create a free account to add courses, plan sessions and keep your progress.",
                style = MaterialTheme.typography.bodyMedium,
                color = MidnightNavy.copy(alpha = 0.8f),
            )
            Spacer(Modifier.height(18.dp))
            RbButton(text = "Sign up", onClick = onSignUp, modifier = Modifier.fillMaxWidth())
            RbTextButton(
                text = "I already have an account",
                onClick = onLogIn,
                modifier = Modifier.fillMaxWidth(),
                contentColor = MidnightNavy,
            )
        }
    }
}
