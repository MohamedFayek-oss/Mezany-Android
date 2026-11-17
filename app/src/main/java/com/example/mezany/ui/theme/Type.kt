package com.example.mezany.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Arabic-friendly type scale. No forced letter spacing, which can disrupt
// joining glyphs and make mixed Arabic/number labels harder to read.
val Typography = Typography(
    titleLarge = TextStyle(
        fontFamily=FontFamily.Default, fontWeight=FontWeight.Bold,
        fontSize=22.sp, lineHeight=30.sp, letterSpacing=0.sp
    ),
    titleMedium = TextStyle(
        fontFamily=FontFamily.Default, fontWeight=FontWeight.SemiBold,
        fontSize=17.sp, lineHeight=26.sp, letterSpacing=0.sp
    ),
    titleSmall = TextStyle(
        fontFamily=FontFamily.Default, fontWeight=FontWeight.SemiBold,
        fontSize=15.sp, lineHeight=23.sp, letterSpacing=0.sp
    ),
    bodyLarge = TextStyle(
        fontFamily=FontFamily.Default, fontWeight=FontWeight.Normal,
        fontSize=16.sp, lineHeight=26.sp, letterSpacing=0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily=FontFamily.Default, fontWeight=FontWeight.Normal,
        fontSize=14.sp, lineHeight=23.sp, letterSpacing=0.sp
    ),
    bodySmall = TextStyle(
        fontFamily=FontFamily.Default, fontWeight=FontWeight.Normal,
        fontSize=12.sp, lineHeight=19.sp, letterSpacing=0.sp
    ),
    labelLarge = TextStyle(
        fontFamily=FontFamily.Default, fontWeight=FontWeight.Medium,
        fontSize=14.sp, lineHeight=21.sp, letterSpacing=0.sp
    ),
    labelMedium = TextStyle(
        fontFamily=FontFamily.Default, fontWeight=FontWeight.Medium,
        fontSize=12.sp, lineHeight=18.sp, letterSpacing=0.sp
    )
)
