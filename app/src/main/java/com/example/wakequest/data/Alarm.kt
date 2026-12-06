package com.example.wakequest.data

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity
data class Alarm(
    @PrimaryKey(autoGenerate = true) val alarmId: Int = 0,
    val alarmName : String,
    val hour : Int, // in 24 hour format
    val minute : Int,
    val isPm : Boolean,
    val repeatDays : Set<Day> = emptySet(), // list of iterated days
    val missionType : String,
    val isEnabled: Boolean = true,
    val syncId: String = java.util.UUID.randomUUID().toString(),
    val ringtoneName: String? = null,
    val ringtoneUrl: String? = null,
    val ringtoneLocalPath: String? = null,
    val scanCode: String? = null,
    // ---- DB v4 ----
    /** 울릴 때 진동도 함께 할지 (알람별) */
    @ColumnInfo(defaultValue = "1") val vibrate: Boolean = true,
    /** 미션 목표 값: 흔들기 횟수 / 걸음 수 / lux / 엎어 둘 초. 0이면 미션 기본값 */
    @ColumnInfo(defaultValue = "0") val missionTarget: Int = 0,
    /** 흔들기 감도 0=Low 1=Medium 2=High */
    @ColumnInfo(defaultValue = "1") val missionLevel: Int = 1
)
