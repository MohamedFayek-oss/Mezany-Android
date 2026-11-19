package com.example.mezany

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Device UI regression for the single-focusable-row language picker. */
@RunWith(AndroidJUnit4::class)
class SettingsLanguageAccessibilityUiTest {
    @get:Rule val compose=createEmptyComposeRule()

    private fun resetLanguage() {
        val db=AppDatabase(ApplicationProvider.getApplicationContext())
        try { db.setSetting("ui_language","ar") } finally { db.close() }
    }

    @Before fun before()=resetLanguage()
    @After fun after()=resetLanguage()

    @Test fun entireLanguageRowSelectsEnglishAndPersistsChoice() {
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithText("إعدادات").performClick()
            compose.onNodeWithText("English").performScrollTo().performClick()
        }
        val db=AppDatabase(ApplicationProvider.getApplicationContext())
        try { assertEquals("en",db.setting("ui_language")) } finally { db.close() }
    }
}
