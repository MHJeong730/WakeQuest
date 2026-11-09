package com.example.wakequest.data

import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.ColumnTypeConverters

@Database(entities = [Alarm::class], version = 1)
@ColumnTypeConverters(DayTypeConverter::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao
}


