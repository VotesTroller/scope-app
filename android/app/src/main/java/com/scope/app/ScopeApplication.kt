package com.scope.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.scope.app.service.FocusTimerService

class ScopeApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        FocusTimerService.recoverState(this)
    }

    private fun createNotificationChannels() {
        val nm = getSystemService(NotificationManager::class.java) ?: return

        val focusChannel = NotificationChannel(
            FocusTimerService.CHANNEL_FOCUS_ID,
            getString(R.string.focus_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.focus_channel_desc)
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }

        val alarmChannel = NotificationChannel(
            FocusTimerService.CHANNEL_ALARM_ID,
            getString(R.string.alarm_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = getString(R.string.alarm_channel_desc)
            enableVibration(true)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }

        nm.createNotificationChannel(focusChannel)
        nm.createNotificationChannel(alarmChannel)
    }
}
