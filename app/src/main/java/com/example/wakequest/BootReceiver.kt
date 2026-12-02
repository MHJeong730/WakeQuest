package com.example.wakequest

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.auth.FirebaseAuth

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || 
            intent.action == Intent.ACTION_TIMEZONE_CHANGED || 
            intent.action == Intent.ACTION_TIME_CHANGED) {
            
            Log.d("BootReceiver", "Re-scheduling all alarms after boot/time change")
            
            val auth = FirebaseAuth.getInstance()
            val ownerUid = auth.currentUser?.uid
            
            AlarmScheduler(context).rescheduleAll(ownerUid)
        }
    }
}
