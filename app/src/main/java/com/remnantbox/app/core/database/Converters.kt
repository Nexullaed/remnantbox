package com.remnantbox.app.core.database

import androidx.room.TypeConverter
import com.remnantbox.app.data.model.SessionStatus

/** Stores a [SessionStatus] as readable text. Unknown values (for example from a newer app version) fall back safely. */
class Converters {
    @TypeConverter
    fun statusToString(status: SessionStatus): String = status.name

    @TypeConverter
    fun stringToStatus(value: String): SessionStatus =
        SessionStatus.entries.firstOrNull { it.name == value } ?: SessionStatus.SCHEDULED
}
