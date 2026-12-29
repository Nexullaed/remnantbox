package com.remnantbox.app.core.di

import android.content.Context
import java.io.File
import java.security.MessageDigest

/**
 * Every account gets its own database file, so two students sharing one phone can never see each other's
 * courses, and signing out never deletes anything. The file name is a hash of the account id, so no text
 * from the server ever becomes part of a file path.
 */
object DataScopeKeys {
    const val GUEST_DATABASE = "remnant_box_guest.db"

    fun databaseNameFor(userId: String): String = "remnant_box_" + sha256Hex(userId).take(24) + ".db"

    private fun sha256Hex(text: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> "%02x".format(byte.toInt() and 0xFF) }
}

/**
 * Versions before 0.3.0 kept everything in one shared database. The first account to sign in on the phone
 * takes that data over (the file is renamed, not copied), so nothing a student already saved is lost.
 */
object LegacyDatabaseClaim {
    private val SUFFIXES = listOf("", "-wal", "-shm", "-journal")

    fun claim(context: Context, legacyName: String, targetName: String): Boolean {
        val legacy = context.getDatabasePath(legacyName)
        val target = context.getDatabasePath(targetName)
        if (!legacy.exists() || target.exists()) return false

        // Move the main file first; if that fails nothing has changed.
        if (!legacy.renameTo(target)) return false
        for (suffix in SUFFIXES.drop(1)) {
            val from = File(legacy.path + suffix)
            if (from.exists()) from.renameTo(File(target.path + suffix))
        }
        return true
    }
}
