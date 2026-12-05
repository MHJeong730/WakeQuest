package com.example.wakequest

import com.example.wakequest.data.MissionCount
import com.example.wakequest.data.StatsCalculator
import com.example.wakequest.data.WakeRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

class StatsCalculatorTest {

    private val zone: ZoneId = ZoneId.of("Asia/Seoul")
    private val now: ZonedDateTime = ZonedDateTime.of(LocalDateTime.of(2026, 12, 2, 9, 0), zone) // 수요일

    private fun record(
        month: Int, day: Int, hour: Int, minute: Int,
        mission: String = "SHAKE", success: Boolean = true, snooze: Int = 0, durationMs: Long = 0L
    ) = WakeRecord(
        wakeTimeMillis = ZonedDateTime.of(LocalDateTime.of(2026, month, day, hour, minute), zone)
            .toInstant().toEpochMilli(),
        missionType = mission,
        isSuccess = success,
        snoozeCount = snooze,
        missionDurationMs = durationMs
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
        assertNull(s.averageMissionSeconds)
        assertEquals(List(7) { 0 }, s.dailyMissionSeconds.map { it.seconds })
        assertEquals(emptyList<MissionCount>(), s.missionsByType)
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

    // ---- v5 ----

    @Test
    fun averageMissionTime_ignoresRecordsWithoutDuration() {
        val records = listOf(
            record(12, 2, 7, 0, durationMs = 30_000L),
            record(12, 1, 7, 0, durationMs = 60_000L),
            record(11, 30, 7, 0)   // v4 이전 기록 (0)
        )
        assertEquals(45, StatsCalculator.calculate(records, now).averageMissionSeconds)
    }

    @Test
    fun averageMissionTime_ignoresFailedRecords() {
        val records = listOf(
            record(12, 2, 7, 0, durationMs = 20_000L),
            record(12, 1, 7, 0, success = false, durationMs = 600_000L)
        )
        assertEquals(20, StatsCalculator.calculate(records, now).averageMissionSeconds)
    }

    @Test
    fun dailyMissionTime_coversLast7Days_oldestFirst() {
        val records = listOf(
            record(12, 2, 7, 0, durationMs = 40_000L),
            record(12, 2, 8, 0, durationMs = 20_000L),   // 같은 날 두 번 → 평균 30
            record(11, 30, 7, 0, durationMs = 60_000L),
            record(11, 25, 7, 0, durationMs = 90_000L)   // 7일 밖
        )
        val daily = StatsCalculator.calculate(records, now).dailyMissionSeconds
        assertEquals(LocalDate.of(2026, 11, 26), daily.first().date)
        assertEquals(LocalDate.of(2026, 12, 2), daily.last().date)
        assertEquals(listOf(0, 0, 0, 0, 60, 0, 30), daily.map { it.seconds })
    }

    @Test
    fun missionsByType_countsSuccessesOnly_sortedByCount() {
        val records = listOf(
            record(12, 2, 7, 0, mission = "Shake"),
            record(12, 1, 7, 0, mission = "SHAKE"),
            record(11, 30, 7, 0, mission = "FLIP"),
            record(11, 29, 7, 0, mission = "WALK"),
            record(11, 28, 7, 0, mission = "WALK"),
            record(11, 27, 7, 0, mission = "WALK"),
            record(11, 26, 7, 0, mission = "LIGHT", success = false)
        )
        assertEquals(
            listOf(MissionCount("WALK", 3), MissionCount("SHAKE", 2), MissionCount("FLIP", 1)),
            StatsCalculator.calculate(records, now).missionsByType
        )
    }

    @Test
    fun missionsByType_tieIsBrokenById() {
        val records = listOf(record(12, 2, 7, 0, mission = "WALK"), record(12, 1, 7, 0, mission = "FLIP"))
        val s = StatsCalculator.calculate(records, now)
        assertEquals(listOf("FLIP", "WALK"), s.missionsByType.map { it.missionId })
        assertEquals("FLIP", s.favoriteMissionId)
    }
}
