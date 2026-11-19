package com.example.mezany

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** UI contract only; real-camera recognition must be validated on actual photos. */
@RunWith(AndroidJUnit4::class)
class PhotoQaLabUiTest {
    @get:Rule val compose=createEmptyComposeRule()

    @Before fun setup() {
        val ctx=ApplicationProvider.getApplicationContext<android.content.Context>()
        val db=AppDatabase(ctx)
        try { db.setSetting("ui_language","ar") } finally { db.close() }
        PhotoQaStore.clear(ctx)
    }

    @After fun cleanup() {
        val ctx=ApplicationProvider.getApplicationContext<android.content.Context>()
        PhotoQaStore.clear(ctx)
        val db=AppDatabase(ctx)
        try { db.setSetting("ui_language","ar") } finally { db.close() }
    }

    @Test fun photoCannotBeEvaluatedWithoutPriorGroundTruth() {
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithText("إعدادات").performClick()
            compose.onNodeWithText("مختبر دقة صور الأكل — اختبار اختياري").assertExists()
            compose.onNodeWithTag("photo_qa_picker").assertIsNotEnabled()
            compose.onNodeWithTag("photo_qa_truth").performScrollTo().performClick()
            compose.onNodeWithText("كشري").performClick()
            compose.onNodeWithTag("photo_qa_picker").assertIsEnabled()
            compose.onNodeWithText("تقرير الاختبارات المحلية").assertExists()
            compose.onNodeWithText("تغطية عينة الصور — شروط المراجعة").assertExists()
            compose.onNodeWithText("العينة لم تستوفِ الحد الأدنى من التنوع بعد.").assertExists()
        }
    }
}
