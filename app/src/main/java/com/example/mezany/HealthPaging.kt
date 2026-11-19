package com.example.mezany

/**
 * Health Connect can return "" instead of null for the final page on some
 * Android/provider combinations. Never send the empty token back to the API.
 *
 * A repeated cursor or an empty page with a continuation is treated as an
 * explicit failure, not a silently truncated health history.
 */
internal fun nextHealthPageToken(
    returnedToken: String?,
    recordsOnPage: Int,
    previouslySeen: MutableSet<String>
): String? {
    val token=returnedToken?.trim()?.takeIf{it.isNotEmpty()} ?: return null
    require(recordsOnPage>0) {
        "Health Connect أعاد صفحة قياسات فارغة مع استمرار التصفح"
    }
    check(previouslySeen.add(token)) {
        "Health Connect أعاد رمز صفحة قياسات متكرر"
    }
    return token
}
