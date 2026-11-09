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

//@Dao
//interface UserDao {
//    @Query("SELECT * FROM user")
//    suspend fun getAll(): List<User>
//
//    @Query("SELECT * FROM user WHERE uid IN (:userIds)")
//    suspend fun loadAllByIds(userIds: IntArray): List<User>
//
//    @Query(
//        """
//        SELECT * FROM user
//        WHERE first_name LIKE :first AND last_name LIKE :last LIMIT 1
//        """
//    )
//    suspend fun findByName(first: String, last: String): User
//
//    @Insert
//    suspend fun insertAll(vararg users: User)
//
//    @Delete
//    suspend fun delete(user: User)
//}