package com.nautaflow.app.data

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import com.nautaflow.app.model.TimerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class TimerRepository(context: Context) {
    private val appContext = context.applicationContext
    private val persistence = TimerPersistence(appContext)
    private val mutableState = MutableStateFlow(TimerState())
    val state: StateFlow<TimerState> = mutableState.asStateFlow()

    init { restore() }

    @Synchronized
    fun start(seconds: Long) {
        val duration = seconds.coerceIn(1L, 86400L)
        val elapsed = SystemClock.elapsedRealtime()
        val wall = System.currentTimeMillis()
        val boot = currentBootCount()
        val endElapsed = elapsed + duration * 1000L
        val next = TimerState(true, duration, duration, endElapsed, wall, wall + duration * 1000L, boot, emptySet(), false)
        check(persistence.save(next.toPersisted( elapsed, wall))) { "Unable to persist timer state" }
        mutableState.value = next
    }

    @Synchronized
    fun stop() {
        persistence.markStopped()
        mutableState.value = TimerState()
    }

    @Synchronized
    fun refresh(): TimerState {
        val current = mutableState.value
        if (!current.isRunning) return current
        val remaining = ((current.deadlineElapsedRealtime - SystemClock.elapsedRealtime()) / 1000L).coerceAtLeast(0L)
        if (remaining == 0L) {
            stop()
            return mutableState.value
        }
        val next = current.copy(remainingSeconds = remaining)
        mutableState.value = next
        return next
    }

    @Synchronized
    fun markAlertFired(minutes: Int): Boolean {
        val current = mutableState.value
        if (!current.isRunning || minutes in current.firedAlerts) return false
        val next = current.copy(firedAlerts = current.firedAlerts + minutes)
        mutableState.value = next
        val persisted = persistence.read() ?: return false
        val mask = next.firedAlerts.fold(0) { acc, value -> acc or alertBit(value) }
        persistence.save(persisted.copy(firedAlertsMask = mask, lastWallTime = System.currentTimeMillis()))
        return true
    }

    @Synchronized
    private fun restore() {
        val saved = persistence.read() ?: return
        if (saved.recoveryUncertain) {
            mutableState.value = TimerState(recoveryUncertain = true)
            return
        }
        if (!saved.running) return
        val boot = currentBootCount()
        if (saved.bootCount < 0 || boot < 0 || saved.bootCount != boot) {
            // A reboot invalidates elapsedRealtime. Wall time may have been edited while powered off.
            mutableState.value = TimerState(recoveryUncertain = true)
            persistence.markUncertain()
            return
        }
        when (val recovery = TimerLogic.recovery(
            saved.bootCount,
            boot,
            saved.endElapsedRealtime,
            SystemClock.elapsedRealtime()
        )) {
            TimerLogic.Recovery.Uncertain -> {
                mutableState.value = TimerState(recoveryUncertain = true)
                persistence.markUncertain()
            }
            TimerLogic.Recovery.Expired -> persistence.markStopped()
            is TimerLogic.Recovery.Running -> {
                val duration = saved.durationSeconds.takeIf { it > 0L } ?: recovery.remainingSeconds
                val alerts = setOf(5, 15, 30).filter { saved.firedAlertsMask and alertBit(it) != 0 }.toSet()
                mutableState.value = TimerState(
                    true, recovery.remainingSeconds, duration, saved.endElapsedRealtime,
                    saved.startedWallTime, saved.endWallTime, boot, alerts, false
                )
            }
        }
    }

    private fun currentBootCount(): Int = try {
        Settings.Global.getInt(appContext.contentResolver, Settings.Global.BOOT_COUNT)
    } catch (_: Exception) { -1 }

    private fun TimerState.toPersisted(startElapsed: Long, wall: Long) = PersistedTimer(
        isRunning, deadlineElapsedRealtime, startElapsed, startedAtWallTime,
        endAtWallTime, bootCount, durationSeconds,
        firedAlerts.fold(0) { acc, value -> acc or alertBit(value) }, wall, false
    )

    private fun alertBit(minutes: Int) = when (minutes) { 5 -> 1; 15 -> 2; 30 -> 4; else -> 0 }
}
