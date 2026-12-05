package com.example.wakequest.ring

import android.content.Context
import com.example.wakequest.AlarmScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** 지금 울리고 있는 알람의 상태. 울림 서비스가 쓰고 울림 화면이 읽는다. */
data class RingState(
    val active: Boolean = false,
    val alarmId: Int = -1,
    val ownerKey: String = AlarmScheduler.OWNER_GUEST,
    val syncId: String = "",
    val alarmName: String = "",
    val missionId: String = "SHAKE",
    val snoozesUsed: Int = 0,
    val snoozeLimit: Int = 0,
    val gradualVolume: Boolean = false,
    val volumePercent: Int = 100,
    val backupAvailable: Boolean = false,
    val scanCode: String? = null
) {
    val snoozesLeft: Int get() = (snoozeLimit - snoozesUsed).coerceAtLeast(0)
}

object RingSession {
    private const val PREFS = "ring_session"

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

    // 스누즈 사용 횟수는 스누즈 동안 서비스가 내려가도 유지돼야 하므로 SharedPreferences에 둔다.
    private fun key(ownerKey: String, alarmId: Int) = "snoozes_${ownerKey}_$alarmId"

    fun snoozesUsed(context: Context, ownerKey: String, alarmId: Int): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(key(ownerKey, alarmId), 0)

    fun saveSnoozesUsed(context: Context, ownerKey: String, alarmId: Int, count: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(key(ownerKey, alarmId), count).apply()
    }

    fun clearSnoozes(context: Context, ownerKey: String, alarmId: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(key(ownerKey, alarmId)).apply()
    }
}
