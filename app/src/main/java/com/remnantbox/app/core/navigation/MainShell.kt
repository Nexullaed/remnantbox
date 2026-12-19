package com.remnantbox.app.core.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.remnantbox.app.core.ui.theme.MidnightNavy
import com.remnantbox.app.feature.ai.RemnantAiScreen
import com.remnantbox.app.feature.home.HomeScreen
import com.remnantbox.app.feature.mybox.MyBoxScreen
import com.remnantbox.app.feature.planner.PlannerScreen
import com.remnantbox.app.feature.profile.ProfileScreen

/**
 * The signed-in app: the five sections plus the floating bottom bar. The bar floats over the
 * content (instead of reserving its own row) so screens can scroll underneath it.
 */
@Composable
fun MainShell(
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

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
            composable(MainDestination.Profile.route) { ProfileScreen(onSignOut = onSignOut) }
        }

        RbBottomBar(
            destinations = MainDestination.entries,
            currentRoute = currentRoute,
            onDestinationSelected = { navController.navigateToSection(it) },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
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
