package com.remnantbox.app.core.update

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class GitHubUpdateCheckerTest {

    @Test
    fun acceptsOwnerSlashRepository() {
        assertNotNull(GitHubUpdateChecker.createOrNull("ada/remnant-box", "0.2.0"))
        assertNotNull(GitHubUpdateChecker.createOrNull("  Ada_L.x/remnant.box-1 ", "0.2.0"))
    }

    @Test
    fun emptyOrMalformedRepositorySwitchesTheCheckOff() {
        assertNull(GitHubUpdateChecker.createOrNull("", "0.2.0"))
        assertNull(GitHubUpdateChecker.createOrNull("just-a-name", "0.2.0"))
        assertNull(GitHubUpdateChecker.createOrNull("a/b/c", "0.2.0"))
        assertNull(GitHubUpdateChecker.createOrNull("../..", "0.2.0"))
        assertNull(GitHubUpdateChecker.createOrNull("ada/../etc", "0.2.0"))
        assertNull(GitHubUpdateChecker.createOrNull("ada/repo?x=1", "0.2.0"))
        assertNull(GitHubUpdateChecker.createOrNull("evil.com/x y", "0.2.0"))
    }
}
