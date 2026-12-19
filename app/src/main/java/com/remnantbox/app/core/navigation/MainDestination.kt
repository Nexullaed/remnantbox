package com.remnantbox.app.core.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.ui.graphics.vector.ImageVector

/** The five main sections, in bottom-bar order. */
enum class MainDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    Home("home", "Home", Icons.Rounded.Home),
    MyBox("my_box", "My Box", Icons.Rounded.Folder),
    Planner("planner", "Planner", Icons.Rounded.CalendarMonth),
    RemnantAi("remnant_ai", "Remnant AI", Icons.Rounded.AutoAwesome),
    Profile("profile", "Profile", Icons.Rounded.Person),
}
