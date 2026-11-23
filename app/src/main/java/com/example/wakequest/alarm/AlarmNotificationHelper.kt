package com.example.wakequest.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

object AlarmNotificationHelper {

    const val CHANNEL_ID = "wakequest_alarm_channel"
    private const val CHANNEL_NAME = "Alarm Notifications"
    private const val CHANNEL_DESCRIPTION = "Notifications for WakeQuest alarm triggers"

    /**
     * Creates the Notification Channel required for alarm notifications.
     */
    fun createNotificationChannel(context: Context) {
        val importance = NotificationManager.IMPORTANCE_HIGH
        val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
            description = CHANNEL_DESCRIPTION
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            enableVibration(true)
            setSound(null, null) // sound is played at Alarmservice
        }

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }
}
