package com.example.mezany

import org.junit.Assert.*
import org.junit.Test

class PhotoQaCsvTest {
    @Test fun exportsOnlyAnonymousQaDataAndSafeSpreadsheetCells() {
        val now=1795000000000L
        val sample=PhotoQaSample(
            "كشري",
            listOf("رز","كشري", "=HYPERLINK(\"https://invalid.example\",\"bad\")"),
            130L,now
        )
        val csv=photoQaCsv(listOf(sample))
        assertTrue(csv.startsWith("sample,reference,guess_1,guess_2,guess_3"))
        assertTrue(csv.contains("\"كشري\""))
        assertTrue(csv.contains("\"'="))
        assertTrue(csv.contains("130"))
        assertTrue(csv.contains(PHOTO_QA_RULE_VERSION))
        assertFalse(csv.contains("content://"))
        assertFalse(csv.contains("filename"))
        assertFalse(csv.contains("nationality"))
        assertFalse(csv.contains("gps"))
        assertEquals(2,csv.trim().lines().size)
        assertEquals(1,photoQaCsv(emptyList()).trim().lines().size)
    }
}
