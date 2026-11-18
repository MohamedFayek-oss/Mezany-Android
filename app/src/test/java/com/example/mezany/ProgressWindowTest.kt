package com.example.mezany

import org.junit.Assert.*
import org.junit.Test

class ProgressWindowTest {
    private val days=listOf(
        ProgressPoint("2026-10-10",84.5),
        ProgressPoint("2026-11-04",83.5),
        ProgressPoint("2026-11-11",83.0),
        ProgressPoint("2026-11-17",82.5),
        ProgressPoint("2026-11-18",82.2)
    )
    @Test fun weekOnlyIncludesLastSevenCalendarDays() {
        val dates=progressWindow(days,7).map{it.date}
        assertEquals(listOf("2026-11-17","2026-11-18"),dates)
    }
    @Test fun monthPreservesGapsAndAllIsUnchanged() {
        val selected=progressWindow(days,30)
        assertEquals(4,selected.size)
        assertEquals(5,progressWindow(days,null).size)
        assertEquals(82.2,selected.last().value,0.001)
    }
    @Test fun staleDataWindowAnchorsToLatestRecordedDay() {
        val old=listOf(
            ProgressPoint("2026-01-01",90.0),ProgressPoint("2026-01-02",89.5))
        assertEquals(2,progressWindow(old,7).size)
    }
    @Test fun emptyAndBadWindow() {
        assertTrue(progressWindow(emptyList(),7).isEmpty())
        try{progressWindow(days,0);fail("Bad window accepted")}
        catch(_:IllegalArgumentException){}
    }
}
