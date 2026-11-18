package com.example.mezany

import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.LocalTime

class BodyProgressTest {
    private val manual=listOf(
        Measurement(1,"2026-11-16",83.0,28.0,98.0,100.0,null,null,null,null),
        Measurement(2,"2026-11-18",82.5,27.8,96.0,99.0,null,null,null,null)
    )
    @Test fun sortedManualWaistProgressHasNoFatClaims() {
        val d=bodyProgressHistory("waist",manual,null)
        assertEquals(listOf("2026-11-16","2026-11-18"),d.map{it.date})
        assertEquals(98.0,d.first().value,1e-8)
        assertEquals(96.0,d.last().value,1e-8)
    }
    @Test fun healthConnectWeightTakesPrecedencePerDate() {
        val scale=ScaleSnapshot(
            listOf(ScalePoint("2026-11-18",Instant.parse("2026-11-18T12:00:00Z"),82.0,"test")),
            null,null,LocalTime.NOON)
        val history=bodyProgressHistory("weight",manual,scale)
        assertEquals(2,history.size)
        assertEquals(82.0,history.last().value,1e-8)
    }
    @Test fun missingMeasurementsAreNotZeros() {
        assertTrue(bodyProgressHistory("thigh",manual,null).isEmpty())
        assertTrue(bodyProgressHistory("arm",manual,null).isEmpty())
    }
}
