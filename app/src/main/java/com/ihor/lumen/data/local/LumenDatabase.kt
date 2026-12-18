package com.ihor.lumen.data.local

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.ihor.lumen.data.model.CheckIn
import com.ihor.lumen.data.model.Habit

// Version 2 added the from_sensor column for the step counter. The AutoMigration keeps the old data instead
// of wiping it, and exportSchema saves each version's schema to app/schemas so LumenMigrationTest can check it.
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
        // Only one database object for the whole app. synchronized stops two threads creating it at the same time
        // (same pattern as the Room codelab).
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
