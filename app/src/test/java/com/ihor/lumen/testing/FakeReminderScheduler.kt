package com.ihor.lumen.testing

import com.ihor.lumen.data.reminders.ReminderScheduler
import java.time.LocalTime

class FakeReminderScheduler : ReminderScheduler {

    val scheduled = mutableListOf<Pair<Boolean, LocalTime>>()
    var runNowCount = 0
        private set

    override fun schedule(enabled: Boolean, time: LocalTime) {
        scheduled += enabled to time
    }

    override fun runNow() {
        runNowCount++
    }
}
