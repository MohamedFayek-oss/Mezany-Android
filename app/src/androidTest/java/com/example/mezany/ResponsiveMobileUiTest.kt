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

/**
 * Android Compose geometry regression at a 320dp viewport, including
 * Arabic RTL and 160% system text scale. No user data or cloud services.
 */
class ResponsiveMobileUiTest {
    @get:Rule val rule=createComposeRule()

    @Test fun compactFoodInputsNeverOverlapAndKeepFullWidth() {
        rule.setContent {
            MaterialTheme {
                Box(Modifier.width(320.dp).testTag("test_viewport")) {
                    FoodPortionFields(
                        grams="100",onGramsChange={},
                        kcal100="200",onKcalChange={}
                    )
                }
            }
        }
        val viewport=rule.onNodeWithTag("test_viewport").getUnclippedBoundsInRoot()
        val grams=rule.onNodeWithTag("food_grams_input").getUnclippedBoundsInRoot()
        val calories=rule.onNodeWithTag("food_kcal_input").getUnclippedBoundsInRoot()
        assertTrue("Fields must stack, not collide horizontally",grams.bottom<=calories.top)
        assertTrue("Grams field outside viewport",grams.left>=viewport.left && grams.right<=viewport.right)
        assertTrue("Calorie field outside viewport",calories.left>=viewport.left && calories.right<=viewport.right)
    }

    @Test fun compactRtlHeaderActionsRemainAccessibleWithLargeFont() {
        rule.setContent {
            val density=LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalDensity provides Density(density.density,1.6f)
            ) {
                MaterialTheme {
                    Box(Modifier.width(320.dp).testTag("test_viewport")) {
                        BrandHeader("home",onHelp={},onSettings={})
                    }
                }
            }
        }
        val viewport=rule.onNodeWithTag("test_viewport").getUnclippedBoundsInRoot()
        val help=rule.onNodeWithTag("header_help").getUnclippedBoundsInRoot()
        val settings=rule.onNodeWithTag("header_settings").getUnclippedBoundsInRoot()
        assertTrue(help.left>=viewport.left && help.right<=viewport.right)
        assertTrue(settings.left>=viewport.left && settings.right<=viewport.right)
        assertTrue("Header actions should not overlap",
            help.right<=settings.left || settings.right<=help.left)
        rule.onNodeWithText("مرحبًا بك في ميزاني").assertExists()
        rule.onNodeWithText("مساعدة").assertExists()
        rule.onNodeWithText("إعدادات").assertExists()
    }

    @Test fun largeFontFoodInputsRemainStackedOnWiderPhone() {
        rule.setContent {
            val density=LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density,1.5f)) {
                MaterialTheme {
                    Box(Modifier.width(350.dp)) {
                        FoodPortionFields("150",{},"100",{})
                    }
                }
            }
        }
        val grams=rule.onNodeWithTag("food_grams_input").getUnclippedBoundsInRoot()
        val calories=rule.onNodeWithTag("food_kcal_input").getUnclippedBoundsInRoot()
        assertTrue(grams.bottom<=calories.top)
    }
    @Test fun narrowNationalitySettingsActionsStayDistinctAndClickable() {
        var saved=false
        var cleared=false
        rule.setContent {
            MaterialTheme {
                Box(Modifier.width(320.dp)) {
                    NationalityActionButtons(
                        canSave=true,canClear=true,
                        onSave={saved=true},onClear={cleared=true}
                    )
                }
            }
        }
        val save=rule.onNodeWithText("حفظ الجنسية").getUnclippedBoundsInRoot()
        val clear=rule.onNodeWithText("مسح الجنسية").getUnclippedBoundsInRoot()
        assertTrue("Actions must stack rather than squeeze",save.bottom<=clear.top)
        rule.onNodeWithText("حفظ الجنسية").performClick()
        rule.onNodeWithText("مسح الجنسية").performClick()
        rule.runOnIdle {
            assertTrue(saved)
            assertTrue(cleared)
        }
    }

}
