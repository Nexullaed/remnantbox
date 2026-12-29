package com.remnantbox.app.core.session

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Runs on a phone or emulator: checks that the encrypted session really survives an app restart. */
@RunWith(AndroidJUnit4::class)
class SessionManagerTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val user = UserProfile(userId = "user-1", username = "ada", email = "ada@example.com")
    private val tokens = AuthTokens(accessToken = "access-1", refreshToken = "refresh-1")

    @Before
    fun startClean() {
        context.deleteSharedPreferences(SessionManager.PREFS_FILE)
    }

    @After
    fun cleanUp() {
        context.deleteSharedPreferences(SessionManager.PREFS_FILE)
    }

    private suspend fun newManager(): SessionManager {
        val manager = SessionManager(context, CoroutineScope(Dispatchers.IO))
        manager.state.first { it !is SessionState.Loading }
        return manager
    }

    @Test
    fun startsSignedOutWhenNothingIsStored() = runTest {
        assertEquals(SessionState.SignedOut(), newManager().state.value)
    }

    @Test
    fun signedInSessionSurvivesRestart() = runTest {
        newManager().signIn(tokens, user)

        val afterRestart = newManager() // a brand new instance reads the encrypted file
        assertEquals(SessionState.SignedIn(user), afterRestart.state.value)
        assertEquals("access-1", afterRestart.accessToken())
        assertEquals("refresh-1", afterRestart.refreshToken())
    }

    @Test
    fun rotatedTokensAreWrittenToDisk() = runTest {
        val manager = newManager()
        manager.signIn(tokens, user)
        manager.updateTokens(AuthTokens("access-2", "refresh-2"))

        val afterRestart = newManager()
        assertEquals("access-2", afterRestart.accessToken())
        assertEquals("refresh-2", afterRestart.refreshToken())
        assertEquals(SessionState.SignedIn(user), afterRestart.state.value)
    }

    @Test
    fun signOutForgetsEverythingAndStaysForgotten() = runTest {
        val manager = newManager()
        manager.signIn(tokens, user)
        manager.signOut()

        assertEquals(SessionState.SignedOut(), manager.state.value)
        assertNull(manager.accessToken())
        assertNull(manager.refreshToken())

        val afterRestart = newManager()
        assertEquals(SessionState.SignedOut(), afterRestart.state.value)
    }

    @Test
    fun expiredSessionNoticeIsShownOnceThenCleared() = runTest {
        val manager = newManager()
        manager.signIn(tokens, user)
        manager.signOut(sessionExpired = true)
        assertEquals(SessionState.SignedOut(sessionExpired = true), manager.state.value)

        manager.acknowledgeSessionExpired()
        assertEquals(SessionState.SignedOut(sessionExpired = false), manager.state.value)
    }

    @Test
    fun storedFileDoesNotContainTheTokensInPlainText() = runTest {
        newManager().signIn(AuthTokens("PLAIN-ACCESS-TOKEN", "PLAIN-REFRESH-TOKEN"), user)

        val file = java.io.File(context.applicationInfo.dataDir, "shared_prefs/${SessionManager.PREFS_FILE}.xml")
        assertTrue(file.exists())
        val text = file.readText()
        assertTrue(!text.contains("PLAIN-ACCESS-TOKEN"))
        assertTrue(!text.contains("PLAIN-REFRESH-TOKEN"))
        assertTrue(!text.contains("ada@example.com"))
    }
}
