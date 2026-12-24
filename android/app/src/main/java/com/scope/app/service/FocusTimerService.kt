package com.scope.app.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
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
    val subjectColorHex: String = "#488AFF",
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
    private var wakeLock: PowerManager.WakeLock? = null
    private var lastProgressNotifUpdateMs: Long = 0L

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
        const val EXTRA_OPEN_FOCUS = "extra_open_focus"

        private const val PREFS_NAME = "scope_timer_state"
        private const val KEY_ACTIVE = "is_active"
        private const val KEY_PAUSED = "is_paused"
        private const val KEY_RINGING = "is_ringing"
        private const val KEY_SUMMARY = "show_summary"
        private const val KEY_MODE = "mode"
        private const val KEY_SUB_ID = "sub_id"
        private const val KEY_SUB_NAME = "sub_name"
        private const val KEY_SUB_COLOR = "sub_color"
        private const val KEY_TASK_ID = "task_id"
        private const val KEY_TASK_NAME = "task_name"
        private const val KEY_TARGET_MIN = "target_min"
        private const val KEY_TIME_LEFT = "time_left"
        private const val KEY_END_MS = "end_ms"
        private const val KEY_SESS_DUR = "sess_dur"
        private const val KEY_SESS_COUNT = "sess_count"

        private val _state = MutableStateFlow(TimerState())
        val state: StateFlow<TimerState> = _state.asStateFlow()

        fun recoverState(context: Context) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (!prefs.contains(KEY_TARGET_MIN)) return
            val mode = try { TimerMode.valueOf(prefs.getString(KEY_MODE, "FOCUS") ?: "FOCUS") } catch (_: Exception) { TimerMode.FOCUS }
            val active = prefs.getBoolean(KEY_ACTIVE, false)
            val paused = prefs.getBoolean(KEY_PAUSED, false)
            val ringing = prefs.getBoolean(KEY_RINGING, false)
            val summary = prefs.getBoolean(KEY_SUMMARY, false)
            val targetMin = prefs.getInt(KEY_TARGET_MIN, 30).coerceIn(1, 240)
            val savedEnd = prefs.getLong(KEY_END_MS, -1L).takeIf { it > 0L }
            val savedLeft = prefs.getInt(KEY_TIME_LEFT, targetMin * 60)
            val sessDur = prefs.getInt(KEY_SESS_DUR, 0)
            val sessCount = prefs.getInt(KEY_SESS_COUNT, 0)

            val subId = prefs.getString(KEY_SUB_ID, "").orEmpty()
            val subName = prefs.getString(KEY_SUB_NAME, "").orEmpty()
            val subColor = prefs.getString(KEY_SUB_COLOR, "#488AFF").orEmpty()
            val taskId = prefs.getString(KEY_TASK_ID, "").orEmpty()
            val taskName = prefs.getString(KEY_TASK_NAME, "").orEmpty()

            if (active && !paused && savedEnd != null) {
                val delta = savedEnd - System.currentTimeMillis()
                if (delta <= 0L) {
                    _state.value = TimerState(
                        mode = mode,
                        subjectId = subId,
                        subjectName = subName,
                        subjectColorHex = subColor,
                        taskId = taskId,
                        taskName = taskName,
                        targetMinutes = targetMin,
                        timeLeftSeconds = 0,
                        isActive = false,
                        isPaused = false,
                        isAlarmRinging = false,
                        showSummary = true,
                        sessionDurationMinutes = targetMin,
                        sessionCount = sessCount + 1,
                        endTimeMs = null
                    )
                    persistState(context, _state.value)
                } else {
                    val remaining = ceil(delta / 1000.0).toInt()
                    _state.value = TimerState(
                        mode = mode,
                        subjectId = subId,
                        subjectName = subName,
                        subjectColorHex = subColor,
                        taskId = taskId,
                        taskName = taskName,
                        targetMinutes = targetMin,
                        timeLeftSeconds = remaining,
                        isActive = true,
                        isPaused = false,
                        isAlarmRinging = false,
                        showSummary = false,
                        sessionDurationMinutes = sessDur,
                        sessionCount = sessCount,
                        endTimeMs = savedEnd
                    )
                    // Restart service smoothly to keep notification + tick loop alive
                    sendAction(context, ACTION_RESUME)
                }
            } else {
                _state.value = TimerState(
                    mode = mode,
                    subjectId = subId,
                    subjectName = subName,
                    subjectColorHex = subColor,
                    taskId = taskId,
                    taskName = taskName,
                    targetMinutes = targetMin,
                    timeLeftSeconds = savedLeft.coerceAtLeast(0),
                    isActive = active,
                    isPaused = paused,
                    isAlarmRinging = ringing,
                    showSummary = summary,
                    sessionDurationMinutes = sessDur,
                    sessionCount = sessCount,
                    endTimeMs = null
                )
            }
        }

        private fun persistState(context: Context, s: TimerState) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putBoolean(KEY_ACTIVE, s.isActive)
                .putBoolean(KEY_PAUSED, s.isPaused)
                .putBoolean(KEY_RINGING, s.isAlarmRinging)
                .putBoolean(KEY_SUMMARY, s.showSummary)
                .putString(KEY_MODE, s.mode.name)
                .putString(KEY_SUB_ID, s.subjectId)
                .putString(KEY_SUB_NAME, s.subjectName)
                .putString(KEY_SUB_COLOR, s.subjectColorHex)
                .putString(KEY_TASK_ID, s.taskId)
                .putString(KEY_TASK_NAME, s.taskName)
                .putInt(KEY_TARGET_MIN, s.targetMinutes)
                .putInt(KEY_TIME_LEFT, s.timeLeftSeconds)
                .putLong(KEY_END_MS, s.endTimeMs ?: -1L)
                .putInt(KEY_SESS_DUR, s.sessionDurationMinutes)
                .putInt(KEY_SESS_COUNT, s.sessionCount)
                .apply()
        }

        fun setMode(mode: TimerMode) {
            if (_state.value.isActive) return
            _state.update { it.copy(mode = mode) }
        }

        fun setSelection(
            subjectId: String,
            subjectName: String,
            taskId: String,
            taskName: String,
            subjectColorHex: String = "#488AFF"
        ) {
            _state.update {
                it.copy(
                    subjectId = subjectId,
                    subjectName = subjectName,
                    subjectColorHex = subjectColorHex.ifBlank { "#488AFF" },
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
            persistState(context, _state.value)
            sendAction(context, ACTION_CANCEL)
        }

        fun dismissSummary(context: Context? = null) {
            _state.update {
                it.copy(
                    showSummary = false,
                    timeLeftSeconds = it.targetMinutes * 60,
                    isActive = false,
                    isPaused = false,
                    endTimeMs = null
                )
            }
            context?.let { persistState(it, _state.value) }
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
            null -> {
                // System restarted service while sticky; resume if active
                val s = _state.value
                if (s.isActive && !s.isPaused && s.endTimeMs != null) {
                    enterForeground(buildOngoingNotification(s.endTimeMs))
                    acquireWakeLock(s.timeLeftSeconds * 1000L + 60_000L)
                    startTickLoop()
                }
            }
        }
        return START_STICKY
    }

    private fun startTimer() {
        val current = _state.value
        val now = System.currentTimeMillis()
        val end = now + current.timeLeftSeconds * 1000L
        _state.update { it.copy(isActive = true, isPaused = false, endTimeMs = end, isAlarmRinging = false) }
        persistState(applicationContext, _state.value)
        cancelCompletionNotification()
        acquireWakeLock(current.timeLeftSeconds * 1000L + 60_000L)
        lastProgressNotifUpdateMs = now
        enterForeground(buildOngoingNotification(end))
        startTickLoop()
    }

    private fun resumeTimer() {
        val current = _state.value
        val now = System.currentTimeMillis()
        val end = now + current.timeLeftSeconds * 1000L
        _state.update { it.copy(isActive = true, isPaused = false, endTimeMs = end) }
        persistState(applicationContext, _state.value)
        acquireWakeLock(current.timeLeftSeconds * 1000L + 60_000L)
        lastProgressNotifUpdateMs = now
        enterForeground(buildOngoingNotification(end))
        startTickLoop()
    }

    private fun pauseTimer() {
        tickJob?.cancel()
        tickJob = null
        releaseWakeLock()
        _state.update { it.copy(isPaused = true, endTimeMs = null) }
        persistState(applicationContext, _state.value)
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildPausedNotification())
    }

    private fun adjustTimer(deltaMinutes: Int) {
        val current = _state.value
        if (!current.isActive) return
        val newSeconds = (current.timeLeftSeconds + deltaMinutes * 60).coerceAtLeast(60)
        val newTarget = max(ceil(newSeconds / 60.0).toInt(), current.targetMinutes + deltaMinutes).coerceAtLeast(1)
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
        persistState(applicationContext, _state.value)
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (newEnd != null) {
            acquireWakeLock(newSeconds * 1000L + 60_000L)
            lastProgressNotifUpdateMs = System.currentTimeMillis()
            enterForeground(buildOngoingNotification(newEnd))
        } else {
            nm.notify(NOTIFICATION_ID, buildPausedNotification())
        }
    }

    private fun finishEarlyInternal() {
        tickJob?.cancel()
        tickJob = null
        releaseWakeLock()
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
        persistState(applicationContext, _state.value)
        stopForegroundAndClear()
        stopSelf()
    }

    private fun startTickLoop() {
        tickJob?.cancel()
        tickJob = serviceScope.launch {
            while (true) {
                val s = _state.value
                val end = s.endTimeMs ?: break
                val now = System.currentTimeMillis()
                val delta = end - now
                val remaining = ceil(delta / 1000.0).toInt()
                if (remaining <= 0) {
                    _state.update { it.copy(timeLeftSeconds = 0) }
                    onTimerComplete()
                    break
                } else {
                    if (remaining != s.timeLeftSeconds) {
                        _state.update { it.copy(timeLeftSeconds = remaining) }
                    }
                    // Gently refresh notification progress bar every 15 seconds (chronometer ticks live natively at 60fps!)
                    if (now - lastProgressNotifUpdateMs >= 15_000L) {
                        lastProgressNotifUpdateMs = now
                        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                        nm.notify(NOTIFICATION_ID, buildOngoingNotification(end))
                    }
                }
                delay(250L)
            }
        }
    }

    private fun onTimerComplete() {
        tickJob?.cancel()
        tickJob = null
        releaseWakeLock()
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
        persistState(applicationContext, _state.value)
        val soundType = LocalStore(applicationContext).loadSettings().timerSound
        AlarmSynthesizer.startLoop(soundType)
        startAlarmVibration()
        showCompletionNotification(current)
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    private fun stopAlarmInternal() {
        AlarmSynthesizer.stop()
        cancelVibration()
        cancelCompletionNotification()
        _state.update { it.copy(isAlarmRinging = false, showSummary = true) }
        persistState(applicationContext, _state.value)
        stopSelf()
    }

    private fun cancelTimer() {
        tickJob?.cancel()
        tickJob = null
        releaseWakeLock()
        AlarmSynthesizer.stop()
        cancelVibration()
        stopForegroundAndClear()
        stopSelf()
    }

    private fun acquireWakeLock(timeoutMs: Long) {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "scope:focus_timer").apply {
                setReferenceCounted(false)
                acquire(timeoutMs.coerceIn(60_000L, 4 * 3_600_000L + 60_000L))
            }
        } catch (_: Exception) {
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {
        }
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

    private fun parseAccentColor(hex: String, fallback: Int = 0xFF488AFF.toInt()): Int {
        return try {
            Color.parseColor(hex)
        } catch (_: Exception) {
            fallback
        }
    }

    private fun mainPendingIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_FOCUS, true)
        }
        return PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun actionPendingIntent(action: String, reqCode: Int, deltaMinutes: Int = 0): PendingIntent {
        val intent = Intent(this, FocusTimerService::class.java).apply {
            this.action = action
            if (deltaMinutes != 0) putExtra(EXTRA_DELTA_MINUTES, deltaMinutes)
        }
        return PendingIntent.getService(this, reqCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun buildOngoingNotification(endMs: Long): Notification {
        val s = _state.value
        val isFocus = s.mode == TimerMode.FOCUS
        val title = if (isFocus) s.subjectName.ifBlank { "Focus Session" } else "Revision Session"
        val subtitle = if (isFocus && s.taskName.isNotBlank()) s.taskName else if (isFocus) "Deep Focus" else "Revision Mode"
        val endTimeStr = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(endMs))
        val accent = if (isFocus) parseAccentColor(s.subjectColorHex) else 0xFFF59E0B.toInt()
        val totalSecs = (s.targetMinutes * 60).coerceAtLeast(1)
        val elapsedSecs = (totalSecs - s.timeLeftSeconds).coerceIn(0, totalSecs)

        return NotificationCompat.Builder(this, CHANNEL_FOCUS_ID)
            .setSmallIcon(R.drawable.notification_icon)
            .setColor(accent)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setSubText("Ends $endTimeStr")
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setWhen(endMs)
            .setShowWhen(true)
            .setProgress(totalSecs, elapsedSecs, false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(mainPendingIntent())
            .addAction(0, "Pause", actionPendingIntent(ACTION_PAUSE, 10))
            .addAction(0, "+5m", actionPendingIntent(ACTION_ADJUST, 14, deltaMinutes = 5))
            .addAction(0, "Finish", actionPendingIntent(ACTION_FINISH_EARLY, 11))
            .build()
    }

    private fun buildPausedNotification(): Notification {
        val s = _state.value
        val isFocus = s.mode == TimerMode.FOCUS
        val title = if (isFocus) s.subjectName.ifBlank { "Focus Session" } else "Revision Session"
        val accent = if (isFocus) parseAccentColor(s.subjectColorHex) else 0xFFF59E0B.toInt()
        val mins = s.timeLeftSeconds / 60
        val secs = s.timeLeftSeconds % 60
        val totalSecs = (s.targetMinutes * 60).coerceAtLeast(1)
        val elapsedSecs = (totalSecs - s.timeLeftSeconds).coerceIn(0, totalSecs)

        return NotificationCompat.Builder(this, CHANNEL_FOCUS_ID)
            .setSmallIcon(R.drawable.notification_icon)
            .setColor(accent)
            .setContentTitle("Paused · $title")
            .setContentText(String.format("%02d:%02d remaining", mins, secs))
            .setSubText(if (s.taskName.isNotBlank() && isFocus) s.taskName else "Tap to resume")
            .setUsesChronometer(false)
            .setShowWhen(false)
            .setProgress(totalSecs, elapsedSecs, false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(mainPendingIntent())
            .addAction(0, "Resume", actionPendingIntent(ACTION_RESUME, 12))
            .addAction(0, "+5m", actionPendingIntent(ACTION_ADJUST, 15, deltaMinutes = 5))
            .addAction(0, "Finish", actionPendingIntent(ACTION_FINISH_EARLY, 13))
            .build()
    }

    private fun showCompletionNotification(s: TimerState) {
        val label = if (s.mode == TimerMode.FOCUS) s.subjectName.ifBlank { "Focus" } else "Revision"
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val openSummaryIntent = PendingIntent.getActivity(
            this,
            20,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_FOCUS, true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(this, CHANNEL_ALARM_ID)
            .setSmallIcon(R.drawable.notification_icon)
            .setColor(0xFF4F46E5.toInt())
            .setContentTitle("Time's Up! · $label")
            .setContentText(if (s.taskName.isNotBlank() && s.mode == TimerMode.FOCUS) "${s.taskName} finished!" else "Session finished! Tap to log progress.")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(false)
            .setOngoing(true)
            .setContentIntent(openSummaryIntent)
            .addAction(0, "Stop Alarm", actionPendingIntent(ACTION_STOP_ALARM, 16))
            .build()
        nm.notify(COMPLETION_ID, notif)
    }

    private fun cancelCompletionNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(COMPLETION_ID)
    }

    @Suppress("DEPRECATION")
    private fun startAlarmVibration() {
        try {
            val pattern = longArrayOf(0, 450, 350, 450, 700)
            val effect = VibrationEffect.createWaveform(pattern, 0)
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

    @Suppress("DEPRECATION")
    private fun cancelVibration() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.cancel()
            } else {
                val v = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                v.cancel()
            }
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        tickJob?.cancel()
        releaseWakeLock()
        AlarmSynthesizer.stop()
        cancelVibration()
        super.onDestroy()
    }
}
