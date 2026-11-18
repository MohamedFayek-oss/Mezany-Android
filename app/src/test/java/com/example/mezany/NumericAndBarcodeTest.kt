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
    @Test fun upcEIsExpandedAsUpcAAndNotTreatedAsEan8() {
        // Generate a valid check digit from the corresponding 11-digit UPC-A.
        val base="01234500005"
        var code=""
        for(n in 0..9) if(validProductBarcode(base+n)) {
            code=(base+n);break
        }
        assertTrue(code.isNotBlank())
        val short="0123455"+code.last()
        assertEquals(code,expandUpcE(short))
        assertNull(expandUpcE("01234559"))
    }
    @Test fun rejectsInvalidOrAmbiguousBarcodes() {
        assertFalse(validProductBarcode("4006381333930"))
        assertFalse(validProductBarcode("123456789"))
        assertFalse(validProductBarcode("٣٦٠٠٠٢٩١٤٥٢"))
        assertFalse(validProductBarcode("invalid"))
    }
}
