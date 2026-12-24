package com.scope.app.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.scope.app.MainActivity
import com.scope.app.R
import com.scope.app.data.LocalStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

enum class TimerMode { FOCUS, REVISION }

data class TimerState(
    val mode: TimerMode = TimerMode.FOCUS,
    val subjectId: String = "",
    val subjectName: String = "",
    val taskId: String = "",
    val taskName: String = "",
    val targetMinutes: Int = 30,
    val timeLeftSeconds: Int = 30 * 60,
    val isActive: Boolean = false,
    val isPaused: Boolean = false,
    val isAlarmRinging: Boolean = false,
    val showSummary: Boolean = false,
    val sessionDurationMinutes: Int = 0,
    val sessionCount: Int = 0,
    val endTimeMs: Long? = null
)

class FocusTimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickJob: Job? = null

    companion object {
        const val CHANNEL_FOCUS_ID = "scope_focus_channel"
        const val CHANNEL_ALARM_ID = "scope_alarm_channel"
        const val NOTIFICATION_ID = 1001
        const val COMPLETION_ID = 1002

        const val ACTION_START = "com.scope.app.action.START"
        const val ACTION_PAUSE = "com.scope.app.action.PAUSE"
        const val ACTION_RESUME = "com.scope.app.action.RESUME"
        const val ACTION_ADJUST = "com.scope.app.action.ADJUST"
        const val ACTION_FINISH_EARLY = "com.scope.app.action.FINISH_EARLY"
        const val ACTION_STOP_ALARM = "com.scope.app.action.STOP_ALARM"
        const val ACTION_CANCEL = "com.scope.app.action.CANCEL"

        const val EXTRA_DELTA_MINUTES = "delta_minutes"

        private val _state = MutableStateFlow(TimerState())
        val state: StateFlow<TimerState> = _state.asStateFlow()

        fun setMode(mode: TimerMode) {
            if (_state.value.isActive) return
            _state.update { it.copy(mode = mode) }
        }

        fun setSelection(subjectId: String, subjectName: String, taskId: String, taskName: String) {
            _state.update {
                it.copy(
                    subjectId = subjectId,
                    subjectName = subjectName,
                    taskId = taskId,
                    taskName = taskName
                )
            }
        }

        fun setTargetMinutes(minutes: Int, context: Context) {
            val safe = minutes.coerceIn(1, 240)
            _state.update {
                it.copy(
                    targetMinutes = safe,
                    timeLeftSeconds = safe * 60,
                    isActive = false,
                    isPaused = false,
                    endTimeMs = null
                )
            }
            sendAction(context, ACTION_CANCEL)
        }

        fun dismissSummary() {
            _state.update {
                it.copy(
                    showSummary = false,
                    timeLeftSeconds = it.targetMinutes * 60,
                    isActive = false,
                    isPaused = false,
                    endTimeMs = null
                )
            }
        }

        fun startOrResume(context: Context) {
            val s = _state.value
            if (!s.isActive) {
                sendAction(context, ACTION_START)
            } else if (s.isPaused) {
                sendAction(context, ACTION_RESUME)
            } else {
                sendAction(context, ACTION_PAUSE)
            }
        }

        fun adjustMinutes(context: Context, deltaMinutes: Int) {
            if (!_state.value.isActive) return
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_ADJUST
                putExtra(EXTRA_DELTA_MINUTES, deltaMinutes)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun finishEarly(context: Context) {
            sendAction(context, ACTION_FINISH_EARLY)
        }

        fun stopAlarm(context: Context) {
            sendAction(context, ACTION_STOP_ALARM)
        }

        private fun sendAction(context: Context, action: String) {
            val intent = Intent(context, FocusTimerService::class.java).apply { this.action = action }
            if (action == ACTION_START || action == ACTION_RESUME || action == ACTION_ADJUST) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                context.startService(intent)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startTimer()
            ACTION_RESUME -> resumeTimer()
            ACTION_PAUSE -> pauseTimer()
            ACTION_ADJUST -> {
                val delta = intent.getIntExtra(EXTRA_DELTA_MINUTES, 0)
                adjustTimer(delta)
            }
            ACTION_FINISH_EARLY -> finishEarlyInternal()
            ACTION_STOP_ALARM -> stopAlarmInternal()
            ACTION_CANCEL -> cancelTimer()
        }
        return START_STICKY
    }

    private fun startTimer() {
        val current = _state.value
        val now = System.currentTimeMillis()
        val end = now + current.timeLeftSeconds * 1000L
        _state.update { it.copy(isActive = true, isPaused = false, endTimeMs = end, isAlarmRinging = false) }
        cancelCompletionNotification()
        enterForeground(buildOngoingNotification(end))
        startTickLoop()
    }

    private fun resumeTimer() {
        val current = _state.value
        val now = System.currentTimeMillis()
        val end = now + current.timeLeftSeconds * 1000L
        _state.update { it.copy(isActive = true, isPaused = false, endTimeMs = end) }
        enterForeground(buildOngoingNotification(end))
        startTickLoop()
    }

    private fun pauseTimer() {
        tickJob?.cancel()
        tickJob = null
        _state.update { it.copy(isPaused = true, endTimeMs = null) }
        val notif = buildPausedNotification()
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, notif)
    }

    private fun adjustTimer(deltaMinutes: Int) {
        val current = _state.value
        if (!current.isActive) return
        val newSeconds = (current.timeLeftSeconds + deltaMinutes * 60).coerceAtLeast(60)
        val newTarget = (current.targetMinutes + deltaMinutes).coerceAtLeast(1)
        val newEnd = if (!current.isPaused && current.endTimeMs != null) {
            System.currentTimeMillis() + newSeconds * 1000L
        } else null
        _state.update {
            it.copy(
                timeLeftSeconds = newSeconds,
                targetMinutes = newTarget,
                endTimeMs = newEnd
            )
        }
        if (newEnd != null) {
            enterForeground(buildOngoingNotification(newEnd))
        }
    }

    private fun finishEarlyInternal() {
        tickJob?.cancel()
        tickJob = null
        val s = _state.value
        val elapsedSeconds = (s.targetMinutes * 60) - s.timeLeftSeconds
        val elapsedMinutes = max(1, (elapsedSeconds / 60.0).roundToInt())
        _state.update {
            it.copy(
                isActive = false,
                isPaused = false,
                endTimeMs = null,
                sessionDurationMinutes = elapsedMinutes,
                showSummary = true
            )
        }
        stopForegroundAndClear()
    }

    private fun startTickLoop() {
        tickJob?.cancel()
        tickJob = serviceScope.launch {
            while (true) {
                val end = _state.value.endTimeMs ?: break
                val delta = end - System.currentTimeMillis()
                val remaining = ceil(delta / 1000.0).toInt()
                if (remaining <= 0) {
                    _state.update { it.copy(timeLeftSeconds = 0) }
                    onTimerComplete()
                    break
                } else {
                    if (remaining != _state.value.timeLeftSeconds) {
                        _state.update { it.copy(timeLeftSeconds = remaining) }
                    }
                }
                delay(250L)
            }
        }
    }

    private fun onTimerComplete() {
        tickJob?.cancel()
        tickJob = null
        val current = _state.value
        _state.update {
            it.copy(
                isActive = false,
                isPaused = false,
                endTimeMs = null,
                isAlarmRinging = true,
                sessionDurationMinutes = current.targetMinutes,
                sessionCount = current.sessionCount + 1
            )
        }
        val soundType = LocalStore(applicationContext).loadSettings().timerSound
        AlarmSynthesizer.startLoop(soundType)
        vibrateAlert()
        showCompletionNotification(current)
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    private fun stopAlarmInternal() {
        AlarmSynthesizer.stop()
        cancelCompletionNotification()
        _state.update { it.copy(isAlarmRinging = false, showSummary = true) }
        stopSelf()
    }

    private fun cancelTimer() {
        tickJob?.cancel()
        tickJob = null
        AlarmSynthesizer.stop()
        stopForegroundAndClear()
        stopSelf()
    }

    private fun stopForegroundAndClear() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(NOTIFICATION_ID)
    }

    private fun enterForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun mainPendingIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun actionPendingIntent(action: String, reqCode: Int): PendingIntent {
        val intent = Intent(this, FocusTimerService::class.java).apply { this.action = action }
        return PendingIntent.getService(this, reqCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun buildOngoingNotification(endMs: Long): Notification {
        val s = _state.value
        val title = if (s.mode == TimerMode.FOCUS) s.subjectName.ifBlank { "Focus Session" } else "Revision Session"
        val timeStr = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(endMs))
        return NotificationCompat.Builder(this, CHANNEL_FOCUS_ID)
            .setSmallIcon(R.drawable.notification_icon)
            .setColor(0xFF488AFF.toInt())
            .setContentTitle("In Progress: $title")
            .setContentText("Focusing until $timeStr")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(mainPendingIntent())
            .addAction(0, "Pause", actionPendingIntent(ACTION_PAUSE, 10))
            .addAction(0, "Finish", actionPendingIntent(ACTION_FINISH_EARLY, 11))
            .build()
    }

    private fun buildPausedNotification(): Notification {
        val s = _state.value
        val title = if (s.mode == TimerMode.FOCUS) s.subjectName.ifBlank { "Focus Session" } else "Revision Session"
        val mins = s.timeLeftSeconds / 60
        val secs = s.timeLeftSeconds % 60
        return NotificationCompat.Builder(this, CHANNEL_FOCUS_ID)
            .setSmallIcon(R.drawable.notification_icon)
            .setColor(0xFF488AFF.toInt())
            .setContentTitle("Paused: $title")
            .setContentText(String.format("%02d:%02d remaining", mins, secs))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(mainPendingIntent())
            .addAction(0, "Resume", actionPendingIntent(ACTION_RESUME, 12))
            .addAction(0, "Finish", actionPendingIntent(ACTION_FINISH_EARLY, 13))
            .build()
    }

    private fun showCompletionNotification(s: TimerState) {
        val label = if (s.mode == TimerMode.FOCUS) s.subjectName.ifBlank { "Focus" } else "Revision"
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notif = NotificationCompat.Builder(this, CHANNEL_ALARM_ID)
            .setSmallIcon(R.drawable.notification_icon)
            .setColor(0xFF4F46E5.toInt())
            .setContentTitle("Session Complete")
            .setContentText("$label session finished!")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(mainPendingIntent())
            .addAction(0, "Stop Alarm", actionPendingIntent(ACTION_STOP_ALARM, 14))
            .build()
        nm.notify(COMPLETION_ID, notif)
    }

    private fun cancelCompletionNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(COMPLETION_ID)
    }

    @Suppress("DEPRECATION")
    private fun vibrateAlert() {
        try {
            val effect = VibrationEffect.createWaveform(longArrayOf(0, 400, 200, 400), -1)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(effect)
            } else {
                val v = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                v.vibrate(effect)
            }
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        tickJob?.cancel()
        AlarmSynthesizer.stop()
        super.onDestroy()
    }
}
