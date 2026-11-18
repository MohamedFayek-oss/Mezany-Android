package com.example.mezany

import org.junit.Assert.*
import org.junit.Test

class PhotoMealCandidateTest {
    private val rice=Food(1,"رز أبيض مطبوخ",130.0,2.7,"تقدير عام")
    private val riceOther=Food(2,"رز بالشعرية",165.0,3.4,"تقدير عام")
    private val chicken=Food(3,"صدور فراخ مشوية",165.0,31.0,"تقدير عام")
    private fun lookup(q:String)=when(q) {
        "رز"->listOf(rice,riceOther)
        "فراخ"->listOf(chicken,rice) // checks ID de-duplication
        else->emptyList()
    }
    @Test fun photoLabelsRankMatchesButNeverInventFoods() {
        val results=suggestedFoodsFromPhoto(
            listOf("Rice" to .9f,"Roasted Chicken" to .83f,"Food" to .98f),
            ::lookup)
        assertEquals(listOf(1L,2L,3L),results.map{it.id})
    }
    @Test fun lowConfidenceOrGenericPhotosProduceNoCandidates() {
        assertTrue(suggestedFoodsFromPhoto(
            listOf("Rice" to .40f,"Food" to .99f),::lookup).isEmpty())
        assertTrue(suggestedFoodsFromPhoto(
            listOf("Meal" to .99f,"Tableware" to .95f),::lookup).isEmpty())
        assertTrue(suggestedFoodsFromPhoto(
            listOf("Rice" to Float.NaN),::lookup).isEmpty())
    }
    @Test fun candidateLimitAppliesWithoutDuplicates() {
        val r=suggestedFoodsFromPhoto(
            listOf("Rice" to .9f,"Roasted Chicken" to .8f),::lookup,limit=2)
        assertEquals(2,r.size)
        assertEquals(2,r.map{it.id}.distinct().size)
    }
}
