package com.nautaflow.app.service

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.nautaflow.app.MainActivity
import com.nautaflow.app.NautaFlowApplication
import com.nautaflow.app.data.TimerLogic
import com.nautaflow.app.R
import java.util.Locale

class TimerService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val repository by lazy { (application as NautaFlowApplication).timerRepository }
    private var windowManager: WindowManager? = null
    private var bubble: TextView? = null

    override fun onBind(intent: Intent?) = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                repository.stop()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val seconds = intent.getLongExtra(EXTRA_SECONDS, 270L * 60L).coerceIn(1L, 86400L)
                repository.start(seconds)
            }
            else -> if (!repository.state.value.isRunning) {
                stopSelf()
                return START_NOT_STICKY
            }
        }
        startForeground(NOTIFICATION_ID, notification("Preparando temporizador…"))
        if (Settings.canDrawOverlays(this)) showBubble() else removeBubble()
        handler.removeCallbacks(tick)
        handler.post(tick)
        return START_STICKY
    }

    private val tick = object : Runnable {
        override fun run() {
            val state = repository.refresh()
            if (!state.isRunning) {
                bubble?.text = "00:00:00"
                stopSelf()
                return
            }
            val remaining = state.remainingSeconds
            val formatted = formatTime(remaining)
            if (Settings.canDrawOverlays(this@TimerService)) {
                if (bubble == null) showBubble()
                bubble?.text = formatted
            } else removeBubble()
            updateNotification(formatted)

            TimerLogic.alertsToFire(state.durationSeconds, remaining, state.firedAlerts).forEach { minutes ->
                if (repository.markAlertFired(minutes)) {
                    val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
                    manager.notify(ALERT_ID + minutes, NotificationCompat.Builder(this@TimerService, CHANNEL)
                        .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                        .setContentTitle("NautaFlow · Aviso de tiempo")
                        .setContentText("Quedan $minutes minutos de tu temporizador.")
                        .setPriority(NotificationCompat.PRIORITY_HIGH).setAutoCancel(true).build())
                }
            }
            handler.postDelayed(this, 1000L)
        }
    }

    private fun showBubble() {
        if (bubble != null || !Settings.canDrawOverlays(this)) return
        val view = TextView(this).apply {
            text = "--:--:--"
            textSize = 14f
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(22, 14, 22, 14)
            setBackgroundColor(0xEE5146A8.toInt())
            elevation = 12f
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 24; y = 220 }
        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> { startX = params.x; startY = params.y; touchX = event.rawX; touchY = event.rawY; true }
                MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (event.rawX - touchX).toInt()
                    params.y = startY + (event.rawY - touchY).toInt()
                    try { windowManager?.updateViewLayout(view, params) } catch (_: Exception) { removeBubble() }
                    true
                }
                else -> false
            }
        }
        try { windowManager?.addView(view, params); bubble = view } catch (_: Exception) { bubble = null }
    }

    private fun removeBubble() {
        try { bubble?.let { windowManager?.removeView(it) } } catch (_: Exception) { }
        bubble = null
    }

    private fun notification(time: String) = NotificationCompat.Builder(this, CHANNEL)
        .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
        .setContentTitle("NautaFlow · Tiempo de sesión")
        .setContentText("Tiempo restante: $time")
        .setOngoing(true).setOnlyAlertOnce(true)
        .setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        .addAction(android.R.drawable.ic_delete, "Detener", PendingIntent.getService(this, 1, Intent(this, TimerService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        .build()

    private fun updateNotification(time: String) {
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).notify(NOTIFICATION_ID, notification(time))
    }

    private fun createChannel() {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Temporizador NautaFlow", NotificationManager.IMPORTANCE_LOW))
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        removeBubble()
        // Do not clear persisted state here: Android may recreate a sticky service.
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).cancel(NOTIFICATION_ID)
        super.onDestroy()
    }

    private fun formatTime(seconds: Long): String =
        String.format(Locale.getDefault(), "%02d:%02d:%02d", seconds / 3600, (seconds % 3600) / 60, seconds % 60)

    companion object {
        const val ACTION_START = "com.nautaflow.START_TIMER"
        const val ACTION_STOP = "com.nautaflow.STOP_TIMER"
        const val ACTION_RESUME = "com.nautaflow.RESUME_TIMER"
        const val EXTRA_SECONDS = "seconds"
        private const val CHANNEL = "nautaflow_timer"
        private const val NOTIFICATION_ID = 301
        private const val ALERT_ID = 302

        fun start(context: Context, seconds: Long) {
            val intent = Intent(context, TimerService::class.java).setAction(ACTION_START).putExtra(EXTRA_SECONDS, seconds)
            context.startService(intent)
        }

        fun resume(context: Context) {
            val intent = Intent(context, TimerService::class.java).setAction(ACTION_RESUME)
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(intent) else context.startService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, TimerService::class.java).setAction(ACTION_STOP)
            context.startService(intent)
        }
    }
}
