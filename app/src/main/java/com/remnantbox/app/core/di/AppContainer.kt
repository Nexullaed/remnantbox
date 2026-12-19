package com.remnantbox.app.core.di

import android.content.Context
import com.remnantbox.app.BuildConfig
import com.remnantbox.app.core.database.RemnantDatabase
import com.remnantbox.app.core.update.GitHubUpdateChecker
import com.remnantbox.app.data.repository.CourseRepository
import com.remnantbox.app.data.repository.OfflineCourseRepository
import com.remnantbox.app.data.repository.OfflineStudySessionRepository
import com.remnantbox.app.data.repository.StudySessionRepository

/**
 * Builds the app's long-lived objects once and hands them to ViewModels. Everything is lazy, so
 * the database is only opened when a screen first needs it.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val database: RemnantDatabase by lazy { RemnantDatabase.create(appContext) }

    val courseRepository: CourseRepository by lazy {
        OfflineCourseRepository(database.courseDao())
    }

    val studySessionRepository: StudySessionRepository by lazy {
        OfflineStudySessionRepository(database.studySessionDao())
    }

    /** Null when no GitHub repository is configured, which switches the update check off. */
    val updateChecker: GitHubUpdateChecker? by lazy {
        GitHubUpdateChecker.createOrNull(BuildConfig.GITHUB_REPO, BuildConfig.VERSION_NAME)
    }
}
