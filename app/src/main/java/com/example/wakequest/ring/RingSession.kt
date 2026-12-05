package com.example.wakequest.ring

import android.content.Context
import com.example.wakequest.AlarmScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** 지금 울리고 있는 알람의 상태. 울림 서비스가 쓰고 울림·성공 화면이 읽는다. */
data class RingState(
    val active: Boolean = false,
    val alarmId: Int = -1,
    val ownerKey: String = AlarmScheduler.OWNER_GUEST,
    val syncId: String = "",
    val alarmName: String = "",
    val missionId: String = "SHAKE",
    val missionTarget: Int = 0,
    val missionLevel: Int = 1,
    val snoozesUsed: Int = 0,
    val snoozeLimit: Int = 0,
    val gradualVolume: Boolean = false,
    val volumePercent: Int = 100,
    val backupAvailable: Boolean = false,
    /** 미션 제한 시간이 지났다. 알람은 계속 울리고, 백업 미션이 바로 열린다. */
    val timedOut: Boolean = false,
    val startedAtMillis: Long = 0L,
    /** "Start mission"을 처음 누른 시각. 0이면 아직 시작 전 */
    val missionStartedAtMillis: Long = 0L,
    val scanCode: String? = null

) {
    val snoozesLeft: Int get() = (snoozeLimit - snoozesUsed).coerceAtLeast(0)

    /** 미션 시작(누르기 전이면 울림 시작)부터 now까지 걸린 시간. */
    fun missionDurationMs(now: Long = System.currentTimeMillis()): Long {
        val start = if (missionStartedAtMillis > 0L) missionStartedAtMillis else startedAtMillis
        return if (start > 0L) (now - start).coerceAtLeast(0L) else 0L
    }
}

object RingSession {
    private const val PREFS = "ring_session"
    private const val KEY_ACTIVE_OWNER = "active_owner"
    private const val KEY_ACTIVE_ALARM = "active_alarm"

    private val _state = MutableStateFlow(RingState())
    val state: StateFlow<RingState> = _state.asStateFlow()

    fun set(newState: RingState) {
        _state.value = newState
    }

    fun update(transform: (RingState) -> RingState) {
        _state.update(transform)
    }

    fun clear() {
        _state.value = RingState()
    }

    /** 미션 화면으로 처음 넘어간 시각을 남긴다 (다시 눌러도 처음 시각 유지). */
    fun markMissionStarted() {
        _state.update {
            if (it.active && it.missionStartedAtMillis == 0L) {
                it.copy(missionStartedAtMillis = System.currentTimeMillis())
            } else {
                it
            }
        }
    }

    // 스누즈 사용 횟수는 스누즈 동안 서비스가 내려가도 유지돼야 하므로 SharedPreferences에 둔다.
    private fun key(ownerKey: String, alarmId: Int) = "snoozes_${ownerKey}_$alarmId"

    fun snoozesUsed(context: Context, ownerKey: String, alarmId: Int): Int =
        prefs(context).getInt(key(ownerKey, alarmId), 0)

    fun saveSnoozesUsed(context: Context, ownerKey: String, alarmId: Int, count: Int) {
        prefs(context).edit().putInt(key(ownerKey, alarmId), count).apply()
    }

    fun clearSnoozes(context: Context, ownerKey: String, alarmId: Int) {
        prefs(context).edit().remove(key(ownerKey, alarmId)).apply()
    }

    // 울리는 중인 알람. 프로세스가 죽거나 재부팅되면 이 값으로 다시 울린다 ("스누즈 외에는 꺼지지 않음").
    fun saveActive(context: Context, ownerKey: String, alarmId: Int) {
        prefs(context).edit().putString(KEY_ACTIVE_OWNER, ownerKey).putInt(KEY_ACTIVE_ALARM, alarmId).apply()
    }

    fun clearActive(context: Context) {
        prefs(context).edit().remove(KEY_ACTIVE_OWNER).remove(KEY_ACTIVE_ALARM).apply()
    }

    /** (ownerKey, alarmId). 저장된 게 없으면 null */
    fun savedActive(context: Context): Pair<String, Int>? {
        val p = prefs(context)
        val owner = p.getString(KEY_ACTIVE_OWNER, null) ?: return null
        val alarmId = p.getInt(KEY_ACTIVE_ALARM, -1)
        return if (alarmId == -1) null else owner to alarmId
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
