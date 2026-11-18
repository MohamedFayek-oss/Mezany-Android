package com.example.mezany

/**
 * Conservative, non-authoritative hint extraction from label OCR.
 * Never converts kJ to kcal, never assumes serving-size values are per 100 g.
 * A human must review both the figures and the stated basis before saving.
 */
internal data class LabelHints(
    val kcal100:Double?,
    val protein100:Double?,
    val mentionsPer100g:Boolean,
    val ambiguousColumns:Boolean
)

internal fun nutritionLabelHints(raw:String):LabelHints {
    val text=raw.trim().map { char -> when(char) {
        in '٠'..'٩' -> ('0'.code + (char.code - '٠'.code)).toChar()
        in '۰'..'۹' -> ('0'.code + (char.code - '۰'.code)).toChar()
        '٫','،' -> '.'
        else -> char
    } }.joinToString("")
    val per100=Regex(
        "(?i)(?:per\\s*100\\s*(?:g|gr|gram|grams)\\b|لكل\\s*100\\s*(?:ج(?:رام|م)?|غرام)\\b|/\\s*100\\s*g\\b)"
    ).containsMatchIn(text)
    val lines=text.lines()
    val calorieRow=lines.filter{Regex("(?i)kcal|calories|calorie|السعرات").containsMatchIn(it)}
    val kcalExplicit=Regex("(?i)(\\d{1,4}(?:[.,]\\d{1,2})?)\\s*kcal\\b")
    val kcalPlain=Regex("(?i)\\b(?:calories|calorie|السعرات)\\s*[:=]?\\s*(\\d{1,4}(?:[.,]\\d{1,2})?)")
    val kcalCandidates=calorieRow.flatMap { row ->
        val withUnits=kcalExplicit.findAll(row).mapNotNull{it.groupValues[1].asDecimal()}.toList()
        if(withUnits.isNotEmpty())withUnits
        else kcalPlain.findAll(row).mapNotNull{it.groupValues[1].asDecimal()}.toList()
    }.distinct()
    val proteinRow=lines.filter{Regex("(?i)protein|بروتين").containsMatchIn(it)}
    val proteinRe=Regex("(?i)(?:protein|بروتين)\\s*(?:\\(g\\))?\\s*[:=]?\\s*(\\d{1,3}(?:[.,]\\d{1,2})?)")
    val proteinCandidates=proteinRow.flatMap{row->
        proteinRe.findAll(row).mapNotNull{it.groupValues[1].asDecimal()}.toList()
    }.distinct()
    val kcal=kcalCandidates.singleOrNull()?.takeIf{it in 0.0..1000.0}
    val protein=proteinCandidates.singleOrNull()?.takeIf{it in 0.0..100.0}
    val ambiguous=kcalCandidates.size>1||proteinCandidates.size>1 ||
        (per100 && Regex("(?i)(per\\s*serving|لكل\\s*حصة)").containsMatchIn(text))
    return LabelHints(
        kcal100=if(per100 && !ambiguous)kcal else null,
        protein100=if(per100 && !ambiguous)protein else null,
        mentionsPer100g=per100,
        ambiguousColumns=ambiguous
    )
}

private fun String.asDecimal():Double? =
    replace(',','.').toDoubleOrNull()?.takeIf{it.isFinite()}
