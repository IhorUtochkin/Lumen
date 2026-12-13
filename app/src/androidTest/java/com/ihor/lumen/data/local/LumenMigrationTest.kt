package com.ihor.lumen.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LumenMigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        LumenDatabase::class.java
    )

    @Test
    fun migrate1To2_keepsCheckInsAsManual() {
        helper.createDatabase(TEST_DB, 1).use { db ->
            db.execSQL(
                "INSERT INTO habits (id, name, icon, category, daily_target, unit, repeat_days, " +
                    "reminder_enabled, tracking, created_on) " +
                    "VALUES (1, 'Walk', 'WALK', 'FITNESS', 8000, 'steps', 127, 0, 'STEP_COUNTER', 20000)"
            )
            db.execSQL(
                "INSERT INTO check_ins (id, habit_id, date, logged_at, amount) " +
                    "VALUES (1, 1, 20000, 1728000000000, 4200)"
            )
        }

        helper.runMigrationsAndValidate(TEST_DB, 2, true).use { db ->
            db.query("SELECT amount, from_sensor FROM check_ins WHERE id = 1").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(4200, cursor.getInt(0))
                assertEquals(0, cursor.getInt(1))
            }
        }
    }

    private companion object {
        const val TEST_DB = "migration-test"
    }
}
