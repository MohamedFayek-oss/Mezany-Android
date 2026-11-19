package com.example.mezany

import java.io.ByteArrayOutputStream
import java.io.InputStream

/**
 * Reads an encrypted backup from a content provider without trusting its
 * advertised size. Some Android providers report statSize = -1 or lie about
 * the length; readBytes() would otherwise allocate until EOF.
 *
 * Keep the strict limit used by the existing restore UI (size < 50 MB).
 * Never interprets, decrypts or writes user data.
 */
internal object BackupImportGuard {
    const val MAX_ENCRYPTED_BYTES = 50_000_000

    fun readBounded(input: InputStream, maxBytes: Int = MAX_ENCRYPTED_BYTES): ByteArray {
        require(maxBytes > 0) { "Invalid backup limit" }
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val count = input.read(buffer)
            if (count == -1) break
            if (count == 0) {
                // Guard against a misbehaving InputStream that reports no progress.
                val single = input.read()
                if (single == -1) break
                require(out.size() < maxBytes - 1) { "النسخة أكبر من الحد المسموح" }
                out.write(single)
            } else {
                require(count <= maxBytes - 1 - out.size()) { "النسخة أكبر من الحد المسموح" }
                out.write(buffer, 0, count)
            }
        }
        return out.toByteArray()
    }
}
