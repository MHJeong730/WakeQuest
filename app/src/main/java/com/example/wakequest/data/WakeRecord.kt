package com.example.wakequest.data

import androidx.room3.ColumnInfo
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
    val snoozeCount: Int = 0,
    // ---- DB v4 ----
    /** 미션 시작(없으면 울림 시작)부터 성공까지 걸린 시간 */
    @ColumnInfo(defaultValue = "0") val missionDurationMs: Long = 0L
)
