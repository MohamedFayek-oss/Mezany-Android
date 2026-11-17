package com.example.mezany

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class HealthMonthRangeTest {
    @Test fun currentMonthEndsAtTodayNotMonthEnd() {
        val r = HealthMonthRange.available(YearMonth.of(2026, 11), LocalDate.of(2026, 11, 18))!!
        assertEquals(LocalDate.of(2026, 11, 1), r.from)
        assertEquals(LocalDate.of(2026, 11, 18), r.through)
    }
    @Test fun pastMonthClipsToRecentThirtyDays() {
        val r = HealthMonthRange.available(YearMonth.of(2026, 10), LocalDate.of(2026, 11, 18))!!
        assertEquals(LocalDate.of(2026, 10, 20), r.from)
        assertEquals(LocalDate.of(2026, 10, 31), r.through)
    }
    @Test fun olderMonthDoesNotPretendZeroIsObserved() {
        assertNull(HealthMonthRange.available(YearMonth.of(2026, 9), LocalDate.of(2026, 11, 18)))
    }
    @Test fun futureMonthDoesNotPretendZeroIsObserved() {
        assertNull(HealthMonthRange.available(YearMonth.of(2026, 12), LocalDate.of(2026, 11, 18)))
    }
    @Test fun leapDayAndNewYearAreHandled() {
        val leap = HealthMonthRange.available(YearMonth.of(2024, 2), LocalDate.of(2024, 2, 29))!!
        assertEquals(LocalDate.of(2024, 2, 29), leap.through)
        val jan = HealthMonthRange.available(YearMonth.of(2025, 1), LocalDate.of(2025, 1, 1))!!
        assertEquals(LocalDate.of(2025, 1, 1), jan.from)
    }
}
