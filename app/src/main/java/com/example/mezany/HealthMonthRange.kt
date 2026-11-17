package com.example.mezany

import java.time.LocalDate
import java.time.YearMonth

/** Conservatively report only the recent 30 calendar days without requesting
 * historical Health Connect access. Never present clipped totals as a full month.
 */
internal data class HealthMonthRange(val from: LocalDate, val through: LocalDate) {
    companion object {
        fun available(month: YearMonth, today: LocalDate): HealthMonthRange? {
            val from = maxOf(month.atDay(1), today.minusDays(29))
            val through = minOf(month.atEndOfMonth(), today)
            return if (through.isBefore(from)) null else HealthMonthRange(from, through)
        }
    }
}
