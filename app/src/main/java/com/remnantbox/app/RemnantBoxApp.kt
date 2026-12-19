package com.remnantbox.app

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.remnantbox.app.core.navigation.MainShell
import com.remnantbox.app.core.navigation.Routes
import com.remnantbox.app.feature.authentication.AuthScreen
import com.remnantbox.app.feature.onboarding.LandingScreen

/** Root of the app: landing -> log in / create account -> the main five-section app. */
@Composable
fun RemnantBoxApp() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.LANDING,
        modifier = Modifier.fillMaxSize(),
        enterTransition = { fadeIn(animationSpec = tween(300)) },
        exitTransition = { fadeOut(animationSpec = tween(300)) },
        popEnterTransition = { fadeIn(animationSpec = tween(300)) },
        popExitTransition = { fadeOut(animationSpec = tween(300)) },
    ) {
        composable(Routes.LANDING) {
            LandingScreen(
                onGetStarted = { navController.navigate(Routes.auth(register = true)) },
                onLogIn = { navController.navigate(Routes.auth(register = false)) },
                onSkip = { navController.enterMainApp() },
            )
        }
        composable(
            route = Routes.AUTH,
            arguments = listOf(navArgument(Routes.ARG_REGISTER) { type = NavType.BoolType }),
        ) { entry ->
            val startInRegister = entry.arguments?.getBoolean(Routes.ARG_REGISTER) ?: false
            AuthScreen(
                startInRegister = startInRegister,
                onBack = { navController.popBackStack() },
                onAuthenticated = { navController.enterMainApp() },
            )
        }
        composable(Routes.MAIN) {
            MainShell(
                onSignOut = {
                    navController.navigate(Routes.LANDING) {
                        popUpTo(Routes.MAIN) { inclusive = true }
                    }
                },
            )
        }
    }
}

/** Go to the main app and clear landing/auth from the back stack so Back exits instead of returning. */
private fun NavController.enterMainApp() {
    navigate(Routes.MAIN) {
        popUpTo(Routes.LANDING) { inclusive = true }
    }
}
