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
    val ringtoneName: String? = null, // alarm sound name. null if user did not select custom ringtone
    val ringtoneUrl: String? = null // alarm sound url. null if user did not select custom ringtone
)
