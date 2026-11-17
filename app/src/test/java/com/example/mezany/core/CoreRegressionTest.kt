package com.example.mezany.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Protects the computations already exercised on the user's phone.
 * Host-unit tests do not simulate SQLite, Health Connect permissions, or APK signing.
 */
class CoreRegressionTest {

    @Test fun mealEditsRecalculateCaloriesWithoutAddingAnotherMeal() {
        val original = FoodMath.portion(150.0, 200.0, 10.0)
        val edited = FoodMath.portion(100.0, 200.0, 10.0)
        assertEquals(300.0, original.kcal, 0.000001)
        assertEquals(15.0, original.protein, 0.000001)
        assertEquals(200.0, edited.kcal, 0.000001)
        assertEquals(10.0, edited.protein, 0.000001)
    }

    @Test fun smartPotTwoEqualServingsReproduceUserScenario() {
        val recipe = FoodMath.recipe(listOf(Ingredient(100.0, 130.0, 2.7)))
        assertEquals(130.0, recipe.kcal, 0.000001)
        val each = FoodMath.batchServing(recipe, cookedYieldGrams = 200.0, servingGrams = 100.0)
        assertEquals(65.0, each.kcal, 0.000001)
        assertEquals(1.35, each.protein, 0.000001)
        assertEquals(recipe.kcal, each.kcal * 2, 0.000001)
        assertEquals(430.0, FoodMath.portion(150.0, 200.0, 10.0).kcal + each.kcal * 2, 0.000001)
        assertEquals(330.0, FoodMath.portion(100.0, 200.0, 10.0).kcal + each.kcal * 2, 0.000001)
    }

    @Test fun smartPotRejectsServingLargerThanCookedBatch() {
        assertThrows(IllegalArgumentException::class.java) {
            FoodMath.batchServing(Nutrients(130.0, 2.7), 200.0, 201.0)
        }
    }

    @Test fun mealMathRejectsInvalidWeightsAndNonFiniteCalories() {
        assertThrows(IllegalArgumentException::class.java) { FoodMath.portion(0.0, 200.0, 10.0) }
        assertThrows(IllegalArgumentException::class.java) { FoodMath.portion(100.0, Double.NaN, 10.0) }
        assertThrows(IllegalArgumentException::class.java) { FoodMath.portion(-1.0, 200.0, 10.0) }
    }

    @Test fun activeWatchCaloriesAreAddedOnlyOnceWithoutSedentaryMultiplier() {
        // Half a day of basal burn (1551 / 2) plus 57 active kcal from Health Connect.
        val actual = WatchBurnMath.estimatedBurnSoFar(1551.0, 720, 57.0)
        assertEquals(832.5, actual ?: Double.NaN, 0.000001)
    }

    @Test fun missingWatchCaloriesStayUnknownRatherThanZero() {
        assertNull(WatchBurnMath.estimatedBurnSoFar(1551.0, 720, null))
        assertNull(WatchBurnMath.estimatedBurnSoFar(null, 720, 57.0))
    }

    @Test fun incompleteFoodDaysDoNotLowerMonthlyAverage() {
        val eaten = mapOf("2026-11-15" to 300.0, "2026-11-16" to 700.0, "2026-11-17" to 50.0)
        val complete = setOf("2026-11-15", "2026-11-16")
        assertEquals(500.0, DiaryMath.averageForCompleteDays(eaten, complete) ?: Double.NaN, 0.000001)
        assertNull(DiaryMath.averageForCompleteDays(eaten, emptySet()))
    }

    @Test fun encryptedBackupRoundTripsWithoutChangingContent() {
        val text = """{"schema":1,"meals":[{"name":"حلة اختبار","grams":100}]}"""
        val plain = text.toByteArray(Charsets.UTF_8)
        val password = "test-only-passphrase-123".toCharArray()
        val blob = BackupCrypto.encrypt(plain, password)
        assertFalse(blob.contentEquals(plain))
        assertTrue(blob.size > plain.size)
        assertArrayEquals(plain, BackupCrypto.decrypt(blob, password))
    }

    @Test fun corruptedBackupAndWrongPasswordAreRejected() {
        val plain = """{"schema":1}""".toByteArray(Charsets.UTF_8)
        val blob = BackupCrypto.encrypt(plain, "test-only-passphrase-123".toCharArray())
        assertThrows(Exception::class.java) {
            BackupCrypto.decrypt(blob, "wrong-test-password-123".toCharArray())
        }
        val corrupted = blob.copyOf()
        corrupted[corrupted.lastIndex] = (corrupted.last().toInt() xor 1).toByte()
        assertThrows(Exception::class.java) {
            BackupCrypto.decrypt(corrupted, "test-only-passphrase-123".toCharArray())
        }
    }

    @Test fun emptyEncryptedPayloadRoundTrips() {
        // The encryption primitive accepts zero bytes, so decryption must too.
        val secret = "test-only-passphrase-123".toCharArray()
        val blob = BackupCrypto.encrypt(byteArrayOf(), secret)
        assertArrayEquals(byteArrayOf(), BackupCrypto.decrypt(blob, secret))
    }
}
