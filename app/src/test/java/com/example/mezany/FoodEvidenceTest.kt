package com.example.mezany

import org.junit.Assert.*
import org.junit.Test

class FoodEvidenceTest {
    @Test fun labelIsUserReviewedNotExternallyVerified() {
        val e=foodEvidence("نقل يدوي ومراجعة المستخدم من ملصق غذائي مصوّر")
        assertEquals("label",e.key)
        assertTrue(e.note.contains("المستخدم"))
    }
    @Test fun crowdDataNotMistakenForLabel() {
        assertEquals("community",foodEvidence("Open Food Facts (OFF:12345678) — بيانات مجتمعية").key)
        assertEquals("estimate",foodEvidence("تقدير عام لكل 100 جم").key)
        assertEquals("user",foodEvidence("عدّله المستخدم").key)
    }
    @Test fun unknownNeverClaimedVerified() {
        assertEquals("other",foodEvidence("مصدر غير محدد").key)
    }
}