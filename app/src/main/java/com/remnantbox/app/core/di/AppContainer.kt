package com.remnantbox.app.core.di

import android.content.Context
import android.os.Build
import com.remnantbox.app.BuildConfig
import com.remnantbox.app.core.database.RemnantDatabase
import com.remnantbox.app.core.session.SessionManager
import com.remnantbox.app.core.session.SessionState
import com.remnantbox.app.core.update.GitHubUpdateChecker
import com.remnantbox.app.data.remote.AuthApiClient
import com.remnantbox.app.data.repository.AuthRepository
import com.remnantbox.app.data.repository.CourseRepository
import com.remnantbox.app.data.repository.OfflineCourseRepository
import com.remnantbox.app.data.repository.OfflineStudySessionRepository
import com.remnantbox.app.data.repository.StudySessionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Builds the app's long-lived objects once and hands them to ViewModels.
 *
 * Study data is per account: [courseRepository] and [studySessionRepository] always point at the database of
 * whoever is signed in right now (or the empty guest database). ViewModels pick them up when they are created,
 * and the app leaves and re-enters the main screens whenever the account changes, so a screen never shows
 * another account's data.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val sessionManager: SessionManager = SessionManager(appContext, appScope)

    private val apiClient = AuthApiClient(
        baseUrl = BuildConfig.API_BASE_URL,
        allowCleartext = BuildConfig.DEBUG,
        sessions = sessionManager,
    )

    val authRepository: AuthRepository = AuthRepository(
        api = apiClient,
        sessions = sessionManager,
        appScope = appScope,
        deviceName = deviceName(),
    )

    private class UserData(database: RemnantDatabase) {
        val courses: CourseRepository by lazy { OfflineCourseRepository(database.courseDao()) }
        val sessions: StudySessionRepository by lazy { OfflineStudySessionRepository(database.studySessionDao()) }
    }

    private val userData = HashMap<String, UserData>()

    @Synchronized
    private fun currentUserData(): UserData {
        val state = sessionManager.state.value
        val databaseName = if (state is SessionState.SignedIn) {
            DataScopeKeys.databaseNameFor(state.user.userId)
        } else {
            DataScopeKeys.GUEST_DATABASE
        }
        return userData.getOrPut(databaseName) {
            if (state is SessionState.SignedIn) {
                LegacyDatabaseClaim.claim(appContext, RemnantDatabase.NAME, databaseName)
            }
            UserData(RemnantDatabase.create(appContext, databaseName))
        }
    }

    val courseRepository: CourseRepository get() = currentUserData().courses

    val studySessionRepository: StudySessionRepository get() = currentUserData().sessions

    /** Null when no GitHub repository is configured, which switches the update check off. */
    val updateChecker: GitHubUpdateChecker? by lazy {
        GitHubUpdateChecker.createOrNull(BuildConfig.GITHUB_REPO, BuildConfig.VERSION_NAME)
    }

    private fun deviceName(): String {
        val model = Build.MODEL.orEmpty().filter { it.isLetterOrDigit() || it == ' ' || it == '-' || it == '_' }
        return model.trim().take(60).ifEmpty { "Android" }
    }
}
