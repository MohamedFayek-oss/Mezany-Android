package com.example.mezany

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.mezany.ui.theme.MezanyTheme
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
internal fun parseNumber(text: String):Double? = text.trim().replace('٫','.').replace('،','.').replace(',','.').toDoubleOrNull()?.takeIf{it.isFinite()}

@Composable
private fun MezanyApp() {
    val context = LocalContext.current
    val db = remember { AppDatabase(context) }
    var screen by rememberSaveable { mutableStateOf("home") }
    var moreMenuOpen by rememberSaveable { mutableStateOf(false) }
    val screenStateHolder = rememberSaveableStateHolder()
    var day by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var refresh by remember { mutableIntStateOf(0) }
    val health = rememberHealthConnection(day)
    val scale = rememberScaleConnection()
    val bump:()->Unit = {refresh++}
    val notify:(String)->Unit = { msg-> Toast.makeText(context,msg,Toast.LENGTH_LONG).show() }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MezanyTheme() {
            Scaffold(
                topBar={
                    Surface(modifier=Modifier.statusBarsPadding(),color=MaterialTheme.colorScheme.surface,tonalElevation=3.dp) {
                        Row(
                            modifier=Modifier.fillMaxWidth().heightIn(min=56.dp).padding(horizontal=12.dp),
                            verticalAlignment=Alignment.CenterVertically
                        ) {
                            Icon(
                                painter=painterResource(R.drawable.ic_launcher_foreground),
                                contentDescription=null,
                                tint=Color.Unspecified,
                                modifier=Modifier.size(42.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                "ميزاني",
                                style=MaterialTheme.typography.titleLarge,
                                fontWeight=FontWeight.Bold,
                                maxLines=1,
                                modifier=Modifier.weight(1f)
                            )
                            Box {
                                TextButton(onClick={moreMenuOpen=true}) { Text("المزيد") }
                                DropdownMenu(
                                    expanded=moreMenuOpen,
                                    onDismissRequest={moreMenuOpen=false}
                                ) {
                                    DropdownMenuItem(
                                        text={Text("الإعدادات والخصوصية")},
                                        onClick={moreMenuOpen=false;screen="settings"}
                                    )
                                    DropdownMenuItem(
                                        text={Text("المساعدة")},
                                        onClick={moreMenuOpen=false;screen="help"}
                                    )
                                }
                            }
                        }
                    }
                },
                bottomBar={
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        val tabs=listOf(
                            Triple("home",R.drawable.ic_nav_today,"يومي"),
                            Triple("food",R.drawable.ic_nav_food,"أكلي"),
                            Triple("activity",R.drawable.ic_nav_activity,"نشاطي"),
                            Triple("body",R.drawable.ic_nav_body,"جسمي"),
                            Triple("reports",R.drawable.ic_nav_reports,"تقاريري")
                        )
                        tabs.forEach { (id,drawable,label)->
                            NavigationBarItem(
                                selected=screen==id,
                                onClick={screen=id},
                                icon={Icon(painter=painterResource(drawable),contentDescription=null,modifier=Modifier.size(24.dp),tint=MaterialTheme.colorScheme.primary)},
                                label={Text(label,maxLines=1)},
                                colors=NavigationBarItemDefaults.colors(
                                    selectedIconColor=MaterialTheme.colorScheme.primary,
                                    selectedTextColor=MaterialTheme.colorScheme.primary,
                                    indicatorColor=MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }
            ) { contentPadding ->
                Box(
                    modifier=Modifier.fillMaxSize().padding(contentPadding),
                    contentAlignment=Alignment.TopCenter
                ) {
                    screenStateHolder.SaveableStateProvider(screen) {
                      Column(
                          Modifier.widthIn(max=680.dp).fillMaxWidth()
                              .verticalScroll(rememberScrollState())
                              .padding(horizontal=16.dp,vertical=12.dp),
                          verticalArrangement=Arrangement.spacedBy(14.dp)
                      ) {
                    when(screen) {
                        "home" -> HomeScreen(db,day,refresh,health.status,health.askPermission,scale.state,onDate={day=it},onFood={screen="food"},onActivity={screen="activity"},onBody={screen="body"},onReports={screen="reports"})
                        "food" -> FoodScreen(db,day,refresh,bump,notify)
                        "activity" -> ActivityScreen(db,day,refresh,health.status,health.askPermission)
                        "body" -> BodyScreen(db,refresh,bump,notify,scale.state,scale.requestPermission)
                        "reports" -> ReportsScreen(db,refresh,bump,notify)
                        "settings" -> SettingsScreen(db,refresh,bump,notify)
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
    Column(verticalArrangement=Arrangement.spacedBy(3.dp)) {
        Text(
            title,
            style=MaterialTheme.typography.titleLarge,
            fontWeight=FontWeight.Bold,
            modifier=Modifier.semantics { heading() }
        )
        if(subtitle!=null)Text(subtitle,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
@Composable internal fun InfoCard(title:String,content:@Composable ColumnScope.()->Unit) {
    Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(18.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceVariant.copy(alpha=.55f))) {
        Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Text(title,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
            content()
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
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick={onDate(LocalDate.parse(day).minusDays(1).toString())}) {Text("السابق")}
        Text(day,modifier=Modifier.weight(1f),maxLines=1,textAlign=TextAlign.Center)
        OutlinedButton(onClick={onDate(LocalDate.parse(day).plusDays(1).toString())}) {Text("التالي")}
    }
    InfoCard("السعرات والحرق") {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {LabeledNumber("الأكل المسجّل", "${number(meals.sumOf{it.kcal},0)} سعرة",if(db.isComplete(day))"تسجيل اليوم مكتمل بإقرارك" else "سجل جزئي إلى أن تؤكد الاكتمال")}
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {LabeledNumber("الحرق حتى الآن",soFar?.let{"${number(it,0)} سعرة"}?:"—", "تقريب: BMR حتى الآن + سعرات النشاط من Health Connect")}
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
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                LabeledNumber(
                    "آخر وزن",
                    if (showScaleWeight) "${number(scaleWeight!!.value)} كجم" else manualMeasurement?.let {"${number(it.weight)} كجم"}?:"غير مسجل",
                    if (showScaleWeight) "Health Connect — ${scaleWeight!!.day}" else "من قياساتك اليدوية"
                )
            }
            Column(Modifier.weight(1f)) {
                LabeledNumber("الهدف",(db.setting("goal_weight")?.let{ "$it كجم" })?:"لم يحدد")
            }
        }
        OutlinedButton(onClick=onBody,modifier=Modifier.fillMaxWidth()){Text("القياسات والتقدم")}
    }
    TextButton(onClick=onReports){Text("عرض التقرير الشهري والمراجعة")}
}

@Composable private fun HelpScreen(onFood:()->Unit,onActivity:()->Unit,onBody:()->Unit) {
    SectionTitle("المساعد المحلي", "مساعدة إرشادية — ليس روبوت ذكاء اصطناعي متصلًا بالشبكة")
    InfoCard("ماذا أستطيع أن أفعل الآن؟") {
        Text("• سجل وجبة من شاشة أكلي وحدد وزن حصتك بالجرام.\n• أنشئ وصفة وحلة بوزن الناتج النهائي، ثم سجل حصتك.\n• اربط Health Connect مرة واحدة لقراءة نشاط الساعة تلقائيًا.\n• أضف وزن الجسم وقياساته، وراجع التقرير الشهري.")
        Hint("لا توجد خدمات AI سحابية أو استماع دائم. الصور والتحليل الصوتي وتكوين مجسم 3D من التطوير المتقدم، غير منفذة في هذه النسخة.")
    }
    Button(onClick=onFood){Text("انتقل إلى أكلي")}
    OutlinedButton(onClick=onActivity){Text("انتقل إلى نشاطي")}
    OutlinedButton(onClick=onBody){Text("انتقل إلى جسمي")}
}
