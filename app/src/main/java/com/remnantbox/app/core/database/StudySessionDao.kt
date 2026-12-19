package com.remnantbox.app.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.remnantbox.app.data.model.SessionStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface StudySessionDao {

    /** Sessions that start in [from, to), oldest first. */
    @Query(
        "SELECT s.*, c.courseName AS courseName FROM study_sessions AS s " +
            "INNER JOIN courses AS c ON c.id = s.courseId " +
            "WHERE s.startAt >= :from AND s.startAt < :to ORDER BY s.startAt ASC",
    )
    fun observeBetween(from: Long, to: Long): Flow<List<StudySessionWithCourse>>

    /** Sessions starting at or after [from], soonest first. */
    @Query(
        "SELECT s.*, c.courseName AS courseName FROM study_sessions AS s " +
            "INNER JOIN courses AS c ON c.id = s.courseId " +
            "WHERE s.startAt >= :from ORDER BY s.startAt ASC",
    )
    fun observeFrom(from: Long): Flow<List<StudySessionWithCourse>>

    /** The most recent sessions before [before], newest first, capped at [limit]. */
    @Query(
        "SELECT s.*, c.courseName AS courseName FROM study_sessions AS s " +
            "INNER JOIN courses AS c ON c.id = s.courseId " +
            "WHERE s.startAt < :before ORDER BY s.startAt DESC LIMIT :limit",
    )
    fun observeBefore(before: Long, limit: Int): Flow<List<StudySessionWithCourse>>

    /** Throws SQLiteConstraintException if the course does not exist. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(session: StudySessionEntity)

    @Query("UPDATE study_sessions SET status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateStatus(id: String, status: SessionStatus, updatedAt: Long): Int

    @Query("DELETE FROM study_sessions WHERE id = :id")
    suspend fun deleteById(id: String): Int
}
