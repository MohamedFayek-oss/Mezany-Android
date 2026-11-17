package com.example.mezany

import java.util.Locale

/** Search helper only: Arabic spelling variations are normalized without changing stored food names. */
internal fun normalizedFoodName(text: String): String = text
    .lowercase(Locale.ROOT)
    .replace(Regex("[\\u064B-\\u065F\\u0670\\u0640]"), "")
    .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
    .replace('ى', 'ي').replace('ؤ', 'و').replace('ئ', 'ي').replace('ة', 'ه')
    .replace(Regex("\\s+"), " ")
    .trim()

internal fun foodNameMatches(name: String, query: String): Boolean =
    normalizedFoodName(query).isBlank() || normalizedFoodName(name).contains(normalizedFoodName(query))
