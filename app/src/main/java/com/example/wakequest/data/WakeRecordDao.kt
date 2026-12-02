package com.example.wakequest.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query

@Dao
interface WakeRecordDao {
    @Query("SELECT * FROM WakeRecord ORDER BY wakeTimeMillis DESC")
    suspend fun getAllRecords(): List<WakeRecord>

    @Query("SELECT COUNT(*) FROM WakeRecord WHERE isSuccess = 1")
    suspend fun getTotalWakeups(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addRecord(record: WakeRecord)
}
