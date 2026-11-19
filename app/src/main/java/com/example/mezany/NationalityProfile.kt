package com.example.mezany

/**
 * Optional self-declared nationality. This is NOT a cuisine preference,
 * food origin, locale, ethnic classification, or an image recognition result.
 *
 * Never infer this value from device language/location or send it online.
 * A future AI assistant may offer to use it only after specific user consent.
 */
internal object NationalityProfile {
    const val KEY = "profile_nationality"
    const val MAX_CHARS = 80

    /** Null means not supplied. Multiple nationalities can be entered as text. */
    fun normalize(raw: String): String? {
        require(raw.none { it.isISOControl() }) {
            "اكتب الجنسية في سطر واحد بدون رموز تحكم."
        }
        val normalized = raw.trim().replace(Regex(" {2,}"), " ")
        if (normalized.isEmpty()) return null
        require(normalized.length <= MAX_CHARS) {
            "الجنسية لا تتجاوز 80 حرفًا."
        }
        require(normalized.any { it.isLetter() }) {
            "الجنسية يجب أن تحتوي على حروف."
        }
        return normalized
    }
}
