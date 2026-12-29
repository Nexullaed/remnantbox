package com.remnantbox.app.feature.mybox

import com.remnantbox.app.core.ui.components.RbSkeletonList
import com.remnantbox.app.core.session.LocalAccountGate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.remnantbox.app.core.di.rememberAppViewModelFactory
import com.remnantbox.app.core.ui.components.RbButton
import com.remnantbox.app.core.ui.components.RbCard
import com.remnantbox.app.core.ui.components.RbConfirmDialog
import com.remnantbox.app.core.ui.components.RbDialog
import com.remnantbox.app.core.ui.components.RbDialogActions
import com.remnantbox.app.core.ui.components.RbEmptyState
import com.remnantbox.app.core.ui.components.RbMessageDialog
import com.remnantbox.app.core.ui.components.RbScreenHeader
import com.remnantbox.app.core.ui.components.RbTextField
import com.remnantbox.app.core.ui.components.rbScreenContentPadding
import com.remnantbox.app.core.ui.theme.MidnightNavy
import com.remnantbox.app.core.ui.theme.RbDimens
import com.remnantbox.app.data.model.Course
import com.remnantbox.app.data.model.Limits
import com.remnantbox.app.data.model.SaveResult

/** My Box, first version: the student's courses. Folders and documents are added in a later update. */
@Composable
fun MyBoxScreen(modifier: Modifier = Modifier) {
   val gate = LocalAccountGate.current
    val viewModel: MyBoxViewModel = viewModel(factory = rememberAppViewModelFactory())
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    var formOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Course?>(null) }
    var deleting by remember { mutableStateOf<Course?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = rbScreenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "header") {
            RbScreenHeader(title = "My Box", subtitle = "Your courses, saved on this device.")
        }
        item(key = "add") {
            RbButton(
    text = "Add course",
    onClick = { formOpen = true },
    leadingIcon = Icons.Rounded.Add,
    modifier = Modifier
        .padding(horizontal = RbDimens.ScreenPadding)
        .fillMaxWidth(),
)
        }
	if (state.isLoading) {
    item(key = "loading") {
        RbSkeletonList(
            rows = 3,
            modifier = Modifier.padding(horizontal = RbDimens.ScreenPadding),
        )
    }
}
        if (!state.isLoading && state.courses.isEmpty()) {
            item(key = "empty") {
                RbEmptyState(
                    icon = Icons.Rounded.School,
                    title = "No courses yet",
                    message = if (gate.isSignedIn) {
                        "Add your first course, like Mathematics or Biology. It stays on this phone, even offline."
                    } else {
                        "Sign up to add courses like Mathematics or Biology and keep them safe on this phone."
                    },
                    modifier = Modifier.padding(horizontal = RbDimens.ScreenPadding),
                )
            }
        }
        items(items = state.courses, key = { it.id }) { course ->
            CourseCard(
                course = course,
                onEdit = {
                        editing = course
                        formOpen = true
                },
                onDelete = { deleting = course },
                modifier = Modifier.padding(horizontal = RbDimens.ScreenPadding),
            )
        }
    }

    if (formOpen) {
        CourseFormDialog(
            initial = editing,
            onSubmit = { name, description, onResult ->
                viewModel.saveCourse(editing?.id, name, description, onResult)
            },
            onDismiss = { formOpen = false },
        )
    }

    val toDelete = deleting
    if (toDelete != null) {
        RbConfirmDialog(
            title = "Delete course?",
            message = "\"${toDelete.name}\" and its study sessions will be removed from this phone. This can't be undone.",
            confirmLabel = "Delete",
            onConfirm = {
                viewModel.deleteCourse(toDelete.id)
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
private fun CourseCard(
    course: Course,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RbCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 22.dp, top = 14.dp, bottom = 14.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = course.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (course.description.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = course.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MidnightNavy.copy(alpha = 0.75f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onEdit) {
                Icon(imageVector = Icons.Rounded.Edit, contentDescription = "Edit ${course.name}")
            }
            IconButton(onClick = onDelete) {
                Icon(imageVector = Icons.Rounded.Delete, contentDescription = "Delete ${course.name}")
            }
        }
    }
}

@Composable
private fun CourseFormDialog(
    initial: Course?,
    onSubmit: (name: String, description: String, onResult: (SaveResult) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    fun save() {
        if (saving || name.isBlank()) return
        saving = true
        onSubmit(name, description) { result ->
            saving = false
            when (result) {
                SaveResult.SAVED -> onDismiss()
                SaveResult.DUPLICATE_NAME -> error = "You already have a course with this name."
                SaveResult.INVALID -> error = "Check the course name and try again."
                SaveResult.NOT_FOUND -> onDismiss()
                SaveResult.ERROR -> error = "Your device could not save this. Check its free storage and try again."
            }
        }
    }

    RbDialog(
        title = if (initial == null) "Add course" else "Edit course",
        onDismiss = onDismiss,
    ) {
        RbTextField(
            value = name,
            onValueChange = {
                if (it.length <= Limits.COURSE_NAME_MAX) {
                    name = it
                    error = null
                }
            },
            label = "Course name",
            errorText = error,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
        )
        Spacer(Modifier.height(12.dp))
        RbTextField(
            value = description,
            onValueChange = {
                if (it.length <= Limits.DESCRIPTION_MAX) description = it
            },
            label = "Description (optional)",
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { save() }),
        )
        Spacer(Modifier.height(20.dp))
        RbDialogActions(
            confirmLabel = "Save",
            onConfirm = { save() },
            onDismiss = onDismiss,
            confirmEnabled = name.isNotBlank() && !saving,
        )
    }
}
