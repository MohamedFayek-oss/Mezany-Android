package com.example.mezany

/**
 * Suggestions from a general-purpose image classifier are NOT proof that the food
 * is present. Match only explicit known food labels against the offline catalog.
 * Return stable, unique food IDs; never create a meal or infer a serving size.
 */
internal fun suggestedFoodsFromPhoto(
    labels:List<Pair<String,Float>>,
    lookup:(String)->List<Food>,
    limit:Int=8
):List<Food> {
    if(limit<=0)return emptyList()
    val suggestions=LinkedHashMap<Long,Food>()
    for((label,confidence) in labels.sortedByDescending{it.second}) {
        if(!confidence.isFinite() || confidence<.55f)continue
        val query=foodSearchFromImageLabel(label)?:continue
        for(food in lookup(query).take(4)) {
            suggestions.putIfAbsent(food.id,food)
            if(suggestions.size>=limit)return suggestions.values.toList()
        }
    }
    return suggestions.values.toList()
}
