package com.example.wakequest.data

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarm")
    suspend fun getAllAlarm(): List<Alarm>

    // bring single Alarm using AlarmId (used when alarm rings)
    @Query("SELECT * FROM alarm WHERE alarmId = :id")
    suspend fun getAlarmById(id: Int): Alarm?

    // 클라우드 문서(syncId)와 로컬 행을 맞출 때 사용
    @Query("SELECT * FROM alarm WHERE syncId = :syncId LIMIT 1")
    suspend fun getAlarmBySyncId(syncId: String): Alarm?

    /** 새로 만든 행의 alarmId를 돌려준다. */
    @Insert
    suspend fun addAlarm(alarm: Alarm): Long

    @Update
    suspend fun updateAlarm(alarm: Alarm)

    @Delete
    suspend fun deleteAlarm(alarm: Alarm)

    @Query("UPDATE alarm SET ringtoneLocalPath = :path WHERE alarmId = :id")
    suspend fun updateRingtoneLocalPath(id: Int, path: String?)
}
