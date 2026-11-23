package com.example.wakequest.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.wakequest.MainActivity
import com.example.wakequest.data.Alarm
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    /**
     * Schedules an exact alarm using [AlarmManager].
     * Supports both one-time alarms and repeating alarms based on [DayOfWeek].
     */
    fun schedule(alarm: Alarm) {
        // Check exact alarm permission for Android 12 (API 31) and higher
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                Log.w(TAG, "Cannot schedule exact alarm: SCHEDULE_EXACT_ALARM permission is not granted.")
                return
            }
        }

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarm.alarmId)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarm.alarmId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Calculate next trigger time using java.time (LocalDateTime & DayOfWeek)
        val triggerAtMillis = calculateNextTriggerTime(alarm)

        // if "next alarm" was pushed, alarm list(MainActivity) is shown
        val showIntent = PendingIntent.getActivity(
            context,
            alarm.alarmId,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // show alarm info when clicked info
        val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)

        // wake up AlarmReceiver at alarm time
        alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)

        val scheduledDateTime = LocalDateTime.ofInstant(
            Instant.ofEpochMilli(triggerAtMillis),
            ZoneId.systemDefault()
        )
        Log.d(TAG, "Alarm scheduled successfully! ID: ${alarm.alarmId}, Trigger Time: $scheduledDateTime")
    }

    /**
     * Cancels a previously scheduled alarm.
     */
    fun cancel(alarm: Alarm) {
        val intent = Intent(context, AlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarm.alarmId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()

        Log.d(TAG, "Alarm canceled successfully! ID: ${alarm.alarmId}")
    }

    /**
     * Calculates the next epoch timestamp (in milliseconds) for the alarm.
     * Uses [DayOfWeek] to determine the next scheduled day for repeating alarms.
     */
    private fun calculateNextTriggerTime(alarm: Alarm): Long {
        val now = LocalDateTime.now()
        var candidate = now.withHour(alarm.hour)
            .withMinute(alarm.minute)
            .withSecond(0)
            .withNano(0)

        val targetDaysOfWeek: Set<DayOfWeek> = alarm.repeatDays.map { it.dayOfWeek }.toSet()

        if (targetDaysOfWeek.isEmpty()) {
            // One-time alarm: if time already passed today, trigger tomorrow
            if (!candidate.isAfter(now)) {
                candidate = candidate.plusDays(1)
            }
        } else {
            // Repeating alarm: find the next day matching one of targetDaysOfWeek
            if (!candidate.isAfter(now)) {
                candidate = candidate.plusDays(1)
            }
            while (candidate.dayOfWeek !in targetDaysOfWeek) {
                candidate = candidate.plusDays(1)
            }
        }

        return candidate.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    companion object {
        private const val TAG = "AlarmScheduler"
    }
}

