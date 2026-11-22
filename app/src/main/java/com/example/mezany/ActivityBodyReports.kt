package com.example.mezany

import android.content.Context
import androidx.compose.ui.platform.LocalContext
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.time.LocalTime
import java.time.Period
import kotlin.coroutines.coroutineContext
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
    askPermission: () -> Unit,
    background: BackgroundSyncStatus,
    requestBackground: () -> Unit
) {
    val legacy = remember(day, refresh) { db.activities(day) }
    BrandActivityPanel(healthState, askPermission, background, requestBackground)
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
    var choice by remember(refresh) {
        mutableStateOf(BodyReferenceChoice.normalize(db.setting(BodyReferenceChoice.KEY)))
    }
    var showVisualChange by remember(refresh) {
        mutableStateOf(db.setting(BodyReferenceChoice.CHANGE_KEY)!="off")
    }
    // A reading without a comparable previous date never reshapes the picture.
    // Overall weight uses paired Health Connect records if newer; regional
    // differences are based ONLY on actual paired manual circumferences.
    val weightHistory=(scaleState as? ScaleState.Ready)?.data?.weights.orEmpty()
    val visualChange=remember(measurements,weightHistory) {
        BodyVisualMath.fromMeasurements(measurements,weightHistory)
    }
    var comparisonId by rememberSaveable {mutableStateOf<Long?>(null)}
    SectionTitle("جسمي", "نموذج مرجعي اختياري وقياساتك الحقيقية")
    BodyReferencePortrait(
        choice=choice,
        onChoice={ selected ->
            if(selected==null) db.deleteSetting(BodyReferenceChoice.KEY)
            else db.setSetting(BodyReferenceChoice.KEY,selected)
            choice=selected
            bump()
            notify("تم تحديث نموذج الجسم على جهازك")
        },
        visualChange=visualChange,
        changeEnabled=showVisualChange,
        onChangeEnabled={ enabled ->
            db.setSetting(BodyReferenceChoice.CHANGE_KEY,if(enabled)"on" else "off")
            showVisualChange=enabled
            bump()
        }
    )
    ScaleConnectionCard(scaleState, requestScalePermission)
    BodyProgressPanel(measurements,scaleState)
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
            MeasurementRecordActions(
                summary="${m.date}: ${number(m.weight)} كجم",
                canCompare=newest?.id!=m.id,
                onCompare={comparisonId=m.id},
                onDelete={db.deleteMeasurement(m.id);bump()}
            )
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
            Hint("اختلاف المحيط لا يثبت مقدار الدهون المفقودة في المنطقة. الصورة المرجعية ليست جسمك الفعلي؛ قياس توزيع الدهون بالصور ليس منفذًا بعد.")
        }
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
        else -> "راجع اتجاه الوزن والقياسات مع نشاط الساعة من Health Connect قبل تغيير أي هدف."
    }
    SectionTitle("تقاريري", "تقرير محلي — بدون إشعارات أو AI سحابي")
    ReportMonthNavigation(
        month=month,
        onPrevious={month=ym.minusMonths(1).toString()},
        onNext={month=ym.plusMonths(1).toString()}
    )
    InfoCard(if(monthFinished)"تقرير الشهر المنتهي" else "لوحة الشهر الجاري") {
        LabeledNumber("أيام الطعام المكتملة", "${complete.size}","من ${ym.lengthOfMonth()} يومًا")
        Text("أيام فيها وجبات مسجلة: ${daily.size}")
        Text("متوسط الأكل في الأيام المكتملة: ${average?.let{number(it,0)+" سعرة"}?:"غير متاح — لا توجد أيام مكتملة بوجبات"}")
        if(complete.size<7)Hint("جودة البيانات محدودة: عدد الأيام المكتملة أقل من 7، ولا ينبغي الجزم بمتوسط شهري فعلي.")
        Text("أرشيف الأنشطة اليدوية القديمة: ${acts.size} جلسة | ${acts.sumOf{it.minutes}} دقيقة")
        Hint("أرشيف الحرق التقديري: ${number(acts.sumOf{it.extraKcal},0)} سعرة — لا يُضاف إلى حرق الساعة. بيانات الساعة الشهرية ظاهرة في البطاقة التالية.")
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
    MonthlyHealthReport(ym)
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


// Reads live Health Connect aggregates: no local duplication of manual exercise logs.
private data class MonthlyHealthDay(
    val date: LocalDate, val steps: Long?, val kcal: Double?, val distance: Double?, val minutes: Long?
) {
    val hasData get() = steps != null || kcal != null || distance != null || minutes != null
}

private sealed interface MonthlyHealthStatus {
    data object Loading : MonthlyHealthStatus
    data object PermissionNeeded : MonthlyHealthStatus
    data class Ready(val days: List<MonthlyHealthDay>, val partialPermission: Boolean, val readAt: LocalTime) : MonthlyHealthStatus
    data class Failed(val reason: String) : MonthlyHealthStatus
}

private suspend fun loadMonthlyHealth(context: Context, month: YearMonth): MonthlyHealthStatus {
    return try {
        if (HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) {
            return MonthlyHealthStatus.Failed("Health Connect غير متاح أو يحتاج تحديث.")
        }
        val client = HealthConnectClient.getOrCreate(context)
        val granted = client.permissionController.getGrantedPermissions()
        val stepsAllowed = HealthPermission.getReadPermission(StepsRecord::class) in granted
        val kcalAllowed = HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class) in granted
        val distanceAllowed = HealthPermission.getReadPermission(DistanceRecord::class) in granted
        val exerciseAllowed = HealthPermission.getReadPermission(ExerciseSessionRecord::class) in granted
        if (!stepsAllowed && !kcalAllowed && !distanceAllowed && !exerciseAllowed) {
            return MonthlyHealthStatus.PermissionNeeded
        }
        val partial = !stepsAllowed || !kcalAllowed || !distanceAllowed || !exerciseAllowed
        val start = month.atDay(1).atStartOfDay()
        val end = minOf(month.plusMonths(1).atDay(1).atStartOfDay(),
            LocalDate.now().plusDays(1).atStartOfDay())
        if (!start.isBefore(end)) return MonthlyHealthStatus.Ready(emptyList(), partial, LocalTime.now())
        val metrics = mutableSetOf<AggregateMetric<*>>()
        if (stepsAllowed) metrics.add(StepsRecord.COUNT_TOTAL)
        if (kcalAllowed) metrics.add(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)
        if (distanceAllowed) metrics.add(DistanceRecord.DISTANCE_TOTAL)
        if (exerciseAllowed) metrics.add(ExerciseSessionRecord.EXERCISE_DURATION_TOTAL)

        // Calendar-day buckets account for daylight savings; Health Connect handles priority.
        val data = client.aggregateGroupByPeriod(
            AggregateGroupByPeriodRequest(
                metrics = metrics,
                timeRangeFilter = TimeRangeFilter.between(start, end),
                timeRangeSlicer = Period.ofDays(1)
            )
        )
        val days = data.map { bucket ->
            MonthlyHealthDay(
                bucket.startTime.toLocalDate(),
                if (stepsAllowed) bucket.result[StepsRecord.COUNT_TOTAL] else null,
                if (kcalAllowed) bucket.result[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories else null,
                if (distanceAllowed) bucket.result[DistanceRecord.DISTANCE_TOTAL]?.inMeters else null,
                if (exerciseAllowed) bucket.result[ExerciseSessionRecord.EXERCISE_DURATION_TOTAL]?.toMinutes() else null
            )
        }.filter { it.hasData }.sortedBy { it.date }
        MonthlyHealthStatus.Ready(days, partial, LocalTime.now())
    } catch (_: SecurityException) {
        MonthlyHealthStatus.Failed("قد تحتاج صلاحية قراءة البيانات القديمة من Health Connect لهذا الشهر.")
    } catch (e: Exception) {
        MonthlyHealthStatus.Failed(e.message ?: "تعذر قراءة تقرير نشاط الشهر.")
    }
}

@Composable
private fun MonthlyHealthReport(month: YearMonth) {
    val context = LocalContext.current.applicationContext
    val owner = LocalLifecycleOwner.current
    var active by remember(owner) {
        mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    var refreshEpoch by remember { mutableIntStateOf(0) }
    var state by remember(month) { mutableStateOf<MonthlyHealthStatus>(MonthlyHealthStatus.Loading) }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) { active = true; refreshEpoch++ }
            if (event == Lifecycle.Event.ON_STOP) active = false
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(month, active, refreshEpoch) {
        if (!active) return@LaunchedEffect
        while (coroutineContext.isActive) {
            state = withContext(Dispatchers.IO) { loadMonthlyHealth(context, month) }
            delay(90_000L)
        }
    }
    InfoCard("نشاط الساعة خلال الشهر — Health Connect") {
        when (val current = state) {
            MonthlyHealthStatus.Loading -> Text("جاري قراءة نشاط الشهر تلقائيًا...")
            MonthlyHealthStatus.PermissionNeeded -> Text("اسمح بقراءة نشاط الساعة من شاشة «نشاطي» أولًا.")
            is MonthlyHealthStatus.Failed -> {
                Text(current.reason)
                Hint("لا نعرض أصفارًا وهمية عند تعذر القراءة.")
            }
            is MonthlyHealthStatus.Ready -> {
                val days = current.days
                if (days.isEmpty()) {
                    Text("لم تصل بيانات نشاط عن الشهر المختار.")
                } else {
                    val steps = days.mapNotNull { it.steps }.takeIf { it.isNotEmpty() }?.sum()
                    val kcal = days.mapNotNull { it.kcal }.takeIf { it.isNotEmpty() }?.sum()
                    val meters = days.mapNotNull { it.distance }.takeIf { it.isNotEmpty() }?.sum()
                    val minutes = days.mapNotNull { it.minutes }.takeIf { it.isNotEmpty() }?.sum()
                    LabeledNumber("إجمالي الخطوات", steps?.toString() ?: "لم تصل")
                    Text("سعرات النشاط: " + (kcal?.let { number(it, 0) + " سعرة" } ?: "لم تصل"))
                    Text("المسافة: " + (meters?.let { number(it / 1000, 2) + " كم" } ?: "لم تصل"))
                    Text("مدة التمارين: " + (minutes?.let { it.toString() + " دقيقة" } ?: "لم تصل"))
                    Text("أيام بها بيانات نشاط: " + days.size)
                    Hint("أحدث 7 أيام لها تسجيلات:")
                    days.takeLast(7).asReversed().forEach { d ->
                        Text(d.date.toString() + " | " + (d.steps?.toString() ?: "—") +
                            " خطوة | " + (d.kcal?.let { number(it, 0) } ?: "—") + " سعرة",
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (current.partialPermission) {
                    Hint("بعض بيانات النشاط لم يُسمح بقراءتها بعد؛ استكمل الأذونات من «نشاطي».")
                }
                if (month.isBefore(YearMonth.now())) {
                    Hint("الشهور القديمة قد تتطلب إذن السجل الصحي السابق. الأيام المفقودة ليست أصفارًا مؤكدة.")
                }
                Hint("آخر تحديث: " + current.readAt.withNano(0).toString() +
                    " — بدون جمع أنشطة الإدخال اليدوي القديمة.")
            }
        }
        Hint("يتحدث عند فتح التقرير والعودة إليه وكل 90 ثانية أثناء عرضه. التحديث في الخلفية قيد التطوير.")
    }
}
