package com.remnantbox.app.core.database

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.remnantbox.app.data.model.SessionStatus
import com.remnantbox.app.data.model.StudySession

/**
 * One planned or completed study session.
 *
 * The foreign key ties every session to a real course and removes a course's sessions when the
 * course is deleted (the UI asks for confirmation first).
 */
@Entity(
    tableName = "study_sessions",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["courseId"]),
        Index(value = ["startAt"]),
    ],
)
data class StudySessionEntity(
    @PrimaryKey val id: String,
    val courseId: String,
    val topic: String,
    val startAt: Long,
    val durationMinutes: Int,
    val status: SessionStatus,
    val createdAt: Long,
    val updatedAt: Long,
)

/** A session joined with its course name, so lists can show both without a second query. */
data class StudySessionWithCourse(
    @Embedded val session: StudySessionEntity,
    @ColumnInfo(name = "courseName") val courseName: String,
)

fun StudySessionWithCourse.toModel(): StudySession = StudySession(
    id = session.id,
    courseId = session.courseId,
    courseName = courseName,
    topic = session.topic,
    startAt = session.startAt,
    durationMinutes = session.durationMinutes,
    status = session.status,
)
