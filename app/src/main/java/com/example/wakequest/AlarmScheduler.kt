package com.example.wakequest

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.example.wakequest.data.Alarm
import com.example.wakequest.data.AppDatabase
import com.example.wakequest.data.SyncRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun schedule(alarm: Alarm, ownerUidOrNull: String?) {
        if (!alarm.isEnabled) {
            cancel(alarm, ownerUidOrNull)
            return
        }

        // Check EXACT_ALARM permission for Android 12+
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                Log.w("AlarmScheduler", "Missing SCHEDULE_EXACT_ALARM permission!")
                return
            }
        }

        val targetTime = AlarmTimeCalculator.calculateNextAlarmTime(alarm.hour, alarm.minute, alarm.repeatDays)
        
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            val ownerKey = ownerUidOrNull ?: "guest"
            data = Uri.parse("wakequest://alarm/$ownerKey/${alarm.alarmId}")
            putExtra("EXTRA_ALARM_ID", alarm.alarmId)
            putExtra("EXTRA_OWNER_KEY", ownerKey)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarm.alarmId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmClockInfo = AlarmManager.AlarmClockInfo(
            targetTime.toInstant().toEpochMilli(),
            null // We could supply a PendingIntent to open the app here
        )

        alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
        Log.d("AlarmScheduler", "Scheduled alarm ${alarm.alarmId} for ${targetTime}")
    }

    fun cancel(alarm: Alarm, ownerUidOrNull: String?) {
        val ownerKey = ownerUidOrNull ?: "guest"
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            data = Uri.parse("wakequest://alarm/$ownerKey/${alarm.alarmId}")
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarm.alarmId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
        Log.d("AlarmScheduler", "Cancelled alarm ${alarm.alarmId}")
    }

    fun rescheduleAll(ownerUidOrNull: String?) {
        CoroutineScope(Dispatchers.IO).launch {
            val db = AppDatabase.getDatabase(context, ownerUidOrNull)
            val alarms = db.alarmDao().getAllAlarm()
            alarms.forEach { alarm ->
                if (alarm.isEnabled) {
                    schedule(alarm, ownerUidOrNull)
                }
            }
        }
    }
}
