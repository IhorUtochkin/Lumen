package com.ihor.lumen.ui

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.Clock
import java.time.LocalDateTime

private const val MINUTE_MILLIS = 60_000L

fun minuteTicks(clock: Clock): Flow<LocalDateTime> = flow {
    while (true) {
        emit(LocalDateTime.now(clock))
        delay(MINUTE_MILLIS)
    }
}
