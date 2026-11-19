package com.example.mezany

import org.junit.Assert.*
import org.junit.Test

/**
 * Android uses logical dp. A Redmi 15C-like narrow viewport and a large-font
 * viewport should reflow regardless of physical resolution/density.
 */
class ResponsiveUiTest {
    @Test fun compact320DpStacksEverythingAndLeavesSafeSideGutters() {
        val ui=mobileLayout(320f,1f)
        assertTrue(ui.compactHeader)
        assertTrue(ui.iconOnlyNavigation)
        assertTrue(ui.stackedDayHeader)
        assertTrue(ui.stackedSummaryTiles)
        assertTrue(ui.stackedFoodInputs)
        assertEquals(10,ui.horizontalGutterDp)
    }

    @Test fun compact360DpKeepsNumericInputsWideEnoughAndUsesIconNavigation() {
        val ui=mobileLayout(360f,1f)
        assertTrue(ui.compactHeader)
        assertTrue(ui.iconOnlyNavigation)
        assertTrue(ui.stackedDayHeader)
        assertTrue(ui.stackedSummaryTiles)
        assertTrue(ui.stackedFoodInputs)
        assertEquals(10,ui.horizontalGutterDp)
    }

    @Test fun regularPhoneUsesItsAvailableSpaceWithoutHardcodedModel() {
        val ui=mobileLayout(412f,1f)
        assertFalse(ui.compactHeader)
        assertFalse(ui.iconOnlyNavigation)
        assertFalse(ui.stackedDayHeader)
        assertFalse(ui.stackedSummaryTiles)
        assertFalse(ui.stackedFoodInputs)
        assertEquals(16,ui.horizontalGutterDp)
    }

    @Test fun largeFontForcesReadableLayoutEvenOnWidePhoneOrTablet() {
        for(width in listOf(393f,430f,700f)) {
            val ui=mobileLayout(width,1.6f)
            assertTrue(ui.compactHeader)
            assertTrue(ui.iconOnlyNavigation)
            assertTrue(ui.stackedDayHeader)
            assertTrue(ui.stackedSummaryTiles)
            assertTrue(ui.stackedFoodInputs)
        }
        assertTrue(mobileLayout(420f,1.25f).stackedFoodInputs)
        assertFalse(mobileLayout(420f,1.25f).iconOnlyNavigation)
    }

    @Test fun invalidFontScaleNeverCrashesOrProducesOutOfRangeGutters() {
        for(scale in listOf(-1f,0f,Float.NaN,Float.POSITIVE_INFINITY)) {
            val ui=mobileLayout(380f,scale)
            assertEquals(16,ui.horizontalGutterDp)
            assertTrue(ui.stackedFoodInputs)
        }
    }
}
