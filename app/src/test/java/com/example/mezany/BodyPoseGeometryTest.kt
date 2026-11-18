package com.example.mezany

import org.junit.Assert.*
import org.junit.Test

class BodyPoseGeometryTest {
    @Test fun validRatioAndMeshScale() {
        val ratio=shoulderToHipJointRatio(.25f,.75f,.30f,.70f)
        assertNotNull(ratio)
        assertEquals(1.25f,ratio!!,.001f)
        assertEquals(1.0f,shoulderMeshScale(ratio),.001f)
    }
    @Test fun rejectBadPoseAndClampAdjustments() {
        assertNull(shoulderToHipJointRatio(.3f,.31f,.4f,.6f))
        assertNull(shoulderToHipJointRatio(.1f,.9f,.4f,.5f))
        assertTrue(shoulderMeshScale(50f)<=1.12f)
        assertTrue(shoulderMeshScale(.2f)>=.90f)
    }
}