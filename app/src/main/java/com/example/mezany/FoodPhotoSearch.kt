package com.example.mezany

import java.util.Locale

/**
 * Conservative, deliberately narrow bridge from general ML Kit image labels to
 * search queries. It does NOT recognize a dish or estimate calories/portion.
 *
 * A photo label must name a food class explicitly. Generic food/scene names,
 * non-food objects ("rice cooker", "eggplant" as egg), mixed dishes and
 * unsupported Egyptian dishes abstain rather than offering a misleading food.
 */
internal const val MIN_FOOD_PHOTO_LABEL_CONFIDENCE = .55f

internal fun foodSearchFromImageLabel(raw:String):String? {
    val label=raw.lowercase(Locale.ROOT).trim()
    val words=Regex("[\\p{L}]+").findAll(label).map { it.value }.toList()
    if(words.isEmpty()) return null
    val tokens=words.toSet()

    // Scene / utensil context is not a food photo, even if a food word appears.
    if(tokens.any { it in setOf(
            "cooker","machine","peeler","grinder","knife","tank","pond",
            "coop","farm","field","plant","stand","rack","box","toy",
            "painting","illustration","logo","package","packaging","board"
        ) }) return null
    // These food-shaped English words are not the same as their prefix token.
    if(tokens.any { it in setOf(
            "breadfruit","eggplant","chickenpox","ricepaper","fishbowl",
            "ricecake","ricepudding"
        ) }) return null

    // A mixed plate or a distinct dish cannot be collapsed to one ingredient.
    if(tokens.contains("and") || tokens.contains("with") || tokens.contains("plus"))
        return null
    if(listOf(
            "rice pudding","rice cake","rice paper","chicken soup",
            "fish cake","pasta salad","potato salad","fruit cake"
        ).any { label.contains(it) }) return null

    // Only *explicitly named* Egyptian dishes are mapped to local catalog
    // searches. General "rice", "pasta" or "vegetable" labels cannot prove
    // that a photo shows koshari, mahshi, falafel or molokhia.
    val namedDish=when {
        tokens.any { it in setOf("koshari","koshary","kosharee") } -> "كشري"
        tokens.any { it in setOf("molokhia","molokhiya","molokheya") } -> "ملوخية"
        tokens.any { it in setOf("falafel","taameya","taamiya") } -> "فلافل"
        tokens.contains("mahshi") -> "محشي"
        tokens.contains("kofta") -> "كفتة"
        tokens.contains("fatta") -> "فتة"
        tokens.containsAll(setOf("ful","medames")) ||
            tokens.containsAll(setOf("foul","medames")) -> "فول"
        tokens.containsAll(setOf("stuffed","grape","leaves")) -> "ورق عنب"
        tokens.containsAll(setOf("stuffed","cabbage")) -> "محشي كرنب"
        tokens.containsAll(setOf("stuffed","zucchini")) -> "محشي كوسة"
        else -> null
    }
    if(namedDish!=null) {
        // "falafel sandwich" must not be treated as plain falafel.
        if(tokens.any { it in setOf("sandwich","burger","wrap","pizza") }) return null
        return namedDish
    }

    val classes=listOfNotNull(
        "رز".takeIf { tokens.contains("rice") },
        "مكرونة".takeIf { tokens.any { it in setOf("pasta","spaghetti","noodle","noodles","macaroni") } },
        "بيتزا".takeIf { tokens.contains("pizza") },
        "عيش".takeIf { tokens.any { it in setOf("bread","toast","baguette") } },
        "فراخ".takeIf { tokens.any { it in setOf("chicken","hen") } },
        "بيض".takeIf { tokens.any { it in setOf("egg","eggs","omelet","omelette") } },
        "سمك".takeIf { tokens.any { it in setOf("fish","salmon","tuna","sardine","sardines") } },
        "شوربة".takeIf { tokens.contains("soup") },
        "سلطة".takeIf { tokens.contains("salad") },
        "جبنة".takeIf { tokens.any { it in setOf("cheese","feta","cheddar") } },
        "ساندوتش".takeIf { tokens.any { it in setOf("sandwich","burger","hamburger") } },
        "كيك".takeIf { tokens.contains("cake") },
        "لحمة".takeIf { tokens.any { it in setOf("meat","steak","beef","lamb") } },
        "بطاطس".takeIf { tokens.any { it in setOf("potato","potatoes","fries") } }
    ).distinct()

    // Multiple classes in a single classification label are ambiguous:
    // individual, separately confident labels may still be searched.
    return classes.singleOrNull()
}

/** Consistent confidence filter for BOTH suggested foods and fallback searches. */
internal fun foodSearchQueriesFromPhoto(
    labels:List<Pair<String,Float>>
):List<String> = labels
    .asSequence()
    .filter { (_,confidence)->confidence.isFinite() && confidence>=MIN_FOOD_PHOTO_LABEL_CONFIDENCE }
    .sortedByDescending { it.second }
    .mapNotNull { foodSearchFromImageLabel(it.first) }
    .distinct()
    .toList()
