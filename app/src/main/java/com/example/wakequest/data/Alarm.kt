package com.example.wakequest.data

import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity
data class Alarm(
    @PrimaryKey(autoGenerate = true) val alarmId: Int = 0,
    val alarmName : String,
    val hour : Int,
    val minute : Int,
    val isEnabled: Boolean = true
)


//@Entity
//data class User(
//    @PrimaryKey val uid: Int,
//    @ColumnInfo(name = "first_name") val firstName: String,
//    @ColumnInfo(name = "last_name") val lastName: String
//)