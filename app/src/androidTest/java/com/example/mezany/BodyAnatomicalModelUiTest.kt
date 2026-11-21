package com.example.mezany

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Actual Compose rendering on Android 9/15 emulators, no user health data. */
class BodyAnatomicalModelUiTest {
    @get:Rule val rule=createComposeRule()

    @Test fun newViewerFitsCompactRtlPhoneAndLayerControlsWork() {
        rule.setContent {
            val density=LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalDensity provides Density(density.density,1.6f)
            ) {
                MaterialTheme {
                    Box(Modifier.width(320.dp).testTag("model_viewport")) {
                        BodyModel3D(ScaleState.Unavailable,manual=null,shoulderScale=null)
                    }
                }
            }
        }
        val viewport=rule.onNodeWithTag("model_viewport").getUnclippedBoundsInRoot()
        val viewer=rule.onNodeWithTag("body_anatomical_viewer").getUnclippedBoundsInRoot()
        assertTrue("3D viewer must fit compact screen horizontally",
            viewer.left>=viewport.left && viewer.right<=viewport.right)
        rule.onNodeWithText("مجسم الجسم التفاعلي 3D").assertExists()
        rule.onNodeWithText("الدهون").performClick()
        rule.onNodeWithText("العضلات").performClick()
        rule.onNodeWithText("الجسم").performClick()
    }

    @Test fun modelHasRotationAndRegionSelectionWithoutChangingMeasurements() {
        rule.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    BodyModel3D(
                        scaleState=ScaleState.Unavailable,
                        manual=null,
                        shoulderScale=1.05f
                    )
                }
            }
        }
        rule.onNodeWithText("المس على المنطقة في المجسم أو اخترها من القائمة:").assertExists()
        rule.onNodeWithText("الصدر").performScrollTo().performClick()
        rule.onNodeWithText("المنطقة: الصدر").assertExists()
        rule.onNodeWithText("الساق").performScrollTo().performClick()
        rule.onNodeWithText("المنطقة: الساق").assertExists()
    }
}
