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

    @Insert(onConflict = androidx.room3.OnConflictStrategy.REPLACE)
    suspend fun addAlarm(alarm : Alarm)

    @Update
    suspend fun updateAlarm(alarm: Alarm)

    @Delete
    suspend fun deleteAlarm(alarm : Alarm)
}
