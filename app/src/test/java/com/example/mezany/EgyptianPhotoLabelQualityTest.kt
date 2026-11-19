package com.example.mezany

import org.junit.Assert.*
import org.junit.Test

/**
 * Hand-annotated TEXT LABEL fixtures, not photographs or ML Kit outputs.
 * This measures safety and consistency of the post-classification mapping
 * only. It MUST NEVER be reported as image-model accuracy.
 */
class EgyptianPhotoLabelQualityTest {
    private data class Fixture(val label:String,val expectedQuery:String?)

    private val supported=listOf(
        Fixture("Rice","رز"),
        Fixture("Fried rice","رز"),
        Fixture("White rice","رز"),
        Fixture("Pasta","مكرونة"),
        Fixture("Spaghetti","مكرونة"),
        Fixture("Macaroni","مكرونة"),
        Fixture("Pizza","بيتزا"),
        Fixture("Bread","عيش"),
        Fixture("Toast","عيش"),
        Fixture("Baguette","عيش"),
        Fixture("Roasted Chicken","فراخ"),
        Fixture("Grilled chicken","فراخ"),
        Fixture("Scrambled eggs","بيض"),
        Fixture("Egg","بيض"),
        Fixture("Omelette","بيض"),
        Fixture("Grilled fish","سمك"),
        Fixture("Salmon","سمك"),
        Fixture("Sardines","سمك"),
        Fixture("Tuna","سمك"),
        Fixture("Beef steak","لحمة"),
        Fixture("Grilled lamb","لحمة"),
        Fixture("French fries","بطاطس"),
        Fixture("Baked potato","بطاطس"),
        Fixture("Cheese","جبنة"),
        Fixture("Feta","جبنة"),
        Fixture("Salad","سلطة"),
        Fixture("Tomato soup","شوربة"),
        Fixture("Burger","ساندوتش"),
        Fixture("Sandwich","ساندوتش"),
        Fixture("Chocolate cake","كيك"),
        // Named Egyptian dishes: accepted ONLY if supplied as named labels.
        Fixture("Koshari","كشري"),
        Fixture("Egyptian koshary","كشري"),
        Fixture("Molokhia","ملوخية"),
        Fixture("Molokheya","ملوخية"),
        Fixture("Falafel","فلافل"),
        Fixture("Taameya","فلافل"),
        Fixture("Mahshi","محشي"),
        Fixture("Kofta","كفتة"),
        Fixture("Fatta","فتة"),
        Fixture("Ful medames","فول"),
        Fixture("Stuffed grape leaves","ورق عنب"),
        Fixture("Stuffed cabbage","محشي كرنب"),
        Fixture("Stuffed zucchini","محشي كوسة")
    )

    private val abstentions=listOf(
        "Food","Meal","Cuisine","Tableware","Fruit","Vegetable","Seafood",
        "Poultry","Plate","Dinner",
        "Breadfruit","Eggplant","Chickenpox",
        "Rice cooker","Rice field","Rice plant","Chicken coop",
        "Fish tank","Fish pond","Pasta machine","Potato peeler",
        "Meat grinder","Bread knife","Pizza box","Cake stand",
        "Toy pizza","Painting of steak","Rice pudding","Rice cake",
        "Rice paper","Chicken soup","Fish cake","Pasta salad",
        "Potato salad","Fruit cake","Rice and chicken",
        "Pasta with cheese","Falafel sandwich","Falafel wrap",
        "Koshari and fish","Stuffed grape leaves and fish",
        "Koshari packaging","Eggplant salad",
        "Stuffed toy","1","",
        "Stuffed grape leaves with rice","Chicken with french fries"
    ).map { Fixture(it,null) }

    @Test fun annotatedLabelBenchmarkHasNoFalseSuggestions() {
        val all=supported+abstentions
        val incorrect=all.filter { foodSearchFromImageLabel(it.label)!=it.expectedQuery }
        println("LABEL_ONLY_BENCHMARK supported=${supported.size} negative=${abstentions.size} "+
            "correct=${all.size-incorrect.size} unsafeFalsePositive="+
            abstentions.count { foodSearchFromImageLabel(it.label)!=null }+
            " (NOT an ML Kit image accuracy score)")
        assertTrue(
            "Label-rule mismatches: "+incorrect.joinToString { "${it.label} => "+
                foodSearchFromImageLabel(it.label)+" (expected ${it.expectedQuery})" },
            incorrect.isEmpty()
        )
        assertTrue("Evaluation needs a meaningful negative sample",abstentions.size>=35)
        assertTrue("Evaluation needs a meaningful supported sample",supported.size>=35)
    }

    @Test fun confidenceGateIsSharedByCandidatesAndFallbackSearch() {
        val labels=listOf(
            "Food" to .99f,
            "Eggplant" to .98f,
            "Rice cooker" to .97f,
            "Rice" to .54f,
            "Roasted Chicken" to .85f,
            "Falafel" to .72f,
            "Rice" to .55f,
            "Salmon" to Float.NaN,
            "Pizza" to Float.POSITIVE_INFINITY,
            "Koshari" to .01f,
            "Chicken" to .2f
        )
        assertEquals(listOf("فراخ","فلافل","رز"),foodSearchQueriesFromPhoto(labels))
        assertTrue(foodSearchQueriesFromPhoto(listOf("Eggplant" to .99f)).isEmpty())
        assertTrue(foodSearchQueriesFromPhoto(listOf("Rice" to .549f)).isEmpty())
        assertEquals(listOf("رز"),foodSearchQueriesFromPhoto(listOf("Rice" to .55f)))
    }

    @Test fun mixedOrUnsupportedEgyptianDishesNeverBecomeInventedMeals() {
        for (label in listOf(
            "Rice with chicken","Fish and chips","Pasta and rice",
            "Unknown Egyptian food","Feseekh dish","Koshari plate with rice"
        )) assertNull("Do not invent a full dish from label: $label",
            foodSearchFromImageLabel(label))
        assertNotEquals(
            "كشري",foodSearchFromImageLabel("Rice")
        )
        assertNotEquals(
            "محشي",foodSearchFromImageLabel("Vegetables")
        )
    }
}
