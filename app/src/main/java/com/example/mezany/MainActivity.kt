package com.example.mezany

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import com.example.mezany.core.WatchBurnMath
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MezanyApp() }
    }
}

internal fun number(value: Double, digits: Int = 1): String = String.format(Locale.US, "%.${digits}f",value)
internal fun parseNumber(text: String):Double? {
    val normalized=text.trim().map { char ->
        when(char) {
            in '٠'..'٩' -> ('0'.code+char.code-'٠'.code).toChar()
            in '۰'..'۹' -> ('0'.code+char.code-'۰'.code).toChar()
            '٫','،',',' -> '.'
            else -> char
        }
    }.joinToString("")
    return normalized.toDoubleOrNull()?.takeIf{it.isFinite()}
}

@Composable
private fun MezanyApp() {
    val context = LocalContext.current
    val db = remember { AppDatabase(context) }
    // Release the SQLite helper when the Activity composition is destroyed.
    DisposableEffect(db) { onDispose { db.close() } }
    var screen by rememberSaveable { mutableStateOf("home") }
    val screenStateHolder = rememberSaveableStateHolder()
    var day by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var refresh by remember { mutableIntStateOf(0) }
    var language by remember { mutableStateOf(languageCode(db.setting("ui_language"))) }
    val setLanguage: (String)->Unit = { choice ->
        val chosen=languageCode(choice)
        if(chosen!=language){
            db.setSetting("ui_language",chosen)
            language=chosen
            refresh++
        }
    }
    val health = rememberHealthConnection(day)
    val scale = rememberScaleConnection()
    val bump:()->Unit = {refresh++}
    val notify:(String)->Unit = { msg-> Toast.makeText(context,msg,Toast.LENGTH_LONG).show() }
    val colors = remember { lightColorScheme(
        primary=Color(0xff0E5A44), onPrimary=Color.White,
        primaryContainer=Color(0xffD9F3E6), onPrimaryContainer=Color(0xff123C30),
        secondary=Color(0xff2E8B6B), secondaryContainer=Color(0xffF7E9CD),
        tertiary=Color(0xffB07B2E), background=Color(0xffFBF9F2),
        surface=Color.White,surfaceVariant=Color(0xffEAF5EE),
        onSurface=Color(0xff183E33),
        onSurfaceVariant=Color(0xff596C61), outline=Color(0xffDFE6D9)
    ) }
    CompositionLocalProvider(
        LocalMezanyLanguage provides language,
        LocalLayoutDirection provides if(language=="ar") LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        MaterialTheme(colorScheme=colors) {
            Scaffold(
                topBar={
                    Surface(modifier=Modifier.statusBarsPadding(),color=MaterialTheme.colorScheme.primary) {
                        BrandHeader(screen, onHelp={screen="help"},onSettings={screen="settings"})
                    }
                },
                bottomBar={
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                      val layout=mobileLayout(maxWidth.value,LocalDensity.current.fontScale)
                      NavigationBar(
                        containerColor=MaterialTheme.colorScheme.surface,
                        tonalElevation=2.dp
                      ) {
                        val tabs=listOf(
                            Triple("home",R.drawable.nav_home,"يومي"),
                            Triple("food",R.drawable.nav_food,"أكلي"),
                            Triple("activity",R.drawable.nav_activity,"نشاطي"),
                            Triple("body",R.drawable.nav_body,"جسمي"),
                            Triple("reports",R.drawable.nav_reports,"تقاريري")
                        )
                        tabs.forEach { (id,iconId,label)->
                            val tabLabel: @Composable () -> Unit = {
                                Text(label,maxLines=1)
                            }
                            NavigationBarItem(
                                selected=screen==id,
                                onClick={screen=id},
                                icon={ Icon(painter=painterResource(iconId),
                                    contentDescription=translateUi(label,language),
                                    modifier=Modifier.size(24.dp),tint=Color.Unspecified) },
                                label=if(layout.iconOnlyNavigation) null else tabLabel,
                                alwaysShowLabel=!layout.iconOnlyNavigation,
                                colors=NavigationBarItemDefaults.colors(
                                    selectedIconColor=MaterialTheme.colorScheme.primary,
                                    selectedTextColor=MaterialTheme.colorScheme.primary,
                                    indicatorColor=MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor=MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor=MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                      }
                    }
                }
            ) { contentPadding ->
                screenStateHolder.SaveableStateProvider(screen) {
                  BoxWithConstraints(
                      Modifier.fillMaxSize().padding(contentPadding).imePadding(),
                      contentAlignment=Alignment.TopCenter
                  ) {
                    val layout=mobileLayout(maxWidth.value,LocalDensity.current.fontScale)
                    Column(
                        Modifier.widthIn(max=640.dp).fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal=layout.horizontalGutterDp.dp,vertical=12.dp),
                        verticalArrangement=Arrangement.spacedBy(14.dp)
                    ) {
                    when(screen) {
                        "home" -> BrandHomeScreen(db,day,refresh,health.status,health.askPermission,scale.state,onDate={day=it},onFood={screen="food"},onActivity={screen="activity"},onBody={screen="body"},onReports={screen="reports"},bump=bump)
                        "food" -> FoodScreen(db,day,refresh,bump,notify,onDate={day=it})
                        "activity" -> ActivityScreen(db,day,refresh,health.status,health.askPermission,health.background,health.requestBackgroundPermission)
                        "body" -> BodyScreen(db,refresh,bump,notify,scale.state,scale.requestPermission)
                        "reports" -> ReportsScreen(db,refresh,bump,notify)
                        "settings" -> SettingsScreen(db,refresh,bump,notify,language,setLanguage)
                        else -> HelpScreen(onFood={screen="food"},onActivity={screen="activity"},onBody={screen="body"})
                    }
                    Spacer(Modifier.height(12.dp))
                    }
                  }
                }
            }
        }
    }
}

@Composable internal fun SectionTitle(title:String, subtitle:String?=null) {
    Column(verticalArrangement=Arrangement.spacedBy(5.dp)) {
        Text(title,style=MaterialTheme.typography.headlineSmall,
            color=MaterialTheme.colorScheme.onSurface,fontWeight=FontWeight.Bold)
        if(subtitle!=null)Text(subtitle,style=MaterialTheme.typography.bodySmall,
            color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
@Composable internal fun InfoCard(title:String,content:@Composable ColumnScope.()->Unit) {
    Card(
        modifier=Modifier.fillMaxWidth(),
        shape=RoundedCornerShape(24.dp),
        elevation=CardDefaults.cardElevation(defaultElevation=2.dp),
        colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val padding=if(maxWidth<350.dp) 12.dp else 18.dp
            Column(Modifier.fillMaxWidth().padding(padding),
                verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Text(title,style=MaterialTheme.typography.titleMedium,
                    color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.SemiBold)
                content()
            }
        }
    }
}
@Composable private fun DashboardMetric(
    label:String,value:String,detail:String,color:Color,modifier:Modifier=Modifier
) {
    Surface(modifier=modifier,shape=RoundedCornerShape(17.dp),color=color) {
        Column(Modifier.padding(13.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
            Text(label,style=MaterialTheme.typography.labelMedium,
                color=MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value,style=MaterialTheme.typography.titleLarge,
                fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onSurface)
            Text(detail,style=MaterialTheme.typography.labelSmall,
                color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
@Composable internal fun Hint(message:String) {
    Text(message,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
}
@Composable internal fun LabeledNumber(label:String,value:String,detail:String="") {
    Column(verticalArrangement=Arrangement.spacedBy(3.dp)) {
        Text(label,style=MaterialTheme.typography.labelMedium)
        Text(value,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
        if(detail.isNotBlank())Hint(detail)
    }
}

@Composable private fun HomeScreen(db:AppDatabase,day:String,refresh:Int,healthState:HealthUiState,askPermission:()->Unit,scaleState:ScaleState,onDate:(String)->Unit,onFood:()->Unit,onActivity:()->Unit,onBody:()->Unit,onReports:()->Unit) {
    val meals=remember(day,refresh){db.meals(day)}
    val measurement=remember(refresh){db.measurements().firstOrNull()}
    val manualBmr=remember(refresh){db.setting("bmr")?.toDoubleOrNull()?.takeIf{it>0}}
    val scaleData=(scaleState as? ScaleState.Ready)?.data
    // Live scale BMR wins when available; explicit manual setting remains a fallback.
    val bmr=scaleData?.bmrKcalPerDay?.value ?: manualBmr
    val healthDay=(healthState as? HealthUiState.Ready)?.day
    val activeKcal=healthDay?.activeKcal
    val today=day==LocalDate.now().toString()
    val minutes=if(today)LocalTime.now().toSecondOfDay()/60 else 1440
    // Basal daily energy + the separate Health Connect active energy only.
    // Never add archived manual extra-kcal or the sedentary 1.2 factor again.
    val soFar=WatchBurnMath.estimatedBurnSoFar(bmr,minutes,activeKcal)
    val manualMeasurement=measurement
    val scaleWeight=scaleData?.lastWeight
    val showScaleWeight=scaleWeight!=null &&
        (manualMeasurement==null || scaleWeight.day >= manualMeasurement.date)
    SectionTitle("يومي", "ملخص اليوم — بيانات محلية على الجهاز")
    Surface(
        modifier=Modifier.fillMaxWidth(),
        shape=RoundedCornerShape(22.dp),
        color=MaterialTheme.colorScheme.primary
    ) {
        Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            Text("كل يوم خطوة أقرب لهدفك",style=MaterialTheme.typography.titleMedium,
                fontWeight=FontWeight.Bold,color=Color.White)
            Text("متابعة الأكل والحركة والقياسات في مكان واحد",
                style=MaterialTheme.typography.bodySmall,color=Color.White.copy(alpha=0.9f))
        }
    }
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick={onDate(LocalDate.parse(day).minusDays(1).toString())}) {Text("السابق")}
        Text(day,modifier=Modifier.weight(1f))
        OutlinedButton(onClick={onDate(LocalDate.parse(day).plusDays(1).toString())}) {Text("التالي")}
    }
    InfoCard("السعرات والحرق") {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            DashboardMetric(
                "الأكل المسجّل",
                "${number(meals.sumOf{it.kcal},0)} سعرة",
                if(db.isComplete(day))"تسجيل اليوم مكتمل" else "التسجيل جزئي",
                MaterialTheme.colorScheme.primaryContainer,
                Modifier.weight(1f)
            )
            DashboardMetric(
                "الحرق حتى الآن",
                soFar?.let{"${number(it,0)} سعرة"}?:"—",
                "BMR + نشاط الساعة",
                MaterialTheme.colorScheme.secondaryContainer,
                Modifier.weight(1f)
            )
        }
        HorizontalDivider()
        Text("خطوات Health Connect: ${healthDay?.steps?.toString() ?: "لم تصل"}")
        Text("حرق النشاط من الساعة: ${activeKcal?.let{number(it,0)+" سعرة"}?:"لم يصل"}")
        Hint("مصدر BMR: ${scaleData?.bmrKcalPerDay?.let { "Health Connect (${it.day})" } ?: if (manualBmr != null) "الإدخال اليدوي" else "لم يصل"}.")
        Hint("سعرات النشاط لا تُجمع مع السجلات اليدوية القديمة. إجمالي الحرق تقريب غير طبي؛ لا يُحسب عند غياب بيانات الساعة أو BMR.")
    }
    InfoCard("اختصارات") {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Button(onClick=onFood,modifier=Modifier.weight(1f)) {Text("+ وجبة")}
            OutlinedButton(onClick=onActivity,modifier=Modifier.weight(1f)) {Text("نشاط الساعة")}
        }
        Hint("تسجيل النشاط من Health Connect تلقائي؛ لا يحتاج إدخالًا يدويًا.")
    }
    HealthConnectionCard(healthState,askPermission)
    InfoCard("رحلة جسمي") {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            LabeledNumber("آخر وزن",if (showScaleWeight) "${number(scaleWeight!!.value)} كجم" else manualMeasurement?.let {"${number(it.weight)} كجم"}?:"غير مسجل",
                if (showScaleWeight) "Health Connect — ${scaleWeight!!.day}" else "من قياساتك اليدوية")
            LabeledNumber("الهدف",(db.setting("goal_weight")?.let{ "$it كجم" })?:"لم يحدد")
        }
        OutlinedButton(onClick=onBody){Text("القياسات والتقدم")}
    }
    TextButton(onClick=onReports){Text("عرض التقرير الشهري والمراجعة")}
}

@Composable private fun HelpScreen(onFood:()->Unit,onActivity:()->Unit,onBody:()->Unit) {
    SectionTitle("المساعد المحلي", "مساعدة إرشادية — ليس روبوت ذكاء اصطناعي متصلًا بالشبكة")
    InfoCard("ماذا أستطيع أن أفعل الآن؟") {
        Text("• سجل وجبة من شاشة أكلي وحدد وزن حصتك بالجرام.\n• أنشئ وصفة وحلة بوزن الناتج النهائي، ثم سجل حصتك.\n• اربط Health Connect مرة واحدة لقراءة نشاط الساعة تلقائيًا.\n• أضف وزن الجسم وقياساته، وراجع التقرير الشهري.")
        Hint("لا يوجد استماع دائم أو تحليل صور سحابي. ميزاني يوفر تحليل صور محليًا ومجسمًا توضيحيًا 3D؛ الصور لا تقيس الدهون الموضعية أو حجم العضلات.")
    }
    Button(onClick=onFood){Text("انتقل إلى أكلي")}
    OutlinedButton(onClick=onActivity){Text("انتقل إلى نشاطي")}
    OutlinedButton(onClick=onBody){Text("انتقل إلى جسمي")}
}
