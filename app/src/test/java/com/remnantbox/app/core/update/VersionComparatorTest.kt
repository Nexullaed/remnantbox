package com.remnantbox.app.core.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionComparatorTest {

    @Test
    fun parsesPlainAndPrefixedVersions() {
        assertEquals(listOf(0, 2, 0), VersionComparator.parse("0.2.0"))
        assertEquals(listOf(1, 10, 3), VersionComparator.parse("v1.10.3"))
        assertEquals(listOf(2, 0, 1), VersionComparator.parse("V2.0.1-beta+7"))
    }

    @Test
    fun rejectsAnythingThatIsNotADottedNumber() {
        assertNull(VersionComparator.parse(""))
        assertNull(VersionComparator.parse("latest"))
        assertNull(VersionComparator.parse("1.x.0"))
        assertNull(VersionComparator.parse("1..0"))
        assertNull(VersionComparator.parse("1.2.3.4.5"))
        assertNull(VersionComparator.parse("99999999.0"))
    }

    @Test
    fun comparesNumbersNotText() {
        assertTrue(VersionComparator.isNewer("0.10.0", "0.9.0"))
        assertTrue(VersionComparator.isNewer("v0.2.1", "0.2.0"))
        assertTrue(VersionComparator.isNewer("1.0", "0.9.9"))
    }

    @Test
    fun sameOrOlderOrInvalidIsNeverNewer() {
        assertFalse(VersionComparator.isNewer("0.2.0", "0.2.0"))
        assertFalse(VersionComparator.isNewer("v0.2.0", "0.2"))
        assertFalse(VersionComparator.isNewer("0.1.9", "0.2.0"))
        assertFalse(VersionComparator.isNewer("garbage", "0.2.0"))
        assertFalse(VersionComparator.isNewer("0.3.0", "garbage"))
    }
}
