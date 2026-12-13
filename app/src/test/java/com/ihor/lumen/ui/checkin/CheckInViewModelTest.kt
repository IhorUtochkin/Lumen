package com.ihor.lumen.ui.checkin

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ihor.lumen.data.model.CheckIn
import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.data.model.HabitCategory
import com.ihor.lumen.data.model.HabitIcon
import com.ihor.lumen.data.model.Mood
import com.ihor.lumen.testing.FakeHabitRepository
import com.ihor.lumen.testing.FakePhotoStore
import com.ihor.lumen.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.LocalDateTime
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class CheckInViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val now = LocalDateTime.of(2026, 3, 11, 9, 30)
    private val today = now.toLocalDate()
    private val clock = Clock.fixed(now.toInstant(ZoneOffset.UTC), ZoneOffset.UTC)
    private val repository = FakeHabitRepository()
    private val photoStore = FakePhotoStore()

    @Test
    fun loadsHabitAndWhatIsLeftForToday() = runTest {
        val id = repository.addHabit(water())
        logToday(id, amount = 3)
        val viewModel = observedViewModel(id)

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Drink water", state.habit?.name)
        assertEquals(5, state.amountToLog)
        assertTrue(state.canSave)
    }

    @Test
    fun missingHabitIsGone() = runTest {
        val viewModel = observedViewModel(42L)

        assertTrue(viewModel.uiState.value.isGone)
        assertFalse(viewModel.uiState.value.canSave)
    }

    @Test
    fun saveLogsTheRestOfTodayWithMoodNoteAndPhoto() = runTest {
        val id = repository.addHabit(water())
        logToday(id, amount = 3)
        val viewModel = observedViewModel(id)
        val photo = viewModel.newPhotoFile()

        viewModel.onPhotoTaken(photo)
        viewModel.selectMood(Mood.GOOD)
        viewModel.updateNote("  Felt great  ")
        viewModel.save()

        val saved = repository.checkIns.last()
        assertEquals(today, saved.date)
        assertEquals(clock.instant(), saved.loggedAt)
        assertEquals(5, saved.amount)
        assertEquals(Mood.GOOD, saved.mood)
        assertEquals("Felt great", saved.note)
        assertEquals(photo.path, saved.photoPath)
        assertTrue(viewModel.uiState.value.isFinished)
        assertFalse(viewModel.uiState.value.canSave)
    }

    @Test
    fun checkInAfterTheTargetIsMetIsAnExtraOne() = runTest {
        val id = repository.addHabit(water())
        logToday(id, amount = 8)
        val viewModel = observedViewModel(id)

        viewModel.save()

        val saved = repository.checkIns.last()
        assertEquals(0, saved.amount)
        assertNull(saved.mood)
        assertNull(saved.note)
        assertNull(saved.photoPath)
    }

    @Test
    fun tappingTheSelectedMoodClearsIt() = runTest {
        val viewModel = observedViewModel(repository.addHabit(water()))

        viewModel.selectMood(Mood.OKAY)
        assertEquals(Mood.OKAY, viewModel.uiState.value.mood)

        viewModel.selectMood(Mood.OKAY)
        assertNull(viewModel.uiState.value.mood)
    }

    @Test
    fun noteStaysOnOneLineAndWithinTheLimit() = runTest {
        val viewModel = observedViewModel(repository.addHabit(water()))

        viewModel.updateNote("Line one\nline two" + "!".repeat(200))

        assertFalse(viewModel.note.contains('\n'))
        assertEquals(CheckInViewModel.MAX_NOTE_LENGTH, viewModel.note.length)
    }

    @Test
    fun retakeDeletesThePhoto() = runTest {
        val viewModel = observedViewModel(repository.addHabit(water()))
        val photo = viewModel.newPhotoFile()
        viewModel.onPhotoTaken(photo)

        viewModel.removePhoto()

        assertNull(viewModel.uiState.value.photoPath)
        assertEquals(listOf(photo.path), photoStore.deleted)
    }

    @Test
    fun importedPhotoReplacesTheCurrentOne() = runTest {
        val viewModel = observedViewModel(repository.addHabit(water()))
        val photo = viewModel.newPhotoFile()
        viewModel.onPhotoTaken(photo)

        viewModel.importPhoto("content://media/picker/1")

        assertEquals("photos/imported.jpg", viewModel.uiState.value.photoPath)
        assertEquals(listOf(photo.path), photoStore.deleted)
    }

    @Test
    fun failedPhotoIsDeletedAndReportedOnce() = runTest {
        val viewModel = observedViewModel(repository.addHabit(water()))
        val photo = viewModel.newPhotoFile()

        viewModel.onPhotoFailed(photo)

        assertTrue(viewModel.uiState.value.photoFailed)
        assertEquals(listOf(photo.path), photoStore.deleted)

        viewModel.photoFailureShown()
        assertFalse(viewModel.uiState.value.photoFailed)
    }

    @Test
    fun failedImportKeepsThePhotoAndReportsIt() = runTest {
        val viewModel = observedViewModel(repository.addHabit(water()))
        val photo = viewModel.newPhotoFile()
        viewModel.onPhotoTaken(photo)
        photoStore.importResult = null

        viewModel.importPhoto("content://media/picker/2")

        assertEquals(photo.path, viewModel.uiState.value.photoPath)
        assertTrue(viewModel.uiState.value.photoFailed)
        assertTrue(photoStore.deleted.isEmpty())
    }

    @Test
    fun draftIsRestoredFromSavedState() = runTest {
        val id = repository.addHabit(water())
        val handle = SavedStateHandle(mapOf(CheckInViewModel.HABIT_ID_KEY to id))
        val first = observedViewModel(handle)
        val photo = first.newPhotoFile()
        first.onPhotoTaken(photo)
        first.selectMood(Mood.GREAT)
        first.updateNote("Half way")

        val restored = observedViewModel(handle)

        assertEquals(photo.path, restored.uiState.value.photoPath)
        assertEquals(Mood.GREAT, restored.uiState.value.mood)
        assertEquals("Half way", restored.note)
    }

    @Test
    fun unsavedPhotoIsDeletedWhenTheScreenCloses() = runTest {
        val id = repository.addHabit(water())
        val store = ViewModelStore()
        val viewModel = storedViewModel(store, id)
        val photo = viewModel.newPhotoFile()
        viewModel.onPhotoTaken(photo)

        store.clear()

        assertEquals(listOf(photo.path), photoStore.deleted)
    }

    @Test
    fun savedPhotoIsKeptWhenTheScreenCloses() = runTest {
        val id = repository.addHabit(water())
        val store = ViewModelStore()
        val viewModel = storedViewModel(store, id)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        viewModel.onPhotoTaken(viewModel.newPhotoFile())
        viewModel.save()

        store.clear()

        assertTrue(photoStore.deleted.isEmpty())
    }

    private fun TestScope.observedViewModel(habitId: Long): CheckInViewModel =
        observedViewModel(SavedStateHandle(mapOf(CheckInViewModel.HABIT_ID_KEY to habitId)))

    private fun TestScope.observedViewModel(handle: SavedStateHandle): CheckInViewModel {
        val viewModel = createViewModel(handle)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        return viewModel
    }

    private fun TestScope.storedViewModel(store: ViewModelStore, habitId: Long): CheckInViewModel {
        val factory = viewModelFactory {
            initializer {
                createViewModel(SavedStateHandle(mapOf(CheckInViewModel.HABIT_ID_KEY to habitId)))
            }
        }
        return ViewModelProvider.create(store, factory)[CheckInViewModel::class]
    }

    private fun TestScope.createViewModel(handle: SavedStateHandle) = CheckInViewModel(
        savedStateHandle = handle,
        repository = repository,
        photoStore = photoStore,
        clock = clock,
        ioDispatcher = UnconfinedTestDispatcher(testScheduler)
    )

    private suspend fun logToday(habitId: Long, amount: Int) {
        repository.addCheckIn(
            CheckIn(
                habitId = habitId,
                date = today,
                loggedAt = today.atTime(8, 0).toInstant(ZoneOffset.UTC),
                amount = amount
            )
        )
    }

    private fun water() = Habit(
        name = "Drink water",
        icon = HabitIcon.WATER,
        category = HabitCategory.HEALTH,
        dailyTarget = 8,
        unit = "glasses",
        createdOn = today.minusDays(10)
    )
}
