package com.example.wakequest.data

import android.content.Context
import androidx.room3.AutoMigration
import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase

/**
 * v4: Alarm에 vibrate·missionTarget·missionLevel, WakeRecord에 missionDurationMs 추가.
 * 컬럼 추가뿐이라 AutoMigration으로 기존 알람·기록을 지우지 않고 올린다
 * (app/schemas/.../3.json 이 있어야 하며, 빌드하면 4.json 이 생긴다).
 */
@Database(
    entities = [Alarm::class, WakeRecord::class],
    version = 4,
    autoMigrations = [AutoMigration(from = 3, to = 4)]
)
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
                    ).fallbackToDestructiveMigration().build()   // v1·v2처럼 경로가 없는 아주 옛 버전만 초기화
                }
            }
        }
    }
}
