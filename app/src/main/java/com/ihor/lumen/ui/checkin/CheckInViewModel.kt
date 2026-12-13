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

    fun selectMood(mood: Mood) {
        savedStateHandle[MOOD_KEY] = if (moodName.value == mood.name) null else mood.name
    }

    fun updateNote(text: String) {
        note = text.filterNot { it == '\n' }.take(MAX_NOTE_LENGTH)
        savedStateHandle[NOTE_KEY] = note
    }

    fun newPhotoFile(): File = photoStore.newPhotoFile()

    fun onPhotoTaken(file: File) {
        replacePhoto(file.path)
    }

    fun onPhotoFailed(file: File) {
        deleteLater(file.path)
        progress.update { it.copy(photoFailed = true) }
    }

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

    override fun onCleared() {
        if (!saved) photoPath.value?.let { photoStore.delete(listOf(it)) }
    }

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
