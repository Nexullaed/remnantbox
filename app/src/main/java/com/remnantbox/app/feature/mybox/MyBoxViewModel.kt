package com.remnantbox.app.feature.mybox

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.remnantbox.app.data.model.Course
import com.remnantbox.app.data.model.SaveResult
import com.remnantbox.app.data.repository.CourseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MyBoxUiState(
    val isLoading: Boolean = true,
    val courses: List<Course> = emptyList(),
)

class MyBoxViewModel(private val repository: CourseRepository) : ViewModel() {

    val uiState: StateFlow<MyBoxUiState> = repository.observeCourses()
        .map { courses -> MyBoxUiState(isLoading = false, courses = courses) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = MyBoxUiState(),
        )

    private val _message = MutableStateFlow<String?>(null)

    /** A problem the student should be told about, or null. */
    val message: StateFlow<String?> = _message.asStateFlow()

    /** Creates a course when [id] is null, otherwise renames/edits that course. [onResult] runs on the main thread. */
    fun saveCourse(id: String?, name: String, description: String, onResult: (SaveResult) -> Unit) {
        viewModelScope.launch {
            val result = if (id == null) {
                repository.addCourse(name, description)
            } else {
                repository.updateCourse(id, name, description)
            }
            onResult(result)
        }
    }

    fun deleteCourse(id: String) {
        viewModelScope.launch {
            if (repository.deleteCourse(id) == SaveResult.ERROR) {
                _message.value = STORAGE_ERROR
            }
        }
    }

    fun dismissMessage() {
        _message.value = null
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val STORAGE_ERROR = "Your device could not save that change. Check that it has free storage, then try again."
    }
}
