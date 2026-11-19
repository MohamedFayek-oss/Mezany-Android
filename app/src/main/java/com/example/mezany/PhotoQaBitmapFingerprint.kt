package com.example.mezany

import android.graphics.Bitmap
import java.security.MessageDigest

/**
 * Exact, memory-only SHA-256 of the decoded photo used by the on-device model.
 * We include dimensions and digest each original pixel row without allocating
 * another full-size bitmap. This avoids near-identical thumbnail collisions.
 *
 * Never saved, logged, exported, or uploaded. Detects exact decoded duplicates
 * in this screen session ONLY, not altered crops or previous sessions.
 */
internal fun sessionPhotoFingerprint(bitmap:Bitmap):String {
    require(!bitmap.isRecycled && bitmap.width>0 && bitmap.height>0)
    val digest=MessageDigest.getInstance("SHA-256")
    val width=bitmap.width
    val height=bitmap.height
    digest.update(byteArrayOf(
        (width ushr 24).toByte(),(width ushr 16).toByte(),
        (width ushr 8).toByte(),width.toByte(),
        (height ushr 24).toByte(),(height ushr 16).toByte(),
        (height ushr 8).toByte(),height.toByte()
    ))
    val pixels=IntArray(width)
    val bytes=ByteArray(width*4)
    for(y in 0 until height) {
        bitmap.getPixels(pixels,0,width,0,y,width,1)
        for(i in pixels.indices) {
            val p=pixels[i]
            val at=i*4
            bytes[at]=(p ushr 24).toByte()
            bytes[at+1]=(p ushr 16).toByte()
            bytes[at+2]=(p ushr 8).toByte()
            bytes[at+3]=p.toByte()
        }
        digest.update(bytes)
    }
    val hex="0123456789abcdef"
    return buildString(64) {
        for(b in digest.digest()) {
            val value=b.toInt() and 0xff
            append(hex[value ushr 4])
            append(hex[value and 0x0f])
        }
    }
}
