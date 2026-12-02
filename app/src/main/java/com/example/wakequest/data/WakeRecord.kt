package com.example.wakequest.data

import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity
data class WakeRecord(
    @PrimaryKey(autoGenerate = true) val recordId: Int = 0,
    val wakeTimeMillis: Long = System.currentTimeMillis(),
    val alarmId: Int = 0,
    val missionType: String = "Shake",
    val isSuccess: Boolean = true,
    val snoozeCount: Int = 0
)
