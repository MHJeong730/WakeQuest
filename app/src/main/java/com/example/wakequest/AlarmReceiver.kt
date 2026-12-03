package com.example.wakequest

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.wakequest.data.AppDatabase
import com.example.wakequest.data.SyncRepository
import com.example.wakequest.ring.AlarmRingService
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * AlarmManager가 깨우면: 알람 확인 → 울림 서비스 시작 → 다음 회차 처리.
 * 화면은 서비스의 풀스크린 알림이 띄운다 (백그라운드에서 startActivity를 직접 호출하지 않는다).
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)
        val ownerKey = intent.getStringExtra(AlarmScheduler.EXTRA_OWNER_KEY) ?: return
        val isSnooze = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_SNOOZE, false)
        if (alarmId == -1) return

        val appContext = context.applicationContext
        val pendingResult = goAsync()   // onReceive가 끝나도 아래 작업이 끝날 때까지 프로세스를 유지
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                handle(appContext, alarmId, ownerKey, isSnooze)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to handle alarm $alarmId", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handle(context: Context, alarmId: Int, ownerKey: String, isSnooze: Boolean) {
        val ownerUid = AlarmScheduler.ownerUid(ownerKey)
        val dao = AppDatabase.getDatabase(context, ownerUid).alarmDao()
        val alarm = dao.getAlarmById(alarmId)
        if (alarm == null) {
            Log.w(TAG, "Alarm $alarmId ($ownerKey) no longer exists")
            return
        }
        if (!isSnooze && !alarm.isEnabled) {
            Log.w(TAG, "Alarm $alarmId is disabled; ignoring")
            return
        }
        Log.d(TAG, "Alarm triggered: $alarmId ($ownerKey), snooze=$isSnooze")

        // 1. 소리부터 시작한다 (다음 처리나 클라우드 반영이 늦어도 알람은 제시간에 울려야 함).
        AlarmRingService.start(context, alarm, ownerKey, isSnooze)

        // 2. 다음 회차 (스누즈 재울림이면 건너뜀)
        if (isSnooze) return
        if (alarm.repeatDays.isEmpty()) {
            val disabled = alarm.copy(isEnabled = false)
            dao.updateAlarm(disabled)
            // 클라우드에도 반영해야 다음 동기화에서 다시 켜지지 않는다.
            if (ownerUid != null && ownerUid == FirebaseAuth.getInstance().currentUser?.uid) {
                SyncRepository(context).uploadAlarm(disabled)
            }
        } else {
            AlarmScheduler(context).schedule(alarm, ownerUid)
        }
    }

    companion object { private const val TAG = "AlarmReceiver" }
}
