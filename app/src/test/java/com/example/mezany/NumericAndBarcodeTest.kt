package com.example.mezany

import org.junit.Assert.*
import org.junit.Test

class NumericAndBarcodeTest {
    @Test fun acceptsArabicIndicNumbers() {
        assertEquals(150.0,parseNumber("١٥٠")!!,0.001)
        assertEquals(250.5,parseNumber("٢٥٠٫٥")!!,0.001)
        assertEquals(82.75,parseNumber("۸۲٫۷۵")!!,0.001)
        assertEquals(100.5,parseNumber("100,5")!!,0.001)
    }
    @Test fun rejectsUnsafeNumericInput() {
        assertNull(parseNumber("abc"))
        assertNull(parseNumber("NaN"))
        assertNull(parseNumber("∞"))
        assertNull(parseNumber(""))
    }
    @Test fun checksValidEANAndUPC() {
        assertTrue(validProductBarcode("4006381333931"))
        assertTrue(validProductBarcode("036000291452"))
        assertTrue(validProductBarcode("96385074"))
    }
    @Test fun rejectsInvalidOrAmbiguousBarcodes() {
        assertFalse(validProductBarcode("4006381333930"))
        assertFalse(validProductBarcode("123456789"))
        assertFalse(validProductBarcode("٣٦٠٠٠٢٩١٤٥٢"))
        assertFalse(validProductBarcode("invalid"))
    }
}
