package com.example.mezany

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Verify both the actual package metadata and the user-visible Settings label.
 * Runs only on isolated CI emulators and never alters a user's installed data.
 */
@RunWith(AndroidJUnit4::class)
class AppVersionSettingsUiTest {
    @get:Rule val compose=createEmptyComposeRule()

    @Test fun betaVersionIsMonotonicAndDisplayedFromInstalledPackage() {
        val context=ApplicationProvider.getApplicationContext<android.content.Context>()
        val pkg=context.packageManager.getPackageInfo(context.packageName,0)
        assertEquals(18L,pkg.longVersionCode)
        assertEquals("0.13.2-beta",pkg.versionName)
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithText("إعدادات").performClick()
            compose.onNodeWithText("0.13.2-beta").performScrollTo().assertIsDisplayed()
        }
    }
}
