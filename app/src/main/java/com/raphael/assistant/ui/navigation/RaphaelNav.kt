package com.raphael.assistant.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.raphael.assistant.ui.RaphaelViewModel
import com.raphael.assistant.ui.screens.DashboardScreen
import com.raphael.assistant.ui.screens.SettingsScreen
import com.raphael.assistant.ui.theme.*

@Composable
fun RaphaelNav(vm: RaphaelViewModel) {
    val nav = rememberNavController()
    val items = listOf("dashboard" to "Dashboard", "settings" to "Settings")
    Scaffold(
        containerColor = RaphaelBlack,
        bottomBar = {
            NavigationBar(containerColor = RaphaelBlackSoft, contentColor = RaphaelGold) {
                val entry by nav.currentBackStackEntryAsState()
                val dest = entry?.destination
                items.forEach { (route, label) ->
                    val selected = dest?.hierarchy?.any { it.route == route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = { nav.navigate(route) { launchSingleTop = true; restoreState = true; popUpTo("dashboard") { saveState = true } } },
                        icon = { Icon(if (route == "dashboard") Icons.Default.Dashboard else Icons.Default.Settings, contentDescription = label) },
                        label = { Text(label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = RaphaelGold,
                            selectedTextColor = RaphaelGold,
                            unselectedIconColor = RaphaelTextMuted,
                            unselectedTextColor = RaphaelTextMuted,
                            indicatorColor = RaphaelGold.copy(alpha = 0.12f)
                        )
                    )
                }
            }
        }
    ) { padding ->
        NavHost(navController = nav, startDestination = "dashboard", modifier = Modifier.padding(padding)) {
            composable("dashboard") { DashboardScreen(vm) }
            composable("settings") { SettingsScreen(vm, onBack = { nav.popBackStack() }) }
        }
    }
}
