package com.remnantbox.app.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * The single entry point to the on-device database.
 *
 * Changing any entity means: raise [version], write a Migration, and commit the new schema JSON.
 * We deliberately do NOT use fallbackToDestructiveMigration(): it would silently erase a
 * student's courses and sessions on update.
 */
@Database(
    entities = [CourseEntity::class, StudySessionEntity::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class RemnantDatabase : RoomDatabase() {

    abstract fun courseDao(): CourseDao

    abstract fun studySessionDao(): StudySessionDao

    companion object {
        /** The single shared database used before accounts existed (0.2.x). */
        const val NAME = "remnant_box.db"

        /** [name] is the database file; each account (and the guest) uses its own file. */
        fun create(context: Context, name: String = NAME): RemnantDatabase =
            Room.databaseBuilder(context.applicationContext, RemnantDatabase::class.java, name)
                .build()
    }
}
