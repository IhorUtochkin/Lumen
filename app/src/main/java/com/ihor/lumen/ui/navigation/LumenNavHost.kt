package com.ihor.lumen.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.ihor.lumen.ui.insights.InsightsScreen
import com.ihor.lumen.ui.settings.SettingsScreen
import com.ihor.lumen.ui.today.TodayScreen

@Composable
fun LumenNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = TodayRoute,
        modifier = modifier
    ) {
        composable<TodayRoute> { TodayScreen() }
        composable<InsightsRoute> { InsightsScreen() }
        composable<SettingsRoute> { SettingsScreen() }
    }
}
