package com.example.mezany

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Geometry + behavior regressions for compact Arabic phones, large text and taps. */
class CompactActionRowsUiTest {
    @get:Rule val rule=createComposeRule()

    @Test fun compactRtlMeasurementActionsDoNotOverlapTextOrEachOther() {
        var comparisons=0
        var deletes=0
        rule.setContent {
            val existing=LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalDensity provides Density(existing.density,1.6f)
            ) {
                MaterialTheme {
                    Box(Modifier.width(320.dp).testTag("viewport")) {
                        MeasurementRecordActions(
                            summary="2026-11-19: 82.5 كجم",
                            canCompare=true,
                            onCompare={comparisons++},onDelete={deletes++}
                        )
                    }
                }
            }
        }
        val viewport=rule.onNodeWithTag("viewport").getUnclippedBoundsInRoot()
        val summary=rule.onNodeWithText("2026-11-19: 82.5 كجم")
            .getUnclippedBoundsInRoot()
        val compare=rule.onNodeWithTag("measure_compare").getUnclippedBoundsInRoot()
        val delete=rule.onNodeWithTag("measure_delete").getUnclippedBoundsInRoot()
        assertTrue(summary.bottom<=compare.top && summary.bottom<=delete.top)
        assertTrue(compare.right<=delete.left || delete.right<=compare.left)
        assertTrue(compare.left>=viewport.left && compare.right<=viewport.right)
        assertTrue(delete.left>=viewport.left && delete.right<=viewport.right)
        rule.onNodeWithTag("measure_compare").performClick()
        rule.onNodeWithTag("measure_delete").performClick()
        rule.runOnIdle {
            assertTrue(comparisons==1)
            assertTrue(deletes==1)
        }
    }

    @Test fun newestMeasurementOnlyShowsDeleteAndNotCompare() {
        rule.setContent {
            MaterialTheme {
                Box(Modifier.width(320.dp)) {
                    MeasurementRecordActions("آخر وزن",false,{}, {})
                }
            }
        }
        rule.onNodeWithTag("measure_delete").assertExists()
        rule.onNodeWithTag("measure_compare").assertDoesNotExist()
    }

    @Test fun compactRtlReportMonthFitsAndRemainsClickableAtLargeText() {
        var prev=0
        var next=0
        rule.setContent {
            val density=LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalDensity provides Density(density.density,1.6f)
            ) {
                MaterialTheme {
                    Box(Modifier.width(320.dp).testTag("viewport")) {
                        ReportMonthNavigation("2026-11",onPrevious={prev++},
                            onNext={next++})
                    }
                }
            }
        }
        val viewport=rule.onNodeWithTag("viewport").getUnclippedBoundsInRoot()
        val month=rule.onNodeWithTag("report_month").getUnclippedBoundsInRoot()
        val previous=rule.onNodeWithTag("report_prev").getUnclippedBoundsInRoot()
        val following=rule.onNodeWithTag("report_next").getUnclippedBoundsInRoot()
        assertTrue(month.bottom<=previous.top && month.bottom<=following.top)
        assertTrue(previous.right<=following.left || following.right<=previous.left)
        assertTrue(previous.left>=viewport.left && previous.right<=viewport.right)
        assertTrue(following.left>=viewport.left && following.right<=viewport.right)
        rule.onNodeWithTag("report_prev").performClick()
        rule.onNodeWithTag("report_next").performClick()
        rule.runOnIdle {
            assertTrue(prev==1)
            assertTrue(next==1)
        }
    }
}
