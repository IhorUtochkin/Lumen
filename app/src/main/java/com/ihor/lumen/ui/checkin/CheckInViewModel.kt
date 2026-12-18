package com.ihor.lumen.ui.checkin

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ihor.lumen.data.HabitRepository
import com.ihor.lumen.data.PhotoStore
import com.ihor.lumen.data.model.CheckIn
import com.ihor.lumen.data.model.Mood
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.LocalDate

// Check-in screen (camera, mood and note). The draft (photo path, mood, note) is kept in SavedStateHandle,
// so rotating the phone, or Android killing the app in the background, doesn't lose what you entered.
class CheckInViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val repository: HabitRepository,
    private val photoStore: PhotoStore,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    private val habitId: Long = checkNotNull(savedStateHandle.get<Long>(HABIT_ID_KEY))
    private val today = LocalDate.now(clock)
    private val photoPath = savedStateHandle.getStateFlow<String?>(PHOTO_KEY, null)
    private val moodName = savedStateHandle.getStateFlow<String?>(MOOD_KEY, null)
    private val progress = MutableStateFlow(Progress())
    private var saved = false

    // The note is Compose state instead of a StateFlow: with a StateFlow the text field's cursor kept
    // jumping to the end while typing.
    var note by mutableStateOf(savedStateHandle.get<String>(NOTE_KEY).orEmpty())
        private set

    private val draft = combine(photoPath, moodName) { photo, mood ->
        Draft(photo, mood?.let { name -> Mood.entries.firstOrNull { it.name == name } })
    }

    val uiState: StateFlow<CheckInUiState> = combine(
        repository.observeHabitDetail(habitId, today),
        draft,
        progress
    ) { detail, draft, progress ->
        CheckInUiState(
            isLoading = false,
            isGone = detail == null,
            habit = detail?.habit,
            todayAmount = detail?.stats?.todayAmount ?: 0,
            photoPath = draft.photoPath,
            mood = draft.mood,
            isSaving = progress.isSaving,
            isFinished = progress.isFinished,
            photoFailed = progress.photoFailed
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = CheckInUiState()
    )

    // Tapping the selected mood again un-selects it
    fun selectMood(mood: Mood) {
        savedStateHandle[MOOD_KEY] = if (moodName.value == mood.name) null else mood.name
    }

    fun updateNote(text: String) {
        // One line only, max 120 characters
        note = text.filterNot { it == '\n' }.take(MAX_NOTE_LENGTH)
        savedStateHandle[NOTE_KEY] = note
    }

    fun newPhotoFile(): File = photoStore.newPhotoFile()

    fun onPhotoTaken(file: File) {
        replacePhoto(file.path)
    }

    // Capture went wrong: delete the empty file and show an error message
    fun onPhotoFailed(file: File) {
        deleteLater(file.path)
        progress.update { it.copy(photoFailed = true) }
    }

    // From the gallery (Photo Picker). Copying the file can be slow, so it runs on the IO dispatcher
    fun importPhoto(uri: String) {
        viewModelScope.launch {
            val path = withContext(ioDispatcher) { photoStore.importPhoto(uri) }
            if (path != null) {
                replacePhoto(path)
            } else {
                progress.update { it.copy(photoFailed = true) }
            }
        }
    }

    fun removePhoto() {
        val current = photoPath.value ?: return
        savedStateHandle[PHOTO_KEY] = null
        deleteLater(current)
    }

    fun photoFailureShown() {
        progress.update { it.copy(photoFailed = false) }
    }

    // Logs what's left of today's target together with the photo, mood and note.
    // 0 is allowed, that just shows up as an extra check-in.
    fun save() {
        val state = uiState.value
        val habit = state.habit ?: return
        if (!state.canSave) return
        progress.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            repository.addCheckIn(
                CheckIn(
                    habitId = habit.id,
                    date = today,
                    loggedAt = Instant.now(clock),
                    amount = state.amountToLog,
                    mood = state.mood,
                    note = note.trim().ifEmpty { null },
                    photoPath = state.photoPath
                )
            )
            saved = true
            progress.update { it.copy(isSaving = false, isFinished = true) }
        }
    }

    // Screen closed without saving? Then the photo is useless, so delete it instead of leaving it in storage forever
    override fun onCleared() {
        if (!saved) photoPath.value?.let { photoStore.delete(listOf(it)) }
    }

    // Retake: the old photo file gets deleted, only the newest one is kept
    private fun replacePhoto(path: String) {
        val previous = photoPath.value
        savedStateHandle[PHOTO_KEY] = path
        if (previous != null && previous != path) deleteLater(previous)
    }

    private fun deleteLater(path: String) {
        viewModelScope.launch(ioDispatcher) { photoStore.delete(listOf(path)) }
    }

    private data class Draft(val photoPath: String?, val mood: Mood?)

    private data class Progress(
        val isSaving: Boolean = false,
        val isFinished: Boolean = false,
        val photoFailed: Boolean = false
    )

    companion object {
        const val HABIT_ID_KEY = "habitId"
        const val MAX_NOTE_LENGTH = 120
        private const val PHOTO_KEY = "photoPath"
        private const val MOOD_KEY = "mood"
        private const val NOTE_KEY = "note"
        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
