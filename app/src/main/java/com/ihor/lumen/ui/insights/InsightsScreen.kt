package com.ihor.lumen.ui.insights

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.window.core.layout.WindowSizeClass
import com.ihor.lumen.R
import com.ihor.lumen.ui.AppViewModelProvider
import com.ihor.lumen.ui.components.fadingVerticalScroll
import com.ihor.lumen.ui.components.Lumi
import com.ihor.lumen.ui.components.MascotMessage
import com.ihor.lumen.ui.components.MascotMood

// Insights tab: completion %, best streak, number of check-ins, a chart and a list by habit
@Composable
fun InsightsScreen(
    onOpenHabit: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: InsightsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    InsightsContent(
        state = state,
        onSelectPeriod = viewModel::selectPeriod,
        onOpenHabit = onOpenHabit,
        modifier = modifier
    )
}

@Composable
fun InsightsContent(
    state: InsightsUiState,
    onSelectPeriod: (InsightsPeriod) -> Unit,
    onOpenHabit: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val wide = currentWindowAdaptiveInfo().windowSizeClass
        .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface
    ) { innerPadding ->
        when {
            state.isLoading -> Unit
            !state.hasHabits -> Column(Modifier.padding(innerPadding)) {
                InsightsTitle(Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                InsightsEmptyState(Modifier.weight(1f))
            }
            // Landscape: stats and chart on the left, Lumi and the habit list on the right
            wide -> Column(Modifier.padding(innerPadding)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InsightsTitle(Modifier.weight(1f))
                    PeriodChips(selected = state.period, onSelect = onSelectPeriod)
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        InsightsStats(state)
                        InsightsChartCard(
                            chart = state.chart,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Column(
                        modifier = Modifier
                            .width(340.dp)
                            .fillMaxHeight()
                            .fadingVerticalScroll(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MascotMessage(mood = state.mood, message = insightsMessage(state.message))
                        ByHabitCard(habits = state.habits, onOpenHabit = onOpenHabit, compact = true)
                    }
                }
            }
            else -> Column(Modifier.padding(innerPadding)) {
                InsightsTitle(Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                PeriodChips(
                    selected = state.period,
                    onSelect = onSelectPeriod,
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fadingVerticalScroll()
                        .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    InsightsStats(state)
                    InsightsChartCard(chart = state.chart, compact = false)
                    MascotMessage(mood = state.mood, message = insightsMessage(state.message))
                    ByHabitCard(habits = state.habits, onOpenHabit = onOpenHabit, compact = false)
                }
            }
        }
    }
}

@Composable
private fun InsightsTitle(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.nav_insights),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.semantics { heading() }
    )
}

@Composable
private fun InsightsEmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .fadingVerticalScroll()
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Lumi(mood = MascotMood.HAPPY, modifier = Modifier.size(160.dp))
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.insights_empty_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.insights_lumi_no_habits),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
