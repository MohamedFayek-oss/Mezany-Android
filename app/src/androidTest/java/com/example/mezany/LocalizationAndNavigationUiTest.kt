package com.example.mezany

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Real Compose navigation and persisted UI language on the emulator. */
@RunWith(AndroidJUnit4::class)
class LocalizationAndNavigationUiTest {
    @get:Rule val compose=createEmptyComposeRule()

    @Before fun defaultToArabic() {
        val context=ApplicationProvider.getApplicationContext<android.content.Context>()
        val db=AppDatabase(context)
        try {db.setSetting("ui_language","ar")}
        finally {db.close()}
    }

    @After fun restoreArabic() {
        val context=ApplicationProvider.getApplicationContext<android.content.Context>()
        val db=AppDatabase(context)
        try {db.setSetting("ui_language","ar")}
        finally {db.close()}
    }

    @Test fun liveLanguageSwitchAndMainScreens() {
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithText("إعدادات").performClick()
            compose.onNodeWithText("English").performClick()
            compose.onNodeWithText("App language").assertExists()
            compose.onNodeWithText("Food").performClick()
            compose.onNodeWithText("Food diary").assertExists()
            compose.onNodeWithText("Body").performClick()
            compose.onNodeWithText("Body reference").assertExists()
            compose.onNodeWithText("Choose the reference you want to view").assertExists()
            compose.onNodeWithText("Activity").performClick()
            compose.onNodeWithText("Reports").performClick()
            compose.onNodeWithText("Settings").performClick()
            compose.onNodeWithText("Español").performClick()
            compose.onNodeWithText("Idioma de la app").assertExists()
            compose.onNodeWithText("Comida").performClick()
            compose.onNodeWithText("Diario de alimentos").assertExists()
        }
    }

    @Test fun chosenLanguageSurvivesActivityRestart() {
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithText("إعدادات").performClick()
            compose.onNodeWithText("Italiano").performClick()
            compose.onNodeWithText("Lingua app").assertExists()
        }
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithText("Cibo").assertExists()
            compose.onNodeWithText("Impostazioni").assertExists()
        }
    }
}
