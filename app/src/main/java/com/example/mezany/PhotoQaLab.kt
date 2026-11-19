package com.example.mezany

import android.net.Uri
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Optional manual real-photo QA, completely separate from the food diary.
 * A reference label is locked BEFORE ML Kit predictions are shown.
 * The image is never persisted in QA data; only the anonymous review result.
 */
@Composable
internal fun PhotoQaLab() {
    val context=LocalContext.current
    val initial=remember(context) { runCatching { PhotoQaStore.load(context) } }
    var samples by remember(context) {
        mutableStateOf(initial.getOrElse { emptyList() })
    }
    var storageError by remember(context) {
        mutableStateOf(initial.exceptionOrNull()?.localizedMessage)
    }
    var truth by rememberSaveable { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var frozenTruth by remember { mutableStateOf("") }
    var working by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<PhotoQaSample?>(null) }
    val sessionDuplicates=remember { PhotoQaSessionDedup() }
    var pendingFingerprint by remember { mutableStateOf<String?>(null) }
    var referenceConfirmed by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    var pendingCsv by remember { mutableStateOf<String?>(null) }
    val saveCsv=rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { destination ->
        val data=pendingCsv
        if(destination!=null && data!=null) {
            try {
                context.contentResolver.openOutputStream(destination)?.use {
                    it.write(data.toByteArray(Charsets.UTF_8))
                } ?: throw IllegalStateException("تعذر فتح ملف التقرير")
            } catch(e:Exception) {
                error="فشل تصدير التقرير: "+(e.localizedMessage?:"مشكلة تخزين")
            }
        }
        pendingCsv=null
    }

    val onImage:(Uri)->Unit = { selected ->
        if(truth in PhotoQaTruth.all && pending==null &&
            !working && storageError==null && samples.size<PHOTO_QA_LIMIT) {
            frozenTruth=truth
            error=null
            referenceConfirmed=false
            pendingFingerprint=null
            selectedUri=selected
        }
    }

    val picker=rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { selected -> if(selected!=null)onImage(selected) }

    LaunchedEffect(selectedUri) {
        val imageUri=selectedUri ?: return@LaunchedEffect
        working=true
        try {
            val start=SystemClock.elapsedRealtime()
            val classified=classifyFoodPhoto(context,imageUri)
            val millis=SystemClock.elapsedRealtime()-start
            try {
                val fingerprint=withContext(Dispatchers.Default) {
                    sessionPhotoFingerprint(classified.bitmap)
                }
                if(sessionDuplicates.alreadyAccepted(fingerprint)) {
                    error="الصورة دي اتسجلت قبل كده خلال فتح المختبر الحالي؛ اختار صورة مختلفة."
                } else {
                    val matches=foodSearchQueriesFromPhoto(classified.detectedLabels).take(8)
                    pendingFingerprint=fingerprint
                    pending=PhotoQaSample(
                        truth=frozenTruth,
                        suggested=matches,
                        elapsedMs=millis,
                        reviewedAtMs=System.currentTimeMillis()
                    )
                }
            } finally {
                classified.bitmap.recycle()
            }
        } catch(e:Exception) {
            error="فشل تحليل عينة الاختبار: "+(e.localizedMessage?:"تعذر قراءة الصورة")
        } finally {
            // Only our own temporary camera URI can be deleted by this helper.
            CameraPhotoCapture.deleteTempUri(context,imageUri)
            selectedUri=null
            working=false
        }
    }

    InfoCard("مختبر دقة صور الأكل — اختبار اختياري") {
        Hint("اختار اسم الأكل الصحيح قبل فتح الصورة. ميزاني هيحللها محليًا باستخدام نفس نموذج الوجبات، من غير حفظ الصورة أو إضافة وجبة.")
        Hint("لا تستخدم صورة شخص أو بيانات خاصة. اختر صورًا تملك حق اختبارها، ولا تكرر نفس الصورة في التقييم.")
        OutlinedButton(
            onClick={menu=true},
            enabled=!working && pending==null,
            modifier=Modifier.fillMaxWidth().testTag("photo_qa_truth")
        ) {
            Text(if(truth.isBlank()) "حدد التصنيف الصحيح قبل الصورة" else PhotoQaTruth.display(truth))
        }
        DropdownMenu(expanded=menu,onDismissRequest={menu=false}) {
            PhotoQaTruth.all.forEach { choice ->
                DropdownMenuItem(
                    text={Text(PhotoQaTruth.display(choice))},
                    onClick={truth=choice;menu=false}
                )
            }
        }
        val enabled=truth in PhotoQaTruth.all && !working &&
            pending==null && samples.size<PHOTO_QA_LIMIT && storageError==null
        OutlinedButton(
            onClick={picker.launch(PickVisualMediaRequest(
                ActivityResultContracts.PickVisualMedia.ImageOnly))},
            enabled=enabled,modifier=Modifier.fillMaxWidth().testTag("photo_qa_picker")
        ) { Text("اختيار صورة اختبار من المعرض") }
        CameraCaptureButton(
            label="تصوير عينة اختبار بالكاميرا",
            enabled=enabled,
            onCaptured=onImage,
            onError={error=it}
        )
        if(working) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Hint("جاري اختبار الصورة على الجهاز...")
        }
        error?.let{Text(it,color=MaterialTheme.colorScheme.error)}
        storageError?.let{
            Text("تعذر قراءة نتائج المختبر؛ البيانات الأصلية لم تتغير.",color=MaterialTheme.colorScheme.error)
            Hint("يمكن مسح نتائج المختبر فقط بعد تأكيدك، دون مسح الوجبات أو قياساتك.")
        }
        pending?.let { item ->
            HorizontalDivider()
            Text("نتيجة العينة — قبل الحفظ",style=MaterialTheme.typography.titleMedium)
            Text("التصنيف المرجعي: "+PhotoQaTruth.display(item.truth))
            Text("كلمات البحث المستنتجة من تصنيف الصورة: "+
                (item.suggested.take(3).joinToString("، ").ifBlank { "لا توجد اقتراحات" }))
            Text("زمن التحليل: "+item.elapsedMs+" مللي ثانية")
            Hint("دي نتيجة تجريبية وليست سعرات أو تأكيد أن الطبق اتعرف. لا تُضاف لليوميات.")
            Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
                Checkbox(
                    checked=referenceConfirmed,
                    onCheckedChange={referenceConfirmed=it},
                    modifier=Modifier.testTag("photo_qa_reference_confirm")
                )
                Text("راجعت الصورة وأؤكد أن تصنيفها المرجعي صحيح ومستقل عن اقتراح النموذج.")
            }
            Button(
                enabled=maySavePhotoQaResult(
                    item,referenceConfirmed,pendingFingerprint,sessionDuplicates
                ),
                onClick={
                    try {
                        val fingerprint=checkNotNull(pendingFingerprint)
                        val updated=PhotoQaStore.add(context,item)
                        sessionDuplicates.acceptSaved(fingerprint)
                        samples=updated
                        pending=null
                        pendingFingerprint=null
                        referenceConfirmed=false
                        error=null
                    } catch(e:Exception) {
                        error="تعذر حفظ نتيجة المختبر: "+(e.localizedMessage?:"خطأ تخزين")
                    }
                },
                modifier=Modifier.fillMaxWidth().testTag("photo_qa_save")
            ){Text("حفظ نتيجة الاختبار فقط")}
            OutlinedButton(onClick={
                pending=null
                pendingFingerprint=null
                referenceConfirmed=false
            },modifier=Modifier.fillMaxWidth()) {
                Text("إلغاء نتيجة العينة")
            }
        }

        val score=photoQaScore(samples)
        HorizontalDivider()
        Text("تقرير الاختبارات المحلية",style=MaterialTheme.typography.titleMedium)
        Text("العينات المحفوظة: "+samples.size+" / 500 حد أقصى")
        Text("العينات المطابقة لإصدار قواعد التحليل الحالي: "+score.total+
            " / 200 مستهدف مبدئي")
        if(samples.size>score.total)
            Hint("توجد "+(samples.size-score.total)+
                " عينات من إصدار سابق، محفوظة للتصدير لكنها مستبعدة من نسب الإصدار الحالي.")
        Text("صور الطعام المعلومة: "+score.knownFoodCount+
            " | الصور السلبية أو الملتبسة: "+score.negativeCount)
        val top1=score.top1Rate?.let{number(it*100,1)+"%"}?:"—"
        val top3=score.top3Rate?.let{number(it*100,1)+"%"}?:"—"
        val falseRate=score.negativeFalseSuggestionRate
            ?.let{number(it*100,1)+"%"}?:"—"
        Text("Top-1: $top1 | Top-3: $top3 (كلمات البحث، ليست أسماء أطباق مؤكدة)")
        Text("اقتراحات مضللة للصور السلبية: $falseRate")
        Text("امتناع النموذج عن الاقتراح: "+
            (score.abstentionRate?.let{number(it*100,1)+"%"}?:"—"))
        if(score.byDish.isNotEmpty()) {
            HorizontalDivider()
            score.byDish.forEach { (dish,counts) ->
                Text(dish+": "+counts.second+" صحيحة ضمن أول 3 / "+counts.first+" عينة")
            }
        }
        Hint("الأرقام وصفية للصور المختبرة بهذا الإصدار فقط، وليست مقياسًا عامًا لدقة AI. لا نعتمد الدقة قبل مراجعة عينة مستقلة ومتنوعة من الصور الفعلية.")
        HorizontalDivider()
        Text("تغطية عينة الصور — شروط المراجعة",
            style=MaterialTheme.typography.titleMedium)
        val coverage=photoQaCoverage(samples)
        if(coverage.meetsMinimumCounts) {
            Text("العدد والتوزيع الأولي مكتملان — يلزم تحقق بشري مستقل.")
        } else {
            Text("العينة لم تستوفِ الحد الأدنى من التنوع بعد.")
            coverage.blockers.take(10).forEach { blocker ->
                Hint("• "+blocker)
            }
        }
        Hint("اكتمال الأعداد لا يثبت دقة التعرف. لازم مراجعة الصور بواسطة بشر، ومنع تكرارها، وتنوع الإضاءة والأجهزة. لا تخزن أداة القياس الصور ولا بصماتها.")
        Hint("فحص التكرار يعمل في الجلسة المفتوحة فقط باستخدام بصمة مؤقتة في الذاكرة؛ لا يكتشف التكرارات القديمة أو كل الصور المعدلة، ولا يحفظ البصمة.")
        if(samples.isNotEmpty()) {
            OutlinedButton(onClick={
                pendingCsv=photoQaCsv(samples)
                saveCsv.launch("mezany-photo-qa-${java.time.LocalDate.now()}.csv")
            },modifier=Modifier.fillMaxWidth()) {
                Text("تصدير تقرير الاختبارات CSV")
            }
            Hint("التقرير للتقييم فقط؛ يحتوي على التصنيف والاقتراحات والزمن دون صور أو بيانات المستخدم.")
        }
        Hint("بيانات الاختبار منفصلة عن يومياتك وغير مشمولة بالنسخ الاحتياطي؛ لا تحتوي على صور أو أسماء ملفات أو جنسية.")
        if(samples.isNotEmpty() || storageError!=null) {
            if(!confirmClear) {
                OutlinedButton(onClick={confirmClear=true},modifier=Modifier.fillMaxWidth()) {
                    Text("مسح نتائج المختبر")
                }
            } else {
                Text("تأكيد: سيتم مسح نتائج المختبر فقط، وليس الوجبات أو القياسات.")
                Button(onClick={
                    try {
                        PhotoQaStore.clear(context)
                        samples=emptyList()
                        storageError=null
                        pending=null
                        pendingFingerprint=null
                        referenceConfirmed=false
                        sessionDuplicates.clear()
                        confirmClear=false
                    } catch(e:Exception) {
                        error="تعذر مسح نتائج المختبر: "+(e.localizedMessage?:"خطأ تخزين")
                    }
                },modifier=Modifier.fillMaxWidth()) {Text("تأكيد مسح نتائج المختبر")}
                OutlinedButton(onClick={confirmClear=false}) {Text("إلغاء المسح")}
            }
        }
    }
}
