package com.remnantbox.app.core.di

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.remnantbox.app.RemnantBoxApplication
import com.remnantbox.app.core.update.UpdateViewModel
import com.remnantbox.app.feature.authentication.AuthViewModel
import com.remnantbox.app.feature.home.HomeViewModel
import com.remnantbox.app.feature.mybox.MyBoxViewModel
import com.remnantbox.app.feature.planner.PlannerViewModel
import com.remnantbox.app.feature.profile.ProfileViewModel

/** Creates ViewModels with the repositories they need. Add each new ViewModel here. */
class AppViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val viewModel: ViewModel = when {
            modelClass.isAssignableFrom(HomeViewModel::class.java) ->
                HomeViewModel(container.studySessionRepository)
            modelClass.isAssignableFrom(MyBoxViewModel::class.java) ->
                MyBoxViewModel(container.courseRepository)
            modelClass.isAssignableFrom(PlannerViewModel::class.java) ->
                PlannerViewModel(container.studySessionRepository, container.courseRepository)
            modelClass.isAssignableFrom(UpdateViewModel::class.java) ->
                UpdateViewModel(container.updateChecker)
            modelClass.isAssignableFrom(AuthViewModel::class.java) ->
                AuthViewModel(container.authRepository)
            modelClass.isAssignableFrom(ProfileViewModel::class.java) ->
                ProfileViewModel(container.authRepository)
            else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
        }
        return viewModel as T
    }
}

@Composable
fun rememberAppViewModelFactory(): AppViewModelFactory {
    val application = LocalContext.current.applicationContext as RemnantBoxApplication
    return remember(application) { AppViewModelFactory(application.container) }
}

@Composable
fun rememberAppContainer(): AppContainer {
    val application = LocalContext.current.applicationContext as RemnantBoxApplication
    return application.container
}
