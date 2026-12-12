package com.ihor.lumen.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.ihor.lumen.R
import kotlinx.serialization.Serializable

@Serializable
data object TodayRoute

@Serializable
data object InsightsRoute

@Serializable
data object SettingsRoute

@Serializable
data object AddHabitRoute

@Serializable
data class EditHabitRoute(val habitId: Long)

@Serializable
data class HabitDetailRoute(val habitId: Long)

@Serializable
data class CheckInRoute(val habitId: Long)

enum class TopLevelDestination(
    val route: Any,
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int
) {
    TODAY(TodayRoute, R.string.nav_today, R.drawable.ic_today),
    INSIGHTS(InsightsRoute, R.string.nav_insights, R.drawable.ic_insights),
    SETTINGS(SettingsRoute, R.string.nav_settings, R.drawable.ic_settings)
}
