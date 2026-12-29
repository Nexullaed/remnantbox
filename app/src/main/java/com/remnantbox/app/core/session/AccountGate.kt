package com.remnantbox.app.core.session

import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Guests can look around; anything that changes data needs an account. Screens wrap such actions in
 * [require]: signed-in students go straight through, guests get the "create an account" prompt.
 */
@Stable
class AccountGate(
    val user: UserProfile?,
    private val onBlocked: () -> Unit,
) {
    val isSignedIn: Boolean get() = user != null

    fun require(action: () -> Unit) {
        if (user != null) action() else onBlocked()
    }
}

/** Fails closed: anything that forgets to provide a gate behaves as a guest. */
val LocalAccountGate = staticCompositionLocalOf { AccountGate(user = null, onBlocked = {}) }
