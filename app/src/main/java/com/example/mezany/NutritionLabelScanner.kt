package com.example.mezany

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

/** The on-device Latin OCR model supports English/Latin nutrition labels.
 * Arabic script is not reliably recognized by this model. The user can type the
 * values manually if the Arabic packaging cannot be read.
 */
private suspend fun readNutritionPhoto(context:android.content.Context,uri:Uri):String {
    val bitmap=withContext(Dispatchers.IO) {
        val src=ImageDecoder.createSource(context.contentResolver,uri)
        ImageDecoder.decodeBitmap(src) { decoder,info,_ ->
            val longest=maxOf(info.size.width,info.size.height)
            decoder.setTargetSampleSize(maxOf(1,(longest+1799)/1800))
            decoder.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
        }
    }
    val detector=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    try {
        val result=suspendCoroutine<com.google.mlkit.vision.text.Text> { cont ->
            detector.process(InputImage.fromBitmap(bitmap,0))
                .addOnSuccessListener{cont.resume(it)}
                .addOnFailureListener{cont.resumeWithException(it)}
        }
        return result.text
    } finally {detector.close()}
}

@Composable
internal fun NutritionLabelScanner(
    db:AppDatabase,
    bump:()->Unit,
    notify:(String)->Unit,
    onUse:(Food)->Unit
) {
    var selected by remember {mutableStateOf<Uri?>(null)}
    var recognized by remember {mutableStateOf("")}
    var loading by remember {mutableStateOf(false)}
    var error by remember {mutableStateOf<String?>(null)}
    var name by rememberSaveable {mutableStateOf("")}
    var kcal by rememberSaveable {mutableStateOf("")}
    var protein by rememberSaveable {mutableStateOf("")}
    var reviewed by rememberSaveable {mutableStateOf(false)}
    val ctx=LocalContext.current
    val picker=rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if(uri!=null) {
            selected=uri;recognized="";error=null;reviewed=false
            kcal="";protein=""
        }
    }
    LaunchedEffect(selected) {
        val uri=selected?:return@LaunchedEffect
        loading=true;error=null
        try {
            recognized=readNutritionPhoto(ctx,uri)
            val suggestions=nutritionLabelHints(recognized)
            kcal=suggestions.kcal100?.let{number(it,1)}?:""
            protein=suggestions.protein100?.let{number(it,1)}?:""
        } catch(e:Exception) {
            error="تعذّرت قراءة الملصق: "+(e.localizedMessage?:"جرّب صورة أوضح")
        } finally {CameraPhotoCapture.deleteTempUri(ctx,uri);loading=false;selected=null}
    }
    InfoCard("قراءة الملصق الغذائي من صورة — على الجهاز") {
        Text("صوّر أو اختار صورة لجدول القيم الغذائية بالإنجليزي، وراجع الأرقام قبل حفظها.",
            style=MaterialTheme.typography.bodySmall)
        Button(onClick={
            picker.launch(PickVisualMediaRequest(
                ActivityResultContracts.PickVisualMedia.ImageOnly))
        },enabled=!loading,modifier=Modifier.fillMaxWidth()) {Text("اختيار صورة الملصق من المعرض")}
        CameraCaptureButton(
            label="تصوير الملصق الغذائي بالكاميرا", enabled=!loading,
            onCaptured={ captured ->
                selected=captured;recognized="";error=null;reviewed=false
                kcal="";protein=""
            },
            onError={ error=it }
        )
        if(loading) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Hint("جاري استخراج النص من الصورة محليًا...")
        }
        error?.let{Text(it,color=MaterialTheme.colorScheme.error)}
        if(recognized.isNotBlank()) {
            val hints=nutritionLabelHints(recognized)
            Text("النص المقروء (راجع الأصل):",fontWeight=FontWeight.Bold)
            Surface(color=MaterialTheme.colorScheme.surfaceVariant) {
                Text(recognized.take(1400),modifier=Modifier.padding(10.dp),
                    style=MaterialTheme.typography.bodySmall)
            }
            if(!hints.mentionsPer100g) {
                Hint("لم نجد تأكيدًا واضحًا أن القيم لكل 100 جرام. اكتب قيم 100 جرام من العبوة بنفسك؛ لا نعتبر قيمة الحصة مساوية لها.")
            }
            if(hints.ambiguousColumns) {
                Hint("الملصق فيه أكثر من عمود أو وحدة؛ لم نعتمد أرقامًا تلقائيًا. راجع عمود 100 جم بنفسك.")
            }
        }
        OutlinedTextField(value=name,onValueChange={name=it;reviewed=false},
            label={Text("اسم المنتج — مطلوب")},singleLine=true,
            modifier=Modifier.fillMaxWidth())
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value=kcal,onValueChange={kcal=it;reviewed=false},
                label={Text("سعرة / 100 جم")},modifier=Modifier.weight(1f),
                keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
            OutlinedTextField(value=protein,onValueChange={protein=it;reviewed=false},
                label={Text("بروتين / 100 جم")},modifier=Modifier.weight(1f),
                keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Checkbox(checked=reviewed,onCheckedChange={reviewed=it})
            Text("راجعت العبوة وتأكدت أن الرقمين لكل 100 جرام وليسا لكل حصة أو 100 مل.",
                style=MaterialTheme.typography.bodySmall,modifier=Modifier.weight(1f))
        }
        val c=parseNumber(kcal)
        val p=parseNumber(protein)
        val valid=name.isNotBlank() && reviewed &&
            c!=null && c in 0.0..1000.0 && p!=null && p in 0.0..100.0
        Button(enabled=valid,modifier=Modifier.fillMaxWidth(),onClick={
            try {
                val food=Food(
                    db.addFood(name.trim(),c!!,p!!,
                        "نقل يدوي ومراجعة المستخدم من ملصق غذائي مصوّر"),
                    name.trim(),c,p,"نقل يدوي ومراجعة المستخدم من ملصق غذائي مصوّر"
                )
                bump()
                onUse(food)
                selected=null;recognized="";error=null;reviewed=false
                name="";kcal="";protein=""
                notify("تم حفظ المنتج وتحضير وجبة للمراجعة")
            }catch(e:Exception){notify(e.localizedMessage?:"تعذّر حفظ المنتج")}
        }) {Text("حفظ في قاعدة أكلي واستخدامه كوجبة")}
        Hint("التطبيق لا يسجل أي وجبة تلقائيًا؛ راجع الوزن والحصة ثم أكد الإضافة في شاشة الوجبة.")
        Hint("يدعم هذا النموذج نصوص الملصقات اللاتينية/الإنجليزية أساسًا؛ العبوة العربية قد تحتاج إدخال الأرقام يدويًا. لا يحتفظ التطبيق بنسخة من الصورة.")
    }
}
