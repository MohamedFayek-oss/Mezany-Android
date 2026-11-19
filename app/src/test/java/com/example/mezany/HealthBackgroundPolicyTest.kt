package com.example.mezany

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalTime

class HealthBackgroundPolicyTest {
    private val healthData=HealthDay(2500L,130.0,1800.0,30L,LocalTime.NOON)
    private val activityReady=HealthUiState.Ready(healthData,false)
    private val scaleReady=ScaleState.Ready(
        ScaleSnapshot(emptyList(),null,null,LocalTime.NOON),true
    )

    @Test fun successfulOrUnpermittedSourcesNeverTriggerRetry() {
        assertFalse(shouldRetryBackgroundHealthRead(activityReady,scaleReady,0))
        assertFalse(shouldRetryBackgroundHealthRead(HealthUiState.NeedsPermission,scaleReady,0))
        assertFalse(shouldRetryBackgroundHealthRead(activityReady,ScaleState.NeedsPermission,0))
        assertFalse(shouldRetryBackgroundHealthRead(HealthUiState.Unavailable,ScaleState.Unavailable,0))
    }

    @Test fun partialFailureRetriesWithoutDiscardingOtherSourceAndIsBounded() {
        val failedActivity=HealthUiState.Failed("temporary read failure")
        val failedScale=ScaleState.Failed("temporary scale failure")
        assertTrue(shouldRetryBackgroundHealthRead(failedActivity,scaleReady,0))
        assertTrue(shouldRetryBackgroundHealthRead(activityReady,failedScale,1))
        assertTrue(shouldRetryBackgroundHealthRead(failedActivity,failedScale,0))
        assertFalse(shouldRetryBackgroundHealthRead(failedActivity,failedScale,2))
        assertFalse(shouldRetryBackgroundHealthRead(failedActivity,failedScale,20))
    }

    @Test fun missingPermissionsAreNotClassifiedAsTransientFailures() {
        assertFalse(shouldRetryBackgroundHealthRead(HealthUiState.NeedsPermission,ScaleState.NeedsPermission,0))
        assertFalse(shouldRetryBackgroundHealthRead(HealthUiState.UpdateNeeded,ScaleState.UpdateNeeded,0))
    }
}
