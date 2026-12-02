package com.example.wakequest.data

import com.google.firebase.firestore.PropertyName

data class AlarmDto(
    var docId: String = "",
    var alarmName: String = "",
    var hour: Int = 0,
    var minute: Int = 0,
    @get:PropertyName("isPm") @set:PropertyName("isPm") var isPm: Boolean = false,
    var repeatDays: List<String> = emptyList(),
    var missionType: String = "",
    @get:PropertyName("isEnabled") @set:PropertyName("isEnabled") var isEnabled: Boolean = true,
    var updatedAt: Long = System.currentTimeMillis()
) {
    fun toAlarm(localId: Int = 0): Alarm {
        val daysSet = repeatDays.mapNotNull { dayName ->
            try { Day.valueOf(dayName) } catch (e: Exception) { null }
        }.toSet()

        return Alarm(
            alarmId = localId,
            alarmName = alarmName,
            hour = hour,
            minute = minute,
            isPm = isPm,
            repeatDays = daysSet,
            missionType = missionType,
            isEnabled = isEnabled
        )
    }

    companion object {
        fun fromAlarm(alarm: Alarm, docId: String = alarm.alarmId.toString()): AlarmDto {
            return AlarmDto(
                docId = docId,
                alarmName = alarm.alarmName,
                hour = alarm.hour,
                minute = alarm.minute,
                isPm = alarm.isPm,
                repeatDays = alarm.repeatDays.map { it.name },
                missionType = alarm.missionType,
                isEnabled = alarm.isEnabled,
                updatedAt = System.currentTimeMillis()
            )
        }
    }
}
