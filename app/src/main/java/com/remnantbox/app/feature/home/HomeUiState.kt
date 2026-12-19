package com.remnantbox.app.feature.home

import com.remnantbox.app.data.model.StudySession

/** Filled in when documents arrive (My Box stage). Home already has a place for them. */
data class RecentDocumentUi(
    val id: String,
    val name: String,
    val course: String,
    val openedLabel: String,
)

/** [fraction] is progress toward the weekly goal, 0f..1f. Only sessions marked done count. */
data class ProgressUi(
    val fraction: Float,
    val studyMinutes: Int,
    val sessionsCompleted: Int,
    val sessionsPlanned: Int,
)

/** Everything the Home screen draws. [isLoading] is true until the first read from the database. */
data class HomeUiState(
    val isLoading: Boolean = true,
    val sessionsToday: List<StudySession> = emptyList(),
    val recentDocuments: List<RecentDocumentUi> = emptyList(),
    val progress: ProgressUi = ProgressUi(
        fraction = 0f,
        studyMinutes = 0,
        sessionsCompleted = 0,
        sessionsPlanned = 0,
    ),
)
