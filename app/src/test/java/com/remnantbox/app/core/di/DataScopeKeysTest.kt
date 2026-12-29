package com.remnantbox.app.core.di

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DataScopeKeysTest {

    @Test
    fun databaseNameIsAHashOfTheAccountId() {
        // SHA-256("abc") starts with ba7816bf8f01cfea414140de
        assertEquals("remnant_box_ba7816bf8f01cfea414140de.db", DataScopeKeys.databaseNameFor("abc"))
    }

    @Test
    fun sameAccountSameFileDifferentAccountsDifferentFiles() {
        val a = DataScopeKeys.databaseNameFor("3f2b8c1e-1111-4222-8333-123456789abc")
        assertEquals(a, DataScopeKeys.databaseNameFor("3f2b8c1e-1111-4222-8333-123456789abc"))
        assertNotEquals(a, DataScopeKeys.databaseNameFor("3f2b8c1e-1111-4222-8333-123456789abd"))
        assertNotEquals(DataScopeKeys.GUEST_DATABASE, a)
    }

    @Test
    fun hostileIdsCannotEscapeTheDatabaseFolder() {
        val safe = Regex("^remnant_box_[0-9a-f]{24}\\.db$")
        for (hostile in listOf("../../etc/passwd", "a/b", "..\\x", "", "id with spaces", "\u0000")) {
            assertTrue(hostile, safe.matches(DataScopeKeys.databaseNameFor(hostile)))
        }
    }
}
