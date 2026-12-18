package com.ihor.lumen.ui.today

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.window.core.layout.WindowSizeClass
import com.ihor.lumen.R
import com.ihor.lumen.data.model.HabitWithStats
import com.ihor.lumen.ui.AppViewModelProvider
import com.ihor.lumen.ui.components.HabitProgressBar
import com.ihor.lumen.ui.components.ConfettiBurst
import com.ihor.lumen.ui.components.Lumi
import com.ihor.lumen.ui.components.RevealText
import com.ihor.lumen.ui.components.RollingNumber
import com.ihor.lumen.ui.components.fadingEdges
import com.ihor.lumen.ui.components.MascotMood
import com.ihor.lumen.ui.components.ProgressRing
import com.ihor.lumen.ui.components.formatNumber
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// Every screen is split in two: TodayScreen gets the ViewModel and its state, TodayContent just draws.
// That way the UI tests can give TodayContent any state they want without a real database.
@Composable
fun TodayScreen(
    showAddHabitButton: Boolean,
    onAddHabit: () -> Unit,
    onOpenHabit: (Long) -> Unit,
    onPhotoCheckIn: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TodayViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val savedCheckIn by viewModel.savedCheckIn.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val savedMessage = stringResource(R.string.snackbar_check_in_saved)
    val undoLabel = stringResource(R.string.action_undo)

    // After a tick, show "Check-in saved" with Undo. Pressing Undo deletes that check-in again
    LaunchedEffect(savedCheckIn) {
        val checkIn = savedCheckIn ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = savedMessage,
            actionLabel = undoLabel,
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.undoCheckIn(checkIn)
        } else {
            viewModel.savedCheckInShown()
        }
    }

    TodayContent(
        state = state,
        showAddHabitButton = showAddHabitButton,
        onAddHabit = onAddHabit,
        onOpenHabit = onOpenHabit,
        onPhotoCheckIn = onPhotoCheckIn,
        onToggleDone = viewModel::toggleDone,
        modifier = modifier,
        snackbarHostState = snackbarHostState
    )
}

@Composable
fun TodayContent(
    state: TodayUiState,
    showAddHabitButton: Boolean,
    onAddHabit: () -> Unit,
    onOpenHabit: (Long) -> Unit,
    onPhotoCheckIn: (Long) -> Unit,
    onToggleDone: (HabitWithStats) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    // Landscape (or any wide screen): summary on the left, habit list on the right
    val wide = currentWindowAdaptiveInfo().windowSizeClass
        .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    // Confetti only when the LAST habit gets ticked, not every time the screen opens with everything already done,
    // so it compares with the previous counts.
    var confetti by remember { mutableIntStateOf(0) }
    var lastCounts by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    LaunchedEffect(state.doneCount, state.totalCount) {
        val before = lastCounts
        val allDone = state.totalCount > 0 && state.doneCount == state.totalCount
        if (allDone && before != null && before.second == state.totalCount && before.first < state.doneCount) {
            confetti++
        }
        lastCounts = state.doneCount to state.totalCount
    }
    Box(modifier) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.surface,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (showAddHabitButton) {
                    ExtendedFloatingActionButton(
                        onClick = onAddHabit,
                        icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
                        text = { Text(stringResource(R.string.action_new_habit)) }
                    )
                }
            }
        ) { innerPadding ->
            when {
                // Draw nothing for the split second while Room loads, so the empty state doesn't flash up
                state.isLoading -> Unit
                !state.hasHabits -> Column(Modifier.padding(innerPadding)) {
                    TodayHeader(state, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                    TodayEmptyState(Modifier.weight(1f))
                }
                wide -> Row(
                    modifier = Modifier
                        .padding(innerPadding)
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .width(320.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TodayHeader(state)
                        TodayProgressCard(state = state, compact = true)
                        state.steps?.let { StepsCard(steps = it) }
                    }
                    HabitList(
                        state = state,
                        showProgressCard = false,
                        onOpenHabit = onOpenHabit,
                        onPhotoCheckIn = onPhotoCheckIn,
                        onToggleDone = onToggleDone,
                        contentPadding = PaddingValues(vertical = 8.dp),
                        spacing = 12.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
                else -> Column(Modifier.padding(innerPadding)) {
                    TodayHeader(state, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                    HabitList(
                        state = state,
                        showProgressCard = true,
                        onOpenHabit = onOpenHabit,
                        onPhotoCheckIn = onPhotoCheckIn,
                        onToggleDone = onToggleDone,
                        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp),
                        spacing = 16.dp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        // Drawn on top of everything, outside the Scaffold
        ConfettiBurst(trigger = confetti, modifier = Modifier.matchParentSize())
    }
}

@Composable
private fun HabitList(
    state: TodayUiState,
    showProgressCard: Boolean,
    onOpenHabit: (Long) -> Unit,
    onPhotoCheckIn: (Long) -> Unit,
    onToggleDone: (HabitWithStats) -> Unit,
    contentPadding: PaddingValues,
    spacing: Dp,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    LazyColumn(
        modifier = modifier.fadingEdges(listState),
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        if (showProgressCard) {
            item(key = "progress") { TodayProgressCard(state = state, compact = false) }
            state.steps?.let { steps -> item(key = "steps") { StepsCard(steps = steps) } }
        }
        if (state.habits.isNotEmpty()) {
            item(key = "header") { HabitsHeader(state) }
        }
        // key = habit id, so Compose knows which card is which when the list changes
        items(state.habits, key = { it.habit.id }) { item ->
            HabitCard(
                item = item,
                onOpen = { onOpenHabit(item.habit.id) },
                onPhotoCheckIn = { onPhotoCheckIn(item.habit.id) },
                onToggleDone = { onToggleDone(item) }
            )
        }
    }
}

@Composable
private fun TodayHeader(state: TodayUiState, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            state.date?.let { date ->
                Text(
                    text = formatDate(date),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = stringResource(
                    when (state.partOfDay) {
                        PartOfDay.MORNING -> R.string.greeting_morning
                        PartOfDay.AFTERNOON -> R.string.greeting_afternoon
                        PartOfDay.EVENING -> R.string.greeting_evening
                        PartOfDay.NIGHT -> R.string.greeting_night
                    }
                ),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        if (state.streakDays > 0) {
            StreakPill(days = state.streakDays)
        }
    }
}

@Composable
private fun StreakPill(days: Int) {
    val daysText = pluralStringResource(R.plurals.streak_days, days, days)
    val description = stringResource(R.string.cd_streak_pill, daysText)
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            // TalkBack reads the whole pill as one sentence instead of an icon and a number
            .semantics(mergeDescendants = true) { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_local_fire_department),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer
        )
        RollingNumber(
            text = daysText,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
private fun TodayProgressCard(state: TodayUiState, compact: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = if (compact) 12.dp else 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProgressRing(done = state.doneCount, total = state.totalCount)
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Lumi(mood = state.mood, modifier = Modifier.size(80.dp))
                RevealText(
                    text = lumiMessage(state.message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun StepsCard(steps: StepsToday, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val stepsText = formatNumber(steps.steps)
    val detail = steps.target?.let { stringResource(R.string.steps_of_target, formatNumber(it)) }
        ?: stringResource(R.string.steps_live)
    val title = stringResource(R.string.steps_today)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "$title: $stepsText, $detail"
            },
        shape = RoundedCornerShape(28.dp),
        color = colors.tertiaryContainer
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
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
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onTertiaryContainer
                )
                RollingNumber(
                    text = stepsText,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onTertiaryContainer
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onTertiaryContainer
                )
                steps.target?.let { target ->
                    HabitProgressBar(
                        progress = steps.steps.toFloat() / target.coerceAtLeast(1),
                        color = colors.tertiary,
                        trackColor = colors.surfaceContainerLowest,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
            Text(
                text = stringResource(R.string.steps_live_badge),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onTertiary,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.tertiary)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun HabitsHeader(state: TodayUiState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.today_section_habits),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        RollingNumber(
            text = stringResource(R.string.today_done_count, state.doneCount, state.totalCount),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TodayEmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Lumi(mood = MascotMood.HAPPY, modifier = Modifier.size(160.dp))
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.today_empty_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.lumi_no_habits),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

// Turns the ViewModel's message into text. pluralStringResource picks the right wording for 1 vs more habits
@Composable
private fun lumiMessage(message: LumiMessage): String = when (message) {
    LumiMessage.NoHabits -> stringResource(R.string.lumi_no_habits)
    LumiMessage.RestDay -> stringResource(R.string.lumi_rest_day)
    LumiMessage.LetsStart -> stringResource(R.string.lumi_lets_start)
    is LumiMessage.ToGo -> pluralStringResource(R.plurals.lumi_to_go, message.count, message.count)
    is LumiMessage.WindDown -> pluralStringResource(R.plurals.lumi_wind_down, message.count, message.count)
    LumiMessage.AllDone -> stringResource(R.string.lumi_all_done)
}

// Date in the phone's own format (day before month in Ireland, month before day in the US)
@Composable
private fun formatDate(date: LocalDate): String {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM"), locale)
    }
    return remember(date, formatter) { date.format(formatter) }
}
