package com.example.mezany

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

internal data class MealPhotoPreview(
    val bitmap:Bitmap,
    val detectedLabels:List<Pair<String,Float>>
)

/** ML Kit bundled model: no cloud requests; no photo storage. */
internal suspend fun classifyFoodPhoto(
    context:android.content.Context,uri:Uri
):MealPhotoPreview {
    val bitmap=withContext(Dispatchers.IO) {
        val source=ImageDecoder.createSource(context.contentResolver,uri)
        ImageDecoder.decodeBitmap(source) { decoder,info,_ ->
            val longest=maxOf(info.size.width,info.size.height)
            decoder.setTargetSampleSize(maxOf(1,(longest+1199)/1200))
            decoder.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
        }
    }
    val labeler=ImageLabeling.getClient(
        ImageLabelerOptions.Builder().setConfidenceThreshold(.55f).build())
    return try {
        val result=suspendCoroutine<List<com.google.mlkit.vision.label.ImageLabel>>{ cont ->
            labeler.process(InputImage.fromBitmap(bitmap,0))
                .addOnSuccessListener{cont.resume(it)}
                .addOnFailureListener{cont.resumeWithException(it)}
        }
        MealPhotoPreview(bitmap,result.sortedByDescending{it.confidence}
            .take(12).map{it.text to it.confidence})
    } finally {labeler.close()}
}

@Composable
internal fun MealPhotoAssistant(
    db:AppDatabase,
    onSearch:(String)->Unit,
    onChoose:(Food,Double)->Unit
) {
    var uri by remember {mutableStateOf<Uri?>(null)}
    var preview by remember {mutableStateOf<MealPhotoPreview?>(null)}
    var loading by remember {mutableStateOf(false)}
    var error by remember {mutableStateOf<String?>(null)}
    val context=LocalContext.current
    val picker=rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { selected ->
        if(selected!=null){uri=selected;preview=null;error=null}
    }
    LaunchedEffect(uri) {
        val value=uri?:return@LaunchedEffect
        loading=true;error=null
        try {
            preview=classifyFoodPhoto(context,value)
        }catch(e:Exception) {
            error="تعذر تحليل صورة الوجبة: "+(e.localizedMessage?:"صورة غير واضحة")
        }finally{CameraPhotoCapture.deleteTempUri(context,value);loading=false;uri=null}
    }
    InfoCard("مساعد الوجبة من صورة — ذكاء اصطناعي محلي") {
        Text("التصوير يعمل بتحليل محلي محدود. لا يمكن استخراج مكونات الطبق المصري أو وزنه وسعراته تلقائيًا؛ Gemini غير متصل.",
            style=MaterialTheme.typography.bodyMedium)
        Button(onClick={picker.launch(PickVisualMediaRequest(
            ActivityResultContracts.PickVisualMedia.ImageOnly))},
            modifier=Modifier.fillMaxWidth(),enabled=!loading) {
            Text("اختيار صورة وجبة من المعرض")
        }
        CameraCaptureButton(
            label="تصوير الوجبة بالكاميرا", enabled=!loading,
            onCaptured={ captured -> uri=captured;preview=null;error=null },
            onError={ error=it }
        )
        if(loading){
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Hint("جاري تحليل الصورة على الموبايل...")
        }
        error?.let{Text(it,color=MaterialTheme.colorScheme.error)}
        preview?.let { result ->
            Image(bitmap=result.bitmap.asImageBitmap(),
                contentDescription="صورة الوجبة المختارة",
                contentScale=ContentScale.Fit,
                modifier=Modifier.fillMaxWidth().heightIn(max=320.dp))
            Hint("تم تحليل الصورة على الموبايل. التصنيفات التالية عامة وقد لا تصف الطبق الحقيقي.")
            if(result.detectedLabels.isEmpty()) {
                Hint("النموذج لم يتعرف على تفاصيل كافية؛ استخدم البحث اليدوي في قاعدة الأكل.")
            }else {
                Hint("ما لاحظه النموذج العام (ليس اسمًا مؤكدًا للطبق):")
                result.detectedLabels.take(6).forEach { (label,score) ->
                    Text(label+" — "+number((score*100).toDouble(),0)+"% ثقة تصنيف",
                        style=MaterialTheme.typography.bodySmall)
                }
            }
            key(result) {
                PhotoSuggestedFoods(db,result.detectedLabels,onSearch,onChoose)
            }
            OutlinedButton(onClick={preview=null;uri=null},
                modifier=Modifier.fillMaxWidth()) {Text("مسح صورة الوجبة من الشاشة")}
        }
        PhotoManualFoodSearch(onSearch)
        HorizontalDivider()
        Hint("السعرات لا تُضاف للسجل إلا بعد اختيار الصنف وكتابة وزن الحصة ومراجعة القيمة. الصورة لا تُخزَّن ولا تُرفع للخادم.")
        Hint("التصنيف العام قد يخطئ في الأكلات المصرية والمخلوطة. ما زلنا لا نستنتج المقادير أو الزيوت من الصورة.")
    }
}

/** Each keystroke only recomposes this small input, not the bitmap or image labels. */
@Composable
internal fun PhotoManualFoodSearch(onSearch:(String)->Unit) {
    var writtenName by rememberSaveable { mutableStateOf("") }
        OutlinedTextField(value=writtenName,onValueChange={writtenName=it},
            label={Text("أو اكتب اسم الأكل بنفسك")},
            modifier=Modifier.fillMaxWidth().testTag("photo_manual_food_name"),singleLine=true)
        Button(enabled=writtenName.isNotBlank(),onClick={
            onSearch(writtenName.trim())
        },modifier=Modifier.fillMaxWidth()) {
            Text("البحث عن الوجبة ثم تحديد الوزن")
        }
}

@Composable
private fun PhotoSuggestedFoods(
    db:AppDatabase,
    labels:List<Pair<String,Float>>,
    onSearch:(String)->Unit,
    onChoose:(Food,Double)->Unit
) {
    // Portion edits must not recompose the decoded photo.
    var portionGrams by remember { mutableStateOf("") }
            // A low-confidence label must not bypass the candidate threshold
            // through the wider manual-search buttons.
    val guesses=foodSearchQueriesFromPhoto(labels)
    val suggested=remember(labels) {
                suggestedFoodsFromPhoto(labels,db::foods)
            }
            if(suggested.isEmpty()) {
                Hint("لا توجد مطابقة محددة من الصورة مع قاعدة الأكل. استخدم البحث اليدوي.")
            } else {
                Text("أصناف محتملة من القاعدة — اختر بنفسك:",
                    fontWeight=FontWeight.Bold)
                Hint("الصورة لا تقيس وزن الحصة. لازم تكتب وزن الأكل اللي أكلته أنت؛ " +
                    "الاقتراحات قد لا تطابق الطبق الفعلي.")
                OutlinedTextField(
                    value=portionGrams,
                    onValueChange={portionGrams=it},
                    label={Text("وزن الحصة الفعلي بالجرام — مطلوب")},
                    keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),
                    modifier=Modifier.fillMaxWidth().testTag("photo_portion_grams"),
                    singleLine=true
                )
                val portion=parseNumber(portionGrams)?.takeIf { it>0.0 && it<=5000.0 }
                suggested.forEach { food ->
                    HorizontalDivider()
                    Text(food.name,fontWeight=FontWeight.SemiBold)
                    Hint(foodEvidence(food.source).label+
                        " | "+number(food.kcal100,0)+" سعرة / 100جم")
                    if(portion!=null) {
                        val previewNutrients=runCatching {
                            com.example.mezany.core.FoodMath.portion(
                                portion,food.kcal100,food.protein100)
                        }.getOrNull()
                        if(previewNutrients!=null) {
                            Hint("لـ "+number(portion,0)+" جم: "+
                                number(previewNutrients.kcal,0)+" سعرة و"+
                                number(previewNutrients.protein,1)+" جم بروتين (حسب المصدر)")
                        }
                    }
                    OutlinedButton(enabled=portion!=null,onClick={
                        onChoose(food,portion!!)
                    },modifier=Modifier.fillMaxWidth()) {
                        Text("اختيار "+food.name+" ومراجعة الوجبة")
                    }
                }
                if(guesses.isNotEmpty()) {
                    HorizontalDivider()
                    Text("مش لاقي الصنف المناسب؟",fontWeight=FontWeight.SemiBold)
                    guesses.take(4).forEach { query ->
                        TextButton(onClick={onSearch(query)}) {
                            Text("بحث أوسع عن "+query)
                        }
                    }
                }
            }
}
