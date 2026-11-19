package com.example.mezany

/**
 * Real-photo evaluation accounting. This deliberately does NOT operate on
 * image bytes, filenames, GPS, nationality, grams or calories.
 *
 * Truth must be chosen by the reviewer BEFORE showing the model's predictions.
 * An actual, independently reviewed dataset is still needed for credible
 * accuracy claims.
 */
internal object PhotoQaTruth {
    const val NOT_FOOD = "__not_food__"
    const val UNCLEAR = "__unclear__"
    val dishes = listOf(
        "كشري", "محشي", "محشي كرنب", "محشي كوسة", "ورق عنب",
        "فلافل", "فول", "ملوخية", "كفتة", "فتة",
        "رز", "مكرونة", "فراخ", "عيش", "بيض", "سمك",
        "بطاطس", "جبنة", "سلطة", "شوربة", "بيتزا", "ساندوتش", "كيك", "لحمة"
    )
    val all = dishes + listOf(NOT_FOOD, UNCLEAR)
    fun display(value:String):String = when(value) {
        NOT_FOOD -> "الصورة ليست لطعام"
        UNCLEAR -> "الصورة ملتبسة / لا يمكن تحديد الأكل"
        else -> value
    }
}

internal const val PHOTO_QA_RULE_VERSION = "mlkit-labels-17.0.9-mapping-20261119"
internal const val PHOTO_QA_LIMIT = 500

internal data class PhotoQaSample(
    val truth:String,
    val suggested:List<String>,
    val elapsedMs:Long,
    val reviewedAtMs:Long,
    val ruleVersion:String = PHOTO_QA_RULE_VERSION
) {
    init {
        require(truth in PhotoQaTruth.all) {"Unknown review category"}
        require(suggested.size<=8 && suggested.all { it.isNotBlank() && it.length<=80 })
        require(suggested.distinct().size==suggested.size) {"Repeated predictions"}
        require(elapsedMs in 0L..600_000L) {"Invalid inference duration"}
        require(reviewedAtMs>0)
        require(ruleVersion.isNotBlank() && ruleVersion.length<=100)
    }
}

internal data class PhotoQaScore(
    val total:Int,
    val knownFoodCount:Int,
    val negativeCount:Int,
    val top1Hits:Int,
    val top3Hits:Int,
    val negativeFalseSuggestions:Int,
    val abstainedAll:Int,
    val knownFoodAbstentions:Int,
    val byDish:Map<String,Pair<Int,Int>>
) {
    val top1Rate get() = if(knownFoodCount>0) top1Hits.toDouble()/knownFoodCount else null
    val top3Rate get() = if(knownFoodCount>0) top3Hits.toDouble()/knownFoodCount else null
    val negativeFalseSuggestionRate get() =
        if(negativeCount>0) negativeFalseSuggestions.toDouble()/negativeCount else null
    val abstentionRate get() = if(total>0) abstainedAll.toDouble()/total else null
}

/**
 * Never mix different mapping/model versions into one accuracy percentage.
 * Historical rows remain in storage/CSV, but only the requested version is
 * counted for statistics. A release migration must not change this behavior.
 */
internal fun photoQaScore(
    samples:List<PhotoQaSample>,
    ruleVersion:String=PHOTO_QA_RULE_VERSION
):PhotoQaScore {
    val compatible=samples.filter { it.ruleVersion==ruleVersion }
    val positive=compatible.filter{it.truth in PhotoQaTruth.dishes}
    val negative=compatible.filter{it.truth==PhotoQaTruth.NOT_FOOD ||
        it.truth==PhotoQaTruth.UNCLEAR}
    val dishStats=positive.groupBy{it.truth}.mapValues { (_,rows) ->
        rows.size to rows.count { it.truth in it.suggested.take(3) }
    }.toSortedMap()
    return PhotoQaScore(
        total=compatible.size,
        knownFoodCount=positive.size,
        negativeCount=negative.size,
        top1Hits=positive.count { it.suggested.firstOrNull()==it.truth },
        top3Hits=positive.count { it.truth in it.suggested.take(3) },
        negativeFalseSuggestions=negative.count { it.suggested.isNotEmpty() },
        abstainedAll=compatible.count { it.suggested.isEmpty() },
        knownFoodAbstentions=positive.count { it.suggested.isEmpty() },
        byDish=dishStats
    )
}
