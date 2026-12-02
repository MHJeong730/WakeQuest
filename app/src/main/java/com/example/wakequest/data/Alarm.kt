package com.example.wakequest.data

import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity
data class Alarm(
    @PrimaryKey(autoGenerate = true) val alarmId: Int = 0,
    val alarmName : String = "",
    val hour : Int = 0, // in 24 hour format
    val minute : Int = 0,
    val isPm : Boolean = false,
    val repeatDays : Set<Day> = emptySet(), // list of iterated days
    val missionType : String = "",
    val isEnabled: Boolean = true
)
