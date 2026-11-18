package com.example.mezany

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

private data class MealPhotoPreview(
    val bitmap:Bitmap,
    val detectedLabels:List<Pair<String,Float>>
)

/** ML Kit bundled model: no cloud requests; no photo storage. */
private suspend fun classifyFoodPhoto(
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
internal fun MealPhotoAssistant(onSearch:(String)->Unit) {
    var uri by remember {mutableStateOf<Uri?>(null)}
    var preview by remember {mutableStateOf<MealPhotoPreview?>(null)}
    var loading by remember {mutableStateOf(false)}
    var error by remember {mutableStateOf<String?>(null)}
    var writtenName by rememberSaveable {mutableStateOf("")}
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
        }finally{loading=false;uri=null}
    }
    InfoCard("مساعد الوجبة من صورة — ذكاء اصطناعي محلي") {
        Text("اختار صورة للوجبة. النموذج ممكن يقترح أنواع أكل عامة؛ مش بيقدر وزنها أو سعراتها من الصورة.",
            style=MaterialTheme.typography.bodyMedium)
        Button(onClick={picker.launch(PickVisualMediaRequest(
            ActivityResultContracts.PickVisualMedia.ImageOnly))},
            modifier=Modifier.fillMaxWidth(),enabled=!loading) {
            Text("اختيار صورة وجبة من المعرض")
        }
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
            if(result.detectedLabels.isEmpty()) {
                Hint("النموذج لم يتعرف على تفاصيل كافية؛ استخدم البحث اليدوي في قاعدة الأكل.")
            }else {
                Hint("ما لاحظه النموذج العام (ليس اسمًا مؤكدًا للطبق):")
                result.detectedLabels.take(6).forEach { (label,score) ->
                    Text(label+" — "+number((score*100).toDouble(),0)+"% ثقة تصنيف",
                        style=MaterialTheme.typography.bodySmall)
                }
            }
            val guesses=result.detectedLabels.mapNotNull {
                foodSearchFromImageLabel(it.first)
            }.distinct()
            if(guesses.isEmpty())Hint("لا توجد مطابقة عربية موثوقة مع القاعدة؛ اكتب اسم الأكلة بنفسك.")
            else {
                Text("اقتراحات للبحث، وليست سعرات جاهزة:",
                    fontWeight=FontWeight.Bold)
                guesses.take(6).forEach { query ->
                    OutlinedButton(onClick={onSearch(query)},
                        modifier=Modifier.fillMaxWidth()) {
                        Text("ابحث عن "+query+" في قاعدة أكلي")
                    }
                }
            }
            OutlinedButton(onClick={preview=null;uri=null},
                modifier=Modifier.fillMaxWidth()) {Text("مسح صورة الوجبة من الشاشة")}
        }
        OutlinedTextField(value=writtenName,onValueChange={writtenName=it},
            label={Text("أو اكتب اسم الأكل بنفسك")},
            modifier=Modifier.fillMaxWidth(),singleLine=true)
        Button(enabled=writtenName.isNotBlank(),onClick={
            onSearch(writtenName.trim())
        },modifier=Modifier.fillMaxWidth()) {
            Text("البحث عن الوجبة ثم تحديد الوزن")
        }
        HorizontalDivider()
        Hint("السعرات لا تُضاف للسجل إلا بعد اختيار الصنف وكتابة وزن الحصة ومراجعة القيمة. الصورة لا تُخزَّن ولا تُرفع للخادم.")
        Hint("التصنيف العام قد يخطئ في الأكلات المصرية والمخلوطة. ما زلنا لا نستنتج المقادير أو الزيوت من الصورة.")
    }
}
