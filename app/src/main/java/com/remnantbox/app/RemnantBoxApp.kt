package com.remnantbox.app

import androidx.compose.ui.platform.LocalContext
import com.remnantbox.app.core.ui.components.RbProgressWidget
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.remnantbox.app.core.di.rememberAppContainer
import com.remnantbox.app.core.navigation.MainShell
import com.remnantbox.app.core.navigation.Routes
import com.remnantbox.app.core.session.SessionState
import com.remnantbox.app.core.ui.theme.MidnightNavy
import com.remnantbox.app.feature.authentication.AuthScreen
import com.remnantbox.app.feature.onboarding.LandingScreen

/**
 * Root of the app.
 * - A student with a valid restored session goes straight to the main app.
 * - Everyone else starts at the landing screen and must sign in or register.
 */
@Composable
fun RemnantBoxApp() {
    val container = rememberAppContainer()
    val sessionState by container.sessionManager.state.collectAsStateWithLifecycle()

    // The encrypted session loads in the background for a moment; the first screen is chosen once, when it is known.
    var startRoute by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(sessionState) {
        if (startRoute == null) {
            when (sessionState) {
                is SessionState.Loading -> Unit
                is SessionState.SignedIn -> startRoute = Routes.MAIN
                is SessionState.SignedOut -> startRoute = Routes.LANDING
            }
        }
    }

    val route = startRoute
    if (route == null) {
        Box(modifier = Modifier.fillMaxSize().background(MidnightNavy))
    } else {
        AppNavigation(startRoute = route, sessionState = sessionState)
    }
}

@Composable
private fun AppNavigation(
    startRoute: String,
    sessionState: SessionState,
) {
    val navController = rememberNavController()
    val container = rememberAppContainer()
	val context = LocalContext.current

LaunchedEffect(sessionState) {
    if (sessionState is SessionState.SignedOut) {
        RbProgressWidget.clear(context)
    }
}

    // Leaving a signed-in session (Log out, or the server ended it) always returns to the landing screen.
    var previousState by remember { mutableStateOf(sessionState) }
    LaunchedEffect(sessionState) {
        if (previousState is SessionState.SignedIn && sessionState is SessionState.SignedOut) {
            navController.navigate(Routes.LANDING) {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        }
        previousState = sessionState
    }

    // While signed in, quietly renew an expired 15-minute access token whenever the network allows.
    val signedIn = sessionState is SessionState.SignedIn
    LaunchedEffect(signedIn) {
        if (signedIn) container.authRepository.refreshSessionIfNeeded()
    }

    NavHost(
        navController = navController,
        startDestination = startRoute,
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
    when (sessionState) {
        is SessionState.SignedIn -> {
            MainShell(
                onOpenAuth = { register ->
                    navController.navigate(Routes.auth(register))
                },
            )
        }

        is SessionState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MidnightNavy),
            )
        }

        is SessionState.SignedOut -> {
            LaunchedEffect(Unit) {
                navController.navigate(Routes.LANDING) {
                    popUpTo(navController.graph.id) {
                        inclusive = true
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MidnightNavy),
            )
        }
    }
}
    }
}

/**
 * Show the main app with a clean back stack. Clearing everything also drops any screens (and their
 * ViewModels) that were built for the previous account, so one account's data never lingers on screen.
 */
private fun NavController.enterMainApp() {
    navigate(Routes.MAIN) {
        popUpTo(graph.id) { inclusive = true }
    }
}
