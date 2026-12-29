package com.remnantbox.app.feature.home

import androidx.compose.runtime.LaunchedEffect
import com.remnantbox.app.core.ui.components.RbProgressWidget
import com.remnantbox.app.core.ui.components.RbWalkthrough
import com.remnantbox.app.core.di.rememberAppContainer
import com.remnantbox.app.core.session.SessionState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.remnantbox.app.core.di.rememberAppViewModelFactory
import com.remnantbox.app.core.navigation.MainDestination
import com.remnantbox.app.core.ui.components.RbBlobs
import com.remnantbox.app.core.ui.components.RbCard
import com.remnantbox.app.core.ui.components.RbEmptyState
import com.remnantbox.app.core.ui.components.RbProgressRing
import com.remnantbox.app.core.ui.components.RbRaisedCard
import com.remnantbox.app.core.ui.components.RbSectionHeader
import com.remnantbox.app.core.ui.components.rbScreenContentPadding
import com.remnantbox.app.core.ui.theme.MidnightNavy
import com.remnantbox.app.core.ui.theme.PowderBlue
import com.remnantbox.app.core.ui.theme.RbDimens
import com.remnantbox.app.core.ui.theme.RbWhite
import com.remnantbox.app.core.ui.theme.SkyBlue
import com.remnantbox.app.core.update.UpdateBanner
import com.remnantbox.app.core.update.UpdateViewModel
import com.remnantbox.app.core.update.openReleasePage
import com.remnantbox.app.core.util.formatClockTime
import com.remnantbox.app.core.util.formatDuration
import com.remnantbox.app.data.model.StudySession
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Home: an update notice when one exists, a floating welcome card, quick actions, a prominent
 * progress card, today's sessions (a horizontal row) and recently opened documents.
 */
@Composable
fun HomeScreen(
    onNavigate: (MainDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val factory = rememberAppViewModelFactory()
    val viewModel: HomeViewModel = viewModel(factory = factory)
    val updateViewModel: UpdateViewModel = viewModel(factory = factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val update by updateViewModel.update.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val container = rememberAppContainer()
val sessionState by container.sessionManager.state.collectAsStateWithLifecycle()
val userName = (sessionState as? SessionState.SignedIn)?.user?.username

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
		LaunchedEffect(
    state.isLoading,
    state.progress.sessionsCompleted,
    state.progress.sessionsPlanned,
) {
    if (!state.isLoading) {
        RbProgressWidget.publish(
            context = context,
            done = state.progress.sessionsCompleted,
            total = state.progress.sessionsPlanned,
        )
    }
}
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = rbScreenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        val availableUpdate = update
        if (availableUpdate != null) {
            item(key = "update") {
                UpdateBanner(
                    update = availableUpdate,
                    onUpdate = { openReleasePage(context, availableUpdate.releaseUrl) },
                    onLater = { updateViewModel.dismiss() },
                    modifier = Modifier.padding(horizontal = RbDimens.ScreenPadding),
                )
            }
        }
        item(key = "welcome") {
            WelcomeCard(
                userName = userName,
                modifier = Modifier.padding(horizontal = RbDimens.ScreenPadding),
            )
        }
		item(key = "walkthrough") {
    RbWalkthrough(
        hasContent = !state.isLoading && state.progress.sessionsPlanned > 0,
        modifier = Modifier.padding(horizontal = RbDimens.ScreenPadding),
    )
}
        item(key = "quick-actions") {
            QuickActions(
                onNavigate = onNavigate,
                modifier = Modifier.padding(horizontal = RbDimens.ScreenPadding),
            )
        }
        item(key = "progress") {
            ProgressCard(
                progress = state.progress,
                modifier = Modifier.padding(horizontal = RbDimens.ScreenPadding),
            )
        }
        if (!state.isLoading) {
            item(key = "sessions") {
                SessionsSection(sessions = state.sessionsToday, onNavigate = onNavigate)
            }
            item(key = "documents") {
                RecentDocumentsSection(documents = state.recentDocuments, onNavigate = onNavigate)
            }
        }
    }
}

// --- Welcome ---------------------------------------------------------------------------------

private fun greetingForNow(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
}

@Composable
private fun WelcomeCard(userName: String?, modifier: Modifier = Modifier) {
    val greeting = remember { greetingForNow() }
    val today = remember { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date()) }

    RbCard(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 56.dp, y = (-56).dp)
                .size(160.dp)
                .background(SkyBlue.copy(alpha = 0.55f), RbBlobs.Large),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 30.dp, y = 40.dp)
                .size(100.dp)
                .background(RbWhite.copy(alpha = 0.55f), RbBlobs.Small),
        )
        Column(
            modifier = Modifier.padding(start = 24.dp, top = 24.dp, bottom = 24.dp, end = 104.dp),
        ) {
            Text(
                text = today,
                style = MaterialTheme.typography.labelMedium,
                color = MidnightNavy.copy(alpha = 0.7f),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (userName != null) "$greeting, $userName" else greeting,
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Here's your study plan for today.",
                style = MaterialTheme.typography.bodyMedium,
                color = MidnightNavy.copy(alpha = 0.8f),
            )
        }
    }
}

// --- Quick actions ---------------------------------------------------------------------------

private data class QuickAction(
    val label: String,
    val icon: ImageVector,
    val target: MainDestination,
)

@Composable
private fun QuickActions(
    onNavigate: (MainDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val actions = remember {
        listOf(
            QuickAction("Add course", Icons.Rounded.School, MainDestination.MyBox),
            QuickAction("Import file", Icons.Rounded.UploadFile, MainDestination.MyBox),
            QuickAction("Schedule", Icons.Rounded.Schedule, MainDestination.Planner),
            QuickAction("Remnant AI", Icons.Rounded.AutoAwesome, MainDestination.RemnantAi),
        )
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        actions.forEach { action ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(role = Role.Button) { onNavigate(action.target) }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .shadow(8.dp, RoundedCornerShape(20.dp))
                        .background(SkyBlue, RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = action.icon,
                        contentDescription = null,
                        tint = MidnightNavy,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Text(
                    text = action.label,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// --- Progress --------------------------------------------------------------------------------

@Composable
private fun ProgressCard(
    progress: ProgressUi,
    modifier: Modifier = Modifier,
) {
    RbRaisedCard(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 50.dp, y = (-50).dp)
                .size(160.dp)
                .background(SkyBlue.copy(alpha = 0.14f), RbBlobs.Medium),
        )
        Column(modifier = Modifier.padding(24.dp)) {
            Text(text = "Study progress", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Your week so far",
                style = MaterialTheme.typography.bodyMedium,
                color = PowderBlue.copy(alpha = 0.75f),
            )
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                RbProgressRing(
                    progress = progress.fraction,
                    trackColor = PowderBlue.copy(alpha = 0.18f),
                    progressColor = SkyBlue,
                    modifier = Modifier.size(112.dp),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${(progress.fraction * 100).roundToInt()}%",
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Text(
                            text = "of goal",
                            style = MaterialTheme.typography.labelSmall,
                            color = PowderBlue.copy(alpha = 0.75f),
                        )
                    }
                }
                Spacer(Modifier.width(24.dp))
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    StatBlock(value = formatDuration(progress.studyMinutes), label = "Study time")
                    StatBlock(
                        value = "${progress.sessionsCompleted} of ${progress.sessionsPlanned}",
                        label = "Sessions completed",
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = "Only sessions you mark as done count toward progress.",
                style = MaterialTheme.typography.bodySmall,
                color = PowderBlue.copy(alpha = 0.65f),
            )
        }
    }
}

@Composable
private fun StatBlock(value: String, label: String) {
    Column {
        Text(text = value, style = MaterialTheme.typography.titleLarge)
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = PowderBlue.copy(alpha = 0.75f),
        )
    }
}

// --- Today's sessions ------------------------------------------------------------------------

@Composable
private fun SessionsSection(
    sessions: List<StudySession>,
    onNavigate: (MainDestination) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        RbSectionHeader(
            title = "Today's study sessions",
            actionLabel = "Open planner",
            onAction = { onNavigate(MainDestination.Planner) },
        )
        if (sessions.isEmpty()) {
            RbEmptyState(
                icon = Icons.Rounded.CalendarMonth,
                title = "No sessions planned today",
                message = "Plan a study session to see it here.",
                actionLabel = "Plan a session",
                onAction = { onNavigate(MainDestination.Planner) },
                modifier = Modifier.padding(horizontal = RbDimens.ScreenPadding),
            )
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = RbDimens.ScreenPadding),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(items = sessions, key = { it.id }) { session ->
                    SessionCard(session = session)
                }
            }
        }
    }
}

@Composable
private fun SessionCard(session: StudySession) {
    RbCard(modifier = Modifier.width(232.dp)) {
        Column(modifier = Modifier.padding(20.dp)) {
            Box(
                modifier = Modifier
                    .background(RbWhite.copy(alpha = 0.7f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = formatClockTime(session.startAt),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = session.courseName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = session.topic,
                style = MaterialTheme.typography.bodyMedium,
                color = MidnightNavy.copy(alpha = 0.75f),
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (session.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.Timer,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (session.isCompleted) {
                        "Done, ${formatDuration(session.durationMinutes)}"
                    } else {
                        formatDuration(session.durationMinutes)
                    },
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

// --- Recently opened documents ---------------------------------------------------------------

@Composable
private fun RecentDocumentsSection(
    documents: List<RecentDocumentUi>,
    onNavigate: (MainDestination) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        RbSectionHeader(
            title = "Recently opened",
            actionLabel = "Open My Box",
            onAction = { onNavigate(MainDestination.MyBox) },
        )
        if (documents.isEmpty()) {
            RbEmptyState(
                icon = Icons.Rounded.Description,
                title = "No documents yet",
                message = "Documents you open will appear here.",
                modifier = Modifier.padding(horizontal = RbDimens.ScreenPadding),
            )
        } else {
            Column(
                modifier = Modifier.padding(horizontal = RbDimens.ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                documents.forEach { document ->
                    DocumentRow(document = document)
                }
            }
        }
    }
}

@Composable
private fun DocumentRow(document: RecentDocumentUi) {
    RbRaisedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        elevation = 4.dp,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(PowderBlue.copy(alpha = 0.16f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Description,
                    contentDescription = null,
                    tint = PowderBlue,
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = document.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${document.course}, ${document.openedLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = PowderBlue.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
