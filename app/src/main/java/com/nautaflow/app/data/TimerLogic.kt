package com.nautaflow.app.data

internal object TimerLogic {
    private val alertThresholds = listOf(30, 15, 5)

    fun alertsToFire(durationSeconds: Long, remainingSeconds: Long, alreadyFired: Set<Int>): List<Int> =
        alertThresholds.filter { minutes ->
            val threshold = minutes * 60L
            durationSeconds >= threshold &&
                remainingSeconds <= threshold &&
                minutes !in alreadyFired
        }

    fun recovery(
        savedBootCount: Int,
        currentBootCount: Int,
        savedEndElapsedRealtime: Long,
        nowElapsedRealtime: Long
    ): Recovery {
        if (savedBootCount < 0 || currentBootCount < 0 || savedBootCount != currentBootCount) {
            return Recovery.Uncertain
        }
        val remainingMillis = savedEndElapsedRealtime - nowElapsedRealtime
        if (remainingMillis <= 0L) return Recovery.Expired
        return Recovery.Running(remainingMillis / 1000L)
    }

    sealed interface Recovery {
        data object Uncertain : Recovery
        data object Expired : Recovery
        data class Running(val remainingSeconds: Long) : Recovery
    }
}
