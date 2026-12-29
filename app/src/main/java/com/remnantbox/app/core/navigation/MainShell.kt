package com.remnantbox.app.core.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.remnantbox.app.core.di.rememberAppContainer
import com.remnantbox.app.core.session.AccountGate
import com.remnantbox.app.core.session.GuestGateDialog
import com.remnantbox.app.core.session.LocalAccountGate
import com.remnantbox.app.core.session.SessionState
import com.remnantbox.app.core.ui.theme.MidnightNavy
import com.remnantbox.app.feature.ai.RemnantAiScreen
import com.remnantbox.app.feature.home.HomeScreen
import com.remnantbox.app.feature.mybox.MyBoxScreen
import com.remnantbox.app.feature.planner.PlannerScreen
import com.remnantbox.app.feature.profile.ProfileScreen

/**
 * The main app: the five sections plus the floating bottom bar. Guests can browse every section; anything
 * that changes data goes through [AccountGate], which shows the "create an account" prompt instead.
 * [onOpenAuth] opens the sign-up (true) or log-in (false) screen.
 */
@Composable
fun MainShell(
    onOpenAuth: (register: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val sessionState by rememberAppContainer().sessionManager.state.collectAsStateWithLifecycle()
    val user = (sessionState as? SessionState.SignedIn)?.user

    var gateVisible by remember { mutableStateOf(false) }
    val gate = remember(user) { AccountGate(user = user, onBlocked = { gateVisible = true }) }

    CompositionLocalProvider(LocalAccountGate provides gate) {
        Box(modifier = modifier.fillMaxSize().background(MidnightNavy)) {
            NavHost(
                navController = navController,
                startDestination = MainDestination.Home.route,
                modifier = Modifier.fillMaxSize(),
                enterTransition = { fadeIn(animationSpec = tween(220)) },
                exitTransition = { fadeOut(animationSpec = tween(160)) },
                popEnterTransition = { fadeIn(animationSpec = tween(220)) },
                popExitTransition = { fadeOut(animationSpec = tween(160)) },
            ) {
                composable(MainDestination.Home.route) {
                    HomeScreen(onNavigate = { navController.navigateToSection(it) })
                }
                composable(MainDestination.MyBox.route) { MyBoxScreen() }
                composable(MainDestination.Planner.route) {
                    PlannerScreen(onOpenMyBox = { navController.navigateToSection(MainDestination.MyBox) })
                }
                composable(MainDestination.RemnantAi.route) { RemnantAiScreen() }
                composable(MainDestination.Profile.route) { ProfileScreen(onOpenAuth = onOpenAuth) }
            }

            RbBottomBar(
                destinations = MainDestination.entries,
                currentRoute = currentRoute,
                onDestinationSelected = { navController.navigateToSection(it) },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        if (gateVisible) {
            GuestGateDialog(
                onSignUp = {
                    gateVisible = false
                    onOpenAuth(true)
                },
                onLogIn = {
                    gateVisible = false
                    onOpenAuth(false)
                },
                onDismiss = { gateVisible = false },
            )
        }
    }
}

/** Switch sections without stacking duplicates, and restore each section's state when returning. */
private fun NavController.navigateToSection(destination: MainDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
