package com.example.mezany

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Works against an isolated emulator database, never the user's main SQLite. */
class FoodDiaryDateUiTest {
    @get:Rule val rule = createComposeRule()
    private lateinit var context:Context
    private lateinit var db:AppDatabase
    private val testDbName="mezany_food_date_nav_qa.db"

    @Before fun prepare() {
        context=ApplicationProvider.getApplicationContext()
        context.deleteDatabase(testDbName)
        db=AppDatabase(context,testDbName)
        db.writableDatabase
    }
    @After fun cleanup() {
        db.close()
        context.deleteDatabase(testDbName)
    }

    @Test fun anEmptyTodayCanJumpToItsActualHistoricalMealWithoutWritingToDatabase() {
        db.saveMeal("2026-11-19","غداء","وجبة قديمة للتحقق",120.0,130.0,3.0,"اختبار آلي")
        rule.setContent {
            var selectedDay by remember { mutableStateOf("2026-11-21") }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        FoodScreen(
                            db=db,day=selectedDay,refresh=0,bump={},notify={},
                            onDate={selectedDay=it}
                        )
                    }
                }
            }
        }
        rule.onNodeWithText("لا توجد وجبات للتاريخ المختار").assertExists()
        rule.onNodeWithTag("food_last_meal_day").performClick()
        rule.onNodeWithText("وجبة قديمة للتحقق",substring=true).assertExists()
        rule.onNodeWithText("2026-11-19").assertExists()
        rule.runOnIdle {
            assertEquals(1,db.meals("2026-11-19").size)
            assertTrue(db.meals("2026-11-21").isEmpty())
        }
    }

    @Test fun summaryTilesStackAtLargeFontWithoutHorizontalOverlap() {
        rule.setContent {
            val density=LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalDensity provides Density(density.density,1.6f)
            ) {
                MaterialTheme {
                    Box(Modifier.width(320.dp).testTag("food_viewport")) {
                        FoodDiarySummary(kcal=540.0,protein=34.5)
                    }
                }
            }
        }
        val viewport=rule.onNodeWithTag("food_viewport").getUnclippedBoundsInRoot()
        val kcal=rule.onNodeWithTag("food_kcal_summary").getUnclippedBoundsInRoot()
        val protein=rule.onNodeWithTag("food_protein_summary").getUnclippedBoundsInRoot()
        assertTrue("Large-font metric cards must stack vertically",kcal.bottom<=protein.top)
        assertTrue(kcal.left>=viewport.left && kcal.right<=viewport.right)
        assertTrue(protein.left>=viewport.left && protein.right<=viewport.right)
        rule.onNodeWithText("540").assertExists()
        rule.onNodeWithText("34.5").assertExists()
    }

    @Test fun navigationControlsFitCompactRtlViewportWithLargeFontAndChangeSelectedDate() {
        rule.setContent {
            var selectedDay by remember { mutableStateOf("2026-11-21") }
            val density=LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalDensity provides Density(density.density,1.6f)
            ) {
                MaterialTheme {
                    Box(Modifier.width(320.dp).testTag("food_viewport")) {
                        FoodDateNavigator(
                            day=selectedDay,latestMealDate="2026-11-19",
                            onDate={selectedDay=it},today="2026-11-21"
                        )
                    }
                }
            }
        }
        val viewport=rule.onNodeWithTag("food_viewport").getUnclippedBoundsInRoot()
        val prev=rule.onNodeWithTag("food_day_previous").getUnclippedBoundsInRoot()
        val next=rule.onNodeWithTag("food_day_next").getUnclippedBoundsInRoot()
        assertTrue(prev.left>=viewport.left && prev.right<=viewport.right)
        assertTrue(next.left>=viewport.left && next.right<=viewport.right)
        assertTrue("Date buttons must not overlap",prev.right<=next.left || next.right<=prev.left)
        rule.onNodeWithTag("food_day_previous").performClick()
        rule.onNodeWithText("2026-11-20").assertExists()
        rule.onNodeWithTag("food_last_meal_day").performClick()
        rule.onNodeWithText("2026-11-19").assertExists()
        rule.onNodeWithTag("food_day_today").performClick()
        rule.onNodeWithText("2026-11-21").assertExists()
    }
}
