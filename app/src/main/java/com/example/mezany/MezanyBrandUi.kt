package com.example.mezany

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.mezany.core.WatchBurnMath
import java.time.LocalDate
import java.time.LocalTime

private val Forest = Color(0xFF0E5A44)
private val Emerald = Color(0xFF2E8B6B)
private val Mint = Color(0xFFD9F3E6)
private val Gold = Color(0xFFB07B2E)
private val Cream = Color(0xFFFBF9F2)
private val Ink = Color(0xFF183E33)

@Composable
private fun HeaderIdentity(title:String, home:Boolean, modifier:Modifier=Modifier) {
    Row(modifier,verticalAlignment=Alignment.CenterVertically) {
        Image(
            painter=painterResource(R.drawable.mezany_brand_icon),
            contentDescription="شعار ميزاني",
            modifier=Modifier.size(48.dp).clip(RoundedCornerShape(15.dp))
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title,style=MaterialTheme.typography.titleLarge,
                fontWeight=FontWeight.Bold,color=Color.White)
            Text(if(home) "توازن أفضل لصحة أفضل" else "صحتك وهدفك في مكان واحد",
                style=MaterialTheme.typography.labelSmall,color=Mint)
        }
    }
}

@Composable
private fun HeaderActions(onHelp:()->Unit,onSettings:()->Unit) {
    Row(verticalAlignment=Alignment.CenterVertically) {
        TextButton(onClick=onHelp,contentPadding=PaddingValues(horizontal=8.dp),
            modifier=Modifier.testTag("header_help")) {
            Text("مساعدة",color=Color.White,style=MaterialTheme.typography.labelMedium)
        }
        TextButton(onClick=onSettings,contentPadding=PaddingValues(horizontal=8.dp),
            modifier=Modifier.testTag("header_settings")) {
            Text("إعدادات",color=Color.White,style=MaterialTheme.typography.labelMedium)
        }
    }
}

/** Responsive two-row header on narrow screens or with large system fonts. */
@Composable
internal fun BrandHeader(screen:String,onHelp:()->Unit,onSettings:()->Unit) {
    val home=screen=="home"
    val title=if(home) "مرحبًا بك في ميزاني" else when(screen) {
        "activity"->"نشاطي"
        "food"->"أكلي"
        "body"->"جسمي"
        "reports"->"تقاريري"
        "settings"->"الإعدادات"
        else->"ميزاني"
    }
    BoxWithConstraints(
        Modifier.fillMaxWidth().background(
            Brush.horizontalGradient(listOf(Forest,Emerald))
        ).padding(horizontal=12.dp,vertical=9.dp)
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawCircle(Color.White.copy(alpha=0.05f),size.width*0.46f,
                Offset(size.width*0.88f,size.height*1.28f))
            drawCircle(Mint.copy(alpha=0.09f),size.width*0.42f,
                Offset(size.width*0.22f,-size.height*0.45f))
        }
        val layout=mobileLayout(maxWidth.value,LocalDensity.current.fontScale)
        if(layout.compactHeader) {
            Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                HeaderIdentity(title,home,Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End) {
                    HeaderActions(onHelp,onSettings)
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                HeaderIdentity(title,home,Modifier.weight(1f))
                HeaderActions(onHelp,onSettings)
            }
        }
    }
}

@Composable
private fun MetricTile(iconRes:Int, label:String, value:String, unit:String,
                       tint:Color, background:Color, modifier:Modifier=Modifier) {
    Surface(modifier=modifier,shape=RoundedCornerShape(18.dp),color=background) {
        Column(
            Modifier.padding(horizontal=7.dp,vertical=12.dp),
            horizontalAlignment=Alignment.CenterHorizontally,
            verticalArrangement=Arrangement.spacedBy(4.dp)
        ) {
            Icon(painterResource(iconRes),contentDescription=null,tint=tint,
                modifier=Modifier.size(27.dp))
            Text(label,style=MaterialTheme.typography.labelSmall,
                color=Ink,maxLines=2,textAlign=TextAlign.Center)
            Text(value,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium,
                color=Ink,maxLines=2,textAlign=TextAlign.Center)
            Text(unit,style=MaterialTheme.typography.labelSmall,color=Ink)
        }
    }
}

@Composable
private fun GoalChip(title:String,value:String,tint:Color,modifier:Modifier=Modifier) {
    Surface(modifier=modifier,shape=RoundedCornerShape(15.dp),
        color=tint.copy(alpha=0.11f)) {
        Column(Modifier.padding(horizontal=5.dp,vertical=13.dp),
            horizontalAlignment=Alignment.CenterHorizontally) {
            Text(title,style=MaterialTheme.typography.labelSmall,color=Ink,textAlign=TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            Text(value,style=MaterialTheme.typography.titleMedium,color=tint,
                fontWeight=FontWeight.Bold,textAlign=TextAlign.Center)
            Text("كجم",style=MaterialTheme.typography.labelSmall,color=Ink)
        }
    }
}

@Composable
private fun WeightGoalRing(weight:Double?,modifier:Modifier=Modifier) {
    Box(modifier,contentAlignment=Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke=11.dp.toPx()
            drawCircle(Mint,radius=(size.minDimension-stroke)/2,style=Stroke(stroke))
            // Decorative ring, not an invented percentage of weight progress.
            drawArc(Emerald,startAngle=-90f,sweepAngle=255f,
                useCenter=false,style=Stroke(stroke),
                topLeft=Offset(stroke/2,stroke/2),
                size=androidx.compose.ui.geometry.Size(
                    size.width-stroke,size.height-stroke))
        }
        Column(horizontalAlignment=Alignment.CenterHorizontally) {
            Icon(painterResource(R.drawable.nav_body),null,tint=Emerald,
                modifier=Modifier.size(25.dp))
            Text(weight?.let{number(it,1)}?:"—",
                style=MaterialTheme.typography.headlineMedium,
                fontWeight=FontWeight.Bold,color=Forest)
            Text("وزنك الحالي / كجم",style=MaterialTheme.typography.labelSmall,
                color=Ink,textAlign=TextAlign.Center)
        }
    }
}

@Composable
private fun DayPickerRow(day:String,onDate:(String)->Unit,modifier:Modifier=Modifier) {
    Row(modifier,verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.SpaceBetween) {
        TextButton(onClick={onDate(LocalDate.parse(day).minusDays(1).toString())},
            modifier=Modifier.testTag("home_previous_day")) {
            Text("‹ السابق",style=MaterialTheme.typography.labelSmall)
        }
        Text(day,style=MaterialTheme.typography.labelSmall,color=Ink)
        TextButton(onClick={onDate(LocalDate.parse(day).plusDays(1).toString())},
            modifier=Modifier.testTag("home_next_day")) {
            Text("التالي ›",style=MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
internal fun BrandHomeScreen(
    db:AppDatabase, day:String, refresh:Int,
    healthState:HealthUiState, askPermission:()->Unit, scaleState:ScaleState,
    onDate:(String)->Unit, onFood:()->Unit, onActivity:()->Unit,
    onBody:()->Unit, onReports:()->Unit, bump:()->Unit
) {
    val meals=remember(day,refresh){db.meals(day)}
    val measurement=remember(refresh){db.measurements().firstOrNull()}
    val bmrManual=remember(refresh){db.setting("bmr")?.toDoubleOrNull()?.takeIf{it>0}}
    val scaleData=(scaleState as? ScaleState.Ready)?.data
    val weightFromScale=scaleData?.lastWeight
    val weight=if(weightFromScale!=null && (measurement==null || weightFromScale.day>=measurement.date))
        weightFromScale.value else measurement?.weight
    val goal=db.setting("goal_weight")?.toDoubleOrNull()?.takeIf{it>0}
    val dayData=(healthState as? HealthUiState.Ready)?.day
    val minutes=if(day==LocalDate.now().toString()) LocalTime.now().toSecondOfDay()/60 else 1440
    val burn=WatchBurnMath.estimatedBurnSoFar(
        scaleData?.bmrKcalPerDay?.value ?: bmrManual,minutes,dayData?.activeKcal)
    val water=remember(day,refresh){db.setting("water_" + day)?.toIntOrNull()?.coerceIn(0,16) ?: 0}
    val foodKcal=meals.sumOf{it.kcal}
    val distanceToGoal=if(goal!=null && weight!=null) (weight-goal).coerceAtLeast(0.0) else null

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val compact=mobileLayout(maxWidth.value,LocalDensity.current.fontScale).stackedDayHeader
        if(compact) {
            Column(Modifier.fillMaxWidth()) {
                Text("متابعة يومك",fontWeight=FontWeight.Bold,
                    style=MaterialTheme.typography.titleMedium,color=Forest)
                DayPickerRow(day,onDate,Modifier.fillMaxWidth())
            }
        } else {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.SpaceBetween) {
                Text("متابعة يومك",fontWeight=FontWeight.Bold,
                    style=MaterialTheme.typography.titleMedium,color=Forest)
                DayPickerRow(day,onDate)
            }
        }
    }

    Surface(shape=RoundedCornerShape(28.dp),color=Color.White,shadowElevation=3.dp) {
        Column(Modifier.fillMaxWidth().padding(15.dp),
            horizontalAlignment=Alignment.CenterHorizontally,
            verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("هدف الوزن",style=MaterialTheme.typography.titleMedium,
                fontWeight=FontWeight.Bold,color=Forest)
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val compact=mobileLayout(maxWidth.value,LocalDensity.current.fontScale)
                    .stackedSummaryTiles
                if(compact) {
                    Column(Modifier.fillMaxWidth(),
                        horizontalAlignment=Alignment.CenterHorizontally,
                        verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        WeightGoalRing(weight,Modifier.size(184.dp))
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            GoalChip("المتبقي",distanceToGoal?.let{number(it,1)}?:"—",
                                Emerald,Modifier.weight(1f))
                            GoalChip("الهدف",goal?.let{number(it,1)}?:"—",
                                Gold,Modifier.weight(1f))
                        }
                    }
                } else {
                    Row(Modifier.fillMaxWidth(),
                        verticalAlignment=Alignment.CenterVertically,
                        horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                        GoalChip("المتبقي",distanceToGoal?.let{number(it,1)}?:"—",
                            Emerald,Modifier.weight(0.8f))
                        WeightGoalRing(weight,Modifier.weight(1.5f).aspectRatio(1f))
                        GoalChip("الهدف",goal?.let{number(it,1)}?:"—",
                            Gold,Modifier.weight(0.8f))
                    }
                }
            }
            Text(
                if(weight==null) "أضف وزنك من «جسمي» لعرض تقدمك الحقيقي"
                else "القيم من قياساتك المسجلة — الدائرة عنصر بصري وليست نسبة إنجاز",
                style=MaterialTheme.typography.labelSmall,
                color=MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign=TextAlign.Center
            )
            TextButton(onClick=onBody){Text("عرض تفاصيل قياسات الجسم")}
        }
    }

    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,
        verticalAlignment=Alignment.CenterVertically) {
        Text("موجز اليوم",style=MaterialTheme.typography.titleMedium,
            fontWeight=FontWeight.Bold,color=Forest)
        TextButton(onClick=onReports){Text("عرض التفاصيل")}
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val compact=mobileLayout(maxWidth.value,LocalDensity.current.fontScale).stackedSummaryTiles
        if(compact) {
            Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                MetricTile(R.drawable.nav_food,"المتناول",number(foodKcal,0),"سعرة",
                    Gold,Color(0xFFFFF4E0),Modifier.fillMaxWidth())
                MetricTile(R.drawable.nav_activity,"الخطوات",
                    dayData?.steps?.toString()?:"—","خطوة",
                    Emerald,Color(0xFFE8F7EC),Modifier.fillMaxWidth())
                MetricTile(R.drawable.nav_reports,"حرق النشاط",
                    dayData?.activeKcal?.let{number(it,0)}?:"—","سعرة",
                    Emerald,Color(0xFFF2F6E6),Modifier.fillMaxWidth())
            }
        } else {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                MetricTile(R.drawable.nav_food,"المتناول",number(foodKcal,0),"سعرة",
                    Gold,Color(0xFFFFF4E0),Modifier.weight(1f))
                MetricTile(R.drawable.nav_activity,"الخطوات",
                    dayData?.steps?.toString()?:"—","خطوة",
                    Emerald,Color(0xFFE8F7EC),Modifier.weight(1f))
                MetricTile(R.drawable.nav_reports,"حرق النشاط",
                    dayData?.activeKcal?.let{number(it,0)}?:"—","سعرة",
                    Emerald,Color(0xFFF2F6E6),Modifier.weight(1f))
            }
        }
    }
    if(!db.isComplete(day)) Hint("الأكل المسجل جزئي إلى أن تؤكد اكتمال اليوم.")
    Hint("حرق الجسم التقريبي حتى الآن: " +
        (burn?.let{number(it,0)+" سعرة"} ?: "غير متاح") +
        " — لا يُضاف حرق النشاط اليدوي القديم.")

    Surface(shape=RoundedCornerShape(21.dp),color=Color.White,shadowElevation=2.dp) {
        Column(Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement=Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.SpaceBetween) {
                Column {
                    Text("شرب الماء",style=MaterialTheme.typography.titleSmall,
                        fontWeight=FontWeight.Bold,color=Forest)
                    Text(water.toString()+" من 8 أكواب",style=MaterialTheme.typography.labelMedium,color=Ink)
                }
                Row(verticalAlignment=Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick={db.setSetting("water_" + day,(water-1).coerceAtLeast(0).toString());bump()},
                        enabled=water>0,contentPadding=PaddingValues(horizontal=10.dp,vertical=0.dp),
                        modifier=Modifier.height(35.dp)
                    ){Text("−")}
                    Spacer(Modifier.width(5.dp))
                    Button(
                        onClick={db.setSetting("water_" + day,(water+1).coerceAtMost(16).toString());bump()},
                        enabled=water<16,contentPadding=PaddingValues(horizontal=10.dp,vertical=0.dp),
                        modifier=Modifier.height(35.dp)
                    ){Text("+")}
                }
            }
            Row(horizontalArrangement=Arrangement.spacedBy(7.dp),
                verticalAlignment=Alignment.CenterVertically,modifier=Modifier.fillMaxWidth()) {
                repeat(8){idx->
                    Box(Modifier.weight(1f).height(23.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if(idx<water) Emerald else Mint)
                        .border(1.dp,Emerald.copy(alpha=.15f),RoundedCornerShape(6.dp)))
                }
            }
            Hint("عداد ماء اختياري تدخله بنفسك، ولا يعتمد على بيانات الساعة.")
        }
    }

    Surface(shape=RoundedCornerShape(22.dp),color=Mint) {
        Row(Modifier.fillMaxWidth().padding(15.dp),
            verticalAlignment=Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.nav_activity),null,tint=Emerald,
                modifier=Modifier.size(37.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("استمر!",style=MaterialTheme.typography.titleMedium,
                    fontWeight=FontWeight.Bold,color=Forest)
                Text("أنت بتتابع صحتك خطوة بخطوة",
                    style=MaterialTheme.typography.bodySmall,color=Ink)
            }
            TextButton(onClick=onActivity){Text("نشاطي")}
        }
    }
    // Keep user-approved Health Connect permission actions and error states accessible.
    if (healthState !is HealthUiState.Ready) HealthConnectionCard(healthState,askPermission)
}

@Composable
internal fun BrandActivityPanel(
    state: HealthUiState,
    askPermission:()->Unit,
    background: BackgroundSyncStatus,
    requestBackground:()->Unit
) {
    val context = LocalContext.current
    var selected by rememberSaveable {mutableStateOf("connection")}
    SectionTitle("نشاطي","نشاطك متزامن تلقائيًا عبر Health Connect")
    Surface(shape=RoundedCornerShape(28.dp),color=Color.White,shadowElevation=2.dp) {
        Column(Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement=Arrangement.spacedBy(16.dp)) {
            Surface(shape=RoundedCornerShape(50.dp),color=Cream) {
                Row(Modifier.fillMaxWidth().padding(5.dp),
                    horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                    listOf("connection" to "الاتصال الصحي","activity" to "النشاط").forEach { (id,label)->
                        if(selected==id) {
                            Surface(shape=RoundedCornerShape(32.dp),color=Forest,
                                modifier=Modifier.weight(1f)) {
                                Text(label,modifier=Modifier.padding(11.dp),
                                    color=Color.White,fontWeight=FontWeight.Bold,
                                    textAlign=TextAlign.Center,style=MaterialTheme.typography.bodySmall)
                            }
                        } else {
                            TextButton(onClick={selected=id},modifier=Modifier.weight(1f)) {
                                Text(label,color=Ink,style=MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
            if(selected=="connection") {
                Box(Modifier.fillMaxWidth().height(154.dp),contentAlignment=Alignment.Center) {
                    Canvas(Modifier.matchParentSize()) {
                        drawOval(Mint.copy(alpha=0.85f),
                            topLeft=Offset(size.width*0.2f,size.height*0.23f),
                            size=androidx.compose.ui.geometry.Size(size.width*.6f,size.height*.58f))
                    }
                    Image(painterResource(R.drawable.mezany_brand_icon),
                        contentDescription="رمز التوازن الصحي",
                        modifier=Modifier.size(129.dp).clip(RoundedCornerShape(29.dp)))
                }
                Text(if(state is HealthUiState.Ready)"صحتك متصلة" else "ربط بيانات صحتك",
                    style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold,
                    color=Forest,modifier=Modifier.fillMaxWidth(),textAlign=TextAlign.Center)
                Text("مزامنة خطواتك ونشاطك وسعراتك من Health Connect وأجهزة تتكامل معه.",
                    style=MaterialTheme.typography.bodyMedium,color=Ink,
                    modifier=Modifier.fillMaxWidth(),textAlign=TextAlign.Center)
                when(state) {
                    is HealthUiState.Ready -> {
                        Surface(shape=RoundedCornerShape(16.dp),color=Mint) {
                            Text("✓ Health Connect متصل — آخر قراءة: " +
                                state.day.updatedAt.withNano(0).toString(),
                                modifier=Modifier.fillMaxWidth().padding(12.dp),
                                color=Forest,textAlign=TextAlign.Center,
                                style=MaterialTheme.typography.bodyMedium)
                        }
                        if(state.incompletePermissions) {
                            Button(onClick=askPermission,modifier=Modifier.fillMaxWidth()) {
                                Text("استكمال أذونات النشاط")
                            }
                        } else {
                            Button(onClick={selected="activity"},modifier=Modifier.fillMaxWidth()) {
                                Text("عرض نشاطك الآن")
                            }
                        }
                    }
                    is HealthUiState.NeedsPermission -> {
                        Button(onClick=askPermission,modifier=Modifier.fillMaxWidth()) {
                            Text("ربط Health Connect")
                        }
                    }
                    is HealthUiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
                    is HealthUiState.Unavailable -> Hint("Health Connect غير مدعوم على هذا الجهاز.")
                    is HealthUiState.UpdateNeeded -> Hint("Health Connect يحتاج تحديثًا.")
                    is HealthUiState.Failed -> Hint("تعذر قراءة النشاط: " + state.detail)
                }
                Text("مصدر البيانات الحالي",style=MaterialTheme.typography.titleSmall,
                    fontWeight=FontWeight.Bold,color=Forest)
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    Surface(modifier=Modifier.weight(1f),shape=RoundedCornerShape(15.dp),
                        color=Cream) {
                        Text("CardoO\nWatch",modifier=Modifier.padding(13.dp),
                            textAlign=TextAlign.Center,style=MaterialTheme.typography.bodySmall,color=Ink)
                    }
                    Surface(modifier=Modifier.weight(1f),shape=RoundedCornerShape(15.dp),
                        color=Cream) {
                        Text("Health\nConnect",modifier=Modifier.padding(13.dp),
                            textAlign=TextAlign.Center,style=MaterialTheme.typography.bodySmall,color=Ink)
                    }
                }
                Hint("يُقرأ نشاط الساعة من Health Connect؛ ميزاني لا يتصل بالساعة مباشرة.")
                HorizontalDivider()
                Text("المزامنة في الخلفية",style=MaterialTheme.typography.titleSmall,
                    fontWeight=FontWeight.Bold,color=Forest)
                when(background) {
                    BackgroundSyncStatus.CHECKING -> Hint("جاري فحص إمكانية التحديث في الخلفية...")
                    BackgroundSyncStatus.UNSUPPORTED -> Hint("هذا الجهاز أو إصدار Health Connect لا يدعم إذن الخلفية. التحديث عند فتح ميزاني مستمر.")
                    BackgroundSyncStatus.PERMISSION_REQUIRED -> {
                        Hint("اختياري: اسمح لميزاني بقراءة Health Connect في الخلفية. لن نجمع حرق السعرات مرتين.")
                        OutlinedButton(onClick=requestBackground,modifier=Modifier.fillMaxWidth()) {
                            Text("السماح بالمزامنة في الخلفية")
                        }
                    }
                    BackgroundSyncStatus.ENABLED -> {
                        Text("✓ تحديث الخلفية مفعّل",color=Forest,fontWeight=FontWeight.SemiBold)
                        Hint("يتحقق النظام دوريًا، لكن قد يؤخر التحديث لتوفير البطارية؛ ليس تتبعًا لحظيًا.")
                    }
                }
                Hint(HealthSnapshotCache.summary(context))
                Hint(HealthSnapshotCache.backgroundSummary(context))
                HealthSnapshotCache.activitySummary(context)?.let {
                    Hint(it + " — قد تكون أقدم من القراءة المباشرة")
                }
            } else {
                when(state) {
                    is HealthUiState.Ready -> {
                        val d=state.day
                        Text("موجز نشاطك",style=MaterialTheme.typography.titleLarge,
                            fontWeight=FontWeight.Bold,color=Forest)
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            MetricTile(R.drawable.nav_activity,"الخطوات",d.steps?.toString()?:"—",
                                "خطوة",Emerald,Mint,Modifier.weight(1f))
                            MetricTile(R.drawable.nav_reports,"السعرات",
                                d.activeKcal?.let{number(it,0)}?:"—",
                                "نشاط",Gold,Cream,Modifier.weight(1f))
                        }
                        Text("المسافة: " + (d.distanceMeters?.let{number(it/1000,2)+" كم"} ?: "لم تصل"),
                            color=Ink)
                        Text("مدة التمارين: " + (d.exerciseMinutes?.let{it.toString()+" دقيقة"} ?: "لم تصل"),
                            color=Ink)
                        Hint("آخر قراءة: "+d.updatedAt.withNano(0).toString())
                    }
                    else -> {
                        Text("بيانات النشاط لم تصل بعد.",color=Ink)
                        OutlinedButton(onClick={selected="connection"}) {
                            Text("العودة إلى الاتصال الصحي")
                        }
                    }
                }
            }
        }
    }
}
