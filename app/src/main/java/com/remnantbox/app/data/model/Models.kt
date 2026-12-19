package com.remnantbox.app.data.model

/**
 * What the rest of the app sees. These plain classes know nothing about Room, so screens and
 * ViewModels keep working unchanged when the data later also comes from a server.
 */
enum class SessionStatus { SCHEDULED, COMPLETED }

data class Course(
    val id: String,
    val name: String,
    val description: String,
    val createdAt: Long,
)

data class StudySession(
    val id: String,
    val courseId: String,
    val courseName: String,
    val topic: String,
    /** Start time as epoch milliseconds (UTC). Shown in the device's time zone. */
    val startAt: Long,
    val durationMinutes: Int,
    val status: SessionStatus,
) {
    val isCompleted: Boolean get() = status == SessionStatus.COMPLETED
}

/** The outcome of a save, so screens can show a precise message instead of crashing. */
enum class SaveResult { SAVED, DUPLICATE_NAME, INVALID, NOT_FOUND, ERROR }
