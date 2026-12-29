package com.remnantbox.app.feature.profile

import androidx.lifecycle.ViewModel
import com.remnantbox.app.core.session.SessionState
import com.remnantbox.app.data.repository.AuthRepository
import kotlinx.coroutines.flow.StateFlow

class ProfileViewModel(private val repository: AuthRepository) : ViewModel() {

    val session: StateFlow<SessionState> = repository.sessionState

    /** Signs out on this phone right away; the app then returns to the landing screen. */
    fun logout() {
        repository.logout()
    }
}
