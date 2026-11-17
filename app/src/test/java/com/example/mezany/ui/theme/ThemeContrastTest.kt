package com.example.mezany.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min

/** Programmatic brand-palette contrast checks, not a substitute for device/large-font UI review. */
class ThemeContrastTest {
    private fun channel(value: Float): Double {
        val v=value.toDouble()
        return if(v <= 0.04045) v/12.92 else Math.pow((v+0.055)/1.055,2.4)
    }
    private fun luminance(color: Color): Double =
        channel(color.red)*0.2126 + channel(color.green)*0.7152 + channel(color.blue)*0.0722
    private fun contrast(a: Color,b: Color): Double {
        val x=luminance(a); val y=luminance(b)
        return (max(x,y)+0.05)/(min(x,y)+0.05)
    }

    @Test fun darkTextOnLightBackgroundIsReadable() {
        assertTrue(contrast(BrandInk, BrandBackground)>=4.5)
    }
    @Test fun lightTextOnDarkBackgroundIsReadable() {
        assertTrue(contrast(BrandInkNight, BrandBackgroundNight)>=4.5)
    }
    @Test fun primaryButtonTextIsReadableInBothModes() {
        assertTrue(contrast(Color.White, BrandGreen)>=4.5)
        assertTrue(contrast(Color(0xFF073E2E), BrandGreenDark)>=4.5)
    }
    @Test fun supportingTextUsesReadableSurfaceContrast() {
        assertTrue(contrast(Color(0xFF485E54), BrandSurfaceTint)>=4.5)
        assertTrue(contrast(Color(0xFFC4D8CC), BrandSurfaceTintNight)>=4.5)
    }
}
