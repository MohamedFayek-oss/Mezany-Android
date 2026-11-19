package com.example.mezany

import org.junit.Assert.*
import org.junit.Test

class PhotoQaCoverageTest {
    private fun samples(label:String,count:Int,rule:String=PHOTO_QA_RULE_VERSION)=
        List(count) { i ->
            PhotoQaSample(label,emptyList(),120L,1795000000000L+i,rule)
        }

    private fun balanced():List<PhotoQaSample> {
        val groups=listOf(
            "كشري","محشي كرنب","فلافل","فول","ملوخية",
            "كفتة","فتة","رز","مكرونة","فراخ","عيش","بيض"
        )
        return groups.flatMap { samples(it,10) } +
            samples("كشري",40) +
            samples(PhotoQaTruth.NOT_FOOD,20) +
            samples(PhotoQaTruth.UNCLEAR,20)
    }

    @Test fun emptyCoverageDoesNotPretendEvaluationIsReady() {
        val x=photoQaCoverage(emptyList())
        assertEquals(0,x.total)
        assertFalse(x.meetsMinimumCounts)
        assertTrue(x.blockers.size>=9)
        assertEquals(0,x.representedDishGroups)
    }

    @Test fun balancedTwoHundredImagesMeetOnlyNumericPrerequisites() {
        val x=photoQaCoverage(balanced())
        assertEquals(200,x.total)
        assertEquals(160,x.foodCount)
        assertEquals(20,x.notFoodCount)
        assertEquals(20,x.unclearCount)
        assertEquals(12,x.representedDishGroups)
        assertEquals(10,x.priorityDishGroups["محشي"])
        assertTrue(x.blockers.toString(),x.meetsMinimumCounts)
    }

    @Test fun twoHundredBiasedPhotosNeverQualifyDespiteHighOverallN() {
        val singleDish=photoQaCoverage(samples("كشري",200))
        assertEquals(200,singleDish.total)
        assertFalse(singleDish.meetsMinimumCounts)
        assertEquals(1,singleDish.representedDishGroups)
        assertTrue(singleDish.blockers.any { it.contains("فلافل") })
        assertTrue(singleDish.blockers.any { it.contains("الصور الملتبسة") })

        val negatives=photoQaCoverage(
            samples(PhotoQaTruth.NOT_FOOD,100)+samples(PhotoQaTruth.UNCLEAR,100)
        )
        assertFalse(negatives.meetsMinimumCounts)
        assertEquals(0,negatives.foodCount)
    }

    @Test fun olderModelSamplesDoNotSatisfyCurrentModelCoverage() {
        val current=samples("كشري",10)
        val old=balanced().map { it.copy(ruleVersion="outdated-model") }
        val x=photoQaCoverage(current+old)
        assertEquals(10,x.total)
        assertFalse(x.meetsMinimumCounts)
        val y=photoQaCoverage(current+old,ruleVersion="outdated-model")
        assertEquals(200,y.total)
        assertTrue(y.meetsMinimumCounts)
    }

    @Test fun mahshiVariantsShareCoverageGroupButNotAccuracyTruth() {
        assertEquals("محشي",photoQaDishGroup("محشي"))
        assertEquals("محشي",photoQaDishGroup("محشي كوسة"))
        assertEquals("محشي",photoQaDishGroup("محشي كرنب"))
        assertEquals("محشي",photoQaDishGroup("ورق عنب"))
        assertEquals("كشري",photoQaDishGroup("كشري"))
        val x=photoQaCoverage(
            samples("محشي كرنب",3)+samples("محشي كوسة",3)+samples("ورق عنب",2)
        )
        assertEquals(8,x.priorityDishGroups["محشي"])
        assertEquals(1,x.representedDishGroups)
    }
}
