package com.example.mezany

import org.junit.Assert.*
import org.junit.Test

class InternationalFoodAliasesTest {
    @Test fun searchInFiveLanguages() {
        val name="ارز ابيض مطبوخ"
        val aliases=EgyptianFoodCatalog.aliasesFor(name)
        for(needle in listOf("rice","riso","riz blanc","arroz")) {
            assertTrue("Missing $needle",foodSearchScore(name,needle,aliases)<Int.MAX_VALUE)
        }
    }
    @Test fun localAliasDoesNotRewriteNutrition() {
        assertEquals(emptyList<String>(),InternationalFoodAliases.forFood("رز جديد من البيت"))
        assertEquals("ارز ابيض مطبوخ",EgyptianFoodCatalog.foods.first{it.name=="ارز ابيض مطبوخ"}.name)
    }
    @Test fun arabicOldAliasesStillWork() {
        val aliases=EgyptianFoodCatalog.aliasesFor("فلافل مقلية")
        assertTrue(foodSearchScore("فلافل مقلية","طعميه",aliases)<Int.MAX_VALUE)
        assertTrue(foodSearchScore("فلافل مقلية","falafel",aliases)<Int.MAX_VALUE)
    }
}
