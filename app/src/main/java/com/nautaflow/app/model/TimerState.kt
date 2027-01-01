package com.nautaflow.app.model

data class TimerState(
    val isRunning: Boolean = false,
    val remainingSeconds: Long = 0L,
    val durationSeconds: Long = 0L,
    val deadlineElapsedRealtime: Long = 0L,
    val startedAtWallTime: Long = 0L,
    val endAtWallTime: Long = 0L,
    val bootCount: Int = -1,
    val firedAlerts: Set<Int> = emptySet(),
    val recoveryUncertain: Boolean = false
)
