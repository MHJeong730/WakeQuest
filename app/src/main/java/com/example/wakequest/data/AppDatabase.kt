package com.example.wakequest.data

import android.content.Context
import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase

@Database(entities = [Alarm::class, WakeRecord::class], version = 2)
@ColumnTypeConverters(DayTypeConverter::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao
    abstract fun wakeRecordDao(): WakeRecordDao

    companion object {
        private val INSTANCES = java.util.concurrent.ConcurrentHashMap<String, AppDatabase>()

        fun getDatabase(context: Context, userId: String? = null): AppDatabase {
            val dbName = if (userId.isNullOrEmpty()) "wakequest_db" else "wakequest_db_$userId"
            return INSTANCES.getOrPut(dbName) {
                synchronized(this) {
                    Room.databaseBuilder(
                        context.applicationContext,
                        AppDatabase::class.java,
                        dbName
                    ).fallbackToDestructiveMigration().build()
                }
            }
        }
    }
}

