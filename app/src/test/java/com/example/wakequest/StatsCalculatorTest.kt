package com.example.wakequest

import com.example.wakequest.data.StatsCalculator
import com.example.wakequest.data.WakeRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

class StatsCalculatorTest {

    private val zone: ZoneId = ZoneId.of("Asia/Seoul")
    private val now: ZonedDateTime = ZonedDateTime.of(LocalDateTime.of(2026, 12, 2, 9, 0), zone) // 수요일

    private fun record(
        month: Int, day: Int, hour: Int, minute: Int,
        mission: String = "SHAKE", success: Boolean = true, snooze: Int = 0
    ) = WakeRecord(
        wakeTimeMillis = ZonedDateTime.of(LocalDateTime.of(2026, month, day, hour, minute), zone)
            .toInstant().toEpochMilli(),
        missionType = mission,
        isSuccess = success,
        snoozeCount = snooze
    )

    @Test
    fun emptyRecords_giveEmptyStats() {
        val s = StatsCalculator.calculate(emptyList(), now)
        assertEquals(0, s.streakDays)
        assertEquals(0, s.totalWakeups)
        assertNull(s.favoriteMissionId)
        assertNull(s.averageWakeMinuteOfDay)
        assertEquals(0, s.snoozeRatePercent)
        assertEquals(emptySet<DayOfWeek>(), s.activeDaysThisWeek)
    }

    @Test
    fun streak_countsTodayAndYesterday() {
        val s = StatsCalculator.calculate(listOf(record(12, 2, 7, 0), record(12, 1, 7, 0)), now)
        assertEquals(2, s.streakDays)
    }

    @Test
    fun streak_startsFromYesterday_whenNoRecordToday() {
        val s = StatsCalculator.calculate(listOf(record(12, 1, 7, 0), record(11, 30, 7, 0)), now)
        assertEquals(2, s.streakDays)
    }

    @Test
    fun streak_breaksOnMissingDay() {
        val s = StatsCalculator.calculate(listOf(record(12, 2, 7, 0), record(11, 30, 7, 0)), now)
        assertEquals(1, s.streakDays)
    }

    @Test
    fun failedRecords_doNotCountAsWakeups() {
        val s = StatsCalculator.calculate(listOf(record(12, 2, 7, 0, success = false), record(12, 1, 7, 0)), now)
        assertEquals(1, s.totalWakeups)
        assertEquals(1, s.streakDays)
    }

    @Test
    fun snoozeRate_isShareOfSnoozedRecords_andNeverAbove100() {
        val records = listOf(
            record(12, 2, 7, 0, snooze = 3),
            record(12, 1, 7, 0),
            record(11, 30, 7, 0),
            record(11, 29, 7, 0)
        )
        assertEquals(25, StatsCalculator.calculate(records, now).snoozeRatePercent)
    }

    @Test
    fun averageWakeTime_isInMinutesOfDay() {
        val s = StatsCalculator.calculate(listOf(record(12, 2, 6, 0), record(12, 1, 7, 0)), now)
        assertEquals(6 * 60 + 30, s.averageWakeMinuteOfDay)
    }

    @Test
    fun week_includesOnlyMondayToSundayOfCurrentWeek() {
        val records = listOf(record(11, 29, 7, 0), record(11, 30, 7, 0), record(12, 2, 7, 0)) // 일(지난주), 월, 수
        val s = StatsCalculator.calculate(records, now)
        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), s.activeDaysThisWeek)
    }

    @Test
    fun favoriteMission_ignoresCaseOfLegacyIds() {
        val records = listOf(
            record(12, 2, 7, 0, mission = "Shake"),
            record(12, 1, 7, 0, mission = "SHAKE"),
            record(11, 30, 7, 0, mission = "FLIP")
        )
        assertEquals("SHAKE", StatsCalculator.calculate(records, now).favoriteMissionId)
    }
}
