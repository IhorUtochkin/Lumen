package com.ihor.lumen.ui

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.Clock
import java.time.LocalDateTime

private const val MINUTE_MILLIS = 60_000L

// Sends the current time every minute so screens notice when the day or part of the day changes (e.g. at midnight)
fun minuteTicks(clock: Clock): Flow<LocalDateTime> = flow {
    while (true) {
        emit(LocalDateTime.now(clock))
        delay(MINUTE_MILLIS)
    }
}
