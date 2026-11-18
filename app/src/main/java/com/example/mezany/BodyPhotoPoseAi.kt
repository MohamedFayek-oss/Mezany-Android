package com.example.mezany

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.accurate.AccuratePoseDetectorOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

/**
 * On-device pose-keypoint detection, not body composition analysis.
 * All photo data and inference stay in memory; no image upload or image database.
 * User explicitly chooses each photograph through the system Photo Picker.
 */
private data class PosePoint(
    val type:Int, val x:Float, val y:Float, val likelihood:Float
)
private data class PosePreview(
    val bitmap:Bitmap, val points:List<PosePoint>
) {
    val visibleCount:Int get()=points.count{it.likelihood>=0.55f}
}

private val bonePairs=listOf(
    PoseLandmark.LEFT_SHOULDER to PoseLandmark.RIGHT_SHOULDER,
    PoseLandmark.LEFT_SHOULDER to PoseLandmark.LEFT_ELBOW,
    PoseLandmark.LEFT_ELBOW to PoseLandmark.LEFT_WRIST,
    PoseLandmark.RIGHT_SHOULDER to PoseLandmark.RIGHT_ELBOW,
    PoseLandmark.RIGHT_ELBOW to PoseLandmark.RIGHT_WRIST,
    PoseLandmark.LEFT_SHOULDER to PoseLandmark.LEFT_HIP,
    PoseLandmark.RIGHT_SHOULDER to PoseLandmark.RIGHT_HIP,
    PoseLandmark.LEFT_HIP to PoseLandmark.RIGHT_HIP,
    PoseLandmark.LEFT_HIP to PoseLandmark.LEFT_KNEE,
    PoseLandmark.LEFT_KNEE to PoseLandmark.LEFT_ANKLE,
    PoseLandmark.RIGHT_HIP to PoseLandmark.RIGHT_KNEE,
    PoseLandmark.RIGHT_KNEE to PoseLandmark.RIGHT_ANKLE
)

private suspend fun analyzeSelectedPhoto(
    context:android.content.Context, uri:Uri
):PosePreview {
    val bitmap=withContext(Dispatchers.IO) {
        val src=ImageDecoder.createSource(context.contentResolver,uri)
        ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
            val longest=maxOf(info.size.width,info.size.height)
            val sample=maxOf(1,(longest+1199)/1200)
            decoder.setTargetSampleSize(sample)
            decoder.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
        }
    }
    val options=AccuratePoseDetectorOptions.Builder()
        .setDetectorMode(AccuratePoseDetectorOptions.SINGLE_IMAGE_MODE)
        .build()
    val detector=PoseDetection.getClient(options)
    try {
        val pose=suspendCoroutine<com.google.mlkit.vision.pose.Pose> { cont ->
            detector.process(InputImage.fromBitmap(bitmap,0))
                .addOnSuccessListener{cont.resume(it)}
                .addOnFailureListener{cont.resumeWithException(it)}
        }
        val points=pose.allPoseLandmarks.map { point ->
            PosePoint(point.landmarkType,
                (point.position.x/bitmap.width).coerceIn(0f,1f),
                (point.position.y/bitmap.height).coerceIn(0f,1f),
                point.inFrameLikelihood)
        }
        return PosePreview(bitmap,points)
    } finally {
        detector.close()
    }
}

private fun photoJointRatio(photo:PosePreview?,view:String):Float? {
    if(photo==null || view=="جانبي")return null
    val points=photo.points.associateBy{it.type}
    fun x(type:Int):Float?=points[type]
        ?.takeIf{it.likelihood>=.75f && it.x in .03f.. .97f}?.x
    val ls=x(PoseLandmark.LEFT_SHOULDER)?:return null
    val rs=x(PoseLandmark.RIGHT_SHOULDER)?:return null
    val lh=x(PoseLandmark.LEFT_HIP)?:return null
    val rh=x(PoseLandmark.RIGHT_HIP)?:return null
    return shoulderToHipJointRatio(ls,rs,lh,rh)
}

@Composable
internal fun BodyPhotoPoseAi(onApplyShoulderScale:(Float?)->Unit) {
    var photoUri by remember {mutableStateOf<Uri?>(null)}
    var selectedView by rememberSaveable {mutableStateOf("أمامي")}
    var capturedView by remember {mutableStateOf("أمامي")}
    var applied by remember {mutableStateOf(false)}
    var loading by remember {mutableStateOf(false)}
    var photos by remember {mutableStateOf<Map<String,PosePreview>>(emptyMap())}
    val preview=photos[selectedView]
    var error by remember {mutableStateOf<String?>(null)}
    val context=LocalContext.current
    val picker=rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if(uri!=null) {
            photoUri=uri
            capturedView=selectedView
            error=null
            applied=false
            onApplyShoulderScale(null)
        }
    }
    LaunchedEffect(photoUri) {
        val uri=photoUri ?: return@LaunchedEffect
        loading=true
        error=null
        try {
            val view=capturedView
            val analyzed=analyzeSelectedPhoto(context,uri)
            photos=photos+(view to analyzed)
        }catch(e:Exception) {
            error="تعذّر تحليل الصورة على الجهاز: "+(e.localizedMessage?:"اختر صورة أوضح")
        }finally{
            CameraPhotoCapture.deleteTempUri(context,uri)
            loading=false
            photoUri=null
        }
    }
    InfoCard("تحليل وضعية الجسم بالذكاء الاصطناعي — محلي") {
        Text("اختر صورة تظهر الجسم كاملًا. نموذج ML Kit يحدد مفاصل ووضعية الجسم في الصورة، ولا يقيس الدهون أو العضلات.",
            style=MaterialTheme.typography.bodyMedium)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
            listOf("أمامي","جانبي","خلفي").forEach { label ->
                FilterChip(selected=selectedView==label,
                    onClick={selectedView=label},
                    label={Text(label+(if(photos.containsKey(label))" ✓" else ""),
                        style=MaterialTheme.typography.labelSmall)},
                    modifier=Modifier.weight(1f))
            }
        }
        Button(onClick={
            picker.launch(PickVisualMediaRequest(
                ActivityResultContracts.PickVisualMedia.ImageOnly))
        },modifier=Modifier.fillMaxWidth(),enabled=!loading) {
            Text("اختيار صورة $selectedView من المعرض")
        }
        CameraCaptureButton(
            label="تصوير الجسم $selectedView بالكاميرا",enabled=!loading,
            onCaptured={captured->
                photoUri=captured;capturedView=selectedView;error=null;applied=false
                onApplyShoulderScale(null)
            },
            onError={error=it}
        )
        if(loading) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Hint("جاري استخراج نقاط الجسم من الصورة على الموبايل...")
        }
        error?.let {Text(it,color=MaterialTheme.colorScheme.error)}
        preview?.let { result ->
            val aspect=result.bitmap.width.toFloat()/result.bitmap.height
            Box(Modifier.fillMaxWidth().aspectRatio(aspect)
                .clip(RoundedCornerShape(17.dp))
                .background(Color(0xFFF2F8F3))) {
                Image(bitmap=result.bitmap.asImageBitmap(),contentDescription="صورة الوضعية $selectedView",
                    modifier=Modifier.matchParentSize(),contentScale=ContentScale.FillBounds)
                Canvas(Modifier.matchParentSize()) {
                    val indexed=result.points.associateBy {it.type}
                    for((a,b) in bonePairs) {
                        val first=indexed[a]; val second=indexed[b]
                        if(first!=null && second!=null &&
                            first.likelihood>=0.55f && second.likelihood>=0.55f) {
                            drawLine(Color(0xFFB07B2E),
                                Offset(first.x*size.width,first.y*size.height),
                                Offset(second.x*size.width,second.y*size.height),
                                strokeWidth=3.dp.toPx(),cap=StrokeCap.Round)
                        }
                    }
                    for(dot in result.points) if(dot.likelihood>=0.55f) {
                        drawCircle(Color(0xFF0E5A44),radius=3.5.dp.toPx(),
                            center=Offset(dot.x*size.width,dot.y*size.height))
                    }
                }
            }
            Text("نقاط الجسم الظاهرة: "+result.visibleCount+" من أصل 33",
                fontWeight=FontWeight.Bold,color=Color(0xFF0E5A44))
            if(result.visibleCount<12) {
                Hint("النقاط قليلة؛ صورة كاملة للجسم مع خلفية واضحة وإضاءة كافية تعطي نتيجة أفضل.")
            } else {
                Hint("تم تحديد معالم الوضعية بصريًا. لا تُفسَّر النقاط ككتلة عضلية أو دهون موضعية.")
            }
            val localRatio=photoJointRatio(result,selectedView)
            if(localRatio!=null) {
                Text("نسبة مفاصل الكتف والحوض لهذه الزاوية: "+
                    number(localRatio.toDouble(),2),
                    style=MaterialTheme.typography.bodySmall)
            } else {
                Hint("هذه الزاوية لا تحتوي نقاطًا كافية لقياس النسبة الهندسية.")
            }
            TextButton(onClick={
                photos=photos-selectedView
                applied=false
                onApplyShoulderScale(null)
            }) { Text("مسح الصورة الحالية") }
        }
        if(photos.isNotEmpty()) {
            HorizontalDivider()
            Text("صور الجلسة: "+photos.keys.joinToString("، "),
                style=MaterialTheme.typography.bodySmall)
            val combined=combineJointRatios(
                photoJointRatio(photos["أمامي"],"أمامي"),
                photoJointRatio(photos["خلفي"],"خلفي")
            )
            if(combined.conflictingViews) {
                Text("القياس بين الصورتين الأمامية والخلفية مختلف بوضوح. "+
                    "لن نطبّق أي تعديل حتى تكون الصورتان متوافقتين.",
                    style=MaterialTheme.typography.bodySmall,
                    color=MaterialTheme.colorScheme.error)
            } else if(combined.ratio!=null) {
                Hint(if(combined.usedViews==2)
                    "نسب المفاصل متقاربة في الصورتين الأمامية والخلفية."
                    else "القياس مبني على زاوية واحدة فقط، والثقة أقل.")
                Button(onClick={
                    onApplyShoulderScale(shoulderMeshScale(combined.ratio))
                    applied=true
                },modifier=Modifier.fillMaxWidth()) {
                    Text(if(applied)"تحديث تناسب المجسم" else
                        "تطبيق النسبة الهندسية على المجسم")
                }
                Hint("النتيجة: "+number(combined.ratio.toDouble(),2)+
                    " — تخصيص بصري بسيط وليس قياسًا للدهون أو العضلات.")
            } else {
                Hint("يلزم ظهور مفاصل الكتف والحوض في صورة أمامية أو خلفية.")
            }
            OutlinedButton(onClick={
                photos=emptyMap();applied=false;photoUri=null
                onApplyShoulderScale(null)
            },modifier=Modifier.fillMaxWidth()) {
                Text("مسح جلسة الصور بالكامل")
            }
        }
        HorizontalDivider()
        Hint("الخصوصية: تحليل الصورة يتم محليًا داخل التطبيق. لا نرفع الصورة أو نحفظ نسخة منها في قاعدة ميزاني؛ عند إزالتها تختفي من العرض.")
        Hint("تُجمع نسب المفاصل من الصور الأمامية والخلفية فقط عندما تتفق تقريبًا. الصورة الجانبية توضّح الوضعية ولا تحدد عمق الجسم؛ جميع الصور في الذاكرة المؤقتة فقط.")
    }
}
