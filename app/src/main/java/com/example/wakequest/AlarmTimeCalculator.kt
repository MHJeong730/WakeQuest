package com.example.wakequest

import com.example.wakequest.data.Day
import java.time.DayOfWeek
import java.time.Duration
import java.time.ZonedDateTime

object AlarmTimeCalculator {

    /**
     * Calculates the next absolute time an alarm should ring.
     * Pure function for easy testing.
     */
    fun calculateNextAlarmTime(
        hour24: Int,
        minute: Int,
        repeatDays: Set<Day>,
        now: ZonedDateTime = ZonedDateTime.now()
    ): ZonedDateTime {
        var candidate = now.withHour(hour24).withMinute(minute).withSecond(0).withNano(0)

        if (repeatDays.isEmpty()) {
            // No repeat: if it's strictly in the future today, ring today. Else tomorrow.
            if (!candidate.isAfter(now)) {
                candidate = candidate.plusDays(1)
            }
            return candidate
        }

        // Repeat: find the next day that is in repeatDays AND strictly after 'now'
        for (i in 0..7) {
            val checkTime = candidate.plusDays(i.toLong())
            val dayOfWeek = checkTime.dayOfWeek
            
            // Map java.time.DayOfWeek to our custom Day enum
            val mappedDay = when (dayOfWeek) {
                DayOfWeek.MONDAY -> Day.MONDAY
                DayOfWeek.TUESDAY -> Day.TUESDAY
                DayOfWeek.WEDNESDAY -> Day.WEDNESDAY
                DayOfWeek.THURSDAY -> Day.THURSDAY
                DayOfWeek.FRIDAY -> Day.FRIDAY
                DayOfWeek.SATURDAY -> Day.SATURDAY
                DayOfWeek.SUNDAY -> Day.SUNDAY
            }

            if (repeatDays.contains(mappedDay) && checkTime.isAfter(now)) {
                return checkTime
            }
        }

        // Fallback (should theoretically never be reached if repeatDays is not empty)
        return candidate.plusDays(1)
    }

    /**
     * Formats the duration between now and the target alarm time into a human-readable string.
     */
    fun formatRemainingTime(targetTime: ZonedDateTime, now: ZonedDateTime = ZonedDateTime.now()): String {
        if (!targetTime.isAfter(now)) return "Rings in less than 1 minute"

        val duration = Duration.between(now, targetTime)
        val days = duration.toDays()
        val hours = duration.toHours() % 24
        val minutes = duration.toMinutes() % 60

        val parts = mutableListOf<String>()
        if (days > 0) parts.add("$days day${if (days > 1) "s" else ""}")
        if (hours > 0) parts.add("$hours hour${if (hours > 1) "s" else ""}")
        if (minutes > 0) parts.add("$minutes min${if (minutes > 1) "s" else ""}")
        
        if (parts.isEmpty()) return "Rings in less than 1 minute"

        return "Rings in ${parts.joinToString(" ")}"
    }
}
