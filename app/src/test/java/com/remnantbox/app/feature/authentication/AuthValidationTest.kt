package com.remnantbox.app.feature.authentication

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthValidationTest {

    @Test
    fun usernameRules() {
        assertTrue(AuthValidation.isValidUsername("ada_99"))
        assertTrue(AuthValidation.isValidUsername("abc"))
        assertTrue(AuthValidation.isValidUsername("a".repeat(30)))
        assertFalse(AuthValidation.isValidUsername("ab"))
        assertFalse(AuthValidation.isValidUsername("a".repeat(31)))
        assertFalse(AuthValidation.isValidUsername("ada lovelace"))
        assertFalse(AuthValidation.isValidUsername("ada-l"))
        assertFalse(AuthValidation.isValidUsername("ada@home"))
        assertFalse(AuthValidation.isValidUsername(""))
    }

    @Test
    fun emailRules() {
        assertTrue(AuthValidation.isValidEmail("ada@example.com"))
        assertTrue(AuthValidation.isValidEmail("a.b+c@sub.example.co"))
        assertFalse(AuthValidation.isValidEmail("ada@example"))
        assertFalse(AuthValidation.isValidEmail("ada example@x.com"))
        assertFalse(AuthValidation.isValidEmail("@example.com"))
        assertFalse(AuthValidation.isValidEmail("ada@@example.com"))
        assertFalse(AuthValidation.isValidEmail("a".repeat(250) + "@x.com"))
    }

    @Test
    fun newPasswordLengthIsEightToOneTwentyEight() {
        assertFalse(AuthValidation.isValidNewPassword("1234567"))
        assertTrue(AuthValidation.isValidNewPassword("12345678"))
        assertTrue(AuthValidation.isValidNewPassword("x".repeat(128)))
        assertFalse(AuthValidation.isValidNewPassword("x".repeat(129)))
    }

    @Test
    fun loginOnlyNeedsSomethingTyped() {
        assertTrue(AuthValidation.isValidLoginPassword("short"))
        assertFalse(AuthValidation.isValidLoginPassword(""))
        assertTrue(AuthValidation.isValidIdentifier("ada"))
        assertFalse(AuthValidation.isValidIdentifier(""))
    }

    @Test
    fun verificationTokenIsFortyThreeUrlSafeCharacters() {
        val good = "A".repeat(20) + "b-_" + "9".repeat(20)
        assertTrue(AuthValidation.isValidVerificationToken(good))
        assertFalse(AuthValidation.isValidVerificationToken(good.dropLast(1)))
        assertFalse(AuthValidation.isValidVerificationToken(good + "x"))
        assertFalse(AuthValidation.isValidVerificationToken("A".repeat(42) + "+"))
        assertFalse(AuthValidation.isValidVerificationToken("A".repeat(42) + " "))
    }

    @Test
    fun resetTokenIsLenientButStillUrlSafe() {
        assertTrue(AuthValidation.isValidResetToken("a".repeat(43)))
        assertFalse(AuthValidation.isValidResetToken("a".repeat(10)))
        assertFalse(AuthValidation.isValidResetToken("a".repeat(40) + "!!!"))
    }
}
