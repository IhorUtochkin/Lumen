package com.ihor.lumen.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.ihor.lumen.data.model.CheckIn
import com.ihor.lumen.data.model.DailyTotal
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface CheckInDao {

    @Insert
    suspend fun insert(checkIn: CheckIn): Long

    @Delete
    suspend fun delete(checkIn: CheckIn)

    @Query("DELETE FROM check_ins WHERE habit_id = :habitId AND date = :date")
    suspend fun deleteForDate(habitId: Long, date: LocalDate)

    @Query("SELECT photo_path FROM check_ins WHERE habit_id = :habitId AND photo_path IS NOT NULL")
    suspend fun photoPaths(habitId: Long): List<String>

    @Query(
        "SELECT photo_path FROM check_ins " +
            "WHERE habit_id = :habitId AND date = :date AND photo_path IS NOT NULL"
    )
    suspend fun photoPathsOn(habitId: Long, date: LocalDate): List<String>

    @Query(
        "SELECT habit_id, date, SUM(amount) AS total, COUNT(*) AS check_ins FROM check_ins " +
            "GROUP BY habit_id, date ORDER BY date"
    )
    fun observeDailyTotals(): Flow<List<DailyTotal>>
}
