package com.remnantbox.app.data.repository

import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteException
import com.remnantbox.app.core.database.StudySessionDao
import com.remnantbox.app.core.database.StudySessionEntity
import com.remnantbox.app.core.database.toModel
import com.remnantbox.app.data.model.Limits
import com.remnantbox.app.data.model.SaveResult
import com.remnantbox.app.data.model.SessionStatus
import com.remnantbox.app.data.model.StudySession
import com.remnantbox.app.data.model.TextSanitizer
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface StudySessionRepository {
    /** Sessions starting in [from, to), oldest first. */
    fun observeBetween(from: Long, to: Long): Flow<List<StudySession>>

    /** Sessions starting at or after [from], soonest first. */
    fun observeFrom(from: Long): Flow<List<StudySession>>

    /** The latest sessions before [before], newest first. */
    fun observeBefore(before: Long, limit: Int): Flow<List<StudySession>>

    suspend fun addSession(courseId: String, topic: String, startAt: Long, durationMinutes: Int): SaveResult
    suspend fun setCompleted(id: String, completed: Boolean): SaveResult
    suspend fun deleteSession(id: String): SaveResult
}

class OfflineStudySessionRepository(
    private val dao: StudySessionDao,
    private val clock: () -> Long = System::currentTimeMillis,
    private val idGenerator: () -> String = { UUID.randomUUID().toString() },
) : StudySessionRepository {

    override fun observeBetween(from: Long, to: Long): Flow<List<StudySession>> =
        dao.observeBetween(from, to).map { rows -> rows.map { it.toModel() } }

    override fun observeFrom(from: Long): Flow<List<StudySession>> =
        dao.observeFrom(from).map { rows -> rows.map { it.toModel() } }

    override fun observeBefore(before: Long, limit: Int): Flow<List<StudySession>> =
        dao.observeBefore(before, limit.coerceIn(1, MAX_PAGE)).map { rows -> rows.map { it.toModel() } }

    override suspend fun addSession(
        courseId: String,
        topic: String,
        startAt: Long,
        durationMinutes: Int,
    ): SaveResult {
        val cleanTopic = TextSanitizer.singleLine(topic)
        val valid = courseId.isNotBlank() &&
            cleanTopic.isNotEmpty() &&
            cleanTopic.length <= Limits.TOPIC_MAX &&
            durationMinutes in Limits.MIN_DURATION_MINUTES..Limits.MAX_DURATION_MINUTES &&
            startAt > 0L
        if (!valid) return SaveResult.INVALID

        val now = clock()
        return try {
            dao.insert(
                StudySessionEntity(
                    id = idGenerator(),
                    courseId = courseId,
                    topic = cleanTopic,
                    startAt = startAt,
                    durationMinutes = durationMinutes,
                    status = SessionStatus.SCHEDULED,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            SaveResult.SAVED
        } catch (e: SQLiteConstraintException) {
            // The course no longer exists.
            SaveResult.INVALID
        } catch (e: SQLiteException) {
            SaveResult.ERROR
        }
    }

    override suspend fun setCompleted(id: String, completed: Boolean): SaveResult {
        val status = if (completed) SessionStatus.COMPLETED else SessionStatus.SCHEDULED
        return try {
            if (dao.updateStatus(id, status, clock()) > 0) SaveResult.SAVED else SaveResult.NOT_FOUND
        } catch (e: SQLiteException) {
            SaveResult.ERROR
        }
    }

    override suspend fun deleteSession(id: String): SaveResult {
        return try {
            if (dao.deleteById(id) > 0) SaveResult.SAVED else SaveResult.NOT_FOUND
        } catch (e: SQLiteException) {
            SaveResult.ERROR
        }
    }

    private companion object {
        const val MAX_PAGE = 100
    }
}
