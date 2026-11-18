package com.example.mezany

/** Existing Food.source strings are preserved for old records/backups.
 * This read-only classification never upgrades community data to verified.
 */
internal data class FoodEvidence(
    val key:String,
    val label:String,
    val note:String,
    val priority:Int
)
internal fun foodEvidence(source:String):FoodEvidence = when {
    source.contains("مراجعة المستخدم من ملصق") ||
        source.contains("نقل يدوي ومراجعة المستخدم") ->
        FoodEvidence("label","ملصق راجعه المستخدم",
            "القيم نُقلت من عبوة وراجعها المستخدم، ولم تتحقق منها جهة مستقلة.",0)
    source.startsWith("عدّله المستخدم") ->
        FoodEvidence("user","قيمة صححها المستخدم",
            "القيمة عُدلت محليًا؛ لا توجد مراجعة غذائية مستقلة.",1)
    source.startsWith("أدخله المستخدم") ||
        source.contains("مدخل يدوي") ->
        FoodEvidence("user","مدخل يدوي",
            "تأكد من المصدر والمقادير قبل الاعتماد على القيمة.",2)
    source.contains("Open Food Facts",ignoreCase=true) ||
        source.contains("OFF:") ->
        FoodEvidence("community","بيانات مجتمعية",
            "منتج من Open Food Facts، قد تكون قيمه ناقصة أو قديمة. راجع العبوة.",3)
    source.contains("تقدير") ||
        source.contains("أولي") ->
        FoodEvidence("estimate","تقدير عام",
            "السعرات لكل 100 جم تقريبية، وخصوصًا الأطعمة المطبوخة والزيوت.",4)
    else -> FoodEvidence("other","مصدر آخر",
        "راجع طريقة حساب القيمة ومصدرها قبل تسجيل الوجبة.",5)
}
