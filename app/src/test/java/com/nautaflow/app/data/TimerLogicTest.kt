package com.nautaflow.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class TimerLogicTest {
    @Test
    fun restoresTimerWhenBootMatchesAndDeadlineIsInFuture() {
        assertEquals(
            TimerLogic.Recovery.Running(900L),
            TimerLogic.recovery(42, 42, 1_000_000L, 100_000L)
        )
    }

    @Test
    fun expiresTimerWhenDeadlineHasPassed() {
        assertEquals(
            TimerLogic.Recovery.Expired,
            TimerLogic.recovery(42, 42, 100_000L, 100_000L)
        )
    }

    @Test
    fun detectsDeviceReboot() {
        assertEquals(
            TimerLogic.Recovery.Uncertain,
            TimerLogic.recovery(42, 43, 1_000_000L, 100_000L)
        )
    }

    @Test
    fun treatsUnavailableBootCountAsUncertain() {
        assertEquals(
            TimerLogic.Recovery.Uncertain,
            TimerLogic.recovery(-1, 43, 1_000_000L, 100_000L)
        )
    }

    @Test
    fun emitsThirtyMinuteAlertAtThreshold() {
        assertEquals(listOf(30), TimerLogic.alertsToFire(3600L, 1800L, emptySet()))
    }

    @Test
    fun emitsFifteenMinuteAlertAtThreshold() {
        assertEquals(listOf(15), TimerLogic.alertsToFire(3600L, 900L, setOf(30)))
    }

    @Test
    fun emitsFiveMinuteAlertAtThreshold() {
        assertEquals(listOf(5), TimerLogic.alertsToFire(3600L, 300L, setOf(30, 15)))
    }

    @Test
    fun doesNotEmitThirtyMinuteAlertForShortTimer() {
        assertEquals(emptyList<Int>(), TimerLogic.alertsToFire(1200L, 1200L, emptySet()))
    }

    @Test
    fun doesNotEmitAlreadyFiredAlertTwice() {
        assertEquals(emptyList<Int>(), TimerLogic.alertsToFire(3600L, 1800L, setOf(30)))
    }

    @Test
    fun emitsAllApplicableUnfiredThresholdsIfTimerJumpsAcrossThem() {
        assertEquals(listOf(30, 15, 5), TimerLogic.alertsToFire(3600L, 240L, emptySet()))
    }
}
