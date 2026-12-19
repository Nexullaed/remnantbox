package com.remnantbox.app.data.model

/** Hard limits, enforced in the repositories (not only in the UI) so no code path can store junk. */
object Limits {
    const val COURSE_NAME_MAX = 60
    const val DESCRIPTION_MAX = 300
    const val TOPIC_MAX = 80
    const val MIN_DURATION_MINUTES = 5
    const val MAX_DURATION_MINUTES = 480
}

/** Cleans text before it is stored: collapses whitespace and drops control characters. */
object TextSanitizer {
    private val whitespace = Regex("\\s+")

    fun singleLine(input: String): String =
        input.replace(whitespace, " ")
            .filterNot { it.isISOControl() }
            .trim()
}
