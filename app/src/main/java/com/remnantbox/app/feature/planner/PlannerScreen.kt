package com.remnantbox.app.feature.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.remnantbox.app.core.di.rememberAppViewModelFactory
import com.remnantbox.app.core.ui.components.RbButton
import com.remnantbox.app.core.ui.components.RbCard
import com.remnantbox.app.core.ui.components.RbChip
import com.remnantbox.app.core.ui.components.RbConfirmDialog
import com.remnantbox.app.core.ui.components.RbDialog
import com.remnantbox.app.core.ui.components.RbDialogActions
import com.remnantbox.app.core.ui.components.RbEmptyState
import com.remnantbox.app.core.ui.components.RbMessageDialog
import com.remnantbox.app.core.ui.components.RbScreenHeader
import com.remnantbox.app.core.ui.components.RbStepper
import com.remnantbox.app.core.ui.components.RbTextField
import com.remnantbox.app.core.ui.components.rbScreenContentPadding
import com.remnantbox.app.core.ui.theme.MidnightNavy
import com.remnantbox.app.core.ui.theme.RbDimens
import com.remnantbox.app.core.util.TimeWindows
import com.remnantbox.app.core.util.formatClockTime
import com.remnantbox.app.core.util.formatDayLabel
import com.remnantbox.app.core.util.formatDuration
import com.remnantbox.app.data.model.Course
import com.remnantbox.app.data.model.Limits
import com.remnantbox.app.data.model.SaveResult
import com.remnantbox.app.data.model.StudySession

private val DurationChoices = listOf(15, 30, 45, 60, 90, 120)
private const val DAYS_AHEAD = 7

/** Planner, first version: log or plan study sessions, mark them done, remove them. All saved on the device. */
@Composable
fun PlannerScreen(
    onOpenMyBox: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: PlannerViewModel = viewModel(factory = rememberAppViewModelFactory())
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    var formOpen by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<StudySession?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }

    val now = System.currentTimeMillis()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = rbScreenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "header") {
            RbScreenHeader(title = "Planner", subtitle = "Plan study sessions and tick them off.")
        }
        if (!state.isLoading && state.courses.isEmpty()) {
            item(key = "no-courses") {
                RbEmptyState(
                    icon = Icons.Rounded.School,
                    title = "Add a course first",
                    message = "Every study session belongs to a course. Create one in My Box, then come back to plan your session.",
                    actionLabel = "Open My Box",
                    onAction = onOpenMyBox,
                    modifier = Modifier.padding(horizontal = RbDimens.ScreenPadding),
                )
            }
        } else {
            item(key = "add") {
                RbButton(
                    text = "Plan a session",
                    onClick = { formOpen = true },
                    leadingIcon = Icons.Rounded.Add,
                    enabled = !state.isLoading,
                    modifier = Modifier
                        .padding(horizontal = RbDimens.ScreenPadding)
                        .fillMaxWidth(),
                )
            }
        }

        if (!state.isLoading && state.courses.isNotEmpty() && state.upcoming.isEmpty()) {
            item(key = "empty") {
                RbEmptyState(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "Nothing planned yet",
                    message = "Plan your first session and it will show up here and on Home.",
                    modifier = Modifier.padding(horizontal = RbDimens.ScreenPadding),
                )
            }
        }
        if (state.upcoming.isNotEmpty()) {
            item(key = "upcoming-title") { SectionTitle("Today and upcoming") }
            items(items = state.upcoming, key = { "u-" + it.id }) { session ->
                SessionCard(
                    session = session,
                    nowMillis = now,
                    onToggleDone = { viewModel.setCompleted(session.id, !session.isCompleted) },
                    onDelete = { deleting = session },
                    modifier = Modifier.padding(horizontal = RbDimens.ScreenPadding),
                )
            }
        }
        if (state.earlier.isNotEmpty()) {
            item(key = "earlier-title") { SectionTitle("Earlier") }
            items(items = state.earlier, key = { "e-" + it.id }) { session ->
                SessionCard(
                    session = session,
                    nowMillis = now,
                    onToggleDone = { viewModel.setCompleted(session.id, !session.isCompleted) },
                    onDelete = { deleting = session },
                    modifier = Modifier.padding(horizontal = RbDimens.ScreenPadding),
                )
            }
        }
    }

    if (formOpen) {
        SessionFormDialog(
            courses = state.courses,
            nowMillis = now,
            onSubmit = { courseId, topic, startAt, minutes, onResult ->
                viewModel.addSession(courseId, topic, startAt, minutes, onResult)
            },
            onDismiss = { formOpen = false },
        )
    }

    val toDelete = deleting
    if (toDelete != null) {
        RbConfirmDialog(
            title = "Delete session?",
            message = "\"${toDelete.topic}\" will be removed from your planner and progress. This can't be undone.",
            confirmLabel = "Delete",
            onConfirm = {
                viewModel.deleteSession(toDelete.id)
                deleting = null
            },
            onDismiss = { deleting = null },
        )
    }

    val problem = message
    if (problem != null) {
        RbMessageDialog(message = problem, onDismiss = { viewModel.dismissMessage() })
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(horizontal = RbDimens.ScreenPadding),
    )
}

@Composable
private fun SessionCard(
    session: StudySession,
    nowMillis: Long,
    onToggleDone: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RbCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${formatDayLabel(session.startAt, nowMillis)}, ${formatClockTime(session.startAt)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MidnightNavy.copy(alpha = 0.7f),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = session.courseName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = session.topic,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MidnightNavy.copy(alpha = 0.8f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (session.isCompleted) {
                        "Done, ${formatDuration(session.durationMinutes)}"
                    } else {
                        formatDuration(session.durationMinutes)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MidnightNavy.copy(alpha = 0.7f),
                )
            }
            IconButton(onClick = onToggleDone) {
                Icon(
                    imageVector = if (session.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (session.isCompleted) "Mark as not done" else "Mark as done",
                )
            }
            IconButton(onClick = onDelete) {
                Icon(imageVector = Icons.Rounded.Delete, contentDescription = "Delete session")
            }
        }
    }
}

@Composable
private fun SessionFormDialog(
    courses: List<Course>,
    nowMillis: Long,
    onSubmit: (
        courseId: String,
        topic: String,
        startAt: Long,
        durationMinutes: Int,
        onResult: (SaveResult) -> Unit,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    // The caller only opens this dialog when at least one course exists.
    val firstCourseId = courses.firstOrNull()?.id.orEmpty()
    val todayStart = remember { TimeWindows.startOfDay(nowMillis) }
    val days = remember { TimeWindows.dayStartsFrom(todayStart, DAYS_AHEAD) }

    var courseId by remember { mutableStateOf(firstCourseId) }
    var topic by remember { mutableStateOf("") }
    var dayIndex by remember { mutableIntStateOf(0) }
    var hour by remember { mutableIntStateOf((TimeWindows.hourOfDay(nowMillis) + 1).coerceAtMost(23)) }
    var minute by remember { mutableIntStateOf(0) }
    var duration by remember { mutableIntStateOf(45) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val startAt = TimeWindows.atTime(days[dayIndex], hour, minute)

    fun save() {
        if (saving || topic.isBlank() || courseId.isEmpty()) return
        saving = true
        onSubmit(courseId, topic, startAt, duration) { result ->
            saving = false
            when (result) {
                SaveResult.SAVED -> onDismiss()
                SaveResult.INVALID, SaveResult.NOT_FOUND, SaveResult.DUPLICATE_NAME ->
                    error = "Check the course and topic, then try again."
                SaveResult.ERROR ->
                    error = "Your device could not save this. Check its free storage and try again."
            }
        }
    }

    RbDialog(title = "Plan a session", onDismiss = onDismiss) {
        FieldLabel("Course")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items = courses, key = { it.id }) { course ->
                RbChip(
                    label = course.name,
                    selected = course.id == courseId,
                    onClick = { courseId = course.id },
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        RbTextField(
            value = topic,
            onValueChange = {
                if (it.length <= Limits.TOPIC_MAX) {
                    topic = it
                    error = null
                }
            },
            label = "Topic",
            errorText = error,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
        )
        Spacer(Modifier.height(16.dp))

        FieldLabel("Day")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(count = days.size) { index ->
                RbChip(
                    label = formatDayLabel(days[index], nowMillis),
                    selected = index == dayIndex,
                    onClick = { dayIndex = index },
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        FieldLabel("Start time")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            RbStepper(
                label = "Hour",
                valueText = hour.toString().padStart(2, '0'),
                onDecrement = { hour = (hour + 23) % 24 },
                onIncrement = { hour = (hour + 1) % 24 },
            )
            RbStepper(
                label = "Minute",
                valueText = minute.toString().padStart(2, '0'),
                onDecrement = { minute = (minute + 55) % 60 },
                onIncrement = { minute = (minute + 5) % 60 },
            )
        }
        Text(
            text = "Starts ${formatDayLabel(startAt, nowMillis)} at ${formatClockTime(startAt)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MidnightNavy.copy(alpha = 0.8f),
        )
        Spacer(Modifier.height(16.dp))

        FieldLabel("Length")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items = DurationChoices) { minutes ->
                RbChip(
                    label = formatDuration(minutes),
                    selected = minutes == duration,
                    onClick = { duration = minutes },
                )
            }
        }
        Spacer(Modifier.height(24.dp))

        RbDialogActions(
            confirmLabel = "Save",
            onConfirm = { save() },
            onDismiss = onDismiss,
            confirmEnabled = topic.isNotBlank() && courseId.isNotEmpty() && !saving,
        )
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MidnightNavy.copy(alpha = 0.7f),
        modifier = Modifier.padding(bottom = 8.dp),
    )
}
