package com.example.mezany

import com.example.mezany.core.BackupCrypto
import com.example.mezany.core.BurnMath
import com.example.mezany.core.DiaryMath
import com.example.mezany.core.FoodMath
import com.example.mezany.core.Ingredient
import com.example.mezany.core.Nutrients
import com.example.mezany.core.WatchBurnMath
import org.junit.Assert.*
import org.junit.Test

class CoreRegressionTest {
    private inline fun rejects(block:()->Unit) {
        try { block(); fail("Invalid input was accepted") }
        catch (_: IllegalArgumentException) {}
    }

    @Test fun foodPortionsAndPanSplitMatchExistingSample() {
        val n=FoodMath.recipe(listOf(Ingredient(100.0,130.0,2.7)))
        assertEquals(130.0,n.kcal,1e-8)
        assertEquals(2.7,n.protein,1e-8)
        val serving=FoodMath.batchServing(n,200.0,100.0)
        assertEquals(65.0,serving.kcal,1e-8)
        assertEquals(1.35,serving.protein,1e-8)
        assertEquals(130.0,serving.kcal*2,1e-8)
    }
    @Test fun panLimitsAndBadNutrientInputsAreRejected() {
        rejects{FoodMath.batchServing(Nutrients(100.0,4.0),200.0,201.0)}
        rejects{FoodMath.batchServing(Nutrients(100.0,4.0),0.0,100.0)}
        rejects{FoodMath.portion(0.0,100.0,2.0)}
        rejects{FoodMath.portion(Double.NaN,100.0,2.0)}
        rejects{FoodMath.portion(50.0,-1.0,2.0)}
        rejects{FoodMath.recipe(emptyList())}
        assertEquals(0.0,FoodMath.portion(100.0,0.0,0.0).kcal,0.0)
    }
    @Test fun watchBurnNeverAddsManualLegacyActivityOrInventsMissingData() {
        assertNull(WatchBurnMath.estimatedBurnSoFar(null,720,200.0))
        assertNull(WatchBurnMath.estimatedBurnSoFar(1500.0,720,null))
        assertEquals(950.0,WatchBurnMath.estimatedBurnSoFar(1500.0,720,200.0)!!,1e-8)
        assertEquals(1500.0,WatchBurnMath.estimatedBurnSoFar(1500.0,1440,0.0)!!,1e-8)
        rejects{WatchBurnMath.estimatedBurnSoFar(1500.0,1441,100.0)}
        rejects{WatchBurnMath.estimatedBurnSoFar(1500.0,700,-20.0)}
    }
    @Test fun manualActivityEstimateNeverCountsSedentaryBaselineTwice() {
        assertEquals(0.0,BurnMath.activityExtraKcal(80.0,60,1.2),1e-8)
        assertTrue(BurnMath.activityExtraKcal(80.0,60,4.0)>0.0)
        assertEquals(0.0,BurnMath.estimatedBurnSoFar(1500.0,0,0.0),1e-8)
    }
    @Test fun diaryAverageIgnoresIncompleteAndMissingDays() {
        val foods=mapOf("2026-11-10" to 1500.0,"2026-11-11" to 1700.0,"2026-11-12" to 100.0)
        assertEquals(1600.0,DiaryMath.averageForCompleteDays(foods,
            setOf("2026-11-10","2026-11-11"))!!,1e-8)
        assertNull(DiaryMath.averageForCompleteDays(foods,setOf("2026-11-13")))
        assertNull(DiaryMath.averageForCompleteDays(emptyMap(),emptySet()))
    }
    @Test fun encryptedBackupRoundTripAndTamperingRejected() {
        val pw="long-secret-for-qa".toCharArray()
        val original="""{"meals":[{"kcal":65}]}""".toByteArray()
        val blob=BackupCrypto.encrypt(original,pw)
        assertArrayEquals(original,BackupCrypto.decrypt(blob,pw))
        try {
            BackupCrypto.decrypt(blob,"another-password".toCharArray())
            fail("Wrong password accepted")
        } catch (_:Exception) {}
        val tampered=blob.copyOf()
        tampered[tampered.lastIndex]=(tampered.last().toInt() xor 1).toByte()
        try {
            BackupCrypto.decrypt(tampered,pw)
            fail("Tampering accepted")
        } catch (_:Exception) {}
        rejects{BackupCrypto.encrypt(original,"short".toCharArray())}
    }
}
