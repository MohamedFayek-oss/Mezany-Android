package com.example.mezany.core

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.max

/** All food inputs are weight of the EATEN portion in grams, not the whole pan. */
data class Nutrients(val kcal: Double, val protein: Double)

data class Ingredient(val grams: Double, val kcalPer100g: Double, val proteinPer100g: Double)

object FoodMath {
    fun portion(grams: Double, kcalPer100g: Double, proteinPer100g: Double): Nutrients {
        require(grams > 0.0 && grams.isFinite()) { "grams must be positive" }
        require(kcalPer100g >= 0.0 && kcalPer100g.isFinite()) { "invalid calories" }
        require(proteinPer100g >= 0.0 && proteinPer100g.isFinite()) { "invalid protein" }
        return Nutrients(grams * kcalPer100g / 100.0, grams * proteinPer100g / 100.0)
    }

    fun recipe(ingredients: List<Ingredient>): Nutrients {
        require(ingredients.isNotEmpty()) { "empty recipe" }
        val parts = ingredients.map { portion(it.grams, it.kcalPer100g, it.proteinPer100g) }
        return Nutrients(parts.sumOf { it.kcal }, parts.sumOf { it.protein })
    }

    /** Proportional allocation is an approximation if a cooked batch is not homogeneous. */
    fun batchServing(batchTotals: Nutrients, cookedYieldGrams: Double, servingGrams: Double): Nutrients {
        require(cookedYieldGrams > 0 && cookedYieldGrams.isFinite()) { "invalid yield" }
        require(servingGrams > 0 && servingGrams.isFinite()) { "invalid serving" }
        require(servingGrams <= cookedYieldGrams + 1e-8) { "portion larger than batch" }
        val ratio = servingGrams / cookedYieldGrams
        return Nutrients(batchTotals.kcal * ratio, batchTotals.protein * ratio)
    }
}

/** Never add BMR + full TDEE, nor count the same activity from two sources. */
object BurnMath {
    const val DEFAULT_SEDENTARY_FACTOR = 1.2

    /** Incremental exercise above sedentary 1.2-MET baseline. Estimates, not medical measurements. */
    fun activityExtraKcal(weightKg: Double, minutes: Int, activityMet: Double): Double {
        require(weightKg > 0 && weightKg.isFinite())
        require(minutes in 1..1440)
        require(activityMet >= DEFAULT_SEDENTARY_FACTOR && activityMet.isFinite())
        return max(0.0, activityMet - DEFAULT_SEDENTARY_FACTOR) * 3.5 * weightKg / 200.0 * minutes
    }

    fun estimatedBurnSoFar(bmrKcal: Double, minuteOfDay: Int, extraExerciseKcal: Double): Double {
        require(bmrKcal > 0 && bmrKcal.isFinite())
        require(minuteOfDay in 0..1440)
        require(extraExerciseKcal >= 0 && extraExerciseKcal.isFinite())
        return bmrKcal * DEFAULT_SEDENTARY_FACTOR * minuteOfDay / 1440.0 + extraExerciseKcal
    }

    fun estimatedFullDay(bmrKcal: Double, extraExerciseKcal: Double): Double =
        estimatedBurnSoFar(bmrKcal, 1440, extraExerciseKcal)
}


/** Automatic-watch policy: basal energy + Health Connect ACTIVE calories only.
 *  Never add legacy manual exercise kcal or 1.2 sedentary factor again.
 *  Missing watch data must remain unknown, not silently estimated.
 */
object WatchBurnMath {
    fun estimatedBurnSoFar(bmrKcal: Double?, minuteOfDay: Int, activeKcal: Double?): Double? {
        if (bmrKcal == null || activeKcal == null) return null
        require(bmrKcal > 0 && bmrKcal.isFinite())
        require(minuteOfDay in 0..1440)
        require(activeKcal >= 0 && activeKcal.isFinite())
        return bmrKcal * minuteOfDay / 1440.0 + activeKcal
    }
}

/** Average only explicitly complete days; absent/partial days never count as zero intake. */
object DiaryMath {
    fun averageForCompleteDays(dailyKcal: Map<String, Double>, completeDates: Set<String>): Double? {
        val values = completeDates.mapNotNull { dailyKcal[it] }
        if (values.isEmpty()) return null
        return values.average()
    }
}

/** Password-protected, transferable, authenticated backup; content is JSON bytes from app DB. */
object BackupCrypto {
    private val header = "MEZANY01".toByteArray(Charsets.US_ASCII)
    private const val PBKDF2_ROUNDS = 210_000
    private val random = SecureRandom()

    fun encrypt(plain: ByteArray, password: CharArray): ByteArray {
        require(password.size >= 10) { "password should have 10+ characters" }
        require(plain.size < 40_000_000) { "backup too large" }
        val salt = ByteArray(16).also(random::nextBytes)
        val nonce = ByteArray(12).also(random::nextBytes)
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, nonce))
        cipher.updateAAD(header)
        val encrypted = cipher.doFinal(plain)
        return header + salt + nonce + encrypted
    }

    fun decrypt(blob: ByteArray, password: CharArray): ByteArray {
        require(blob.size >= header.size + 16 + 12 + 16 && blob.size < 50_000_000) { "bad backup size" }
        require(blob.copyOfRange(0, header.size).contentEquals(header)) { "unsupported backup format" }
        val salt = blob.copyOfRange(header.size, header.size + 16)
        val nonce = blob.copyOfRange(header.size + 16, header.size + 28)
        val ciphertext = blob.copyOfRange(header.size + 28, blob.size)
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, nonce))
        cipher.updateAAD(header)
        return cipher.doFinal(ciphertext)
    }

    private fun deriveKey(password: CharArray, salt: ByteArray): SecretKeySpec {
        val params = PBEKeySpec(password, salt, PBKDF2_ROUNDS, 256)
        return try {
            val encoded = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(params).encoded
            SecretKeySpec(encoded, "AES")
        } finally { params.clearPassword() }
    }
}
