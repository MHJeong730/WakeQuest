package com.example.wakequest

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** 재부팅·시간/시간대 변경 후 현재 소유자(로그인 계정 또는 게스트)의 알람을 다시 예약한다. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_TIMEZONE_CHANGED &&
            action != Intent.ACTION_TIME_CHANGED
        ) return

        val appContext = context.applicationContext
        val pendingResult = goAsync()   // 코루틴이 끝날 때까지 프로세스를 유지
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val uid = FirebaseAuth.getInstance().currentUser?.uid
                AlarmScheduler(appContext).rescheduleAll(uid)
                Log.d(TAG, "Rescheduled alarms after $action")
            } catch (e: Exception) {
                Log.w(TAG, "Reschedule failed: ${e.message}", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object { private const val TAG = "BootReceiver" }
}
