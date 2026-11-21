package com.example.mezany

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Isolated database and Compose regression; does not claim a measured FPS. */
class PhotoManualTypingUiTest {
    @get:Rule val rule=createComposeRule()
    private lateinit var context:Context
    private lateinit var db:AppDatabase
    private val dbName="mezany_typing_qa.db"

    @Before fun setup() {
        context=ApplicationProvider.getApplicationContext()
        context.deleteDatabase(dbName)
        db=AppDatabase(context,dbName)
        db.writableDatabase
    }
    @After fun cleanup() {
        db.close()
        context.deleteDatabase(dbName)
    }

    @Test fun manualPhotoInputAcceptsTypingAndRequiresExplicitSearch() {
        var search:String?=null
        rule.setContent {
            MaterialTheme {
                PhotoManualFoodSearch(onSearch={search=it})
            }
        }
        rule.onNodeWithTag("photo_manual_food_name").performTextInput("rice")
        rule.onNodeWithText("البحث عن الوجبة ثم تحديد الوزن").performClick()
        rule.runOnIdle { assertEquals("rice",search) }
        assertTrue("Typing must not create an unreviewed meal",db.meals("2026-11-21").isEmpty())
    }

    @Test fun changingFoodQueryDoesNotShowOutdatedSuggestionsOrWriteMeals() {
        rule.setContent {
            var query by remember { mutableStateOf("رز") }
            val snapshot=rememberFoodLookup(db,query,0)
            MaterialTheme {
                Column {
                    OutlinedTextField(value=query,onValueChange={query=it},
                        modifier=Modifier.testTag("search_input"))
                    Text(
                        if(snapshot.isCurrent(query,"all")) "READY:"+query
                        else "SEARCHING",
                        modifier=Modifier.testTag("search_status")
                    )
                }
            }
        }
        rule.waitUntil(12_000) {
            rule.onNodeWithTag("search_status").fetchSemanticsNode()
                .config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)
                ?.any { it.text=="READY:رز" } == true
        }
        rule.onNodeWithTag("search_input").performTextReplacement("فراخ")
        rule.waitUntil(12_000) {
            rule.onNodeWithTag("search_status").fetchSemanticsNode()
                .config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)
                ?.any { it.text=="READY:فراخ" } == true
        }
        assertTrue(db.meals("2026-11-21").isEmpty())
    }
}
