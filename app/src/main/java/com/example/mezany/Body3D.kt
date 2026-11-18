package com.example.mezany

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
 * A real 3D ellipsoid mesh projected to Compose Canvas. Rotation changes
 * visible surfaces and perspective; this is not a static 2D silhouette.
 * Generic anatomy only: regional fat and muscle amounts CANNOT be inferred
 * from one scale's weight / overall impedance body-fat percentage.
 */
private data class V3(val x:Float,val y:Float,val z:Float)
private data class Part(
    val region:String,val x:Float,val y:Float,val z:Float,
    val rx:Float,val ry:Float,val rz:Float
)
private data class Face(val z:Float,val points:List<Offset>,val color:Color)

private val baseParts=listOf(
    Part("head",0f,.87f,0f,.19f,.25f,.18f),
    Part("neck",0f,.59f,0f,.105f,.17f,.105f),
    Part("chest",0f,.27f,0f,.33f,.40f,.19f),
    Part("abdomen",0f,-.20f,0f,.285f,.37f,.21f),
    Part("hips",0f,-.53f,0f,.325f,.25f,.205f),
    Part("shoulder",-0.40f,.37f,0f,.17f,.19f,.15f),
    Part("shoulder",.40f,.37f,0f,.17f,.19f,.15f),
    Part("arm",-0.52f,.04f,0f,.12f,.32f,.12f),
    Part("arm",.52f,.04f,0f,.12f,.32f,.12f),
    Part("arm",-0.57f,-.37f,.01f,.105f,.27f,.105f),
    Part("arm",.57f,-.37f,.01f,.105f,.27f,.105f),
    Part("hand",-0.58f,-.67f,.01f,.085f,.15f,.075f),
    Part("hand",.58f,-.67f,.01f,.085f,.15f,.075f),
    Part("thigh",-0.18f,-.92f,0f,.155f,.42f,.17f),
    Part("thigh",.18f,-.92f,0f,.155f,.42f,.17f),
    Part("calf",-0.19f,-1.47f,.015f,.105f,.33f,.117f),
    Part("calf",.19f,-1.47f,.015f,.105f,.33f,.117f),
    Part("foot",-0.19f,-1.8f,.085f,.12f,.09f,.22f),
    Part("foot",.19f,-1.8f,.085f,.12f,.09f,.22f)
)
private val muscleParts=listOf(
    Part("muscle",-0.17f,.38f,.15f,.13f,.15f,.07f),
    Part("muscle",.17f,.38f,.15f,.13f,.15f,.07f),
    Part("muscle",-0.12f,.03f,.19f,.085f,.11f,.05f),
    Part("muscle",.12f,.03f,.19f,.085f,.11f,.05f),
    Part("muscle",-0.12f,-.18f,.2f,.085f,.10f,.05f),
    Part("muscle",.12f,-.18f,.2f,.085f,.10f,.05f),
    Part("muscle",-0.52f,.02f,.104f,.08f,.23f,.045f),
    Part("muscle",.52f,.02f,.104f,.08f,.23f,.045f),
    Part("muscle",-0.19f,-1.0f,.14f,.10f,.27f,.05f),
    Part("muscle",.19f,-1.0f,.14f,.10f,.27f,.05f),
    Part("muscle",-0.18f,.24f,-.16f,.14f,.27f,.06f),
    Part("muscle",.18f,.24f,-.16f,.14f,.27f,.06f)
)
private fun turn(p:V3,c:Float,s:Float) =
    V3(p.x*c+p.z*s,p.y,p.z*c-p.x*s)
private fun partColor(part:Part,mode:String,chosen:String):Color {
    if(part.region=="muscle")return Color(0xFF1A806A)
    if(mode=="fat" && part.region in setOf("chest","abdomen","hips","thigh"))
        return Color(0xFFD6B276) // Location illustration, NOT detected regional fat.
    val selected=when(chosen) {
        "الصدر"->part.region=="chest"
        "البطن","الوسط"->part.region=="abdomen"
        "الأرداف"->part.region=="hips"
        "الذراع"->part.region=="arm"
        "الفخذ"->part.region=="thigh"
        "الساق"->part.region=="calf"
        else->false
    }
    return if(selected)Color(0xFFB79A5D)
        else if(part.region in setOf("head","neck","hand","foot"))Color(0xFFA9D0BE)
        else Color(0xFF8EBFA9)
}
private fun DrawScope.drawBody3D(degrees:Float,mode:String,chosen:String,shoulderScale:Float?) {
    val yaw=(degrees*PI/180.0).toFloat()
    val c=cos(yaw);val s=sin(yaw)
    val unit=min(size.width/1.8f,size.height/3.35f)
    val centerX=size.width/2f
    val centerY=size.height*.405f
    fun project(p:V3):Offset {
        val r=turn(p,c,s)
        val perspective=3.7f/(3.7f-r.z)
        return Offset(centerX+r.x*unit*perspective,centerY-r.y*unit*perspective)
    }
    val patches=ArrayList<Face>(3000)
    for(original in (if(mode=="muscle")baseParts+muscleParts else baseParts)) {
        // Adjust only shoulder-region geometry, never hips/abdomen/fat layers.
        val ratio=shoulderScale?.coerceIn(.90f,1.12f) ?: 1f
        val p=if(original.region in setOf("chest","shoulder","arm","hand"))
            original.copy(
                x=original.x*ratio,
                rx=if(original.region=="chest")original.rx*ratio else original.rx
            )
            else original
        val color=partColor(p,mode,chosen)
        for(i in 0 until 9) {
            val latitude0=(-PI/2+PI*i/9).toFloat()
            val latitude1=(-PI/2+PI*(i+1)/9).toFloat()
            for(j in 0 until 18) {
                val longitude0=(2*PI*j/18).toFloat()
                val longitude1=(2*PI*(j+1)/18).toFloat()
                fun point(v:Float,u:Float):V3 {
                    val x=cos(v)
                    return V3(p.x+p.rx*x*cos(u),p.y+p.ry*sin(v),
                        p.z+p.rz*x*sin(u))
                }
                val vertices=listOf(point(latitude0,longitude0),
                    point(latitude0,longitude1),point(latitude1,longitude1),
                    point(latitude1,longitude0))
                val average=V3(
                    vertices.map {it.x}.average().toFloat(),
                    vertices.map {it.y}.average().toFloat(),
                    vertices.map {it.z}.average().toFloat()
                )
                val normal=turn(V3((average.x-p.x)/p.rx,
                    (average.y-p.y)/p.ry,(average.z-p.z)/p.rz),c,s)
                val light=max(0f,normal.z*.72f-normal.x*.2f+normal.y*.24f)
                val intensity=.60f+.40f*light
                val shaded=Color(
                    red=(color.red*intensity).coerceIn(0f,1f),
                    green=(color.green*intensity).coerceIn(0f,1f),
                    blue=(color.blue*intensity).coerceIn(0f,1f)
                )
                patches.add(Face(turn(average,c,s).z,vertices.map(::project),shaded))
            }
        }
    }
    patches.sortBy {it.z}
    for(patch in patches) {
        val path=Path().apply {
            moveTo(patch.points[0].x,patch.points[0].y)
            for(i in 1 until 4)lineTo(patch.points[i].x,patch.points[i].y)
            close()
        }
        drawPath(path,patch.color)
    }
}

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
            Text("دوّره بإصبعك أو شريط الدوران",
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
            Canvas(Modifier.fillMaxWidth().height(380.dp)
                .background(Color(0xFFF2F8F3),RoundedCornerShape(22.dp))
                .pointerInput(Unit) {
                    detectDragGestures { change,delta ->
                        yaw=(yaw+delta.x*.85f+360f)%360f
                        change.consume()
                    }
                }.pointerInput(Unit) {
                    detectTapGestures { tap ->
                        val y=tap.y/size.height
                        val x=tap.x/size.width
                        selected=when {
                            y<.35f ->"الصدر"
                            y<.56f -> if(x>.31f && x<.69f)"البطن" else "الذراع"
                            y<.67f ->"الأرداف"
                            y<.84f ->"الفخذ"
                            else ->"الساق"
                        }
                    }
                }) {
                drawBody3D(yaw,mode,selected,shoulderScale)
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
            Text("المس على منطقة أو اختر من القائمة:",
                style=MaterialTheme.typography.labelSmall)
            listOf("الصدر","البطن","الوسط","الأرداف","الذراع","الفخذ")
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
                else -> "المجسم نموذج عام؛ تعديل عرض الكتفين من الصورة لا يعيد بناء جسمك الحقيقي."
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
