package com.ihor.lumen.data.local

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.ihor.lumen.data.model.CheckIn
import com.ihor.lumen.data.model.Habit

@Database(
    entities = [Habit::class, CheckIn::class],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)]
)
@TypeConverters(Converters::class)
abstract class LumenDatabase : RoomDatabase() {

    abstract fun habitDao(): HabitDao

    abstract fun checkInDao(): CheckInDao

    companion object {
        @Volatile
        private var instance: LumenDatabase? = null

        fun getDatabase(context: Context): LumenDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LumenDatabase::class.java,
                    "lumen.db"
                ).build().also { instance = it }
            }
    }
}
