package com.example.wakequest

import com.example.wakequest.data.Day
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

class AlarmTimeCalculatorTest {

    @Test
    fun testAlarmTime_NoRepeat_LaterToday() {
        val now = ZonedDateTime.of(LocalDateTime.of(2026, 12, 1, 10, 0), ZoneId.systemDefault())
        val alarmTime = AlarmTimeCalculator.calculateNextAlarmTime(15, 30, emptySet(), now)
        assertEquals(ZonedDateTime.of(LocalDateTime.of(2026, 12, 1, 15, 30), ZoneId.systemDefault()).toEpochSecond(), alarmTime.toEpochSecond())
    }

    @Test
    fun testAlarmTime_NoRepeat_EarlierToday() {
        val now = ZonedDateTime.of(LocalDateTime.of(2026, 12, 1, 10, 0), ZoneId.systemDefault())
        val alarmTime = AlarmTimeCalculator.calculateNextAlarmTime(8, 30, emptySet(), now)
        assertEquals(ZonedDateTime.of(LocalDateTime.of(2026, 12, 2, 8, 30), ZoneId.systemDefault()).toEpochSecond(), alarmTime.toEpochSecond())
    }

    @Test
    fun testAlarmTime_NoRepeat_SameMinute_MovesToNextDay() {
        val now = ZonedDateTime.of(LocalDateTime.of(2026, 12, 1, 10, 0, 30), ZoneId.systemDefault())
        val alarmTime = AlarmTimeCalculator.calculateNextAlarmTime(10, 0, emptySet(), now)
        assertEquals(ZonedDateTime.of(LocalDateTime.of(2026, 12, 2, 10, 0), ZoneId.systemDefault()).toEpochSecond(), alarmTime.toEpochSecond())
    }

    @Test
    fun testAlarmTime_Repeat_LaterToday() {
        val now = ZonedDateTime.of(LocalDateTime.of(2026, 12, 1, 10, 0), ZoneId.systemDefault()) // Tuesday
        val repeatDays = setOf(Day.TUESDAY, Day.THURSDAY)
        val alarmTime = AlarmTimeCalculator.calculateNextAlarmTime(15, 30, repeatDays, now)
        assertEquals(ZonedDateTime.of(LocalDateTime.of(2026, 12, 1, 15, 30), ZoneId.systemDefault()).toEpochSecond(), alarmTime.toEpochSecond())
    }

    @Test
    fun testAlarmTime_Repeat_EarlierToday_MovesToNextDay() {
        val now = ZonedDateTime.of(LocalDateTime.of(2026, 12, 1, 10, 0), ZoneId.systemDefault()) // Tuesday
        val repeatDays = setOf(Day.TUESDAY, Day.THURSDAY)
        val alarmTime = AlarmTimeCalculator.calculateNextAlarmTime(8, 30, repeatDays, now)
        assertEquals(ZonedDateTime.of(LocalDateTime.of(2026, 12, 3, 8, 30), ZoneId.systemDefault()).toEpochSecond(), alarmTime.toEpochSecond()) // Thursday
    }
}
