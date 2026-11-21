package com.example.mezany

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.PI
import kotlin.math.sqrt
import kotlin.math.cos
import kotlin.math.sin

private data class VisibleBodyFace(
    val depth:Float,
    val corners:List<Offset>,
    val color:Color
)

private fun bodyZoneColor(material:String,zone:String,mode:String,selected:String):Color {
    val name=when(zone) {
        "chest"->"الصدر"
        "abdomen"->"البطن"
        "waist"->"الوسط"
        "hips"->"الأرداف"
        "arm"->"الذراع"
        "thigh"->"الفخذ"
        "calf"->"الساق"
        else->""
    }
    if(material=="muscle") {
        return if(selected==name) Color(0xFF12775D) else Color(0xFF58A78D)
    }
    // "Fat" merely colors sample body areas; it is NOT a mapped fat measurement.
    if(mode=="fat" && zone in setOf("abdomen","waist","hips","thigh"))
        return if(selected==name) Color(0xFFC79243) else Color(0xFFDCB878)
    if(name.isNotEmpty() && selected==name)return Color(0xFF72B29A)
    return when(zone) {
        "head","ear","nose","hand","foot" -> Color(0xFFC5D5CB)
        "neck" -> Color(0xFFB7C9BF)
        else -> Color(0xFFAFC7BB)
    }
}

/**
 * Painter's algorithm over lighted, outward-facing surfaces. Sorting each
 * frame preserves correct occlusion on rotation, with no network/3D engine.
 */
internal fun DrawScope.drawAnatomicalBody(
    mesh:List<BodySurfaceQuad>,yawDegrees:Float,
    mode:String,selected:String
) {
    drawRect(brush=Brush.verticalGradient(listOf(
        Color(0xFFF7FAF7),Color(0xFFEBF3EE),Color(0xFFE4EDE7)
    )))
    val shadowWidth=size.width*.48f
    drawOval(
        color=Color(0xFF314F41).copy(alpha=.09f),
        topLeft=Offset((size.width-shadowWidth)/2f,size.height*.924f),
        size=Size(shadowWidth,size.height*.036f)
    )

    val angle=yawDegrees*PI/180.0
    val c=cos(angle).toFloat()
    val s=sin(angle).toFloat()
    val unit=bodyProjectionScale(size.width,size.height)
    val centerX=size.width*.5f
    val centerY=size.height*.415f
    fun rotate(p:BodyPoint3D)=BodyPoint3D(p.x*c+p.z*s,p.y,p.z*c-p.x*s)
    fun project(p:BodyPoint3D):Offset {
        val perspective=3.7f/(3.7f-p.z)
        return Offset(centerX+p.x*unit*perspective,centerY-p.y*unit*perspective)
    }

    val visible=ArrayList<VisibleBodyFace>(mesh.size)
    for (quad in mesh) {
        val p0=rotate(quad.a)
        val p1=rotate(quad.b)
        val p2=rotate(quad.c)
        val p3=rotate(quad.d)
        // Face normal from first horizontal and vertical sides.
        val ax=p1.x-p0.x;val ay=p1.y-p0.y;val az=p1.z-p0.z
        val bx=p3.x-p0.x;val by=p3.y-p0.y;val bz=p3.z-p0.z
        var nx=ay*bz-az*by
        var ny=az*bx-ax*bz
        var nz=ax*by-ay*bx
        val length=sqrt(nx*nx+ny*ny+nz*nz)
        if(length<1e-7f)continue
        nx/=length;ny/=length;nz/=length
        // Back-facing faces are hidden, preventing a harsh wireframe appearance.
        if(nz<=.005f)continue
        val illumination=(nx*-.20f+ny*.40f+nz*.87f).coerceIn(0f,1f)
        val light=.69f+.31f*illumination
        val base=bodyZoneColor(quad.material,quad.zone,mode,selected)
        val shaded=Color(
            red=(base.red*light).coerceIn(0f,1f),
            green=(base.green*light).coerceIn(0f,1f),
            blue=(base.blue*light).coerceIn(0f,1f),
            alpha=1f
        )
        visible.add(VisibleBodyFace(
            depth=(p0.z+p1.z+p2.z+p3.z)/4f,
            corners=listOf(project(p0),project(p1),project(p2),project(p3)),
            color=shaded
        ))
    }
    visible.sortBy { it.depth }
    for (face in visible) {
        val polygon=Path().apply {
            moveTo(face.corners[0].x,face.corners[0].y)
            lineTo(face.corners[1].x,face.corners[1].y)
            lineTo(face.corners[2].x,face.corners[2].y)
            lineTo(face.corners[3].x,face.corners[3].y)
            close()
        }
        drawPath(polygon,face.color)
    }
}
