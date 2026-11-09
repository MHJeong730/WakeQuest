package com.example.wakequest.data

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarm")
    suspend fun getAllAlarm(): List<Alarm>

    @Insert
    suspend fun addAlarm(alarm : Alarm)

    @Delete
    suspend fun deleteAlarm(alarm : Alarm)
}
