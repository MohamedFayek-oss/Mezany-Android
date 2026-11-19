package com.example.mezany

import org.junit.Assert.*
import org.junit.Test

class PhotoQaMetricsTest {
    private fun sample(truth:String,vararg suggestions:String)=PhotoQaSample(
        truth,suggestions.toList(),elapsedMs=234L,reviewedAtMs=1795000000000L
    )

    @Test fun computesTopOneTopThreeFalseSuggestionsAndAbstentionsWithCorrectDenominators() {
        val results=listOf(
            sample("كشري","كشري","رز"),
            sample("محشي","رز","ملوخية","محشي"),
            sample("فلافل","عيش"),
            sample("فول"),
            sample(PhotoQaTruth.NOT_FOOD),
            sample(PhotoQaTruth.NOT_FOOD,"فراخ"),
            sample(PhotoQaTruth.UNCLEAR)
        )
        val score=photoQaScore(results)
        assertEquals(7,score.total)
        assertEquals(4,score.knownFoodCount)
        assertEquals(3,score.negativeCount)
        assertEquals(1,score.top1Hits)
        assertEquals(2,score.top3Hits)
        assertEquals(1,score.negativeFalseSuggestions)
        assertEquals(3,score.abstainedAll)
        assertEquals(1,score.knownFoodAbstentions)
        assertEquals(.25,score.top1Rate!!,1e-9)
        assertEquals(.5,score.top3Rate!!,1e-9)
        assertEquals(1.0/3,score.negativeFalseSuggestionRate!!,1e-9)
        assertEquals(3.0/7,score.abstentionRate!!,1e-9)
        assertEquals(1 to 1,score.byDish["كشري"])
        assertEquals(1 to 1,score.byDish["محشي"])
        assertEquals(1 to 0,score.byDish["فلافل"])
        assertEquals(1 to 0,score.byDish["فول"])
        assertFalse(score.byDish.containsKey(PhotoQaTruth.NOT_FOOD))
    }

    @Test fun noSamplesOrNoPositivesNeverFakeAccuracyPercentages() {
        val empty=photoQaScore(emptyList())
        assertNull(empty.top1Rate)
        assertNull(empty.top3Rate)
        assertNull(empty.negativeFalseSuggestionRate)
        assertNull(empty.abstentionRate)
        val onlyNegatives=photoQaScore(listOf(
            sample(PhotoQaTruth.NOT_FOOD),
            sample(PhotoQaTruth.UNCLEAR,"كشري")
        ))
        assertNull(onlyNegatives.top1Rate)
        assertNull(onlyNegatives.top3Rate)
        assertEquals(.5,onlyNegatives.negativeFalseSuggestionRate!!,1e-9)
    }

    @Test fun accuracyReportNeverCombinesDifferentModelOrMappingVersions() {
        val old=PhotoQaSample("كشري",listOf("كشري"),150L,1795000000000L,
            ruleVersion="legacy-mlkit-rule")
        val current=sample("كشري","رز")
        val currentNegative=sample(PhotoQaTruth.NOT_FOOD)
        val input=listOf(old,current,currentNegative)

        val currentReport=photoQaScore(input)
        assertEquals(2,currentReport.total)
        assertEquals(1,currentReport.knownFoodCount)
        assertEquals(0,currentReport.top1Hits)
        assertEquals(0,currentReport.top3Hits)
        assertEquals(1,currentReport.negativeCount)
        assertEquals(0.0,currentReport.top1Rate!!,1e-9)

        val oldReport=photoQaScore(input,ruleVersion="legacy-mlkit-rule")
        assertEquals(1,oldReport.total)
        assertEquals(1,oldReport.top1Hits)
        assertEquals(1.0,oldReport.top1Rate!!,1e-9)
        assertNull(oldReport.negativeFalseSuggestionRate)

        val unknown=photoQaScore(input,ruleVersion="no-such-version")
        assertEquals(0,unknown.total)
        assertNull(unknown.top1Rate)
        assertNull(unknown.top3Rate)
    }

    @Test fun rejectsUnreviewedInconsistentAndUnexpectedData() {
        fun rejected(block:()->Unit) {
            try {block();fail("Invalid QA sample should be rejected")}
            catch (_:IllegalArgumentException) {}
        }
        rejected {sample("Unknown food","كشري")}
        rejected {sample("كشري","رز","رز")}
        rejected {PhotoQaSample("كشري",emptyList(),-1L,1795000000000L)}
        rejected {PhotoQaSample("كشري",emptyList(),2L,0L)}
        rejected {PhotoQaSample("كشري",List(9){"meal$it"},2L,1795000000000L)}
        assertEquals("الصورة ليست لطعام",PhotoQaTruth.display(PhotoQaTruth.NOT_FOOD))
        assertEquals("كشري",PhotoQaTruth.display("كشري"))
    }
}
