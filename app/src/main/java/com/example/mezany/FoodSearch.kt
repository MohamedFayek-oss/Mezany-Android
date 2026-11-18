package com.example.mezany

import java.util.Locale
import kotlin.math.abs

/** Arabic normalization is used for matching only; original labels remain intact. */
internal fun normalizedFoodName(text: String): String = text
    .lowercase(Locale.ROOT)
    .replace(Regex("[\\u064B-\\u065F\\u0670\\u0640]"), "")
    .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
    .replace('ى', 'ي').replace('ؤ', 'و').replace('ئ', 'ي').replace('ة', 'ه')
    .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
    .replace(Regex("\\s+"), " ")
    .trim()

internal fun foodNameMatches(name:String,query:String):Boolean =
    foodSearchScore(name,query, emptyList()) < Int.MAX_VALUE

/**
 * Rank prefixes first, then interior matches, aliases and modest typos.
 * With a short query, typo matching is disabled to avoid noisy suggestions.
 */
internal fun foodSearchScore(name:String, query:String, aliases:List<String>):Int {
    val needle=normalizedFoodName(query)
    if(needle.isEmpty()) return 0
    val canonical=normalizedFoodName(name)
    if(canonical==needle) return 0
    if(canonical.startsWith(needle)) return 1
    if(canonical.split(' ').any{it.startsWith(needle)}) return 2
    if(canonical.contains(needle)) return 3
    val variants=aliases.map(::normalizedFoodName)
    if(variants.any{it==needle}) return 4
    if(variants.any{it.startsWith(needle)}) return 5
    if(variants.any{it.contains(needle)}) return 6
    if(needle.length>=4) {
        val pieces=(canonical.split(' ') + variants.flatMap{it.split(' ')})
        if(pieces.any { word ->
            abs(word.length-needle.length)<=1 && editDistanceWithinOne(word,needle)
        }) return 8
    }
    return Int.MAX_VALUE
}

private fun editDistanceWithinOne(a:String,b:String):Boolean {
    if(abs(a.length-b.length)>1)return false
    var i=0;var j=0;var edits=0
    while(i<a.length && j<b.length) {
        if(a[i]==b[j]) {i++;j++;continue}
        edits++
        if(edits>1)return false
        when {
            a.length>b.length -> i++
            b.length>a.length -> j++
            else -> {i++;j++}
        }
    }
    return edits + (a.length-i) + (b.length-j) <=1
}
