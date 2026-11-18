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
    val metric=metrics.first{it.first==selection}
    val points=remember(selection,manual,snapshot){
        bodyProgressHistory(selection,manual,snapshot)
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
                Canvas(Modifier.fillMaxWidth().height(160.dp)) {
                    val min=points.minOf{it.value}
                    val max=points.maxOf{it.value}
                    val padding=12.dp.toPx()
                    val span=(max-min).coerceAtLeast(.01)
                    val path=Path()
                    points.forEachIndexed{i,p->
                        val x=padding+(size.width-2*padding)*i/(points.size-1)
                        val y=size.height-padding-
                            ((p.value-min)/span*(size.height-2*padding)).toFloat()
                        if(i==0)path.moveTo(x,y) else path.lineTo(x,y)
                    }
                    drawPath(path,tint,style=Stroke(width=2.6.dp.toPx()))
                    points.forEachIndexed{i,p->
                        val x=padding+(size.width-2*padding)*i/(points.size-1)
                        val y=size.height-padding-
                            ((p.value-min)/span*(size.height-2*padding)).toFloat()
                        drawCircle(tint,radius=3.dp.toPx(),center=Offset(x,y))
                    }
                }
                Hint("عدد الأيام ذات القراءات: "+points.size+
                    ". أي قراءتين في نفس اليوم تُعرض منهما قراءة واحدة، وHealth Connect له الأولوية للوزن.")
            } else Hint("تحتاج قراءة ثانية في تاريخ مختلف لإظهار اتجاه زمني.")
        }
        Hint("الرسم يعرض تغيّر الوزن أو المحيط أو نسبة الدهون الكلية. لا يحدد نوع التغير في منطقة بعينها، ولا يدّعي قياس دهون البطن أو عضلاتها.")
    }
}
