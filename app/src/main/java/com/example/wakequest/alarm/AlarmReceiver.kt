package com.example.wakequest.alarm

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.wakequest.R
import com.example.wakequest.ui.RingingActivity

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getIntExtra(EXTRA_ALARM_ID, -1)
        Log.d(TAG, "Alarm fired! alarmId = $alarmId")

        // Create Full-Screen Intent targeting RingingActivity
        val ringingIntent = Intent(context, RingingActivity::class.java).apply {
            putExtra(EXTRA_ALARM_ID, alarmId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            alarmId,
            ringingIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Ensure notification channel is created
        AlarmNotificationHelper.createNotificationChannel(context)

        // Build Notification with Full Screen Intent
        val notification = NotificationCompat.Builder(context, AlarmNotificationHelper.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("WakeQuest Alarm")
            .setContentText("Wake up! Your alarm is ringing.")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setAutoCancel(true)
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notificationId = if (alarmId != -1) alarmId else NOTIFICATION_ID
        notificationManager.notify(notificationId, notification)
    }

    companion object { // list of constants
        const val EXTRA_ALARM_ID = "EXTRA_ALARM_ID"
        private const val NOTIFICATION_ID = 1001
        private const val TAG = "AlarmReceiver"
    }
}
