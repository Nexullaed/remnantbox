package com.remnantbox.app.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Every query uses bound parameters (:name). Never build SQL by joining strings with user text.
 */
@Dao
interface CourseDao {

    @Query("SELECT * FROM courses ORDER BY courseName COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<CourseEntity>>

    /** Throws SQLiteConstraintException if a course with the same name (any case) already exists. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(course: CourseEntity)

    /** Returns how many rows changed: 0 means no course has this id. */
    @Query("UPDATE courses SET courseName = :name, description = :description, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateDetails(id: String, name: String, description: String, updatedAt: Long): Int

    /** Also deletes the course's study sessions (foreign key cascade). */
    @Query("DELETE FROM courses WHERE id = :id")
    suspend fun deleteById(id: String): Int
}
