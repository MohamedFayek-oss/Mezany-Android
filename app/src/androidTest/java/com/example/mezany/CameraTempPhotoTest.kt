package com.example.mezany

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.FileNotFoundException

@RunWith(AndroidJUnit4::class)
class CameraTempPhotoTest {
    @Test fun fullResolutionCameraUsesPrivateCacheAndDeletesAfterUse() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val uri = CameraPhotoCapture.createTempUri(context)
        assertEquals("content", uri.scheme)
        assertEquals(context.packageName + ".capture", uri.authority)
        context.contentResolver.openOutputStream(uri)!!.use {
            it.write(byteArrayOf(21, 34, 55))
        }
        assertArrayEquals(byteArrayOf(21, 34, 55),
            context.contentResolver.openInputStream(uri)!!.use { it.readBytes() })
        CameraPhotoCapture.deleteTempUri(context, uri)
        try {
            context.contentResolver.openInputStream(uri)?.close()
            fail("Captured photo should be removed from private cache")
        } catch (_: FileNotFoundException) { }
    }
}
