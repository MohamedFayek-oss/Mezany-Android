package com.example.mezany

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import com.example.mezany.core.FoodMath
import com.example.mezany.core.Ingredient
import java.time.LocalDate

@Composable
internal fun RecipeScreen(db:AppDatabase,day:String,refresh:Int,bump:()->Unit,notify:(String)->Unit) {
    var title by rememberSaveable {mutableStateOf("")}
    var foodSearch by rememberSaveable {mutableStateOf("")}
    var selectedFood by remember {mutableStateOf<Food?>(null)}
    var foodGrams by rememberSaveable {mutableStateOf("100")}
    val ingredients=remember {mutableStateListOf<RecipeItem>()}
    var selectedRecipeId by rememberSaveable{mutableStateOf<Long?>(null)}
    var yieldGrams by rememberSaveable{mutableStateOf("")}
    var estimatedYield by rememberSaveable{mutableStateOf(false)}
    var selectedBatchId by rememberSaveable{mutableStateOf<Long?>(null)}
    var portionGrams by rememberSaveable{mutableStateOf("")}
    var group by rememberSaveable{mutableStateOf("غداء")}
    val recipes=remember(refresh){db.recipes()}
    val batches=remember(refresh){db.batches()}
    // Load the full local catalogue once so selection does not depend on a SQL LIKE search.
    // This also gives a discoverable list when the user does not know the exact food name.
    val availableFoods=remember(refresh){db.foods("")}
    val matchingFoods=remember(availableFoods,foodSearch) {
        if(foodSearch.isBlank()) availableFoods else availableFoods.map{f->
            f to foodSearchScore(f.name,foodSearch,EgyptianFoodCatalog.aliasesFor(f.name))
        }.filter{it.second<Int.MAX_VALUE}.sortedBy{it.second}.map{it.first}
    }
    var ingredientMenuOpen by remember {mutableStateOf(false)}

    InfoCard("1. احفظ قالب وصفة البيت") {
        Hint("اكتب مكونات الوصفة قبل الطبخ. التوابل والمياه لا تضيف سعرات مهمة عادة، أما الزيت والسمنة فلازم يتحسبوا.")
        OutlinedTextField(value=title,onValueChange={title=it},label={Text("اسم الوصفة: ملوخية / كشري / محشي...")},modifier=Modifier.fillMaxWidth())
        OutlinedTextField(
            value=foodSearch,
            onValueChange={foodSearch=it;selectedFood=null;ingredientMenuOpen=true},
            label={Text("بحث باسم المكوّن (اختياري)")},
            modifier=Modifier.fillMaxWidth(),
            singleLine=true
        )
        Box(Modifier.fillMaxWidth()) {
            OutlinedButton(onClick={ingredientMenuOpen=true},modifier=Modifier.fillMaxWidth()) {
                Text(if(selectedFood==null) "اختر مكوّنًا من قاعدة الطعام" else "تغيير المكوّن: ${selectedFood!!.name}")
            }
            DropdownMenu(
                expanded=ingredientMenuOpen,
                onDismissRequest={ingredientMenuOpen=false},
                modifier=Modifier.heightIn(max=360.dp)
            ) {
                if(availableFoods.isEmpty()) {
                    DropdownMenuItem(text={Text("قاعدة الأكل فارغة. أضف مكوّنًا من «قاعدة الأكل».")},onClick={},enabled=false)
                } else if(matchingFoods.isEmpty()) {
                    DropdownMenuItem(text={Text("لا توجد نتائج للبحث الحالي")},onClick={},enabled=false)
                    DropdownMenuItem(text={Text("عرض كل المكوّنات")},onClick={foodSearch=""})
                } else {
                    matchingFoods.take(100).forEach { f ->
                        DropdownMenuItem(
                            text={Text("${f.name} — ${number(f.kcal100,0)} سعرة / 100 جم")},
                            onClick={selectedFood=f;foodSearch="";ingredientMenuOpen=false}
                        )
                    }
                }
            }
        }
        if(foodSearch.isNotBlank() && matchingFoods.isEmpty()) {
            Hint("لا توجد نتائج مطابقة. اضغط «اختر مكوّنًا من قاعدة الطعام» ثم «عرض كل المكوّنات»، أو أضف المكوّن من «قاعدة الأكل».")
        }
        Text("المكوّن المحدد: ${selectedFood?.name?:"لا يوجد"}")
        OutlinedTextField(value=foodGrams,onValueChange={foodGrams=it},label={Text("وزن هذا المكوّن قبل الطبخ (جرام)")},modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
        OutlinedButton(enabled=selectedFood!=null && (parseNumber(foodGrams)?:0.0)>0,onClick={
            val f=selectedFood!!
            ingredients.add(RecipeItem(0,0,f.name,parseNumber(foodGrams)!!,f.kcal100,f.protein100))
            selectedFood=null;foodGrams="100"
        }){Text("+ أضف مكوّنًا")}
        ingredients.forEachIndexed{index,p->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                Text("${p.name} — ${number(p.grams,0)} جم",modifier=Modifier.weight(1f))
                TextButton(onClick={ingredients.removeAt(index)}){Text("حذف")}
            }
        }
        val totals=if(ingredients.isNotEmpty())FoodMath.recipe(ingredients.map{Ingredient(it.grams,it.kcal100,it.protein100)}) else null
        if(totals!=null)Text("إجمالي مكونات الوصفة: ${number(totals.kcal,0)} سعرة | ${number(totals.protein)} جم بروتين")
        Button(enabled=title.isNotBlank()&&ingredients.isNotEmpty(),onClick={
            try {db.addRecipe(title,ingredients.toList());ingredients.clear();title="";bump();notify("تم حفظ قالب الوصفة")}
            catch(e:Exception){notify(e.message?:"تعذر حفظ الوصفة")}
        }){Text("حفظ قالب الوصفة")}
    }

    InfoCard("2. أنشئ حلة مطبوخة من وصفة محفوظة") {
        Hint("الحلة هي دفعة طبخ محددة بتاريخها؛ لا تغير الوصفات اللاحقة سعرات الحصص القديمة.")
        if(recipes.isEmpty())Hint("احفظ وصفة أولًا.")
        recipes.forEach{r->
            FilterChip(selected=selectedRecipeId==r.id,onClick={selectedRecipeId=r.id},label={Text(r.title)})
        }
        if(selectedRecipeId!=null) {
            val r=recipes.firstOrNull{it.id==selectedRecipeId}
            if(r!=null){
                val parts=db.recipeItems(r.id)
                val total=if(parts.isNotEmpty())FoodMath.recipe(parts.map{Ingredient(it.grams,it.kcal100,it.protein100)}) else null
                if(total!=null)Text("مكونات ${r.title}: ${number(total.kcal,0)} سعرة | ${number(total.protein)} جم بروتين")
                OutlinedTextField(value=yieldGrams,onValueChange={yieldGrams=it},label={Text("وزن الأكل النهائي بعد الطبخ (جرام)")},modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                    Text("الوزن النهائي تقديري وليس مقاسًا")
                    Checkbox(checked=estimatedYield,onCheckedChange={estimatedYield=it})
                }
                Button(enabled=(parseNumber(yieldGrams)?:0.0)>0,onClick={
                    try {db.addBatch(r,parseNumber(yieldGrams)!!,estimatedYield);yieldGrams="";selectedRecipeId=null;bump();notify("تم إنشاء الحلة")}
                    catch(e:Exception){notify(e.message?:"خطأ في الحلة")}
                }){Text("إنشاء الحلة")}
            }
        }
    }
    InfoCard("3. سجل حصتك أنت من الحلة") {
        Hint("اختيار الحلة لا يسجّل شيئًا تلقائيًا. أدخل فقط وزن الحصة التي أكلتها.")
        if(batches.isEmpty())Hint("لا توجد حلل مطبوخة محفوظة.")
        batches.forEach {b->
            val remaining=db.remainingBatchGrams(b)
            FilterChip(selected=selectedBatchId==b.id,onClick={selectedBatchId=b.id},label={Text("${b.title} (${b.date}) — باقي ${number(remaining,0)} جم")})
        }
        val selected=batches.firstOrNull{it.id==selectedBatchId}
        if(selected!=null) {
            val remaining=db.remainingBatchGrams(selected)
            Text("الحلة: ${selected.title}")
            Hint(if(selected.estimatedYield)"وزن الطبخ النهائي تقديري — السعرات لكل جرام غير مؤكدة" else "الوزن النهائي مقاس وفق ما أدخلته")
            OutlinedTextField(value=portionGrams,onValueChange={portionGrams=it},label={Text("وزن حصتك المأكولة بالجرام")},modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
            val g=parseNumber(portionGrams)
            if(g!=null && g>0 && g<=remaining) {
                val n=FoodMath.batchServing(com.example.mezany.core.Nutrients(selected.totalKcal,selected.totalProtein),selected.cookedGrams,g)
                Text("الحصة المقترحة: ${number(n.kcal,0)} سعرة | ${number(n.protein)} جم بروتين")
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(4.dp)) {listOf("فطار","غداء","عشاء","تخاطيف").forEach{FilterChip(selected=group==it,onClick={group=it},label={Text(it)})}}
            Button(enabled=g!=null && g>0 && g<=remaining,onClick={
                try {db.serveBatch(selected,g!!,day,group);portionGrams="";selectedBatchId=null;bump();notify("تم تسجيل حصتك من الحلة")}
                catch(e:Exception){notify(e.message?:"تعذر تسجيل الحصة")}
            }){Text("تأكيد وتسجيل الحصة")}
            if(g!=null&&g>remaining)Text("الحصة أكبر من المتبقي في الحلة؛ راجع الوزن.",color=MaterialTheme.colorScheme.error)
        }
    }
}
