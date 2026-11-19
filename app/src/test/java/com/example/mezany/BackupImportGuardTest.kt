package com.example.mezany

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.InputStream

class BackupImportGuardTest {
    @Test fun smallEncryptedPayloadRemainsByteForByteIdentical() {
        val source = byteArrayOf(0, 1, 2, -1, 17, 0, 42, 5, 6)
        assertArrayEquals(source, BackupImportGuard.readBounded(ByteArrayInputStream(source), 10))
    }

    @Test fun exactLimitAndLargerFilesAreRejected() {
        for (count in listOf(10, 11, 100)) {
            try {
                BackupImportGuard.readBounded(ByteArrayInputStream(ByteArray(count)), 10)
                fail("Expected rejection of $count bytes")
            } catch (_: IllegalArgumentException) {
                // Import must fail *before* the caller attempts JSON restore.
            }
        }
    }

    @Test fun unknownSizeProviderCannotStreamUnboundedData() {
        var bytesServed = 0
        val maliciousStream = object : InputStream() {
            override fun read(): Int { bytesServed++; return 7 }
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                val amount = minOf(len, 8)
                b.fill(7, off, off + amount)
                bytesServed += amount
                return amount // Endless provider, no EOF and no known statSize.
            }
        }
        try {
            BackupImportGuard.readBounded(maliciousStream, 65)
            fail("Expected bounded import to reject endless provider")
        } catch (_: IllegalArgumentException) {
            assertTrue("Must stop before unbounded stream", bytesServed <= 72)
        }
    }

    @Test fun emptyAndZeroProgressStreamsDoNotHang() {
        assertArrayEquals(byteArrayOf(), BackupImportGuard.readBounded(ByteArrayInputStream(byteArrayOf()), 10))
        var first = true
        val sometimesEmpty = object : InputStream() {
            override fun read(): Int = 12
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                if (first) { first = false; return 0 }
                return -1
            }
        }
        assertArrayEquals(byteArrayOf(12), BackupImportGuard.readBounded(sometimesEmpty, 10))
    }

    @Test fun invalidLimitIsRejected() {
        try {
            BackupImportGuard.readBounded(ByteArrayInputStream(byteArrayOf(1)), 0)
            fail("Expected invalid limit rejection")
        } catch (_: IllegalArgumentException) {}
    }
}
