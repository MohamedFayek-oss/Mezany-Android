package com.example.mezany

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.TreeMap

/** Health Connect wins over manual data on an overlapping date, not counted twice. */
internal data class ProgressPoint(val date:String,val value:Double)
internal fun bodyProgressHistory(
    type:String, manual:List<Measurement>, scale:ScaleSnapshot?
):List<ProgressPoint> {
    val byDate=TreeMap<String,Double>()
    for(m in manual.sortedWith(compareBy<Measurement>{it.date}.thenBy{it.id})) {
        val value=when(type){
            "weight"->m.weight
            "fat"->m.bodyFat
            "waist"->m.waist
            "navel"->m.navel
            "chest"->m.chest
            "hips"->m.hips
            "arm"->m.arm
            "thigh"->m.thigh
            else->null
        }
        if(value!=null && value.isFinite() && value>0)byDate[m.date]=value
    }
    when(type) {
        "weight" -> scale?.dailyWeights?.forEach{p->
            if(p.value>0 && p.value.isFinite())byDate[p.day]=p.value
        }
        "fat" -> scale?.bodyFat?.let{p->
            if(p.value>0 && p.value<=100 && p.value.isFinite())byDate[p.day]=p.value
        }
    }
    return byDate.map{ProgressPoint(it.key,it.value)}.takeLast(90)
}

/**
 * A seven-/thirty-day interval is anchored to the latest RECORDED day, not
 * today's date. Missing days stay missing; no interpolated measurements.
 */
internal fun progressWindow(points:List<ProgressPoint>,days:Int?):List<ProgressPoint> {
    if(points.isEmpty())return emptyList()
    val ordered=points.sortedBy{it.date}
    if(days==null)return ordered
    require(days>0)
    val latest=LocalDate.parse(ordered.last().date)
    val firstDay=latest.minusDays(days.toLong()-1L)
    return ordered.filter {
        val date=LocalDate.parse(it.date)
        !date.isBefore(firstDay) && !date.isAfter(latest)
    }
}

@Composable
internal fun BodyProgressPanel(manual:List<Measurement>,scaleState:ScaleState) {
    val snapshot=(scaleState as? ScaleState.Ready)?.data
    val metrics=listOf(
        Triple("weight","الوزن","كجم"),
        Triple("fat","دهون كلية","%"),
        Triple("waist","الوسط","سم"),
        Triple("navel","البطن عند السرة","سم"),
        Triple("chest","الصدر","سم"),
        Triple("hips","الأرداف","سم"),
        Triple("arm","الذراع","سم"),
        Triple("thigh","الفخذ","سم")
    )
    var selection by rememberSaveable{mutableStateOf("weight")}
    var window by rememberSaveable{mutableStateOf("30")}
    val metric=metrics.first{it.first==selection}
    val allPoints=remember(selection,manual,snapshot){
        bodyProgressHistory(selection,manual,snapshot)
    }
    val points=remember(allPoints,window) {
        progressWindow(allPoints,when(window){
            "7"->7
            "30"->30
            else->null
        })
    }
    InfoCard("تطور قياسات جسمي عبر الزمن") {
        Text("اختَر القياس لعرض الأيام المسجلة والفرق بين أول وآخر قراءة.",
            style=MaterialTheme.typography.bodySmall)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement=Arrangement.spacedBy(5.dp)) {
            metrics.forEach{item->
                FilterChip(selected=item.first==selection,
                    onClick={selection=item.first},label={Text(item.second)})
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            listOf("7" to "7 أيام","30" to "30 يوم","all" to "آخر 90 قراءة").forEach{(id,label)->
                FilterChip(selected=window==id,onClick={window=id},label={Text(label)})
            }
        }
        Hint("الفترة تنتهي عند تاريخ آخر قياس مسجل؛ الأيام بدون قياسات لا تُحسب كصفر.")
        if(points.isEmpty()) {
            Hint("لسه مفيش قياس متاح. تسجيل الوزن أو المحيط في تاريخين مختلفين هيظهر التغير هنا.")
        } else {
            val first=points.first()
            val last=points.last()
            Text("آخر قراءة: "+number(last.value,1)+" "+metric.third+" — "+last.date,
                fontWeight=FontWeight.Bold)
            if(points.size>=2) {
                val difference=last.value-first.value
                Text("من "+first.date+" إلى "+last.date+": "+
                    (if(difference>0)"+" else "")+number(difference,1)+" "+metric.third,
                    style=MaterialTheme.typography.bodySmall)
                val tint=MaterialTheme.colorScheme.primary
                val startDay=LocalDate.parse(points.first().date)
                val totalDays=ChronoUnit.DAYS.between(
                    startDay,LocalDate.parse(points.last().date)).coerceAtLeast(1L)
                Canvas(Modifier.fillMaxWidth().height(160.dp)) {
                    val min=points.minOf{it.value}
                    val max=points.maxOf{it.value}
                    val padding=12.dp.toPx()
                    val span=(max-min).coerceAtLeast(.01)
                    fun pointOffset(p:ProgressPoint):Offset {
                        val offsetDays=ChronoUnit.DAYS.between(
                            startDay,LocalDate.parse(p.date))
                        val x=padding+(size.width-2*padding)*
                            (offsetDays.toFloat()/totalDays.toFloat())
                        val y=size.height-padding-
                            ((p.value-min)/span*(size.height-2*padding)).toFloat()
                        return Offset(x,y)
                    }
                    val path=Path()
                    points.forEachIndexed{i,p->
                        val point=pointOffset(p)
                        if(i==0)path.moveTo(point.x,point.y)
                        else path.lineTo(point.x,point.y)
                    }
                    drawPath(path,tint,style=Stroke(width=2.6.dp.toPx()))
                    points.forEach{p->
                        drawCircle(tint,radius=3.dp.toPx(),center=pointOffset(p))
                    }
                }
                Hint("عدد الأيام ذات القراءات: "+points.size+
                    ". أي قراءتين في نفس اليوم تُعرض منهما قراءة واحدة، وHealth Connect له الأولوية للوزن.")
            } else Hint("الفترة المختارة فيها قراءة واحدة فقط؛ وسّع المدة للمقارنة بين يومين مختلفين.")
        }
        Hint("المحور الأفقي يعرض المسافة الفعلية بين تواريخ القياسات، بدون اختراع قراءات للأيام الناقصة.")
        Hint("الرسم يعرض تغيّر الوزن أو المحيط أو نسبة الدهون الكلية. لا يحدد نوع التغير في منطقة بعينها، ولا يدّعي قياس دهون البطن أو عضلاتها.")
    }
}
