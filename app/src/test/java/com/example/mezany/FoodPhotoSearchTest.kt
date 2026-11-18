package com.example.mezany

import org.junit.Assert.*
import org.junit.Test

class FoodPhotoSearchTest {
    @Test fun explicitLabelsOnly() {
        assertEquals("رز",foodSearchFromImageLabel("Rice"))
        assertEquals("مكرونة",foodSearchFromImageLabel("Pasta"))
        assertEquals("فراخ",foodSearchFromImageLabel("Roasted Chicken"))
        assertEquals("عيش",foodSearchFromImageLabel("Bread"))
        assertEquals("بطاطس",foodSearchFromImageLabel("Potato"))
    }
    @Test fun genericLabelsNeverFakeSpecificFood() {
        assertNull(foodSearchFromImageLabel("Food"))
        assertNull(foodSearchFromImageLabel("Meal"))
        assertNull(foodSearchFromImageLabel("Tableware"))
    }
}
