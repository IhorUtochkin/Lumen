package com.ihor.lumen.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.ihor.lumen.ui.checkin.CheckInScreen
import com.ihor.lumen.ui.habit.HabitDetailScreen
import com.ihor.lumen.ui.habit.HabitFormScreen
import com.ihor.lumen.ui.insights.InsightsScreen
import com.ihor.lumen.ui.settings.SettingsScreen
import com.ihor.lumen.ui.today.TodayScreen

// The nav graph: every screen in the app and where it can go. Today is the start destination.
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
                // dropUnlessResumed ignores taps while a screen change is already happening, so a double tap can't open a screen twice
                onAddHabit = dropUnlessResumed { navController.navigate(AddHabitRoute) },
                onOpenHabit = { id -> navController.navigate(HabitDetailRoute(id)) },
                onPhotoCheckIn = { id -> navController.navigate(CheckInRoute(id)) }
            )
        }
        composable<InsightsRoute> {
            InsightsScreen(onOpenHabit = { id -> navController.navigate(HabitDetailRoute(id)) })
        }
        composable<SettingsRoute> { SettingsScreen() }
        // Add and Edit share one form screen, the ViewModel checks whether there's a habitId
        composable<AddHabitRoute> {
            HabitFormScreen(onClose = dropUnlessResumed { navController.navigateUp() })
        }
        composable<EditHabitRoute> {
            HabitFormScreen(onClose = dropUnlessResumed { navController.navigateUp() })
        }
        composable<HabitDetailRoute> { entry ->
            val habitId = entry.toRoute<HabitDetailRoute>().habitId
            HabitDetailScreen(
                onBack = dropUnlessResumed { navController.navigateUp() },
                onEdit = dropUnlessResumed { navController.navigate(EditHabitRoute(habitId)) },
                onCheckIn = dropUnlessResumed { navController.navigate(CheckInRoute(habitId)) }
            )
        }
        composable<CheckInRoute> {
            CheckInScreen(onClose = dropUnlessResumed { navController.navigateUp() })
        }
    }
}
