package com.remnantbox.app.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.remnantbox.app.data.model.SaveResult
import com.remnantbox.app.data.model.SessionStatus
import com.remnantbox.app.data.repository.OfflineCourseRepository
import com.remnantbox.app.data.repository.OfflineStudySessionRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Runs on a phone or emulator: `./gradlew connectedDebugAndroidTest` or the Run button in Android Studio. */
@RunWith(AndroidJUnit4::class)
class RemnantDatabaseTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: RemnantDatabase
    private lateinit var courses: OfflineCourseRepository
    private lateinit var sessions: OfflineStudySessionRepository

    @Before
    fun openInMemoryDatabase() {
        db = Room.inMemoryDatabaseBuilder(context, RemnantDatabase::class.java).build()
        courses = OfflineCourseRepository(db.courseDao())
        sessions = OfflineStudySessionRepository(db.studySessionDao())
    }

    @After
    fun closeDatabase() {
        db.close()
    }

    @Test
    fun savedCourseIsReadBackAndTidied() = runTest {
        assertEquals(SaveResult.SAVED, courses.addCourse("  Mathematics \n", "Calculus   and algebra"))

        val saved = courses.observeCourses().first()
        assertEquals(1, saved.size)
        assertEquals("Mathematics", saved[0].name)
        assertEquals("Calculus and algebra", saved[0].description)
    }

    @Test
    fun blankOrTooLongNamesAreRejected() = runTest {
        assertEquals(SaveResult.INVALID, courses.addCourse("   ", ""))
        assertEquals(SaveResult.INVALID, courses.addCourse("x".repeat(61), ""))
        assertTrue(courses.observeCourses().first().isEmpty())
    }

    @Test
    fun duplicateNameIgnoringCaseIsRejected() = runTest {
        assertEquals(SaveResult.SAVED, courses.addCourse("Biology", ""))
        assertEquals(SaveResult.DUPLICATE_NAME, courses.addCourse("bIOLOGY", "again"))
        assertEquals(1, courses.observeCourses().first().size)
    }

    @Test
    fun editingACourseChangesItInPlace() = runTest {
        courses.addCourse("Chemistry", "")
        val id = courses.observeCourses().first().single().id

        assertEquals(SaveResult.SAVED, courses.updateCourse(id, "Organic Chemistry", "Year 2"))
        assertEquals(SaveResult.NOT_FOUND, courses.updateCourse("missing-id", "Anything", ""))

        val updated = courses.observeCourses().first().single()
        assertEquals("Organic Chemistry", updated.name)
        assertEquals("Year 2", updated.description)
    }

    @Test
    fun sessionIsSavedWithItsCourseAndCanBeMarkedDone() = runTest {
        courses.addCourse("Physics", "")
        val course = courses.observeCourses().first().single()

        assertEquals(SaveResult.SAVED, sessions.addSession(course.id, "Newton's laws", 1_000L, 45))
        val saved = sessions.observeFrom(0L).first().single()
        assertEquals("Physics", saved.courseName)
        assertEquals(SessionStatus.SCHEDULED, saved.status)

        assertEquals(SaveResult.SAVED, sessions.setCompleted(saved.id, true))
        assertTrue(sessions.observeFrom(0L).first().single().isCompleted)
    }

    @Test
    fun sessionsWithBadValuesOrMissingCoursesAreRejected() = runTest {
        courses.addCourse("History", "")
        val course = courses.observeCourses().first().single()

        assertEquals(SaveResult.INVALID, sessions.addSession(course.id, "  ", 1_000L, 45))
        assertEquals(SaveResult.INVALID, sessions.addSession(course.id, "Topic", 1_000L, 2))
        assertEquals(SaveResult.INVALID, sessions.addSession(course.id, "Topic", 1_000L, 9_999))
        assertEquals(SaveResult.INVALID, sessions.addSession("no-such-course", "Topic", 1_000L, 45))
        assertTrue(sessions.observeFrom(0L).first().isEmpty())
    }

    @Test
    fun deletingACourseAlsoDeletesItsSessions() = runTest {
        courses.addCourse("Geography", "")
        val course = courses.observeCourses().first().single()
        sessions.addSession(course.id, "Rivers", 1_000L, 30)
        assertEquals(1, sessions.observeFrom(0L).first().size)

        assertEquals(SaveResult.SAVED, courses.deleteCourse(course.id))

        assertTrue(courses.observeCourses().first().isEmpty())
        assertTrue(sessions.observeFrom(0L).first().isEmpty())
    }

    /** The offline-persistence check: write, close the database (like the app being killed), reopen, read. */
    @Test
    fun dataSurvivesClosingAndReopeningTheDatabaseFile() = runTest {
        val fileName = "persistence-test.db"
        context.deleteDatabase(fileName)
        try {
            val first = Room.databaseBuilder(context, RemnantDatabase::class.java, fileName).build()
            val firstCourses = OfflineCourseRepository(first.courseDao())
            val firstSessions = OfflineStudySessionRepository(first.studySessionDao())
            firstCourses.addCourse("Economics", "Micro and macro")
            val id = firstCourses.observeCourses().first().single().id
            firstSessions.addSession(id, "Supply and demand", 5_000L, 60)
            first.close()

            val second = Room.databaseBuilder(context, RemnantDatabase::class.java, fileName).build()
            val reopenedCourses = OfflineCourseRepository(second.courseDao()).observeCourses().first()
            val reopenedSessions = OfflineStudySessionRepository(second.studySessionDao()).observeFrom(0L).first()
            second.close()

            assertEquals(listOf("Economics"), reopenedCourses.map { it.name })
            assertEquals(listOf("Supply and demand"), reopenedSessions.map { it.topic })
        } finally {
            context.deleteDatabase(fileName)
        }
    }
}
