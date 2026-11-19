package com.example.mezany

/**
 * Checks minimum sample counts and class balance before INDEPENDENT review.
 * Does not establish model accuracy: independently verified ground truth,
 * duplicate checks, permissions, lighting and device diversity are manual.
 * Reads labels only; no image bytes, files, identities or nationality.
 */
internal data class PhotoQaCoverage(
    val total:Int,
    val foodCount:Int,
    val notFoodCount:Int,
    val unclearCount:Int,
    val representedDishGroups:Int,
    val priorityDishGroups:Map<String,Int>,
    val blockers:List<String>
) {
    val meetsMinimumCounts:Boolean get()=blockers.isEmpty()
}

internal fun photoQaDishGroup(truth:String):String =
    if(truth in setOf("محشي","محشي كرنب","محشي كوسة","ورق عنب"))
        "محشي"
    else truth

internal fun photoQaCoverage(
    samples:List<PhotoQaSample>,
    ruleVersion:String=PHOTO_QA_RULE_VERSION
):PhotoQaCoverage {
    val current=samples.filter { it.ruleVersion==ruleVersion }
    val known=current.filter { it.truth in PhotoQaTruth.dishes }
    val notFood=current.count { it.truth==PhotoQaTruth.NOT_FOOD }
    val unclear=current.count { it.truth==PhotoQaTruth.UNCLEAR }
    val byGroup=known.groupingBy { photoQaDishGroup(it.truth) }.eachCount()
    val priority=listOf("كشري","محشي","فلافل","فول","ملوخية")
        .associateWith { byGroup[it] ?: 0 }
    val represented=byGroup.count { it.value>=5 }
    val blockers=buildList {
        if(current.size<200) add("إجمالي الصور أقل من 200 ("+current.size+"/200)")
        if(known.size<120) add("صور الأكل المرجعية أقل من 120 ("+known.size+"/120)")
        if(notFood<20) add("صور غير الطعام أقل من 20 ("+notFood+"/20)")
        if(unclear<20) add("الصور الملتبسة أقل من 20 ("+unclear+"/20)")
        if(represented<12) add("الأصناف الممثلة بخمس صور على الأقل أقل من 12 ("+represented+"/12)")
        for((dish,count) in priority) {
            if(count<8) add("عينات "+dish+" أقل من 8 ("+count+"/8)")
        }
    }
    return PhotoQaCoverage(
        total=current.size,
        foodCount=known.size,
        notFoodCount=notFood,
        unclearCount=unclear,
        representedDishGroups=represented,
        priorityDishGroups=priority,
        blockers=blockers
    )
}
