package com.example.wakequest.data

import java.time.DayOfWeek

enum class Day(
    val dayOfWeek: DayOfWeek,
    val label: String,
    val bit: Int // 2의 거듭제곱 비트 값
) {
    MONDAY(DayOfWeek.MONDAY, "Monday", 1 shl 0),    // 1 (0000001)
    TUESDAY(DayOfWeek.TUESDAY, "Tuesday", 1 shl 1),   // 2 (0000010)
    WEDNESDAY(DayOfWeek.WEDNESDAY, "Wednesday", 1 shl 2), // 4 (0000100)
    THURSDAY(DayOfWeek.THURSDAY, "Thursday", 1 shl 3),  // 8 (0001000)
    FRIDAY(DayOfWeek.FRIDAY, "Friday", 1 shl 4),    // 16 (0010000)
    SATURDAY(DayOfWeek.SATURDAY, "Saturday", 1 shl 5),  // 32 (0100000)
    SUNDAY(DayOfWeek.SUNDAY, "Sunday", 1 shl 6);    // 64 (1000000)

    // since room cannot store DayOfWeek, so we have to convert it into Integer
    companion object {
        // convert Integer bitmask number into Set<Day>
        fun fromBitmask(mask: Int): Set<Day> {
            return entries.filter { (mask and it.bit) != 0 }.toSet()
        }

        // Set<Day>를 Integer 비트마스크 숫자로 변환
        // convert Set<Day> into Integer bitmask number
        fun toBitmask(days: Set<Day>): Int {
            return days.fold(0) { acc, day -> acc or day.bit }
        }
    }
}