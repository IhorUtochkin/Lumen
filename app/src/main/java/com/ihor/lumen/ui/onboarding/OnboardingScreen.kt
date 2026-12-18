package com.ihor.lumen.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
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
import com.ihor.lumen.ui.components.MascotMood
import com.ihor.lumen.ui.components.rememberStepPermissionRequest

// The first screen a new user sees: meet Lumi, pick starter habits, and optionally allow step counting
@Composable
fun OnboardingScreen(
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    val requestStepPermission = rememberStepPermissionRequest(onResult = viewModel::refreshStepPermission)
    OnboardingContent(
        state = state,
        onTogglePick = viewModel::togglePick,
        onAllowSteps = requestStepPermission,
        // Pass getString in, so the habit names get saved in the phone's language
        onGetStarted = { viewModel.getStarted(resources::getString) },
        onSkip = viewModel::skip,
        modifier = modifier
    )
}

@Composable
fun OnboardingContent(
    state: OnboardingUiState,
    onTogglePick: (StarterHabit) -> Unit,
    onAllowSteps: () -> Unit,
    onGetStarted: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val wide = currentWindowAdaptiveInfo().windowSizeClass
        .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface
    ) { innerPadding ->
        // Landscape: two columns so there's less scrolling
        if (wide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(32.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.8f)
                        .fillMaxHeight()
                        .fadingVerticalScroll(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Welcome(lumiSize = 140)
                }
                Column(
                    modifier = Modifier
                        .weight(1.2f)
                        .fillMaxHeight()
                        .fadingVerticalScroll()
                        .padding(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
                ) {
                    StarterPicks(state = state, onTogglePick = onTogglePick)
                    StepsCard(state = state, onAllowSteps = onAllowSteps)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SkipButton(enabled = !state.isSaving, onSkip = onSkip)
                        GetStartedButton(enabled = !state.isSaving, onGetStarted = onGetStarted)
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fadingVerticalScroll()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Welcome(lumiSize = 180)
                    }
                    StarterPicks(state = state, onTogglePick = onTogglePick)
                    StepsCard(state = state, onAllowSteps = onAllowSteps)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    GetStartedButton(
                        enabled = !state.isSaving,
                        onGetStarted = onGetStarted,
                        modifier = Modifier.fillMaxWidth()
                    )
                    SkipButton(enabled = !state.isSaving, onSkip = onSkip)
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.Welcome(lumiSize: Int) {
    Lumi(mood = MascotMood.CHEERING, modifier = Modifier.size(lumiSize.dp))
    Text(
        text = stringResource(R.string.onboarding_title),
        style = MaterialTheme.typography.headlineMedium,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .padding(top = 16.dp)
            .semantics { heading() }
    )
    Text(
        text = stringResource(R.string.onboarding_body),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun StarterPicks(state: OnboardingUiState, onTogglePick: (StarterHabit) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.onboarding_starter_habits),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() }
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StarterHabit.entries.forEach { habit ->
                val selected = habit in state.picks
                FilterChip(
                    selected = selected,
                    onClick = { onTogglePick(habit) },
                    label = { Text(stringResource(habit.nameRes)) },
                    leadingIcon = if (selected) {
                        {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize)
                            )
                        }
                    } else {
                        null
                    }
                )
            }
        }
    }
}

// Asks for the activity permission here already, so the Walk habit can fill itself in from day one
@Composable
private fun StepsCard(state: OnboardingUiState, onAllowSteps: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainer
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.tertiary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_directions_walk),
                    contentDescription = null,
                    tint = colors.onTertiary
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.onboarding_steps_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = stringResource(
                        if (state.hasStepCounter) R.string.onboarding_steps_body else R.string.onboarding_steps_missing
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
            if (state.hasStepCounter) {
                FilledTonalButton(onClick = onAllowSteps, enabled = !state.stepPermissionGranted) {
                    if (state.stepPermissionGranted) {
                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            modifier = Modifier
                                .size(18.dp)
                                .padding(end = 2.dp)
                        )
                        Text(stringResource(R.string.onboarding_steps_allowed))
                    } else {
                        Text(stringResource(R.string.action_allow))
                    }
                }
            }
        }
    }
}

@Composable
private fun GetStartedButton(enabled: Boolean, onGetStarted: () -> Unit, modifier: Modifier = Modifier) {
    Button(onClick = onGetStarted, enabled = enabled, modifier = modifier) {
        Text(stringResource(R.string.onboarding_get_started))
    }
}

@Composable
private fun SkipButton(enabled: Boolean, onSkip: () -> Unit) {
    TextButton(onClick = onSkip, enabled = enabled) {
        Text(stringResource(R.string.onboarding_skip))
    }
}
