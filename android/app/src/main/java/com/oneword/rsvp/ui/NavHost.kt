package com.oneword.rsvp.ui

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.oneword.rsvp.AppContainer
import com.oneword.rsvp.R
import com.oneword.rsvp.ui.library.LibraryScreen
import com.oneword.rsvp.ui.reader.ReaderScreen
import com.oneword.rsvp.ui.settings.SettingsScreen
import com.oneword.rsvp.ui.stats.StatsScreen

private enum class Tab(val route: String, val label: Int, val icon: ImageVector) {
    Library("library", R.string.tab_library, Icons.AutoMirrored.Filled.LibraryBooks),
    Stats("stats", R.string.tab_stats, Icons.Filled.BarChart),
    Settings("settings", R.string.tab_settings, Icons.Filled.Settings),
}

@Composable
fun OneWordNavHost(container: AppContainer) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val showTabs = Tab.entries.any { it.route == route }

    // Link ou texto recebido de outro app: leva para a Biblioteca, onde a importação é tratada.
    LaunchedEffect(Unit) {
        for (signal in container.showLibrary) {
            if (nav.currentDestination?.route != Tab.Library.route) {
                nav.navigate(Tab.Library.route) {
                    popUpTo(nav.graph.findStartDestination().id)
                    launchSingleTop = true
                }
            }
        }
    }

    Scaffold(
        bottomBar = {
            if (showTabs) {
                Column {
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 0.dp) {
                    Tab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(stringResource(tab.label)) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = Color.Transparent,
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = Tab.Library.route, modifier = Modifier.padding(padding).consumeWindowInsets(padding)) {
            composable(Tab.Library.route) {
                LibraryScreen(container, onOpen = { id -> nav.navigate("reader/$id") })
            }
            composable(Tab.Stats.route) { StatsScreen(container) }
            composable(Tab.Settings.route) { SettingsScreen(container) }
            composable("reader/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                ReaderScreen(container, documentId = entry.arguments?.getLong("id") ?: 0L, onBack = { nav.popBackStack() })
            }
        }
    }
}
