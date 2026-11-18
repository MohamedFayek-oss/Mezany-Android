package com.example.mezany

import org.junit.Assert.*
import org.junit.Test

class JointRatioFusionTest {
    @Test fun agreeingViewsCombine() {
        val x=combineJointRatios(1.25f,1.35f)
        assertEquals(2,x.usedViews)
        assertFalse(x.conflictingViews)
        assertEquals(1.30f,x.ratio!!,.001f)
    }
    @Test fun oneViewAllowedWithLowerConfidence() {
        val x=combineJointRatios(null,1.20f)
        assertEquals(1,x.usedViews)
        assertEquals(1.20f,x.ratio!!,.001f)
    }
    @Test fun contradictoryViewsNotApplied() {
        val x=combineJointRatios(.8f,1.8f)
        assertTrue(x.conflictingViews)
        assertNull(x.ratio)
    }
    @Test fun invalidNumbersAreRejected() {
        assertNull(combineJointRatios(Float.NaN,null).ratio)
        assertEquals(0,combineJointRatios(null,null).usedViews)
    }
}