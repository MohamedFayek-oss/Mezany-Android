package com.example.mezany

import org.junit.Assert.*
import org.junit.Test

class NutritionLabelParserTest {
    @Test fun per100EnglishLabel() {
        val hint=nutritionLabelHints("Per 100g\nEnergy 1050 kJ / 250 kcal\nFat 8g\nProtein 12.5g")
        assertTrue(hint.mentionsPer100g)
        assertEquals(250.0,hint.kcal100!!,.01)
        assertEquals(12.5,hint.protein100!!,.01)
    }
    @Test fun perServingNeverAutofilled() {
        val hint=nutritionLabelHints("Per serving 30g\nCalories 150\nProtein 2g")
        assertFalse(hint.mentionsPer100g)
        assertNull(hint.kcal100)
        assertNull(hint.protein100)
    }
    @Test fun mixedColumnsAreNotAutofilled() {
        val hint=nutritionLabelHints("Per 100g | Per serving\nEnergy 250 kcal | 125 kcal\nProtein 12.5g | 6.2g")
        assertTrue(hint.ambiguousColumns)
        assertNull(hint.kcal100)
    }
    @Test fun missingNutrientsNeverZero() {
        val hint=nutritionLabelHints("per 100g\nEnergy 280 kcal\nSalt 0.5g")
        assertEquals(280.0,hint.kcal100!!,.01)
        assertNull(hint.protein100)
    }
}
