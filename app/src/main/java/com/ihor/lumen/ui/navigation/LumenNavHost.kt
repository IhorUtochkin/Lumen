package com.ihor.lumen.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.ihor.lumen.ui.checkin.CheckInScreen
import com.ihor.lumen.ui.habit.AddHabitScreen
import com.ihor.lumen.ui.habit.HabitDetailScreen
import com.ihor.lumen.ui.insights.InsightsScreen
import com.ihor.lumen.ui.settings.SettingsScreen
import com.ihor.lumen.ui.today.TodayScreen

@Composable
fun LumenNavHost(
    navController: NavHostController,
    showAddHabitButton: Boolean,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = TodayRoute,
        modifier = modifier
    ) {
        composable<TodayRoute> {
            TodayScreen(
                showAddHabitButton = showAddHabitButton,
                onAddHabit = { navController.navigate(AddHabitRoute) },
                onOpenHabit = { id -> navController.navigate(HabitDetailRoute(id)) },
                onPhotoCheckIn = { id -> navController.navigate(CheckInRoute(id)) }
            )
        }
        composable<InsightsRoute> { InsightsScreen() }
        composable<SettingsRoute> { SettingsScreen() }
        composable<AddHabitRoute> { AddHabitScreen(onBack = { navController.navigateUp() }) }
        composable<HabitDetailRoute> { HabitDetailScreen(onBack = { navController.navigateUp() }) }
        composable<CheckInRoute> { CheckInScreen(onBack = { navController.navigateUp() }) }
    }
}
