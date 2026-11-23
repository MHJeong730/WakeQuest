package com.example.wakequest.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getIntExtra(EXTRA_ALARM_ID, -1)
        Log.d(TAG, "Alarm fired! alarmId = $alarmId")
    }

    companion object { // list of constants
        const val EXTRA_ALARM_ID = "EXTRA_ALARM_ID"
        private const val TAG = "AlarmReceiver"
    }
}