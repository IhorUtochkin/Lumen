package com.ihor.lumen.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldLayout
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldValue
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.adaptive.navigationsuite.rememberNavigationSuiteScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.window.core.layout.WindowSizeClass
import com.ihor.lumen.R
import com.ihor.lumen.ui.navigation.AddHabitRoute
import com.ihor.lumen.ui.navigation.LumenNavHost
import com.ihor.lumen.ui.navigation.TopLevelDestination

@Composable
fun LumenApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showNavigation = currentDestination == null ||
        TopLevelDestination.entries.any { currentDestination.hasRoute(it.route::class) }

    val useRail = currentWindowAdaptiveInfo().windowSizeClass
        .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val navigationState = rememberNavigationSuiteScaffoldState()
    LaunchedEffect(showNavigation) {
        if (showNavigation) navigationState.show() else navigationState.hide()
    }

    Surface(color = MaterialTheme.colorScheme.surface) {
        NavigationSuiteScaffoldLayout(
            navigationSuite = {
                if (useRail) {
                    LumenNavigationRail(
                        currentDestination = currentDestination,
                        onSelect = navController::navigateToTopLevel,
                        onAddHabit = { navController.navigate(AddHabitRoute) }
                    )
                } else {
                    LumenNavigationBar(
                        currentDestination = currentDestination,
                        onSelect = navController::navigateToTopLevel
                    )
                }
            },
            navigationSuiteType = if (useRail) {
                NavigationSuiteType.NavigationRail
            } else {
                NavigationSuiteType.NavigationBar
            },
            state = navigationState
        ) {
            val navigationHidden = navigationState.currentValue == NavigationSuiteScaffoldValue.Hidden &&
                !navigationState.isAnimating
            val coveredInsets = when {
                navigationHidden -> WindowInsets(0, 0, 0, 0)
                useRail -> NavigationRailDefaults.windowInsets.only(WindowInsetsSides.Start)
                else -> NavigationBarDefaults.windowInsets.only(WindowInsetsSides.Bottom)
            }
            LumenNavHost(
                navController = navController,
                showAddHabitButton = !useRail,
                modifier = Modifier.consumeWindowInsets(coveredInsets)
            )
        }
    }
}

@Composable
private fun LumenNavigationBar(
    currentDestination: NavDestination?,
    onSelect: (TopLevelDestination) -> Unit
) {
    NavigationBar {
        TopLevelDestination.entries.forEach { destination ->
            NavigationBarItem(
                selected = currentDestination.isOn(destination),
                onClick = { onSelect(destination) },
                icon = { Icon(painterResource(destination.icon), contentDescription = null) },
                label = { Text(stringResource(destination.label)) }
            )
        }
    }
}

@Composable
private fun LumenNavigationRail(
    currentDestination: NavDestination?,
    onSelect: (TopLevelDestination) -> Unit,
    onAddHabit: () -> Unit
) {
    NavigationRail(
        header = {
            FloatingActionButton(onClick = onAddHabit) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = stringResource(R.string.action_new_habit)
                )
            }
            Spacer(Modifier.height(32.dp))
        }
    ) {
        TopLevelDestination.entries.forEach { destination ->
            NavigationRailItem(
                selected = currentDestination.isOn(destination),
                onClick = { onSelect(destination) },
                icon = { Icon(painterResource(destination.icon), contentDescription = null) },
                label = { Text(stringResource(destination.label)) }
            )
        }
    }
}

private fun NavDestination?.isOn(destination: TopLevelDestination): Boolean =
    this?.hierarchy?.any { it.hasRoute(destination.route::class) } == true

private fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
