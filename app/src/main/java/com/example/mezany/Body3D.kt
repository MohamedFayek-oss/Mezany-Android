package com.example.mezany

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * The model and all selected regions are conceptual educational illustrations.
 * Geometry and colors are not reconstructed from health readings or photos.
 */
private fun regionMeasurement(region:String,manual:Measurement?):String {
    val v=when(region) {
        "الصدر"->manual?.chest
        "البطن"->manual?.navel
        "الوسط"->manual?.waist
        "الأرداف"->manual?.hips
        "الذراع"->manual?.arm
        "الفخذ"->manual?.thigh
        else->null
    }
    return if(v==null)"لا يوجد قياس محيط لهذه المنطقة"
        else number(v,1)+" سم — "+manual?.date
}

@Composable
internal fun BodyModel3D(scaleState:ScaleState, manual:Measurement?, shoulderScale:Float?) {
    var yaw by rememberSaveable {mutableFloatStateOf(0f)}
    var mode by rememberSaveable {mutableStateOf("body")}
    var selected by rememberSaveable {mutableStateOf("البطن")}
    val mesh=remember(mode,shoulderScale){buildAnatomicalBodyMesh(mode,shoulderScale)}
    val data=(scaleState as? ScaleState.Ready)?.data
    val weight=data?.lastWeight?.let {number(it.value,1)+" كجم — "+it.day}
        ?:manual?.let {number(it.weight,1)+" كجم — "+it.date}?:"لم يصل"
    val totalFat=data?.bodyFat?.let {number(it.value,1)+"% — "+it.day}
        ?:manual?.bodyFat?.let {number(it,1)+"% — "+manual.date}?:"لم تصل"
    Card(shape=RoundedCornerShape(26.dp),
        colors=CardDefaults.cardColors(containerColor=Color.White),
        elevation=CardDefaults.cardElevation(defaultElevation=3.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement=Arrangement.spacedBy(10.dp),
            horizontalAlignment=androidx.compose.ui.Alignment.CenterHorizontally) {
            Text("مجسم الجسم التفاعلي 3D",
                color=Color(0xFF0E5A44),fontWeight=FontWeight.Bold,
                style=MaterialTheme.typography.titleLarge)
            Text("مجسم تشريحي توضيحي محسّن — دوّره بإصبعك أو شريط الدوران",
                style=MaterialTheme.typography.bodySmall)
            if(shoulderScale!=null) {
                Text("تم تطبيق تناسب مفاصل الكتف من الصورة على الرسم (تقريب بصري فقط)",
                    style=MaterialTheme.typography.bodySmall,
                    color=Color(0xFF0E5A44),textAlign=TextAlign.Center)
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                listOf("body" to "الجسم","fat" to "الدهون","muscle" to "العضلات").forEach{(id,label)->
                    FilterChip(selected=mode==id,onClick={mode=id},
                        label={Text(label,style=MaterialTheme.typography.labelSmall)},
                        modifier=Modifier.weight(1f))
                }
            }
            Canvas(Modifier.fillMaxWidth().height(400.dp)
                .clip(RoundedCornerShape(22.dp))
                .testTag("body_anatomical_viewer")
                .pointerInput(Unit) {
                    detectDragGestures { change,delta ->
                        yaw=(yaw+delta.x*.85f+360f)%360f
                        change.consume()
                    }
                }.pointerInput(Unit) {
                    detectTapGestures { tap ->
                        bodyRegionAtTap(
                            tap.x,tap.y,size.width.toFloat(),size.height.toFloat(),yaw
                        )?.let { selected=it }
                    }
                }) {
                drawAnatomicalBody(mesh,yaw,mode,selected)
            }
            Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
                Text("0°",style=MaterialTheme.typography.labelSmall)
                Slider(value=yaw,onValueChange={yaw=it},valueRange=0f..360f,
                    modifier=Modifier.weight(1f))
                Text(number(yaw.toDouble(),0)+"°",style=MaterialTheme.typography.labelSmall)
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                listOf(0f to "أمامي",90f to "جانبي",180f to "خلفي").forEach{(degrees,label)->
                    OutlinedButton(onClick={yaw=degrees},modifier=Modifier.weight(1f),
                        contentPadding=PaddingValues(horizontal=5.dp,vertical=3.dp)){
                        Text(label,style=MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Text("المس على المنطقة في المجسم أو اخترها من القائمة:",
                style=MaterialTheme.typography.labelSmall)
            listOf("الصدر","البطن","الوسط","الأرداف","الذراع","الفخذ","الساق")
                .chunked(3).forEach{ group ->
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                        group.forEach{zone->
                            FilterChip(selected=selected==zone,onClick={selected=zone},
                                label={Text(zone,style=MaterialTheme.typography.labelSmall)},
                                modifier=Modifier.weight(1f))
                        }
                    }
                }
            Surface(color=Color(0xFFEAF5EE),shape=RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement=Arrangement.spacedBy(5.dp)) {
                    Text("المنطقة: "+selected,fontWeight=FontWeight.Bold,
                        color=Color(0xFF0E5A44))
                    Text(regionMeasurement(selected,manual))
                    Text("آخر وزن: "+weight,style=MaterialTheme.typography.bodySmall)
                    Text("دهون الجسم الكلية: "+totalFat,
                        style=MaterialTheme.typography.bodySmall)
                }
            }
            val disclaimer=when(mode) {
                "fat" -> "اللون الذهبي يوضح المناطق فقط، ولا يعني وجود دهون زائدة فيها."
                "muscle" -> "العضلات مرسومة للتوضيح، وليست قياسًا لحجمها أو قوتها."
                else -> "المجسم تشريحي عام، ليس صورة دقيقة لجسمك؛ تناسب الكتفين تقريبي فقط."
            }
            Text(disclaimer,textAlign=TextAlign.Center,
                style=MaterialTheme.typography.bodySmall,
                color=Color(0xFF52645A))
            HorizontalDivider()
            Text("الوزن ونسبة الدهون الكلية لا يحددان توزيع الدهون والعضلات على مناطق الجسم. " +
                "الذكاء الاصطناعي وتحليل الصور مرحلة لاحقة اختيارية.",
                style=MaterialTheme.typography.labelSmall,textAlign=TextAlign.Center,
                color=Color(0xFF756B59))
        }
    }
}
