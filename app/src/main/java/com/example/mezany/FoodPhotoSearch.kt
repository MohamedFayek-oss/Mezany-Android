package com.example.mezany

/**
 * Conservative bridge from general on-device image labels to local food searches.
 * These are merely search suggestions; not nutrition recognition or calorie estimates.
 */
internal fun foodSearchFromImageLabel(raw:String):String? {
    val value=raw.lowercase().trim()
    return when {
        value.contains("rice") -> "رز"
        value.contains("pasta") || value.contains("spaghetti") || value.contains("noodle") -> "مكرونة"
        value.contains("pizza") -> "بيتزا"
        value.contains("bread") || value.contains("toast") -> "عيش"
        value.contains("chicken") || value.contains("poultry") -> "فراخ"
        value.contains("egg") -> "بيض"
        value.contains("fish") || value.contains("seafood") -> "سمك"
        value.contains("soup") -> "شوربة"
        value.contains("salad") -> "سلطة"
        value.contains("cheese") -> "جبنة"
        value.contains("sandwich") || value.contains("burger") -> "ساندوتش"
        value.contains("cake") -> "كيك"
        value.contains("fruit") -> "فاكهة"
        value.contains("vegetable") -> "خضار"
        value.contains("meat") || value.contains("steak") -> "لحمة"
        value.contains("potato") || value.contains("french fries") -> "بطاطس"
        else -> null
    }
}
