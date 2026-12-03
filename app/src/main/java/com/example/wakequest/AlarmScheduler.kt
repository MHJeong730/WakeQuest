package com.example.wakequest

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import com.example.wakequest.data.Alarm
import com.example.wakequest.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** AlarmManager 예약·취소. 정규 알람과 스누즈는 data URI(alarm/snooze)로 구분한다. */
class AlarmScheduler(context: Context) {

    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExact(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    /** 활성 알람이면 다음 울림을 예약하고, 비활성이면 취소한다. 정확한 알람 권한이 없으면 false. */
    fun schedule(alarm: Alarm, ownerUidOrNull: String?): Boolean {
        if (!alarm.isEnabled) {
            cancel(alarm, ownerUidOrNull)
            return true
        }
        if (!canScheduleExact()) {
            Log.w(TAG, "Exact alarm permission missing; alarm ${alarm.alarmId} not scheduled")
            return false
        }
        val key = ownerKey(ownerUidOrNull)
        val target = AlarmTimeCalculator.calculateNextAlarmTime(alarm.hour, alarm.minute, alarm.repeatDays)
        setAlarmClock(target.toInstant().toEpochMilli(), operation(alarm.alarmId, key, isSnooze = false))
        Log.d(TAG, "Scheduled alarm ${alarm.alarmId} ($key) for $target")
        return true
    }

    /** 지금부터 minutes분 뒤에 같은 알람을 한 번 더 울린다. */
    fun scheduleSnooze(alarmId: Int, ownerKey: String, minutes: Int): Boolean {
        if (!canScheduleExact()) return false
        val triggerAt = System.currentTimeMillis() + minutes * 60_000L
        setAlarmClock(triggerAt, operation(alarmId, ownerKey, isSnooze = true))
        Log.d(TAG, "Snoozed alarm $alarmId ($ownerKey) for $minutes min")
        return true
    }

    /**
     * 울리던 알람이 끊겼을 때(프로세스 종료·재부팅) 또는 다른 알람이 울리는 중일 때 delayMs 뒤에 다시 울린다.
     * 스누즈 경로(isSnooze = true)를 쓰므로 다음 회차 계산·한 번짜리 알람 끄기는 다시 하지 않는다.
     */
    fun scheduleResume(alarmId: Int, ownerKey: String, delayMs: Long): Boolean {
        if (!canScheduleExact()) return false
        setAlarmClock(System.currentTimeMillis() + delayMs, operation(alarmId, ownerKey, isSnooze = true))
        Log.d(TAG, "Resume alarm $alarmId ($ownerKey) in $delayMs ms")
        return true
    }

    /** scheduleResume으로 걸어 둔 예약만 취소한다 (정규 예약은 그대로). */
    fun cancelResume(alarmId: Int, ownerKey: String) {
        val pending = PendingIntent.getBroadcast(
            appContext,
            alarmId,
            alarmIntent(alarmId, ownerKey, isSnooze = true),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pending)
        pending.cancel()
    }

    /** 정규 예약과 대기 중인 스누즈를 모두 취소한다. */
    fun cancel(alarm: Alarm, ownerUidOrNull: String?) {
        val key = ownerKey(ownerUidOrNull)
        for (isSnooze in listOf(false, true)) {
            val pending = PendingIntent.getBroadcast(
                appContext,
                alarm.alarmId,
                alarmIntent(alarm.alarmId, key, isSnooze),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pending != null) {
                alarmManager.cancel(pending)
                pending.cancel()
            }
        }
        Log.d(TAG, "Cancelled alarm ${alarm.alarmId} ($key)")
    }

    /** 해당 소유자의 모든 알람을 DB 상태대로 다시 예약/취소한다. 하나라도 권한 때문에 실패하면 false. */
    suspend fun rescheduleAll(ownerUidOrNull: String?): Boolean = withContext(Dispatchers.IO) {
        var allScheduled = true
        AppDatabase.getDatabase(appContext, ownerUidOrNull).alarmDao().getAllAlarm().forEach { alarm ->
            if (!schedule(alarm, ownerUidOrNull)) allScheduled = false
        }
        allScheduled
    }

    suspend fun cancelAll(ownerUidOrNull: String?) {
        withContext(Dispatchers.IO) {
            AppDatabase.getDatabase(appContext, ownerUidOrNull).alarmDao().getAllAlarm()
                .forEach { cancel(it, ownerUidOrNull) }
        }
    }

    private fun setAlarmClock(triggerAtMillis: Long, operation: PendingIntent) {
        val showIntent = PendingIntent.getActivity(
            appContext, 0, Intent(appContext, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent), operation)
    }

    private fun operation(alarmId: Int, ownerKey: String, isSnooze: Boolean): PendingIntent =
        PendingIntent.getBroadcast(
            appContext,
            alarmId,
            alarmIntent(alarmId, ownerKey, isSnooze),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun alarmIntent(alarmId: Int, ownerKey: String, isSnooze: Boolean): Intent =
        Intent(appContext, AlarmReceiver::class.java).apply {
            data = Uri.parse("wakequest://${if (isSnooze) "snooze" else "alarm"}/$ownerKey/$alarmId")
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_OWNER_KEY, ownerKey)
            putExtra(EXTRA_IS_SNOOZE, isSnooze)
        }

    companion object {
        private const val TAG = "AlarmScheduler"
        const val EXTRA_ALARM_ID = "EXTRA_ALARM_ID"
        const val EXTRA_OWNER_KEY = "EXTRA_OWNER_KEY"
        const val EXTRA_IS_SNOOZE = "EXTRA_IS_SNOOZE"
        const val OWNER_GUEST = "guest"

        fun ownerKey(uid: String?): String = uid ?: OWNER_GUEST
        fun ownerUid(ownerKey: String): String? = if (ownerKey == OWNER_GUEST) null else ownerKey
    }
}
