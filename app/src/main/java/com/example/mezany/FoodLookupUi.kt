package com.example.mezany

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Search snapshots are prepared off the Compose/UI thread. A new query cancels
 * the old producer; callers must compare [query] and [evidenceFilter] before
 * showing results so a previous query cannot masquerade as the current one.
 *
 * Bounded debounce avoids scanning the offline food catalog once per keystroke.
 * SQLite writes and all meal-calorie calculations remain unchanged.
 */
internal data class FoodLookupUiResult(
    val query:String = "",
    val evidenceFilter:String = "all",
    val ready:Boolean = false,
    val foods:List<Food> = emptyList(),
    val presets:List<Preset> = emptyList()
) {
    fun isCurrent(expectedQuery:String,expectedFilter:String):Boolean =
        ready && query==expectedQuery && evidenceFilter==expectedFilter
}

@Composable
internal fun rememberFoodLookup(
    db:AppDatabase,
    query:String,
    refresh:Int,
    evidenceFilter:String="all",
    includePresets:Boolean=false
):FoodLookupUiResult {
    val result by produceState(
        initialValue=FoodLookupUiResult(),
        key1=db,key2=query,key3=refresh,key4=evidenceFilter,key5=includePresets
    ) {
        delay(170L)
        val loaded=withContext(Dispatchers.IO) {
            val foods=db.foods(query).filter {
                evidenceFilter=="all" || foodEvidence(it.source).key==evidenceFilter
            }
            val presets=if(includePresets && query.isNotBlank()) {
                db.presets().filter { foodNameMatches(it.title,query) }.take(4)
            } else emptyList()
            FoodLookupUiResult(query,evidenceFilter,true,foods,presets)
        }
        value=loaded
    }
    return result
}
