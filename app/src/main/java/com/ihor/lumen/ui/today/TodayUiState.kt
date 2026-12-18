package com.ihor.lumen.ui.today

import com.ihor.lumen.data.model.HabitWithStats
import com.ihor.lumen.ui.components.MascotMood
import java.time.LocalDate
import java.time.LocalTime

// Everything the Today screen needs to draw itself. The UI only reads this, it never changes it.
data class TodayUiState(
    val isLoading: Boolean = true,
    val date: LocalDate? = null,
    val partOfDay: PartOfDay = PartOfDay.MORNING,
    val hasHabits: Boolean = false,
    val habits: List<HabitWithStats> = emptyList(),
    val doneCount: Int = 0,
    val streakDays: Int = 0,
    val mood: MascotMood = MascotMood.HAPPY,
    val message: LumiMessage = LumiMessage.NoHabits,
    val steps: StepsToday? = null,
    val lowLight: Boolean = false
) {
    val totalCount: Int get() = habits.size
}

data class StepsToday(val steps: Int, val target: Int?)

enum class PartOfDay {
    MORNING,
    AFTERNOON,
    EVENING,
    NIGHT;

    companion object {
        // For the "Good morning / afternoon / evening" greeting
        fun of(time: LocalTime): PartOfDay = when (time.hour) {
            in 5..11 -> MORNING
            in 12..16 -> AFTERNOON
            in 17..21 -> EVENING
            else -> NIGHT
        }
    }
}

// The ViewModel only picks which message, the screen turns it into text from strings.xml (so it can be translated)
sealed interface LumiMessage {
    data object NoHabits : LumiMessage
    data object RestDay : LumiMessage
    data object LetsStart : LumiMessage
    data class ToGo(val count: Int) : LumiMessage
    data class WindDown(val count: Int) : LumiMessage
    data object AllDone : LumiMessage
}
