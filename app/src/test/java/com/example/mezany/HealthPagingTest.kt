package com.example.mezany

import org.junit.Assert.*
import org.junit.Test

class HealthPagingTest {
    private inline fun rejects(block:()->Unit) {
        try { block(); fail("Unexpectedly accepted invalid Health Connect pagination") }
        catch (_: IllegalArgumentException) {}
    }

    @Test fun acceptsNullEmptyAndWhitespaceAsEndOfPages() {
        val seen=mutableSetOf<String>()
        assertNull(nextHealthPageToken(null,10,seen))
        assertNull(nextHealthPageToken("",10,seen))
        assertNull(nextHealthPageToken("   ",0,seen))
        assertTrue(seen.isEmpty())
    }

    @Test fun traversesUniquePagesAndStopsAtBlankEnd() {
        val seen=mutableSetOf<String>()
        assertEquals("page-2",nextHealthPageToken("page-2",500,seen))
        assertEquals(" page-3 ",nextHealthPageToken(" page-3 ",15,seen))
        assertNull(nextHealthPageToken("",3,seen))
        assertEquals(setOf("page-2"," page-3 "),seen)
    }

    @Test fun failsClosedOnRepeatedTokenInsteadOfHanging() {
        val seen=mutableSetOf<String>()
        assertEquals("repeat",nextHealthPageToken("repeat",200,seen))
        try {
            nextHealthPageToken("repeat",200,seen)
            fail("Repeated cursor caused endless pagination")
        } catch (_:IllegalStateException) {}
    }

    @Test fun rejectsEmptyPageWithContinuationInsteadOfInfiniteLoop() {
        rejects { nextHealthPageToken("more",0,mutableSetOf()) }
        rejects { nextHealthPageToken("more",-1,mutableSetOf()) }
    }

    @Test fun independentTypesHaveIndependentCursors() {
        val weightTokens=mutableSetOf<String>()
        val fatTokens=mutableSetOf<String>()
        assertEquals("same",nextHealthPageToken("same",1,weightTokens))
        assertEquals("same",nextHealthPageToken("same",1,fatTokens))
    }
}
