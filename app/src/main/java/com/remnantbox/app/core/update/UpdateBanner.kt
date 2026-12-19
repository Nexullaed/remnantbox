package com.remnantbox.app.core.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.remnantbox.app.core.ui.components.RbCard
import com.remnantbox.app.core.ui.components.RbTextButton
import com.remnantbox.app.core.ui.theme.MidnightNavy
import com.remnantbox.app.core.ui.theme.RbWhite
import com.remnantbox.app.core.ui.theme.SkyBlue

/** The "update available" card shown at the top of Home. Sky Blue because it is the action to take. */
@Composable
fun UpdateBanner(
    update: AppUpdate,
    onUpdate: () -> Unit,
    onLater: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RbCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = SkyBlue,
        contentColor = MidnightNavy,
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(text = "Update available", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Remnant Box ${update.versionName} is ready to install.",
                style = MaterialTheme.typography.bodyMedium,
            )
            if (update.notes.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = update.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MidnightNavy.copy(alpha = 0.8f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onUpdate,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MidnightNavy,
                        contentColor = RbWhite,
                    ),
                ) {
                    Text(text = "Update now", style = MaterialTheme.typography.labelLarge)
                }
                RbTextButton(text = "Later", onClick = onLater, contentColor = MidnightNavy)
            }
        }
    }
}

/** Opens the release page in the browser. Refuses anything that is not a github.com page. */
fun openReleasePage(context: Context, url: String) {
    if (!url.startsWith("https://github.com/")) return
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE)
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        // No browser installed: nothing to open.
    }
}
