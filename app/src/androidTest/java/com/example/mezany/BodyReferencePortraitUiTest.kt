package com.example.mezany

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** UI tests use the two actual bundled, offline reference photos. */
class BodyReferencePortraitUiTest {
    @get:Rule val rule=createComposeRule()

    @Test fun maleAndFemaleResourcesAreRealReadablePortraits() {
        val context=ApplicationProvider.getApplicationContext<Context>()
        val ids=listOf(
            BodyReferenceChoice.imageFor(BodyReferenceChoice.MALE),
            BodyReferenceChoice.imageFor(BodyReferenceChoice.FEMALE)
        )
        for(id in ids) {
            assertNotNull(id)
            val bitmap=BitmapFactory.decodeResource(context.resources,id!!)
            assertNotNull("User-supplied reference must decode on Android",bitmap)
            assertTrue(bitmap.width>=500 && bitmap.height>=600)
            bitmap.recycle()
        }
        assertNull(BodyReferenceChoice.imageFor(null))
        assertNull(BodyReferenceChoice.imageFor("unknown"))
    }

    @Test fun unselectedShowsNoPhotoAndSwitchingChangesTheActualPortrait() {
        rule.setContent {
            var choice by remember { mutableStateOf<String?>(null) }
            MaterialTheme {
                BodyReferencePortrait(choice=choice,onChoice={choice=it})
            }
        }
        rule.onNodeWithTag("body_reference_unselected").assertExists()
        rule.onNodeWithTag("body_reference_picture").assertDoesNotExist()

        rule.onNodeWithTag("body_reference_male_choice").performClick()
        rule.onNodeWithTag("body_reference_picture").assertExists()
        rule.onNodeWithContentDescription("نموذج رجل مرجعي من الأمام").assertExists()

        rule.onNodeWithTag("body_reference_female_choice").performClick()
        rule.onNodeWithContentDescription("نموذج امرأة مرجعي من الأمام").assertExists()
        rule.onNodeWithContentDescription("نموذج رجل مرجعي من الأمام").assertDoesNotExist()

        rule.onNodeWithTag("body_reference_clear").performClick()
        rule.onNodeWithTag("body_reference_unselected").assertExists()
        rule.onNodeWithTag("body_reference_picture").assertDoesNotExist()
    }

    @Test fun pairedMeasurementsWarpEitherPortraitAndUserCanRestoreOriginal() {
        val change=BodyVisualChange(
            overall=-.027f,waist=-.06f,hips=-.03f,
            weightDeltaKg=-4.5,
            weightDates="2026-11-01 — 2026-11-20 (يدوي)",
            perimeterDates="2026-11-01 — 2026-11-20"
        )
        rule.setContent {
            var active by remember { mutableStateOf(BodyReferenceChoice.MALE) }
            var enabled by remember { mutableStateOf(true) }
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    BodyReferencePortrait(
                        choice=active,onChoice={active=it ?: BodyReferenceChoice.MALE},
                        visualChange=change,
                        changeEnabled=enabled,
                        onChangeEnabled={enabled=it}
                    )
                }
            }
        }
        rule.onNodeWithTag("body_reference_morphed_image").assertExists()
        rule.onNodeWithTag("body_visual_change_toggle").performScrollTo().performClick()
        rule.onNodeWithTag("body_reference_morphed_image").assertDoesNotExist()
        rule.onNodeWithContentDescription("نموذج رجل مرجعي من الأمام").assertExists()
        rule.onNodeWithTag("body_visual_change_toggle").performScrollTo().performClick()
        rule.onNodeWithTag("body_reference_morphed_image").assertExists()
        rule.onNodeWithTag("body_reference_female_choice").performScrollTo().performClick()
        rule.onNodeWithTag("body_reference_morphed_image").assertExists()
    }

    @Test fun missingComparisonNeverWarpsPhotosOrInventsFatLocation() {
        rule.setContent {
            MaterialTheme {
                BodyReferencePortrait(
                    choice=BodyReferenceChoice.FEMALE,onChoice={},
                    visualChange=null
                )
            }
        }
        rule.onNodeWithTag("body_reference_morphed_image").assertDoesNotExist()
        rule.onNodeWithTag("body_visual_no_comparison").assertExists()
        rule.onNodeWithContentDescription("نموذج امرأة مرجعي من الأمام").assertExists()
    }

    @Test fun modelChoiceButtonsFit320dpRtlWithVeryLargeFont() {
        rule.setContent {
            val density=LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalDensity provides Density(density.density,1.6f)
            ) {
                MaterialTheme {
                    Box(Modifier.width(320.dp).testTag("body_viewport")) {
                        BodyReferencePortrait(
                            choice=BodyReferenceChoice.MALE,
                            onChoice={}
                        )
                    }
                }
            }
        }
        val viewport=rule.onNodeWithTag("body_viewport").getUnclippedBoundsInRoot()
        val male=rule.onNodeWithTag("body_reference_male_choice").getUnclippedBoundsInRoot()
        val female=rule.onNodeWithTag("body_reference_female_choice").getUnclippedBoundsInRoot()
        val picture=rule.onNodeWithTag("body_reference_picture").getUnclippedBoundsInRoot()
        for(area in listOf(male,female,picture)) {
            assertTrue(area.left>=viewport.left && area.right<=viewport.right)
        }
        assertTrue(male.right<=female.left || female.right<=male.left)
    }
}
