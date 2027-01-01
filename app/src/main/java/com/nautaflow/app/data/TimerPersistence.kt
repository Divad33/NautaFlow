package com.nautaflow.app.data

import android.content.Context
import android.content.SharedPreferences

internal data class PersistedTimer(
    val running: Boolean,
    val endElapsedRealtime: Long,
    val startedElapsedRealtime: Long,
    val startedWallTime: Long,
    val endWallTime: Long,
    val bootCount: Int,
    val durationSeconds: Long,
    val firedAlertsMask: Int,
    val lastWallTime: Long,
    val recoveryUncertain: Boolean
)

/**
 * Timer-only persistence. It deliberately reuses the existing "nautaflow_timer"
 * preferences file and keeps the legacy "end_elapsed" key for sticky-service
 * compatibility. Nauta accounts/history live elsewhere and are not touched.
 */
internal class TimerPersistence(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun read(): PersistedTimer? {
        if (prefs.getInt(KEY_VERSION, 0) >= VERSION) {
            return PersistedTimer(
                running = prefs.getBoolean(KEY_RUNNING, false),
                endElapsedRealtime = prefs.getLong(KEY_END, 0L),
                startedElapsedRealtime = prefs.getLong(KEY_STARTED_ELAPSED, 0L),
                startedWallTime = prefs.getLong(KEY_STARTED_WALL, 0L),
                endWallTime = prefs.getLong(KEY_END_WALL, 0L),
                bootCount = prefs.getInt(KEY_BOOT_COUNT, -1),
                durationSeconds = prefs.getLong(KEY_DURATION, 0L),
                firedAlertsMask = prefs.getInt(KEY_FIRED_ALERTS, 0),
                lastWallTime = prefs.getLong(KEY_LAST_WALL, 0L),
                recoveryUncertain = prefs.getBoolean(KEY_RECOVERY_UNCERTAIN, false)
            )
        }

        // One-time migration of the previous service's elapsed-realtime marker.
        val legacyEnd = prefs.getLong(KEY_END, 0L)
        if (legacyEnd > 0L) {
            return PersistedTimer(
                running = true,
                endElapsedRealtime = legacyEnd,
                startedElapsedRealtime = 0L,
                startedWallTime = 0L,
                endWallTime = 0L,
                bootCount = -1,
                durationSeconds = 0L,
                firedAlertsMask = 0,
                lastWallTime = 0L,
                recoveryUncertain = false
            )
        }
        return null
    }

    fun save(timer: PersistedTimer): Boolean = prefs.edit()
        .putInt(KEY_VERSION, VERSION)
        .putBoolean(KEY_RUNNING, timer.running)
        .putLong(KEY_END, if (timer.running) timer.endElapsedRealtime else 0L)
        .putLong(KEY_STARTED_ELAPSED, timer.startedElapsedRealtime)
        .putLong(KEY_STARTED_WALL, timer.startedWallTime)
        .putLong(KEY_END_WALL, timer.endWallTime)
        .putInt(KEY_BOOT_COUNT, timer.bootCount)
        .putLong(KEY_DURATION, timer.durationSeconds)
        .putInt(KEY_FIRED_ALERTS, timer.firedAlertsMask)
        .putLong(KEY_LAST_WALL, timer.lastWallTime)
        .putBoolean(KEY_RECOVERY_UNCERTAIN, false)
        .commit()

    fun markUncertain(): Boolean = prefs.edit()
        .putInt(KEY_VERSION, VERSION)
        .putBoolean(KEY_RUNNING, false)
        .putBoolean(KEY_RECOVERY_UNCERTAIN, true)
        .remove(KEY_END)
        .commit()

    fun markStopped(): Boolean = prefs.edit()
        .putInt(KEY_VERSION, VERSION)
        .putBoolean(KEY_RUNNING, false)
        .putBoolean(KEY_RECOVERY_UNCERTAIN, false)
        .remove(KEY_END)
        .commit()

    companion object {
        private const val PREFS = "nautaflow_timer"
        private const val VERSION = 2
        private const val KEY_VERSION = "timer_schema_version"
        private const val KEY_RUNNING = "timer_running"
        private const val KEY_END = "end_elapsed"
        private const val KEY_STARTED_ELAPSED = "timer_started_elapsed"
        private const val KEY_STARTED_WALL = "timer_started_wall"
        private const val KEY_END_WALL = "timer_end_wall"
        private const val KEY_BOOT_COUNT = "timer_boot_count"
        private const val KEY_DURATION = "timer_duration_seconds"
        private const val KEY_FIRED_ALERTS = "timer_fired_alerts"
        private const val KEY_LAST_WALL = "timer_last_wall"
        private const val KEY_RECOVERY_UNCERTAIN = "timer_recovery_uncertain"
    }
}
