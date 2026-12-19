package com.remnantbox.app.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.remnantbox.app.core.ui.theme.MidnightNavy
import com.remnantbox.app.core.ui.theme.PowderBlue
import com.remnantbox.app.core.ui.theme.RbDimens
import com.remnantbox.app.core.ui.theme.RbWhite
import com.remnantbox.app.core.ui.theme.SkyBlue

/**
 * A designed stand-in for a section that is built in a later stage. It already uses the final
 * header, card and spacing styles, so replacing it with the real screen won't change the layout.
 */
@Composable
fun RbPlaceholderScreen(
    title: String,
    subtitle: String,
    icon: ImageVector,
    headline: String,
    message: String,
    plannedItems: List<String>,
    modifier: Modifier = Modifier,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(rbScreenContentPadding()),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        RbScreenHeader(title = title, subtitle = subtitle)

        RbCard(modifier = Modifier.padding(horizontal = RbDimens.ScreenPadding).fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 56.dp, y = (-56).dp)
                    .size(170.dp)
                    .background(SkyBlue.copy(alpha = 0.45f), RbBlobs.Large),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 28.dp, y = 40.dp)
                    .size(110.dp)
                    .background(RbWhite.copy(alpha = 0.5f), RbBlobs.Small),
            )
            Column(modifier = Modifier.padding(24.dp)) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(SkyBlue, RbBlobs.Medium),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MidnightNavy,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Spacer(Modifier.height(18.dp))
                Box(
                    modifier = Modifier
                        .background(MidnightNavy, RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "Coming soon",
                        style = MaterialTheme.typography.labelMedium,
                        color = PowderBlue,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = headline,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(end = 56.dp),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MidnightNavy.copy(alpha = 0.8f),
                )
            }
        }

        RbRaisedCard(modifier = Modifier.padding(horizontal = RbDimens.ScreenPadding).fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(text = "Planned for this section", style = MaterialTheme.typography.titleMedium)
                plannedItems.forEach { item ->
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

        footer?.invoke(this)
    }
}
