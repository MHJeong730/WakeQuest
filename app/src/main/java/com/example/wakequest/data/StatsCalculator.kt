package com.example.wakequest.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

data class DailyMissionTime(val date: LocalDate, val seconds: Int)

data class MissionCount(val missionId: String, val count: Int)

data class StatsSnapshot(
    val streakDays: Int,
    val totalWakeups: Int,
    val favoriteMissionId: String?,
    val averageWakeMinuteOfDay: Int?,   // 0..1439, 기록 없으면 null
    val snoozeRatePercent: Int,         // 0..100
    val activeDaysThisWeek: Set<DayOfWeek>,
    /** 성공 기록 중 미션 시간이 있는 것들의 평균(초). 없으면 null */
    val averageMissionSeconds: Int? = null,
    /** 오늘 포함 최근 7일(오래된 날 → 오늘)의 하루 평균 미션 시간(초). 기록 없는 날은 0 */
    val dailyMissionSeconds: List<DailyMissionTime> = emptyList(),
    /** 미션별 성공 횟수 (많은 순, 같으면 ID순) */
    val missionsByType: List<MissionCount> = emptyList()
)

/** 기상 기록 → 스탯 (Android 의존 없음, 단위 테스트 대상). */
object StatsCalculator {

    fun calculate(records: List<WakeRecord>, now: ZonedDateTime): StatsSnapshot {
        val zone = now.zone
        val successes = records.filter { it.isSuccess }
        val successDates: Set<LocalDate> = successes.map { dateOf(it, zone) }.toSet()

        // 연속 일수: 오늘(오늘 기록이 아직 없으면 어제)부터 거꾸로, 성공 기록이 있는 날이 이어진 수
        val today = now.toLocalDate()
        var day = if (today in successDates) today else today.minusDays(1)
        var streak = 0
        while (day in successDates) {
            streak++
            day = day.minusDays(1)
        }

        // 이번 주(월~일)에 성공 기록이 있는 요일
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val weekEnd = weekStart.plusDays(6)
        val activeDays = successDates
            .filter { !it.isBefore(weekStart) && !it.isAfter(weekEnd) }
            .map { it.dayOfWeek }
            .toSet()

        // 미션별 성공 횟수 (옛 기록의 "Shake"도 SHAKE로)
        val byType = successes
            .groupingBy { it.missionType.uppercase() }
            .eachCount()
            .map { MissionCount(it.key, it.value) }
            .sortedWith(compareByDescending<MissionCount> { it.count }.thenBy { it.missionId })
        val favorite = byType.firstOrNull()?.missionId

        val averageMinute = if (successes.isEmpty()) {
            null
        } else {
            successes.map {
                val time = Instant.ofEpochMilli(it.wakeTimeMillis).atZone(zone)
                time.hour * 60 + time.minute
            }.average().roundToInt()
        }

        val snoozeRate = if (records.isEmpty()) {
            0
        } else {
            (records.count { it.snoozeCount > 0 } * 100.0 / records.size).roundToInt()
        }

        // 미션 시간: v4 이전 기록은 0이라 제외한다.
        val timed = successes.filter { it.missionDurationMs > 0L }
        val averageMissionSeconds = averageSeconds(timed)
        val daily = (6 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            DailyMissionTime(date, averageSeconds(timed.filter { dateOf(it, zone) == date }) ?: 0)
        }

        return StatsSnapshot(
            streakDays = streak,
            totalWakeups = successes.size,
            favoriteMissionId = favorite,
            averageWakeMinuteOfDay = averageMinute,
            snoozeRatePercent = snoozeRate,
            activeDaysThisWeek = activeDays,
            averageMissionSeconds = averageMissionSeconds,
            dailyMissionSeconds = daily,
            missionsByType = byType
        )
    }

    private fun dateOf(record: WakeRecord, zone: ZoneId): LocalDate =
        Instant.ofEpochMilli(record.wakeTimeMillis).atZone(zone).toLocalDate()

    private fun averageSeconds(records: List<WakeRecord>): Int? =
        if (records.isEmpty()) null else (records.map { it.missionDurationMs }.average() / 1000.0).roundToInt()
}
