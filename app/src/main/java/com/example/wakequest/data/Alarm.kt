package com.example.wakequest.data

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
    val scanCode: String? = null
)
