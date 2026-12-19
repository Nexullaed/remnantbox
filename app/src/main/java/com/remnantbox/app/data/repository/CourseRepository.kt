package com.remnantbox.app.data.repository

import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteException
import com.remnantbox.app.core.database.CourseDao
import com.remnantbox.app.core.database.CourseEntity
import com.remnantbox.app.core.database.toModel
import com.remnantbox.app.data.model.Course
import com.remnantbox.app.data.model.Limits
import com.remnantbox.app.data.model.SaveResult
import com.remnantbox.app.data.model.TextSanitizer
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** What the app can do with courses. ViewModels depend on this, never on Room directly. */
interface CourseRepository {
    fun observeCourses(): Flow<List<Course>>
    suspend fun addCourse(name: String, description: String): SaveResult
    suspend fun updateCourse(id: String, name: String, description: String): SaveResult
    suspend fun deleteCourse(id: String): SaveResult
}

/** Courses stored in the on-device database, so everything works with no internet. */
class OfflineCourseRepository(
    private val dao: CourseDao,
    private val clock: () -> Long = System::currentTimeMillis,
    private val idGenerator: () -> String = { UUID.randomUUID().toString() },
) : CourseRepository {

    override fun observeCourses(): Flow<List<Course>> =
        dao.observeAll().map { entities -> entities.map { it.toModel() } }

    override suspend fun addCourse(name: String, description: String): SaveResult {
        val cleanName = TextSanitizer.singleLine(name)
        val cleanDescription = TextSanitizer.singleLine(description)
        if (!isValid(cleanName, cleanDescription)) return SaveResult.INVALID

        val now = clock()
        return try {
            dao.insert(
                CourseEntity(
                    id = idGenerator(),
                    courseName = cleanName,
                    description = cleanDescription,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            SaveResult.SAVED
        } catch (e: SQLiteConstraintException) {
            SaveResult.DUPLICATE_NAME
        } catch (e: SQLiteException) {
            SaveResult.ERROR
        }
    }

    override suspend fun updateCourse(id: String, name: String, description: String): SaveResult {
        val cleanName = TextSanitizer.singleLine(name)
        val cleanDescription = TextSanitizer.singleLine(description)
        if (id.isBlank() || !isValid(cleanName, cleanDescription)) return SaveResult.INVALID

        return try {
            val changed = dao.updateDetails(id, cleanName, cleanDescription, clock())
            if (changed > 0) SaveResult.SAVED else SaveResult.NOT_FOUND
        } catch (e: SQLiteConstraintException) {
            SaveResult.DUPLICATE_NAME
        } catch (e: SQLiteException) {
            SaveResult.ERROR
        }
    }

    override suspend fun deleteCourse(id: String): SaveResult {
        return try {
            if (dao.deleteById(id) > 0) SaveResult.SAVED else SaveResult.NOT_FOUND
        } catch (e: SQLiteException) {
            SaveResult.ERROR
        }
    }

    private fun isValid(name: String, description: String): Boolean =
        name.isNotEmpty() &&
            name.length <= Limits.COURSE_NAME_MAX &&
            description.length <= Limits.DESCRIPTION_MAX
}
