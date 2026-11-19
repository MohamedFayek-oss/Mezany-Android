package com.example.mezany

/**
 * Layout breakpoints use logical dp and the user's font scale, never raw
 * physical pixels or a hardcoded phone model. The layout must work on
 * compact phones, portrait phones and larger/foldable windows.
 */
internal data class MobileLayout(
    val compactHeader:Boolean,
    val iconOnlyNavigation:Boolean,
    val stackedDayHeader:Boolean,
    val stackedSummaryTiles:Boolean,
    val stackedFoodInputs:Boolean,
    val horizontalGutterDp:Int
)

internal fun mobileLayout(
    availableWidthDp:Float,
    fontScale:Float
):MobileLayout {
    val width=availableWidthDp.coerceAtLeast(0f)
    val scale=if(fontScale.isFinite() && fontScale>0f) fontScale else 1f
    return MobileLayout(
        compactHeader=width<410f || scale>=1.3f,
        iconOnlyNavigation=width<=380f || scale>=1.3f,
        stackedDayHeader=width<395f || scale>=1.3f,
        stackedSummaryTiles=width<380f || scale>=1.3f,
        stackedFoodInputs=width<390f || scale>=1.25f,
        horizontalGutterDp=if(width<=360f) 10 else 16
    )
}
