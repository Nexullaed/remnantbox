package com.remnantbox.app.feature.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.remnantbox.app.core.util.TimeWindows
import com.remnantbox.app.data.model.Course
import com.remnantbox.app.data.model.SaveResult
import com.remnantbox.app.data.model.StudySession
import com.remnantbox.app.data.repository.CourseRepository
import com.remnantbox.app.data.repository.StudySessionRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PlannerUiState(
    val isLoading: Boolean = true,
    val courses: List<Course> = emptyList(),
    /** Today and later, soonest first. */
    val upcoming: List<StudySession> = emptyList(),
    /** Before today, newest first. */
    val earlier: List<StudySession> = emptyList(),
)

class PlannerViewModel(
    private val sessions: StudySessionRepository,
    private val courses: CourseRepository,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val todayStart = MutableStateFlow(TimeWindows.startOfDay(clock()))

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<PlannerUiState> = todayStart
        .flatMapLatest { start ->
            combine(
                courses.observeCourses(),
                sessions.observeFrom(start),
                sessions.observeBefore(start, EARLIER_LIMIT),
            ) { allCourses, upcoming, earlier ->
                PlannerUiState(
                    isLoading = false,
                    courses = allCourses,
                    upcoming = upcoming,
                    earlier = earlier,
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = PlannerUiState(),
        )

    private val _message = MutableStateFlow<String?>(null)

    /** A problem the student should be told about, or null. */
    val message: StateFlow<String?> = _message.asStateFlow()

    /** Called when the screen returns to the foreground so the Today/Earlier split never goes stale overnight. */
    fun onResume() {
        todayStart.value = TimeWindows.startOfDay(clock())
    }

    /** [onResult] runs on the main thread once the save has finished. */
    fun addSession(
        courseId: String,
        topic: String,
        startAt: Long,
        durationMinutes: Int,
        onResult: (SaveResult) -> Unit,
    ) {
        viewModelScope.launch {
            onResult(sessions.addSession(courseId, topic, startAt, durationMinutes))
        }
    }

    fun setCompleted(id: String, completed: Boolean) {
        viewModelScope.launch {
            if (sessions.setCompleted(id, completed) == SaveResult.ERROR) {
                _message.value = STORAGE_ERROR
            }
        }
    }

    fun deleteSession(id: String) {
        viewModelScope.launch {
            if (sessions.deleteSession(id) == SaveResult.ERROR) {
                _message.value = STORAGE_ERROR
            }
        }
    }

    fun dismissMessage() {
        _message.value = null
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val EARLIER_LIMIT = 30
        const val STORAGE_ERROR = "Your device could not save that change. Check that it has free storage, then try again."
    }
}
