package com.example.mezany

import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Runs only on a clean CI emulator; does not change production user data. */
@RunWith(AndroidJUnit4::class)
class NationalitySettingsUiTest {
    @get:Rule val compose=createEmptyComposeRule()

    private fun clearFixture() {
        val context=ApplicationProvider.getApplicationContext<android.content.Context>()
        val db=AppDatabase(context)
        try {
            db.setSetting("ui_language","ar")
            db.deleteSetting(NationalityProfile.KEY)
        } finally { db.close() }
    }

    @Before fun before()=clearFixture()
    @After fun after()=clearFixture()

    @Test fun userCanOptInReopenAndClearNationalityWithoutAnyCuisineAssignment() {
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithText("إعدادات").performClick()
            compose.onNodeWithTag("nationality_input").performScrollTo()
                .performTextInput("مصري، إيطالي")
            compose.onNodeWithText("حفظ الجنسية").performScrollTo().performClick()
        }

        val context=ApplicationProvider.getApplicationContext<android.content.Context>()
        AppDatabase(context).use { db ->
            assertEquals("مصري، إيطالي",db.setting(NationalityProfile.KEY))
            assertNull(db.setting("preferred_cuisine"))
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithText("إعدادات").performClick()
            compose.onNodeWithTag("nationality_input").performScrollTo()
                .assertTextContains("مصري، إيطالي")
            compose.onNodeWithText("مسح الجنسية").performScrollTo().performClick()
        }

        AppDatabase(context).use { db ->
            assertNull(db.setting(NationalityProfile.KEY))
            assertNull(db.setting("preferred_cuisine"))
        }
    }
}
