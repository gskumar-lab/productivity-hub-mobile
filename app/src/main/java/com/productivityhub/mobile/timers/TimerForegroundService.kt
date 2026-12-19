package com.productivityhub.mobile.timers

import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.productivityhub.mobile.MainActivity
import com.productivityhub.mobile.data.TimersRepository
import com.productivityhub.mobile.notifications.NotificationChannels
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ActiveTimerState(
    val label: String = "",
    val totalSeconds: Int = 0,
    val remainingSeconds: Int = 0,
    val running: Boolean = false,
    val isPomodoro: Boolean = false,
    val isBreak: Boolean = false,
    val workSeconds: Int = 25 * 60,
    val breakSeconds: Int = 5 * 60,
)

class TimerForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        NotificationChannels.ensureAll(this)
        when (intent?.action) {
            ACTION_START -> {
                val label = intent.getStringExtra(EXTRA_LABEL) ?: "Timer"
                val seconds = intent.getIntExtra(EXTRA_SECONDS, 300).coerceAtLeast(1)
                val isPomodoro = intent.getBooleanExtra(EXTRA_IS_POMODORO, false)
                val workSecs = intent.getIntExtra(EXTRA_WORK_SECONDS, 25 * 60)
                val breakSecs = intent.getIntExtra(EXTRA_BREAK_SECONDS, 5 * 60)
                _state.value = ActiveTimerState(
                    label = label,
                    totalSeconds = seconds,
                    remainingSeconds = seconds,
                    running = true,
                    isPomodoro = isPomodoro,
                    isBreak = false,
                    workSeconds = workSecs,
                    breakSeconds = breakSecs,
                )
                startForeground(ONGOING_NOTIF_ID, buildOngoingNotification(_state.value))
                startTicking()
            }
            ACTION_PAUSE_RESUME -> {
                val cur = _state.value
                if (cur.totalSeconds > 0) {
                    val next = cur.copy(running = !cur.running)
                    _state.value = next
                    if (next.running) startTicking() else tickJob?.cancel()
                    updateOngoingNotification(next)
                }
            }
            ACTION_EXTEND -> {
                val addSecs = intent.getIntExtra(EXTRA_SECONDS, 60)
                val cur = _state.value
                if (cur.totalSeconds > 0) {
                    val next = cur.copy(
                        totalSeconds = cur.totalSeconds + addSecs,
                        remainingSeconds = cur.remainingSeconds + addSecs,
                    )
                    _state.value = next
                    updateOngoingNotification(next)
                }
            }
            ACTION_STOP -> stopTimerService()
        }
        return START_NOT_STICKY
    }

    private fun startTicking() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (_state.value.running && _state.value.remainingSeconds > 0) {
                delay(1000L)
                val cur = _state.value
                if (!cur.running) break
                val nextRem = (cur.remainingSeconds - 1).coerceAtLeast(0)
                val updated = cur.copy(remainingSeconds = nextRem)
                _state.value = updated
                if (nextRem == 0) {
                    onTimerFinished(updated)
                    break
                } else {
                    updateOngoingNotification(updated)
                }
            }
        }
    }

    private fun onTimerFinished(finished: ActiveTimerState) {
        postFinishedNotification(finished.label)
        if (finished.isPomodoro && !finished.isBreak && finished.breakSeconds > 0) {
            val next = finished.copy(
                label = "${finished.label} (Break)",
                totalSeconds = finished.breakSeconds,
                remainingSeconds = finished.breakSeconds,
                running = true,
                isBreak = true,
            )
            _state.value = next
            updateOngoingNotification(next)
            startTicking()
        } else {
            stopTimerService()
        }
    }

    private fun stopTimerService() {
        tickJob?.cancel()
        _state.value = ActiveTimerState()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildOngoingNotification(state: ActiveTimerState) =
        NotificationCompat.Builder(this, NotificationChannels.TIMERS_ONGOING)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(state.label.ifBlank { "Timer" })
            .setContentText(TimersRepository.formatTime(state.remainingSeconds))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(mainActivityIntent())
            .build()

    private fun updateOngoingNotification(state: ActiveTimerState) {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        nm.notify(ONGOING_NOTIF_ID, buildOngoingNotification(state))
    }

    private fun postFinishedNotification(label: String) {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val notif = NotificationCompat.Builder(this, NotificationChannels.TIMERS_DONE)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Timer Finished")
            .setContentText(label.ifBlank { "Countdown complete" })
            .setAutoCancel(true)
            .setContentIntent(mainActivityIntent())
            .build()
        nm.notify(DONE_NOTIF_ID, notif)
    }

    private fun mainActivityIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java)
        return PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val ONGOING_NOTIF_ID = 2001
        private const val DONE_NOTIF_ID = 2002

        const val ACTION_START = "com.productivityhub.mobile.timers.START"
        const val ACTION_PAUSE_RESUME = "com.productivityhub.mobile.timers.PAUSE_RESUME"
        const val ACTION_EXTEND = "com.productivityhub.mobile.timers.EXTEND"
        const val ACTION_STOP = "com.productivityhub.mobile.timers.STOP"

        const val EXTRA_LABEL = "label"
        const val EXTRA_SECONDS = "seconds"
        const val EXTRA_IS_POMODORO = "is_pomodoro"
        const val EXTRA_WORK_SECONDS = "work_seconds"
        const val EXTRA_BREAK_SECONDS = "break_seconds"

        private val _state = MutableStateFlow(ActiveTimerState())
        val state: StateFlow<ActiveTimerState> = _state.asStateFlow()

        fun startCountdown(context: Context, label: String, seconds: Int) {
            val intent = Intent(context, TimerForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_LABEL, label)
                putExtra(EXTRA_SECONDS, seconds)
            }
            context.startForegroundService(intent)
        }

        fun startPomodoro(
            context: Context,
            label: String = "Pomodoro",
            workSeconds: Int = 25 * 60,
            breakSeconds: Int = 5 * 60,
        ) {
            val intent = Intent(context, TimerForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_LABEL, label)
                putExtra(EXTRA_SECONDS, workSeconds)
                putExtra(EXTRA_IS_POMODORO, true)
                putExtra(EXTRA_WORK_SECONDS, workSeconds)
                putExtra(EXTRA_BREAK_SECONDS, breakSeconds)
            }
            context.startForegroundService(intent)
        }

        fun togglePauseResume(context: Context) {
            context.startService(
                Intent(context, TimerForegroundService::class.java).apply {
                    action = ACTION_PAUSE_RESUME
                }
            )
        }

        fun extend(context: Context, addSeconds: Int) {
            context.startService(
                Intent(context, TimerForegroundService::class.java).apply {
                    action = ACTION_EXTEND
                    putExtra(EXTRA_SECONDS, addSeconds)
                }
            )
        }

        fun stopAll(context: Context) {
            context.stopService(Intent(context, TimerForegroundService::class.java))
            _state.value = ActiveTimerState()
        }
    }
}
