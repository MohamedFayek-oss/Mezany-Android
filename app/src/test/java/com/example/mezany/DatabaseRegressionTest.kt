package com.example.mezany

import android.content.Context
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Real SQLite behavior under Robolectric, isolated from any user's phone or data.
 * SDK 35 is intentional: it is supported by our JDK 17 CI job.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DatabaseRegressionTest {
    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private val day = "2026-11-16"

    @Before fun openIsolatedDatabase() {
        context = RuntimeEnvironment.getApplication()
        context.deleteDatabase("mezany_local.db")
        db = AppDatabase(context)
        db.writableDatabase
    }

    @After fun closeIsolatedDatabase() {
        db.close()
        context.deleteDatabase("mezany_local.db")
    }

    private fun testBatch(): Batch {
        val id = db.addRecipe(
            "حلة اختبار",
            listOf(RecipeItem(0, 0, "رز أبيض مطبوخ", 100.0, 130.0, 2.7))
        )
        val recipe = db.recipes().first { it.id == id }
        db.addBatch(recipe, 200.0, false)
        return db.batches().first()
    }

    @Test fun mealEditAndUndoKeepOneRowAndCorrectTotals() {
        val id = db.saveMeal(day, "غداء", "اختبار فقط", 150.0, 200.0, 10.0, "اختبار")
        val original = db.meals(day).single()
        assertEquals(300.0, original.kcal, 1e-6)
        assertEquals(id, original.id)

        db.saveMeal(day, "غداء", "اختبار فقط", 100.0, 200.0, 10.0, "اختبار", id = id)
        assertEquals(1, db.meals(day).size)
        assertEquals(200.0, db.meals(day).single().kcal, 1e-6)

        db.restoreMeal(original)
        assertEquals(1, db.meals(day).size)
        assertEquals(150.0, db.meals(day).single().grams, 1e-6)
        assertEquals(300.0, db.meals(day).single().kcal, 1e-6)
    }

    @Test fun batchDeleteAndUndoReturnTheExpectedRemainingWeight() {
        val batch = testBatch()
        db.serveBatch(batch, 100.0, day, "غداء")
        db.serveBatch(batch, 100.0, day, "غداء")
        assertEquals(0.0, db.remainingBatchGrams(batch), 1e-6)

        val removed = db.meals(day).first()
        db.deleteMeal(removed.id)
        assertEquals(100.0, db.remainingBatchGrams(batch), 1e-6)
        assertEquals(65.0, db.meals(day).single().kcal, 1e-6)

        db.restoreMeal(removed)
        assertEquals(0.0, db.remainingBatchGrams(batch), 1e-6)
        assertEquals(130.0, db.meals(day).sumOf { it.kcal }, 1e-6)
    }

    @Test fun cannotUndoDeletedServingAfterCapacityWasConsumedAgain() {
        val batch = testBatch()
        db.serveBatch(batch, 100.0, day, "غداء")
        db.serveBatch(batch, 100.0, day, "غداء")
        val deleted = db.meals(day).first()
        db.deleteMeal(deleted.id)
        db.serveBatch(batch, 100.0, day, "غداء")
        assertEquals(0.0, db.remainingBatchGrams(batch), 1e-6)

        assertThrows(IllegalArgumentException::class.java) { db.restoreMeal(deleted) }
        assertEquals(2, db.meals(day).size)
        assertEquals(0.0, db.remainingBatchGrams(batch), 1e-6)
    }

    @Test fun remainingBatchWeightSurvivesDatabaseReopening() {
        val batch = testBatch()
        db.serveBatch(batch, 75.0, day, "غداء")
        db.close()
        db = AppDatabase(context)

        val reloaded = db.batches().single()
        assertEquals(125.0, db.remainingBatchGrams(reloaded), 1e-6)
        assertEquals(48.75, db.meals(day).single().kcal, 1e-6)
    }

    @Test fun encryptedBackupRestoresFoodRecipesAndBatchOnlyInThisTestDatabase() {
        val batch = testBatch()
        db.serveBatch(batch, 100.0, day, "غداء")
        val foodId = db.addFood("اختبار الطعام", 15.0, 1.0)
        db.setSetting("goal_weight", "73")
        db.setComplete(day, true)
        val before = db.exportJson()
        val secret = "unit-test-secret-123".toCharArray()
        val encrypted = com.example.mezany.core.BackupCrypto.encrypt(
            before.toString().toByteArray(Charsets.UTF_8), secret
        )

        db.deleteMeal(db.meals(day).single().id)
        db.setSetting("goal_weight", "90")
        assertEquals(200.0, db.remainingBatchGrams(batch), 1e-6)

        val decrypted = com.example.mezany.core.BackupCrypto.decrypt(encrypted, secret)
        db.restoreJson(JSONObject(String(decrypted, Charsets.UTF_8)))
        assertEquals(1, db.meals(day).size)
        assertEquals(100.0, db.remainingBatchGrams(db.batches().single()), 1e-6)
        assertEquals("73", db.setting("goal_weight"))
        assertTrue(db.isComplete(day))
        assertNotNull(db.foods("اختبار الطعام").firstOrNull { it.id == foodId })
    }

    @Test fun malformedRestoreRollsBackInsteadOfDestroyingExistingData() {
        val id = db.saveMeal(day, "غداء", "اختبار فقط", 150.0, 200.0, 10.0, "اختبار")
        val invalid = JSONObject(db.exportJson().toString())
        // This is present but violates the real database NOT NULL constraint.
        invalid.getJSONArray("foods").getJSONObject(0).put("name", JSONObject.NULL)

        assertThrows(Exception::class.java) { db.restoreJson(invalid) }
        assertEquals(id, db.meals(day).single().id)
        assertEquals(300.0, db.meals(day).single().kcal, 1e-6)
        assertTrue(db.foods().isNotEmpty())
    }

    @Test fun editingDeletedMealMustFailRatherThanClaimSuccess() {
        val id = db.saveMeal(day, "غداء", "اختبار", 150.0, 200.0, 10.0, "يدوي")
        db.deleteMeal(id)
        assertThrows(IllegalArgumentException::class.java) {
            db.saveMeal(day, "غداء", "اختبار", 100.0, 200.0, 10.0, "يدوي", id = id)
        }
        assertTrue(db.meals(day).isEmpty())
    }

    @Test fun recipeCatalogueSearchCanAccessFoodsBeyondFirstHundred() {
        repeat(110) { index ->
            db.addFood("مكوّن اختبار ${index.toString().padStart(3, '0')}", 100.0, 5.0)
        }
        assertTrue(db.foods("").size <= 100)
        assertTrue(db.foods("", limit = 2000).size > 100)
        assertTrue(db.foods("", limit = 2000).any { it.name == "مكوّن اختبار 109" })
    }

    @Test fun batchRejectsExcessServingWithoutChangingDatabase() {
        val batch = testBatch()
        db.serveBatch(batch, 200.0, day, "غداء")
        assertThrows(IllegalArgumentException::class.java) {
            db.serveBatch(batch, 1.0, day, "غداء")
        }
        assertEquals(1, db.meals(day).size)
        assertEquals(0.0, db.remainingBatchGrams(batch), 1e-6)
    }
}
