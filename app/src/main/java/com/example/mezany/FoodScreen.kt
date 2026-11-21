package com.example.mezany

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.example.mezany.core.FoodMath

/**
 * Numeric nutrition fields stack vertically on narrow windows / large fonts.
 * This prevents two half-width editable fields from clipping or overlapping.
 */
@Composable
internal fun FoodPortionFields(
    grams:String,
    onGramsChange:(String)->Unit,
    kcal100:String,
    onKcalChange:(String)->Unit,
    readOnlyCalories:Boolean=false
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stacked=mobileLayout(maxWidth.value,LocalDensity.current.fontScale).stackedFoodInputs
        if(stacked) {
            Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value=grams,onValueChange=onGramsChange,
                    label={Text("الحصة بالجرام")},singleLine=true,
                    modifier=Modifier.fillMaxWidth().testTag("food_grams_input"),
                    keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
                OutlinedTextField(value=kcal100,onValueChange=onKcalChange,
                    label={Text("سعرة / 100جم")},readOnly=readOnlyCalories,singleLine=true,
                    modifier=Modifier.fillMaxWidth().testTag("food_kcal_input"),
                    keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
            }
        } else {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value=grams,onValueChange=onGramsChange,
                    label={Text("الحصة بالجرام")},singleLine=true,
                    modifier=Modifier.weight(1f).testTag("food_grams_input"),
                    keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
                OutlinedTextField(value=kcal100,onValueChange=onKcalChange,
                    label={Text("سعرة / 100جم")},readOnly=readOnlyCalories,singleLine=true,
                    modifier=Modifier.weight(1f).testTag("food_kcal_input"),
                    keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
            }
        }
    }
}

@Composable
internal fun FoodScreen(db:AppDatabase,day:String,refresh:Int,bump:()->Unit,notify:(String)->Unit,onDate:(String)->Unit) {
    var tab by rememberSaveable {mutableStateOf("diary")}
    var foodQuery by rememberSaveable {mutableStateOf("")}
    var name by rememberSaveable {mutableStateOf("")}
    var grams by rememberSaveable {mutableStateOf("100")}
    var kcal100 by rememberSaveable {mutableStateOf("")}
    var protein100 by rememberSaveable {mutableStateOf("")}
    var source by rememberSaveable {mutableStateOf("مدخل يدوي")}
    var mealGroup by rememberSaveable {mutableStateOf("غداء")}
    var editingId by rememberSaveable {mutableStateOf<Long?>(null)}
    var review by rememberSaveable {mutableStateOf(false)}
    var duplicateAllowed by rememberSaveable {mutableStateOf(false)}
    var undo by remember {mutableStateOf<Meal?>(null)}
    val currentMeals=remember(day,refresh){db.meals(day)}
    val latestMealDate=remember(refresh){db.latestMealDate()}

    fun loadDraft(foodName:String,weight:Double,calories:Double,protein:Double,src:String,edit:Long?=null,group:String="غداء") {
        name=foodName;grams=number(weight);kcal100=number(calories);protein100=number(protein);source=src
        editingId=edit;mealGroup=group;review=false;duplicateAllowed=false;tab="add"
    }
    SectionTitle("أكلي", "الوجبات والوصفات والحلة الذكية")
    if(tab=="diary") {
        FoodDateNavigator(day=day,latestMealDate=latestMealDate,onDate={chosen->
            if(chosen!=day) {
                // A draft or editing target from another day must never be
                // reused when the selected day changes.
                editingId=null;review=false;duplicateAllowed=false
                name="";foodQuery="";grams="100";kcal100="";protein100="";source="مدخل يدوي";mealGroup="غداء"
                undo=null
                onDate(chosen)
            }
        })
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
        listOf("diary" to "اليوميات", "add" to "+ وجبة", "presets" to "محفوظة").forEach{(key,text)->
            FilterChip(selected=tab==key,onClick={tab=key},label={Text(text)})
        }
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
        listOf("recipes" to "الحلة الذكية", "catalog" to "قاعدة الأكل", "online" to "منتجات أونلاين", "label" to "صورة الملصق", "photo" to "صورة وجبة").forEach{(key,text)->
            FilterChip(selected=tab==key,onClick={tab=key},label={Text(text)})
        }
    }
    when(tab) {
        "diary" -> {
            InfoCard("سجل الطعام") {
                if(currentMeals.isEmpty()) {
                    FoodDiaryEmpty(hasRecordedMeals=latestMealDate!=null,onAddMeal={tab="add"})
                } else {
                    FoodDiarySummary(currentMeals.sumOf{it.kcal},currentMeals.sumOf{it.protein})
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,
                    verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
                    Text("اكتمال تسجيل اليوم",modifier=Modifier.weight(1f))
                    Switch(checked=db.isComplete(day),onCheckedChange={db.setComplete(day,it);bump()})
                }
                Hint("لن نفترض أن الفطار وحده هو كل أكلك. اكتمال اليوم اختيار يدوي، بدون تنبيهات.")
                val chronological=(db.setting("meal_view")?:"groups")=="chronological"
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected=!chronological,onClick={db.setSetting("meal_view","groups");bump()},label={Text("حسب الوجبة")})
                    FilterChip(selected=chronological,onClick={db.setSetting("meal_view","chronological");bump()},label={Text("بالوقت")})
                }
                // The empty-state card above explains this date filter explicitly.
                val groups=if(chronological) listOf("السجل الزمني" to currentMeals) else listOf("فطار","غداء","عشاء","تخاطيف").map{label->label to currentMeals.filter{it.group==label}}
                for((group,list) in groups) if(list.isNotEmpty()) {
                    Surface(
                        color=MaterialTheme.colorScheme.surfaceVariant,
                        shape=androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                    ) {
                        Text(group,
                            style=MaterialTheme.typography.titleSmall,
                            color=MaterialTheme.colorScheme.primary,
                            fontWeight=FontWeight.SemiBold,
                            modifier=Modifier.padding(horizontal=12.dp,vertical=8.dp))
                    }
                    list.forEach {meal->
                        HorizontalDivider()
                        Text("${meal.foodName} — ${number(meal.grams,0)} جم",fontWeight=FontWeight.SemiBold)
                        Text("${number(meal.kcal,0)} سعرة | بروتين ${number(meal.protein)} جم")
                        Hint(meal.source)
                        Row(Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                            TextButton(onClick={loadDraft(meal.foodName,meal.grams,meal.kcal100,meal.protein100,meal.source,meal.id,meal.group)}){Text("تعديل")}
                            TextButton(onClick={db.savePreset(meal);bump();notify("تم حفظ الوجبة")}){Text("حفظ كوجبة")}
                            TextButton(onClick={undo=meal;db.deleteMeal(meal.id);bump()}){Text("حذف")}
                        }
                    }
                }
                if(undo!=null) {
                    OutlinedButton(onClick={db.restoreMeal(undo!!);undo=null;bump()}){Text("تراجع عن آخر حذف أو تعديل")}
                }
            }
        }
        "add" -> {
            InfoCard(if(editingId==null)"إضافة وجبة — مسودة" else "تعديل الوجبة") {
                Hint("اختر أكلة من القاعدة أو أدخل بياناتها. لن تُضاف للسجل قبل التأكيد.")
                OutlinedTextField(value=foodQuery,onValueChange={foodQuery=it},label={Text("بحث في الأطعمة")},modifier=Modifier.fillMaxWidth(),singleLine=true)
                if(foodQuery.isNotBlank()) {
                    val lookup=rememberFoodLookup(db,foodQuery,refresh,includePresets=true)
                    val ready=lookup.isCurrent(foodQuery,"all")
                    if(!ready) Hint("جاري البحث في قاعدة الأكل...")
                    val results=if(ready) lookup.foods.take(12) else emptyList()
                    if(ready && results.isEmpty()) Hint("لم نجد نتيجة. جرّب جزءًا آخر من الاسم، أو أدخل أكلة جديدة يدويًا.")
                    for(food in results) {
                        TextButton(onClick={
                            name=food.name;kcal100=number(food.kcal100);protein100=number(food.protein100)
                            source=food.source;foodQuery=food.name;review=false;duplicateAllowed=false
                        },modifier=Modifier.fillMaxWidth()) {
                            Text("${food.name} — ${number(food.kcal100,0)} سعرة/100جم")
                        }
                    }
                    val saved=if(ready) lookup.presets else emptyList()
                    saved.forEach { preset ->
                        TextButton(onClick={
                            loadDraft(preset.title,preset.grams,preset.kcal100,preset.protein100,preset.source)
                            foodQuery=""
                        }) { Text("وجبة محفوظة: ${preset.title}") }
                    }
                }
                val originalBatchMeal=currentMeals.firstOrNull{it.id==editingId && it.batchId!=null}
                if(originalBatchMeal!=null)Hint("هذه حصة من حلة محفوظة: يمكنك تغيير وزن الحصة فقط دون تغيير المكونات أو السعرات لكل 100 جم.")
                OutlinedTextField(value=name,onValueChange={name=it;review=false},label={Text("اسم الأكلة")},modifier=Modifier.fillMaxWidth(),readOnly=originalBatchMeal!=null)
                FoodPortionFields(
                    grams=grams,
                    onGramsChange={grams=it;review=false},
                    kcal100=kcal100,
                    onKcalChange={kcal100=it;review=false},
                    readOnlyCalories=originalBatchMeal!=null
                )
                OutlinedTextField(value=protein100,onValueChange={protein100=it;review=false},label={Text("بروتين / 100جم")},modifier=Modifier.fillMaxWidth(),readOnly=originalBatchMeal!=null,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
                Hint("مصدر القيمة: $source")
                Hint("تصنيف البيانات: "+foodEvidence(source).label+" — "+
                    foodEvidence(source).note)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                    listOf("فطار","غداء","عشاء","تخاطيف").forEach{g->FilterChip(selected=mealGroup==g,onClick={mealGroup=g},label={Text(g)})}
                }
                val g=parseNumber(grams);val c=parseNumber(kcal100);val p=parseNumber(protein100)
                val actualCalories=originalBatchMeal?.kcal100 ?: c
                val actualProtein=originalBatchMeal?.protein100 ?: p
                val nutrients=if(g!=null&&actualCalories!=null&&actualProtein!=null) runCatching{FoodMath.portion(g,actualCalories,actualProtein)}.getOrNull() else null
                if(nutrients!=null) {
                    Text("${number(nutrients.kcal,0)} سعرة — بروتين ${number(nutrients.protein)} جم",fontWeight=FontWeight.Bold)
                    Hint("لو المكونات أو الزيوت غير معروفة، القيمة تقديرية وليست حقيقة مقاسة.")
                }
                if(!review) {
                    Button(enabled=name.isNotBlank()&&nutrients!=null,onClick={review=true},modifier=Modifier.fillMaxWidth()){Text("مراجعة قبل التسجيل")}
                } else {
                    val duplicate=editingId==null && db.possibleRecentDuplicate(day,name)
                    if(duplicate && !duplicateAllowed) {
                        Text("⚠️ وجبة بنفس الاسم اتسجلت خلال آخر 15 دقيقة. هل دي وجبة تانية فعلًا؟",color=MaterialTheme.colorScheme.error)
                        OutlinedButton(onClick={duplicateAllowed=true}){Text("نعم، أريد تسجيلها مرة أخرى")}
                    }
                    Button(enabled=nutrients!=null&&(!duplicate||duplicateAllowed),modifier=Modifier.fillMaxWidth(),onClick={
                        try {
                            val original=currentMeals.firstOrNull{it.id==editingId}
                            if(original!=null) undo=original
                            val batchId=original?.batchId
                            // For a saved pan serving, keep its nutrition snapshot: do not silently detach from the batch.
                            db.saveMeal(day,mealGroup,name,g!!,actualCalories!!,actualProtein!!,source,batchId=batchId,id=editingId)
                            notify("تم حفظ الوجبة");bump();editingId=null;name="";grams="100";kcal100="";protein100="";review=false;duplicateAllowed=false;tab="diary"
                        } catch(e:Exception){notify(e.message?:"تعذر الحفظ")}
                    }) {Text(if(editingId==null)"تأكيد وإضافة لليوم" else "حفظ التعديل")}
                }
                TextButton(onClick={editingId=null;name="";review=false;tab="diary"}){Text("إلغاء المسودة")}
            }
        }
        "presets" -> {
            val saved=remember(refresh){db.presets()}
            InfoCard("وجباتي المحفوظة") {
                if(saved.isEmpty())Hint("احفظ وجبة من اليوميات لتظهر هنا.")
                saved.forEach {p->
                    Text("${p.title} — ${number(p.grams,0)} جم",fontWeight=FontWeight.SemiBold)
                    Row {
                        TextButton(onClick={loadDraft(p.title,p.grams,p.kcal100,p.protein100,p.source)}){Text("استخدم وعدّل ثم أكد")}
                        TextButton(onClick={db.deletePreset(p.id);bump()}){Text("احذف من المحفوظات")}
                    }
                    HorizontalDivider()
                }
            }
        }
        "catalog" -> FoodCatalog(db,refresh,bump,notify)
        "photo" -> MealPhotoAssistant(
            db=db,
            onSearch={searchTerm->
                foodQuery=searchTerm
                tab="add"
            },
            onChoose={food,weight->
                loadDraft(food.name,weight,food.kcal100,food.protein100,food.source)
                foodQuery=""
            }
        )
        "label" -> NutritionLabelScanner(db,bump,notify,onUse={ product ->
            loadDraft(product.name,100.0,product.kcal100,product.protein100,product.source)
        })
        "online" -> OnlineFoodSearch(db,onUse={ product ->
            loadDraft(product.displayName,100.0,product.kcal100,product.protein100,product.source)
        },bump=bump,notify=notify)
        "recipes" -> RecipeScreen(db,day,refresh,bump,notify)
    }
}

@Composable private fun FoodCatalog(db:AppDatabase,refresh:Int,bump:()->Unit,notify:(String)->Unit) {
    var query by rememberSaveable {mutableStateOf("")}
    var evidenceFilter by rememberSaveable {mutableStateOf("all")}
    var name by rememberSaveable{mutableStateOf("")}
    var kcal by rememberSaveable{mutableStateOf("")}
    var protein by rememberSaveable{mutableStateOf("")}
    var editingId by rememberSaveable {mutableStateOf<Long?>(null)}
    InfoCard("قاعدة الطعام المصرية — بحث فوري بدون إنترنت") {
        Hint("${remember(refresh){db.foodCount()}} صنف محلي، بالإضافة إلى وجباتك المحفوظة. اكتب جزءًا من الاسم أو مرادفًا.")
        OutlinedTextField(value=query,onValueChange={query=it},label={Text("ابحث: رز، فرا، محشي، بانيه...")},modifier=Modifier.fillMaxWidth(),singleLine=true)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            listOf(
                "all" to "الكل",
                "label" to "ملصق راجعته",
                "user" to "إدخال شخصي",
                "community" to "بيانات مجتمعية",
                "estimate" to "تقديرات"
            ).forEach{(key,title)->
                FilterChip(selected=evidenceFilter==key,
                    onClick={evidenceFilter=key},label={Text(title)})
            }
        }
        val lookup=rememberFoodLookup(db,query,refresh,evidenceFilter)
        val ready=lookup.isCurrent(query,evidenceFilter)
        val matches=if(ready)lookup.foods else emptyList()
        if(!ready) {
            Hint("جاري البحث في قاعدة الأكل...")
        } else {
            Hint("نتائج البحث: "+matches.size+" صنف. ترتيب المتشابه يبدأ بالأقرب اسمًا ثم الأوضح مصدرًا.")
        }
        val results=matches.take(if(query.isBlank())20 else 40)
        if(ready && results.isEmpty())Hint("لا يوجد صنف مطابق لهذا البحث والتصنيف؛ غيّر الفلتر أو أضف صنفًا.")
        results.forEach{f->
            Text(f.name+": "+number(f.kcal100,0)+" سعرة/100 جم | "+
                number(f.protein100)+" جم بروتين")
            val evidence=foodEvidence(f.source)
            Text(evidence.label,style=MaterialTheme.typography.labelMedium,
                fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
            Hint(evidence.note)
            Hint("التفاصيل: "+f.source)
            TextButton(onClick={editingId=f.id;name=f.name;kcal=number(f.kcal100);protein=number(f.protein100)}){Text("تصحيح البيانات")}
            HorizontalDivider()
        }
        if(ready && matches.size>results.size)Hint("عرض أول "+results.size+" نتيجة؛ اكتب جزءًا من الاسم لتضييق البحث.")
    }
    InfoCard(if(editingId==null)"إضافة منتج / أكلة" else "تعديل بيانات الطعام") {
        OutlinedTextField(value=name,onValueChange={name=it},label={Text("الاسم")},modifier=Modifier.fillMaxWidth())
        OutlinedTextField(value=kcal,onValueChange={kcal=it},label={Text("السعرات لكل 100 جرام")},modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
        OutlinedTextField(value=protein,onValueChange={protein=it},label={Text("البروتين لكل 100 جرام")},modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
        Button(enabled=name.isNotBlank() && (parseNumber(kcal)?:-1.0)>=0 && (parseNumber(protein)?:-1.0)>=0,onClick={
            try {
                if(editingId==null)db.addFood(name,parseNumber(kcal)!!,parseNumber(protein)!!) else db.updateFood(editingId!!,name,parseNumber(kcal)!!,parseNumber(protein)!!)
                editingId=null;name="";kcal="";protein="";bump();notify("تم حفظ بيانات الطعام")
            } catch(e:Exception){notify(e.message?:"خطأ")}
        }){Text("حفظ")}
        Hint("قيم الأطعمة المبدئية تقريبية لكل 100جم، خصوصًا الأكلات المطبوخة. لا نستخدم قيمة منتج معلب دون ملصقه. الوجبات السابقة لا تتغير عند تصحيح الصنف.")
    }
}
