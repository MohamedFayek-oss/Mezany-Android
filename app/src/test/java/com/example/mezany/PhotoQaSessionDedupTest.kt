package com.example.mezany

import org.junit.Assert.*
import org.junit.Test

class PhotoQaSessionDedupTest {
    private fun fingerprint(c:Char):String= c.toString().repeat(64)
    private val sample=PhotoQaSample("كشري",listOf("كشري"),100L,1795000000000L)

    @Test fun repeatOnlyBlocksAfterSuccessfulSave() {
        val seen=PhotoQaSessionDedup()
        val fp=fingerprint('a')
        assertFalse(seen.alreadyAccepted(fp))
        assertFalse(maySavePhotoQaResult(sample,false,fp,seen))
        assertTrue(maySavePhotoQaResult(sample,true,fp,seen))
        // If the reviewer discards an unsaved preview, the photo is allowed again.
        assertFalse(seen.alreadyAccepted(fp))
        assertTrue(seen.acceptSaved(fp))
        assertTrue(seen.alreadyAccepted(fp))
        assertFalse(maySavePhotoQaResult(sample,true,fp,seen))
        assertFalse(seen.acceptSaved(fp))
        assertEquals(1,seen.acceptedCount)
    }

    @Test fun distinctImagesAllowedAndClearResetsOnlySession() {
        val seen=PhotoQaSessionDedup()
        val one=fingerprint('1')
        val two=fingerprint('2')
        assertTrue(seen.acceptSaved(one))
        assertTrue(maySavePhotoQaResult(sample,true,two,seen))
        assertTrue(seen.acceptSaved(two))
        assertEquals(2,seen.acceptedCount)
        seen.clear()
        assertEquals(0,seen.acceptedCount)
        assertTrue(maySavePhotoQaResult(sample,true,one,seen))
    }

    @Test fun invalidOrMissingReviewNeverGetsSaved() {
        val seen=PhotoQaSessionDedup()
        assertFalse(maySavePhotoQaResult(null,true,fingerprint('a'),seen))
        assertFalse(maySavePhotoQaResult(sample,true,null,seen))
        assertFalse(maySavePhotoQaResult(sample,false,fingerprint('a'),seen))
        try {
            seen.acceptSaved("not a hash")
            fail("Malformed fingerprint accepted")
        } catch (_:IllegalArgumentException) {}
        assertEquals(0,seen.acceptedCount)
    }
}
