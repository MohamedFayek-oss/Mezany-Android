package com.example.mezany

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** Synthetic bitmaps only; this does not measure real photo recognition. */
@RunWith(AndroidJUnit4::class)
class PhotoQaBitmapFingerprintTest {
    @Test fun samePhotoPixelsHaveSameEphemeralFingerprint() {
        val first=Bitmap.createBitmap(64,64,Bitmap.Config.ARGB_8888)
        val second=Bitmap.createBitmap(64,64,Bitmap.Config.ARGB_8888)
        try {
            first.eraseColor(Color.RED)
            second.eraseColor(Color.RED)
            val fp=sessionPhotoFingerprint(first)
            assertEquals(64,fp.length)
            assertEquals(fp,sessionPhotoFingerprint(second))
            second.eraseColor(Color.BLUE)
            assertNotEquals(fp,sessionPhotoFingerprint(second))
            // Exact pixel digest detects a one-pixel change, unlike a small thumbnail.
            second.eraseColor(Color.RED)
            second.setPixel(22,22,Color.BLUE)
            assertNotEquals(fp,sessionPhotoFingerprint(second))
            assertFalse(first.isRecycled)
        } finally {
            first.recycle()
            second.recycle()
        }
    }
}
