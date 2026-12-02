package com.example.wakequest.data

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity(indices = [Index(value = ["wakeTimeMillis"], unique = true)])
data class WakeRecord(
    @PrimaryKey(autoGenerate = true) val recordId: Int = 0,
    val wakeTimeMillis: Long = System.currentTimeMillis(),
    val alarmSyncId: String = "",
    val missionType: String = "Shake",
    val isSuccess: Boolean = true,
    val snoozeCount: Int = 0
)
