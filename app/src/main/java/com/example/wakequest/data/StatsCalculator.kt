package com.example.wakequest.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

data class StatsSnapshot(
    val streakDays: Int,
    val totalWakeups: Int,
    val favoriteMissionId: String?,
    val averageWakeMinuteOfDay: Int?,   // 0..1439, 기록 없으면 null
    val snoozeRatePercent: Int,         // 0..100
    val activeDaysThisWeek: Set<DayOfWeek>
)

/** 기상 기록 → 스탯 (Android 의존 없음, 단위 테스트 대상). */
object StatsCalculator {

    fun calculate(records: List<WakeRecord>, now: ZonedDateTime): StatsSnapshot {
        val zone = now.zone
        val successes = records.filter { it.isSuccess }
        val successDates: Set<LocalDate> = successes
            .map { Instant.ofEpochMilli(it.wakeTimeMillis).atZone(zone).toLocalDate() }
            .toSet()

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

        val favorite = successes
            .groupingBy { it.missionType.uppercase() }   // 옛 기록의 "Shake"도 SHAKE로
            .eachCount()
            .maxByOrNull { it.value }
            ?.key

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

        return StatsSnapshot(streak, successes.size, favorite, averageMinute, snoozeRate, activeDays)
    }
}
