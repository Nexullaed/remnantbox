package com.remnantbox.app.core.update

/** A newer release found on GitHub. [releaseUrl] has already been checked to be a github.com page for our repository. */
data class AppUpdate(
    val versionName: String,
    val releaseUrl: String,
    val notes: String,
)
