package com.remnantbox.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.remnantbox.app.core.util.DayWeekWindow
import com.remnantbox.app.core.util.TimeWindows
import com.remnantbox.app.data.model.SessionStatus
import com.remnantbox.app.data.model.StudySession
import com.remnantbox.app.data.repository.StudySessionRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Turns this week's saved sessions into what Home shows. The repository is the only data source,
 * so this class does not care whether the rows come from the phone or (later) a server.
 */
class HomeViewModel(
    private val sessions: StudySessionRepository,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val window = MutableStateFlow(TimeWindows.window(clock()))

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<HomeUiState> = window
        .flatMapLatest { current ->
            sessions.observeBetween(current.weekStart, current.weekEnd)
                .map { weekSessions -> buildState(weekSessions, current) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = HomeUiState(),
        )

    /** Called when the screen returns to the foreground, so "today" and "this week" never go stale overnight. */
    fun onResume() {
        window.value = TimeWindows.window(clock())
    }

    private fun buildState(weekSessions: List<StudySession>, current: DayWeekWindow): HomeUiState {
        val today = weekSessions.filter { it.startAt >= current.dayStart && it.startAt < current.dayEnd }
        val completed = weekSessions.filter { it.status == SessionStatus.COMPLETED }
        val studyMinutes = completed.sumOf { it.durationMinutes }
        val fraction = (studyMinutes.toFloat() / WEEKLY_GOAL_MINUTES).coerceIn(0f, 1f)
        return HomeUiState(
            isLoading = false,
            sessionsToday = today,
            progress = ProgressUi(
                fraction = fraction,
                studyMinutes = studyMinutes,
                sessionsCompleted = completed.size,
                sessionsPlanned = weekSessions.size,
            ),
        )
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L

        /** A fixed 5-hour weekly goal for now; it becomes a setting in the Profile stage. */
        const val WEEKLY_GOAL_MINUTES = 300
    }
}
