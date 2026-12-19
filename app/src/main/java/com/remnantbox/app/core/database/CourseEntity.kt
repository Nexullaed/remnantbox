package com.remnantbox.app.core.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.remnantbox.app.data.model.Course

/**
 * One course (for example "Mathematics").
 *
 * - [id] is a random UUID string, so records can be merged safely when cloud sync is added.
 * - Names are unique ignoring upper/lower case, enforced by the database itself.
 */
@Entity(
    tableName = "courses",
    indices = [Index(value = ["courseName"], unique = true)],
)
data class CourseEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val courseName: String,
    val description: String,
    val createdAt: Long,
    val updatedAt: Long,
)

fun CourseEntity.toModel(): Course = Course(
    id = id,
    name = courseName,
    description = description,
    createdAt = createdAt,
)
