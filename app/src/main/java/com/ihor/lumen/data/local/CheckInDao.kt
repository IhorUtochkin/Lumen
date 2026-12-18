package com.ihor.lumen.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.ihor.lumen.data.model.CheckIn
import com.ihor.lumen.data.model.DailyTotal
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

// Room generates the actual code for these at build time (KSP).
// suspend = runs off the main thread, Flow = keeps sending new results whenever the table changes.
@Dao
interface CheckInDao {

    @Insert
    suspend fun insert(checkIn: CheckIn): Long

    @Delete
    suspend fun delete(checkIn: CheckIn)

    @Update
    suspend fun update(checkIn: CheckIn)

    // The one check-in the step counter keeps updating for that day
    @Query("SELECT * FROM check_ins WHERE habit_id = :habitId AND date = :date AND from_sensor = 1 LIMIT 1")
    suspend fun sensorCheckIn(habitId: Long, date: LocalDate): CheckIn?

    // Used when you un-tick a habit: removes today's check-ins for it
    @Query("DELETE FROM check_ins WHERE habit_id = :habitId AND date = :date")
    suspend fun deleteForDate(habitId: Long, date: LocalDate)

    // Need the file paths before the rows are deleted, so the photos can be removed from storage as well
    @Query("SELECT photo_path FROM check_ins WHERE habit_id = :habitId AND photo_path IS NOT NULL")
    suspend fun photoPaths(habitId: Long): List<String>

    @Query(
        "SELECT photo_path FROM check_ins " +
            "WHERE habit_id = :habitId AND date = :date AND photo_path IS NOT NULL"
    )
    suspend fun photoPathsOn(habitId: Long, date: LocalDate): List<String>

    // Let SQL do the maths: one row per habit per day with the total amount and the number of check-ins.
    // Much cheaper than loading every single check-in and adding them up in Kotlin.
    @Query(
        "SELECT habit_id, date, SUM(amount) AS total, COUNT(*) AS check_ins FROM check_ins " +
            "GROUP BY habit_id, date ORDER BY date"
    )
    fun observeDailyTotals(): Flow<List<DailyTotal>>
}
