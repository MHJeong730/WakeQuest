package com.example.wakequest.data

import androidx.room3.ColumnTypeConverter


class DayTypeConverter {
    @ColumnTypeConverter
    fun fromDaySet(days: Set<Day>?): Int {
        if (days.isNullOrEmpty()) return 0
        return Day.toBitmask(days)
    }

    @ColumnTypeConverter
    fun toDaySet(mask: Int): Set<Day> {
        if (mask == 0) return emptySet()
        return Day.fromBitmask(mask)
    }
}