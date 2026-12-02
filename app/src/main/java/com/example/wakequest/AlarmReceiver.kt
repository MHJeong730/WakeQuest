package com.example.wakequest

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.wakequest.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getIntExtra("EXTRA_ALARM_ID", -1)
        val ownerKey = intent.getStringExtra("EXTRA_OWNER_KEY") ?: return
        
        Log.d("AlarmReceiver", "Alarm triggered! ID: $alarmId, Owner: $ownerKey")

        if (alarmId == -1) return

        val ownerUidOrNull = if (ownerKey == "guest") null else ownerKey

        CoroutineScope(Dispatchers.IO).launch {
            val db = AppDatabase.getDatabase(context, ownerUidOrNull)
            val alarm = db.alarmDao().getAlarmById(alarmId)
            
            if (alarm != null) {
                // If it's a non-repeating alarm, disable it. Else reschedule.
                if (alarm.repeatDays.isEmpty()) {
                    val updated = alarm.copy(isEnabled = false)
                    db.alarmDao().updateAlarm(updated)
                    // TODO: Cloud sync this state change if logged in
                } else {
                    AlarmScheduler(context).schedule(alarm, ownerUidOrNull)
                }

                // Launch RingingActivity
                val ringingIntent = Intent(context, com.example.wakequest.ui.RingingActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra("EXTRA_ALARM_ID", alarmId)
                    putExtra("EXTRA_OWNER_KEY", ownerKey)
                }
                context.startActivity(ringingIntent)
            }
        }
    }
}
