package com.example.mezany

import android.graphics.Bitmap
import java.security.MessageDigest

/**
 * Compute a short-lived digest of a tiny normalized preview, to stop accidental
 * duplicate evaluation *within this screen session*. The hash is never saved to
 * SharedPreferences/SQLite/CSV and never sent to an API.
 *
 * This cannot detect all crops, edits, or duplicates from past sessions.
 */
internal fun sessionPhotoFingerprint(bitmap:Bitmap):String {
    require(!bitmap.isRecycled && bitmap.width>0 && bitmap.height>0)
    val size=48
    val thumbnail=Bitmap.createScaledBitmap(bitmap,size,size,false)
    return try {
        val pixels=IntArray(size*size)
        thumbnail.getPixels(pixels,0,size,0,0,size,size)
        val bytes=ByteArray(pixels.size*4)
        for(i in pixels.indices) {
            val p=pixels[i]
            val at=i*4
            bytes[at]=(p ushr 24).toByte()
            bytes[at+1]=(p ushr 16).toByte()
            bytes[at+2]=(p ushr 8).toByte()
            bytes[at+3]=p.toByte()
        }
        val hex="0123456789abcdef"
        val digest=MessageDigest.getInstance("SHA-256").digest(bytes)
        buildString(digest.size*2) {
            for(b in digest) {
                val value=b.toInt() and 0xff
                append(hex[value ushr 4])
                append(hex[value and 0x0f])
            }
        }
    } finally {
        if(thumbnail!==bitmap) thumbnail.recycle()
    }
}
