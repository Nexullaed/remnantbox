package com.remnantbox.app.core.update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Checks once when it is created. [update] is null when there is nothing to show. */
class UpdateViewModel(private val checker: GitHubUpdateChecker?) : ViewModel() {

    private val _update = MutableStateFlow<AppUpdate?>(null)
    val update: StateFlow<AppUpdate?> = _update.asStateFlow()

    init {
        if (checker != null) {
            viewModelScope.launch { _update.value = checker.check() }
        }
    }

    /** "Later": hide the banner until the next app start. */
    fun dismiss() {
        _update.value = null
    }
}
