package com.example.mezany

import org.junit.Assert.*
import org.junit.Test

class FoodSearchTest {
    @Test fun arabicVariantsAndPartialNames() {
        assertEquals(normalizedFoodName("مكرونة"),normalizedFoodName("مكرونه"))
        assertEquals(normalizedFoodName("أرز"),normalizedFoodName("ارز"))
        assertTrue(foodSearchScore("فراخ مشوية","فرا",emptyList()) < Int.MAX_VALUE)
        assertTrue(foodSearchScore("مكرونة بشاميل","بشا",emptyList()) < Int.MAX_VALUE)
        assertTrue(foodSearchScore("كشري مصري","كشر",listOf("كشري")) < Int.MAX_VALUE)
    }
    @Test fun aliasesAndSmallTypos() {
        assertTrue(foodSearchScore("فلافل مقلية","طعميه",listOf("طعمية")) < Int.MAX_VALUE)
        assertTrue(foodSearchScore("رز بالشعرية","ارز",listOf("ارز شعرية")) < Int.MAX_VALUE)
        assertTrue(foodSearchScore("طماطم","طماطمم",emptyList()) < Int.MAX_VALUE)
        assertEquals(Int.MAX_VALUE,foodSearchScore("موز","فراخ",emptyList()))
    }
    @Test fun starterCatalogHasValidUniqueValues() {
        val foods=EgyptianFoodCatalog.foods
        assertTrue(foods.size >= 150)
        assertEquals(foods.size,foods.map{normalizedFoodName(it.name)}.distinct().size)
        assertTrue(foods.all{it.kcal100 in 0.0..1000.0 && it.protein100 in 0.0..100.0})
    }
}