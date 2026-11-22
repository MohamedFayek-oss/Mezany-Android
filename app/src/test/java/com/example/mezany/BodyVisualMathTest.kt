package com.example.mezany

import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import kotlin.math.abs

class BodyVisualMathTest {
    private fun measured(
        id:Long,day:String,kg:Double,fat:Double?,
        waist:Double?,navel:Double?,chest:Double?,
        hips:Double?,arm:Double?,thigh:Double?
    )=Measurement(id,day,kg,fat,waist,navel,chest,hips,arm,thigh)

    private fun point(day:String,kg:Double)=ScalePoint(
        day,Instant.parse(day+"T12:00:00Z"),kg,"qa.scale"
    )

    @Test fun oneReadingAndTotalBodyFatDoNotGenerateFakeLocalFatMap() {
        val only=measured(1,"2026-11-20",82.5,29.0,100.0,105.0,108.0,104.0,34.0,60.0)
        assertNull(BodyVisualMath.fromMeasurements(listOf(only),emptyList()))
        assertNull(BodyVisualMath.fromMeasurements(emptyList(),listOf(point("2026-11-20",82.5))))
        assertNull(BodyVisualMath.fromMeasurements(emptyList(),emptyList()))
    }

    @Test fun comparableCircumferencesModifyOnlySupportedRegions() {
        val older=measured(1,"2026-11-01",82.5,31.0,100.0,105.0,108.0,104.0,34.0,60.0)
        val newer=measured(2,"2026-11-20",78.0,26.0,95.0,99.0,106.0,102.0,32.0,57.0)
        val shape=BodyVisualMath.fromMeasurements(listOf(newer,older),emptyList())!!
        assertTrue(shape.hasVisibleDifference)
        assertTrue(shape.overall<0f)
        assertTrue(shape.waist<0f)
        assertTrue(shape.chest<0f)
        assertTrue(shape.hips<0f)
        assertTrue(shape.arm<0f)
        assertTrue(shape.thigh<0f)
        assertEquals(-4.5,shape.weightDeltaKg!!,0.01)
        assertEquals("2026-11-01 — 2026-11-20",shape.perimeterDates)
        // Fat-percent change alone never supplied a local geometry value.
        val withoutCircumference=BodyVisualMath.fromMeasurements(
            listOf(older.copy(waist=null,navel=null,chest=null,hips=null,arm=null,thigh=null),
                newer.copy(waist=null,navel=null,chest=null,hips=null,arm=null,thigh=null)),
            emptyList()
        )!!
        assertEquals(0f,withoutCircumference.waist,0f)
        assertEquals(0f,withoutCircumference.chest,0f)
        assertTrue(withoutCircumference.overall<0f)
    }

    @Test fun differentWaistNavelLocationsAreNotMixed() {
        val old=measured(1,"2026-11-01",80.0,null,100.0,null,null,null,null,null)
        val newer=measured(2,"2026-11-20",80.0,null,null,93.0,null,null,null,null)
        assertEquals(0f,BodyVisualMath.fromMeasurements(listOf(old,newer),emptyList())!!.waist,0f)
    }

    @Test fun healthConnectWeightTrendAffectsOnlyOverallSize() {
        val latest=point("2026-11-20",76.5)
        val oldest=point("2026-11-01",84.0)
        val shape=BodyVisualMath.fromMeasurements(emptyList(),listOf(latest,oldest))!!
        assertTrue(shape.overall<0f)
        assertEquals(0f,shape.chest,0f)
        assertEquals(0f,shape.waist,0f)
        assertEquals(0f,shape.hips,0f)
        assertEquals(0f,shape.arm,0f)
        assertTrue(shape.weightDates!!.contains("Health Connect"))
    }

    @Test fun nonsensicalMeasurementsCannotProduceExtremeOrFoldedWarp() {
        val previous=measured(1,"2026-11-01",35.0,18.0,35.0,40.0,39.0,45.0,20.0,30.0)
        val latest=measured(2,"2026-11-20",200.0,60.0,220.0,230.0,200.0,210.0,90.0,140.0)
        val shape=BodyVisualMath.fromMeasurements(listOf(previous,latest),emptyList())!!
        assertTrue(abs(shape.overall)<=BodyVisualMath.MAX_GLOBAL+1e-6)
        assertTrue(abs(shape.waist)<=BodyVisualMath.MAX_REGIONAL+1e-6)
        for(row in 0..30) {
            val y=row.toFloat()/30
            var lastX=-1f
            for(col in 0..20) {
                val x=col.toFloat()/20
                val moved=BodyVisualMath.shiftedX(x,y,shape)
                assertTrue(moved in 0f..1f)
                assertTrue("Image folds at $row:$col",moved>=lastX)
                lastX=moved
            }
        }
        val vertices=BodyVisualMath.meshPoints(640,853,shape)
        assertEquals(21*31*2,vertices.size)
        assertTrue(vertices.all {it.isFinite()})
    }

    @Test fun noPairedCircumferenceDoesNotFabricateThighOrArmShape() {
        val a=measured(1,"2026-11-01",82.0,31.0,null,null,null,null,32.0,null)
        val b=measured(2,"2026-11-20",82.0,28.0,null,null,null,null,null,58.0)
        val shape=BodyVisualMath.fromMeasurements(listOf(a,b),emptyList())!!
        assertEquals(0f,shape.arm,0f)
        assertEquals(0f,shape.thigh,0f)
        assertEquals(0f,shape.overall,0f)
        assertFalse(shape.hasVisibleDifference)
    }
}
