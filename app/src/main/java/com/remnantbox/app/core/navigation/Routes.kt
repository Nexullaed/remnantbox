package com.remnantbox.app.core.navigation

/** Top-level routes: landing -> auth -> main (the five-section app). */
object Routes {
    const val LANDING = "landing"

    const val ARG_REGISTER = "register"
    const val AUTH = "auth/{$ARG_REGISTER}"

    const val MAIN = "main"

    fun auth(register: Boolean): String = "auth/$register"
}
