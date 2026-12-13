package com.ihor.lumen.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.data.model.HabitWithCheckIns
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {

    @Insert
    suspend fun insert(habit: Habit): Long

    @Insert
    suspend fun insertAll(habits: List<Habit>): List<Long>

    @Update
    suspend fun update(habit: Habit)

    @Delete
    suspend fun delete(habit: Habit)

    @Query("DELETE FROM habits")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM habits")
    suspend fun count(): Int

    @Query("SELECT * FROM habits ORDER BY id")
    fun observeAll(): Flow<List<Habit>>

    @Query("SELECT * FROM habits WHERE tracking = 'STEP_COUNTER'")
    suspend fun stepHabits(): List<Habit>

    @Query("SELECT * FROM habits WHERE id = :id")
    fun observe(id: Long): Flow<Habit?>

    @Transaction
    @Query("SELECT * FROM habits WHERE id = :id")
    fun observeWithCheckIns(id: Long): Flow<HabitWithCheckIns?>
}
