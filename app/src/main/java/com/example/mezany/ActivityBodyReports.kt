package com.example.mezany

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.mezany.core.BurnMath
import com.example.mezany.core.DiaryMath
import java.time.LocalDate
import java.time.YearMonth

@Composable
internal fun ActivityScreen(
    db: AppDatabase,
    day: String,
    refresh: Int,
    healthState: HealthUiState,
    askPermission: () -> Unit
) {
    val legacy = remember(day, refresh) { db.activities(day) }
    SectionTitle("نشاطي", "خطوات وسعرات وتمارين تُقرأ تلقائيًا من Health Connect")
    HealthConnectionCard(healthState, askPermission)
    BackgroundSyncCard()
    InfoCard("طريقة حساب الحرق") {
        Text("ميزاني يأخذ سعرات النشاط النشطة من Health Connect. لا يحول عدد الخطوات إلى سعرات مرة ثانية، ولا يضيف حرق السجلات اليدوية القديمة.")
        Hint("سعرات النشاط تختلف عن إجمالي حرق الجسم. إن لم يرسل المصدر سعرات نشاط، ستظهر «لم تصل» بدل تقدير مختلق.")
    }
    if (legacy.isNotEmpty()) {
        InfoCard("أرشيف أنشطة سبق تسجيلها") {
            legacy.forEach { old ->
                Text("${old.kind} — ${old.minutes} دقيقة — ${number(old.extraKcal,0)} سعرة تقديرية قديمة")
            }
            Hint("هذه السجلات محفوظة، لكن مستبعدة من حساب الحرق التلقائي لتفادي التكرار.")
        }
    }
}

@Composable
internal fun BodyScreen(db:AppDatabase,refresh:Int,bump:()->Unit,notify:(String)->Unit,
    scaleState:ScaleState,requestScalePermission:()->Unit) {
    var date by rememberSaveable {mutableStateOf(LocalDate.now().toString())}
    var weight by rememberSaveable {mutableStateOf("")}
    var fat by rememberSaveable {mutableStateOf("")}
    var waist by rememberSaveable {mutableStateOf("")}
    var navel by rememberSaveable {mutableStateOf("")}
    var chest by rememberSaveable {mutableStateOf("")}
    var hips by rememberSaveable {mutableStateOf("")}
    var arm by rememberSaveable {mutableStateOf("")}
    var thigh by rememberSaveable {mutableStateOf("")}
    val measurements=remember(refresh){db.measurements()}
    var comparisonId by rememberSaveable {mutableStateOf<Long?>(null)}
    var pendingDeleteId by rememberSaveable {mutableStateOf<Long?>(null)}
    SectionTitle("جسمي", "قياسات يدوية وقراءات Health Connect — بدون ادعاء تحديد دهون مناطق الجسم")
    ScaleConnectionCard(scaleState, requestScalePermission)
    InfoCard("سجل قياسات جديدة") {
        OutlinedTextField(value=date,onValueChange={date=it},label={Text("التاريخ YYYY-MM-DD")},modifier=Modifier.fillMaxWidth())
        OutlinedTextField(value=weight,onValueChange={weight=it},label={Text("الوزن / كجم — مطلوب")},modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
        listOf("نسبة الدهون المقدرة %" to fat,"الوسط / سم" to waist,"البطن عند السرة / سم" to navel,"الصدر / سم" to chest,"الأرداف / سم" to hips,"الذراع / سم" to arm,"الفخذ / سم" to thigh).forEachIndexed{index,(label,value)->
            OutlinedTextField(value=value,onValueChange={when(index){0->fat=it;1->waist=it;2->navel=it;3->chest=it;4->hips=it;5->arm=it;else->thigh=it}},label={Text(label)},modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true)
        }
        val kg=parseNumber(weight)
        Button(enabled=kg!=null && kg>0,onClick={
            try {
                db.addMeasurement(Measurement(0,date,kg!!,parseNumber(fat),parseNumber(waist),parseNumber(navel),parseNumber(chest),parseNumber(hips),parseNumber(arm),parseNumber(thigh)))
                weight="";fat="";waist="";navel="";chest="";hips="";arm="";thigh=""
                bump();notify("تم حفظ جلسة القياس")
            } catch(e:Exception) {notify(e.message?:"تحقق من التاريخ والقياسات")}
        }){Text("حفظ القياسات")}
        Hint("نفس الموضع ونفس توقيت القياس يحسن المقارنة. قراءات الدهون من الميزان تقديرية وتتأثر بالترطيب.")
    }
    // The trend displays one point per calendar day, giving Health Connect priority
    // on overlapping dates. It never writes duplicate records into SQLite.
    val scaleWeights=(scaleState as? ScaleState.Ready)?.data?.dailyWeights.orEmpty()
    val trendByDay=measurements.asReversed().associate { it.date to it.weight }.toMutableMap()
    scaleWeights.forEach { trendByDay[it.day]=it.value }
    val chartWeights=trendByDay.toSortedMap().values.toList()
    val freshestWeight=scaleWeights.firstOrNull()
    val manualLatest=measurements.firstOrNull()
    val lastDisplay=if(freshestWeight!=null && (manualLatest==null || freshestWeight.day>=manualLatest.date))
        "${number(freshestWeight.value)} كجم (${freshestWeight.day} - Health Connect)"
        else manualLatest?.let { "${number(it.weight)} كجم (${it.date} - يدوي)" }?:"لا يوجد"
    InfoCard("تغير الوزن") {
        if(trendByDay.size>=2) TrendLine(chartWeights)
        else if(measurements.size>=2) Hint("القياسات الموجودة في نفس اليوم فقط؛ اتجاه الوزن عبر الزمن يحتاج تاريخين مختلفين.")
        else Hint("سجل قياسين في يومين مختلفين، أو انتظر وصول الوزن من Health Connect.")
        Hint("آخر قياس: $lastDisplay | الهدف: ${db.setting("goal_weight")?:"غير محدد"} كجم")
        Hint("الرسم يأخذ قراءة واحدة لليوم عند التكرار، لكنه لا يحذف سجلاتك اليدوية الأصلية.")
    }
    InfoCard("جلسات القياس ومقارنة تاريخين") {
        if(measurements.isEmpty())Hint("لم تسجل قياسات بعد.")
        val newest=measurements.firstOrNull()
        measurements.forEach {m->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                Text("${m.date}: ${number(m.weight)} كجم",modifier=Modifier.weight(1f))
                if(newest?.id!=m.id)TextButton(onClick={comparisonId=m.id}){Text("قارن")}
                TextButton(onClick={pendingDeleteId=m.id}){Text("حذف")}
            }
        }
        val old=measurements.firstOrNull{it.id==comparisonId}
        if(newest!=null && old!=null) {
            if(old.date==newest.date) {
                Text("مقارنة قراءتين في نفس اليوم (${newest.date})",fontWeight=FontWeight.Bold)
                Text("فرق الوزن بين القراءتين: ${number(newest.weight-old.weight)} كجم")
                Hint("هذا فرق بين قياسين في يوم واحد، ولا يُعد اتجاهًا لنزول الوزن عبر أيام.")
            } else {
                Text("من ${old.date} إلى ${newest.date}",fontWeight=FontWeight.Bold)
                Text("تغير الوزن بين التاريخين: ${number(newest.weight-old.weight)} كجم")
            }
            if(old.waist!=null&&newest.waist!=null)Text("الوسط: ${number(newest.waist-old.waist)} سم")
            if(old.navel!=null&&newest.navel!=null)Text("البطن عند السرة: ${number(newest.navel-old.navel)} سم")
            if(old.chest!=null&&newest.chest!=null)Text("الصدر: ${number(newest.chest-old.chest)} سم")
            if(old.hips!=null&&newest.hips!=null)Text("الأرداف: ${number(newest.hips-old.hips)} سم")
            Hint("اختلاف المحيط لا يثبت مقدار الدهون المفقودة في المنطقة. 3D بالصور محفوظ كمرحلة متقدمة، غير منفذ هنا.")
        }
    }
    // Body measurements have no immediate undo; require confirmation before destructive deletion.
    val selectedForDeletion=measurements.firstOrNull { it.id==pendingDeleteId }
    if (selectedForDeletion!=null) {
        AlertDialog(
            onDismissRequest={pendingDeleteId=null},
            title={Text("تأكيد حذف القياس")},
            text={Text("هل تريد حذف جلسة القياس بتاريخ ${selectedForDeletion.date}؟ لن تُحذف قياسات أخرى، ولا يمكن التراجع عن هذا الحذف من الشاشة.")},
            confirmButton={
                TextButton(onClick={
                    db.deleteMeasurement(selectedForDeletion.id)
                    pendingDeleteId=null
                    comparisonId=null
                    bump()
                    notify("تم حذف جلسة القياس")
                }) {Text("حذف القياس",color=MaterialTheme.colorScheme.error)}
            },
            dismissButton={TextButton(onClick={pendingDeleteId=null}){Text("إلغاء")}}
        )
    }
}

@Composable private fun TrendLine(values:List<Double>) {
    val color=MaterialTheme.colorScheme.primary
    Canvas(Modifier.fillMaxWidth().height(130.dp)) {
        if(values.size<2)return@Canvas
        val min=values.minOrNull()?:return@Canvas
        val max=values.maxOrNull()?:return@Canvas
        val span=(max-min).takeIf{it>0}?:1.0
        val path=Path()
        values.forEachIndexed{i,y->
            val x=(size.width*i/(values.size-1))
            val pos=(size.height-(y-min)/span*size.height*.85).toFloat()
            if(i==0)path.moveTo(x,pos)else path.lineTo(x,pos)
        }
        drawPath(path,color,style=Stroke(width=4.dp.toPx()))
        values.forEachIndexed{i,y->
            val x=(size.width*i/(values.size-1))
            val pos=(size.height-(y-min)/span*size.height*.85).toFloat()
            drawCircle(color, radius=4.dp.toPx(),center=Offset(x,pos))
        }
    }
}

@Composable
internal fun ReportsScreen(db:AppDatabase,refresh:Int,bump:()->Unit,notify:(String)->Unit) {
    var month by rememberSaveable {mutableStateOf(YearMonth.now().toString())}
    val ym=runCatching{YearMonth.parse(month)}.getOrElse{YearMonth.now()}
    val watchMonth = rememberHealthMonth(month)
    val meals=remember(month,refresh){db.allMealsForMonth(ym)}
    val acts=remember(month,refresh){db.monthActivities(ym)}
    val complete=remember(month,refresh){db.completeDates(ym)}
    val weights=remember(month,refresh){db.measurementsForMonth(ym)}
    val decisions=remember(month,refresh){db.decisions(ym)}
    val daily=meals.groupBy{it.date}.mapValues{(_,rows)->rows.sumOf{it.kcal}}
    val average=DiaryMath.averageForCompleteDays(daily,complete)
    val monthFinished=ym.isBefore(YearMonth.now())
    val suggestion = when {
        complete.size<7 -> "تسجيل الطعام المكتمل قليل؛ الأفضل تحسين اكتمال البيانات قبل تعديل السعرات."
        else -> "راجع اتجاه الوزن والقياسات مع انتظام النشاط قبل تغيير أي هدف."
    }
    SectionTitle("تقاريري", "تقرير محلي — بدون إشعارات أو AI سحابي")
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
        OutlinedButton(onClick={month=ym.minusMonths(1).toString()}){Text("شهر سابق")}
        Text(month,modifier=Modifier.padding(top=12.dp))
        OutlinedButton(onClick={month=ym.plusMonths(1).toString()}){Text("التالي")}
    }
    InfoCard(if(monthFinished)"تقرير الشهر المنتهي" else "لوحة الشهر الجاري") {
        LabeledNumber("أيام الطعام المكتملة", "${complete.size}","من ${ym.lengthOfMonth()} يومًا")
        Text("أيام فيها وجبات مسجلة: ${daily.size}")
        Text("متوسط الأكل في الأيام المكتملة: ${average?.let{number(it,0)+" سعرة"}?:"غير متاح — لا توجد أيام مكتملة بوجبات"}")
        if(complete.size<7)Hint("جودة البيانات محدودة: عدد الأيام المكتملة أقل من 7، ولا ينبغي الجزم بمتوسط شهري فعلي.")
        Text("أرشيف الأنشطة اليدوية القديمة: ${acts.size} جلسة | ${acts.sumOf{it.minutes}} دقيقة")
        Hint("أرشيف الحرق التقديري: ${number(acts.sumOf{it.extraKcal},0)} سعرة — لا يُضاف إلى حرق الساعة أو مجاميع Health Connect.")
        if(weights.map{it.date}.distinct().size>=2){
            val first=weights.first();val last=weights.last()
            Text("تغير الوزن بين ${first.date} و${last.date}: ${number(last.weight-first.weight)} كجم")
            if(first.waist!=null && last.waist!=null)Text("تغير محيط الوسط: ${number(last.waist-first.waist)} سم")
            if(first.navel!=null && last.navel!=null)Text("تغير محيط البطن: ${number(last.navel-first.navel)} سم")
        } else if(weights.size>=2) {
            Hint("توجد قراءات وزن متعددة في نفس اليوم؛ لا يمكن اعتبار فرقها تغيرًا شهريًا. سجّل قياسًا في تاريخ مختلف للمقارنة.")
        } else Hint("القياسات غير كافية لمقارنة الوزن في هذا الشهر.")
        Hint("لا نحسب الأيام غير المكتملة كأنها صفر طعام. ولا نستنتج كمية الدهون الموضعية من تغيّر المحيط.")
    }
    InfoCard("نشاط الساعة — Health Connect") {
        when (val snapshot = watchMonth) {
            HealthMonthUiState.Loading -> Text("جاري حساب نشاط الشهر من Health Connect...")
            HealthMonthUiState.Unavailable -> Text("Health Connect غير متاح؛ لن نعرض أرقامًا تقديرية.")
            HealthMonthUiState.NeedsPermission -> Text("اسمح لميزاني بقراءة النشاط من شاشة نشاطي لعرض التقرير.")
            HealthMonthUiState.OutOfRange -> Text("هذا الشهر خارج نافذة قراءة البيانات المتاحة حاليًا. لا نعتبر الأيام غير المتاحة صفر نشاط.")
            is HealthMonthUiState.Failed -> Text("تعذرت قراءة نشاط الشهر: " + snapshot.detail)
            is HealthMonthUiState.Ready -> {
                val data = snapshot.summary
                Text("الفترة المقروءة: " + data.from + " إلى " + data.through)
                Text("أيام بها بيانات نشاط: " + data.daysWithRecords)
                Text("الخطوات: " + (data.steps?.toString() ?: "لم تصل"))
                Text("المسافة: " + (data.distanceMeters?.let { number(it / 1000.0, 2) + " كم" } ?: "لم تصل"))
                Text("سعرات النشاط: " + (data.activeKcal?.let { number(it, 0) + " سعرة" } ?: "لم تصل"))
                Text("مدة التمارين: " + (data.exerciseMinutes?.let { "$it دقيقة" } ?: "لم تصل"))
                if (data.from != ym.atDay(1) || data.through != ym.atEndOfMonth()) {
                    Hint("هذه أرقام الفترة المتاحة فقط، وليست بالضرورة مجموع الشهر كاملًا.")
                }
                if (snapshot.incompletePermissions) Hint("الأذونات جزئية؛ بعض المقاييس قد لا تظهر.")
                Hint("المجاميع مأخوذة من Health Connect؛ لا نضيف سعرات الأرشيف اليدوي أو سعرات مشتقة من الخطوات.")
            }
        }
    }
    InfoCard("مراجعة الخطة — عند فتح التقرير أو طلبك") {
        Text(suggestion)
        Hint("الموافقة هنا تعني حفظ رأيك في الاقتراح، ولا تعدّل أهدافك أو السعرات تلقائيًا.")
        Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            listOf("موافقة للمراجعة","تأجيل","رفض").forEach{status->
                TextButton(onClick={db.saveDecision(month,suggestion,status);bump();notify("تم تسجيل قرارك")}){Text(status)}
            }
        }
        decisions.take(5).forEach{decision->Text("${decision.status} — ${decision.proposal}",style=MaterialTheme.typography.bodySmall)}
    }
    InfoCard("الأهداف والتفسير") {
        Text("الهدف الحالي: ${db.setting("goal_weight")?:"—"} كجم")
        Hint("لا نعدّل هدف السعرات أو تمارينك تلقائيًا. احتياج الطاقة الفعلي يحتاج بيانات كافية، وقيم 1400 و2500 السابقة ليست وصفة صحية تلقائية.")
    }
}
