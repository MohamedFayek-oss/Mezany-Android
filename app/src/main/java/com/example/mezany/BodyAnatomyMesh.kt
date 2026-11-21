package com.example.mezany

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Neutral, generic anatomical mannequin mesh.
 *
 * Contiguous tapered surfaces are used instead of a pile of independent
 * ellipsoids. This is a *visual guide*, not an individual's 3D reconstruction,
 * body-fat map or medical inference.
 */
internal data class BodyPoint3D(val x:Float,val y:Float,val z:Float)
internal data class BodySurfaceQuad(
    val zone:String,
    val material:String,
    val a:BodyPoint3D,
    val b:BodyPoint3D,
    val c:BodyPoint3D,
    val d:BodyPoint3D
)

private data class ProfileRing(
    val x:Float,val y:Float,val z:Float,
    val width:Float,val depth:Float
)

private const val BODY_SEGMENTS=20

/** Order is top to bottom, with normals oriented outwards. */
private fun meshSwept(
    output:MutableList<BodySurfaceQuad>,
    rings:List<ProfileRing>,
    zone:(Float)->String,
    material:String="skin",
    segments:Int=BODY_SEGMENTS
) {
    require(rings.size>=2)
    for (row in 0 until rings.lastIndex) {
        val upper=rings[row]
        val lower=rings[row+1]
        val label=zone((upper.y+lower.y)/2f)
        fun point(r:ProfileRing,j:Int):BodyPoint3D {
            val angle=2.0*PI*j/segments
            return BodyPoint3D(
                r.x+r.width*cos(angle).toFloat(),
                r.y,
                r.z+r.depth*sin(angle).toFloat()
            )
        }
        for (j in 0 until segments) {
            output.add(BodySurfaceQuad(
                label,material,
                point(upper,j),point(upper,j+1),
                point(lower,j+1),point(lower,j)
            ))
        }
    }
}

private fun ellipsoid(
    output:MutableList<BodySurfaceQuad>,
    zone:String,cx:Float,cy:Float,cz:Float,
    rx:Float,ry:Float,rz:Float,
    material:String="skin",
    latitudes:Int=10,
    segments:Int=16
) {
    val rings=(0..latitudes).map { i ->
        val latitude=PI/2-PI*i/latitudes
        ProfileRing(
            cx,
            cy+ry*sin(latitude).toFloat(),
            cz,
            max(.0005f,rx*cos(latitude).toFloat()),
            max(.0005f,rz*cos(latitude).toFloat())
        )
    }
    meshSwept(output,rings,{zone},material,segments)
}

private fun limb(
    output:MutableList<BodySurfaceQuad>,
    zone:String,
    side:Float,
    specifications:List<ProfileRing>
) {
    meshSwept(output,specifications.map { it.copy(x=it.x*side) },{zone})
}

/**
 * Build ~1500 low-polygon *surface* quads. The mesh and scale are stable across
 * rotation frames; no bitmap, sensor information, camera or network is needed.
 */
internal fun buildAnatomicalBodyMesh(
    mode:String,
    shoulderScale:Float?
):List<BodySurfaceQuad> {
    val ratio=shoulderScale?.takeIf { it.isFinite() }?.coerceIn(.90f,1.12f) ?: 1f
    val parts=ArrayList<BodySurfaceQuad>(1700)

    val torso=listOf(
        ProfileRing(0f,.66f,0f,.115f,.10f),
        ProfileRing(0f,.53f,0f,.255f*ratio,.16f),
        ProfileRing(0f,.43f,0f,.374f*ratio,.206f),
        ProfileRing(0f,.29f,0f,.350f*ratio,.220f),
        ProfileRing(0f,.05f,0f,.297f,.200f),
        ProfileRing(0f,-.17f,.012f,.251f,.200f),
        ProfileRing(0f,-.33f,.023f,.265f,.228f),
        ProfileRing(0f,-.51f,0f,.316f,.234f),
        ProfileRing(0f,-.67f,0f,.295f,.222f),
        ProfileRing(0f,-.76f,0f,.220f,.17f)
    )
    meshSwept(parts,torso,{ height->
        when {
            height >= .04f -> "chest"
            height >= -.26f -> "abdomen"
            height >= -.49f -> "waist"
            else -> "hips"
        }
    })

    // The head, neck and face are deliberately neutral and non-identifying.
    ellipsoid(parts,"neck",0f,.67f,0f,.111f,.155f,.106f)
    ellipsoid(parts,"head",0f,.955f,0f,.173f,.224f,.167f,latitudes=12,segments=20)
    ellipsoid(parts,"nose",0f,.917f,.167f,.038f,.075f,.075f,latitudes=8,segments=12)
    for (side in listOf(-1f,1f)) {
        ellipsoid(parts,"ear",side*.17f,.950f,0f,.034f,.064f,.038f,latitudes=8,segments=12)

        // Tapered arms join the shoulders and articulate through the elbow.
        val arm=listOf(
            ProfileRing(.395f*ratio,.44f,0f,.122f,.144f),
            ProfileRing(.465f*ratio,.31f,0f,.125f,.126f),
            ProfileRing(.505f*ratio,.07f,0f,.109f,.107f),
            ProfileRing(.532f*ratio,-.10f,.008f,.092f,.100f),
            ProfileRing(.552f*ratio,-.28f,.016f,.101f,.094f),
            ProfileRing(.576f*ratio,-.51f,.018f,.071f,.070f),
            ProfileRing(.581f*ratio,-.60f,.022f,.067f,.064f)
        )
        limb(parts,"arm",side,arm)
        ellipsoid(parts,"hand",side*.582f*ratio,-.700f,.026f,
            .075f,.146f,.063f,latitudes=10,segments=14)

        val thigh=listOf(
            ProfileRing(.164f,-.676f,0f,.153f,.171f),
            ProfileRing(.172f,-.82f,0f,.164f,.176f),
            ProfileRing(.184f,-1.03f,0f,.137f,.147f),
            ProfileRing(.19f,-1.205f,0f,.117f,.122f)
        )
        limb(parts,"thigh",side,thigh)
        val calf=listOf(
            ProfileRing(.19f,-1.20f,0f,.116f,.124f),
            ProfileRing(.198f,-1.35f,-.013f,.117f,.128f),
            ProfileRing(.198f,-1.51f,-.02f,.100f,.104f),
            ProfileRing(.20f,-1.715f,-.02f,.070f,.079f),
            ProfileRing(.20f,-1.755f,-.01f,.070f,.076f)
        )
        limb(parts,"calf",side,calf)
        ellipsoid(parts,"foot",side*.20f,-1.81f,.116f,
            .105f,.078f,.217f,latitudes=8,segments=16)
    }
    if(mode=="muscle") {
        // Conceptual muscle groups only. No muscle mass or strength estimated.
        for(side in listOf(-1f,1f)) {
            ellipsoid(parts,"chest",side*.175f,.33f,.18f,
                .144f,.126f,.067f,"muscle",latitudes=8,segments=12)
            ellipsoid(parts,"arm",side*.48f,.215f,.105f,
                .075f,.175f,.046f,"muscle",latitudes=8,segments=12)
            ellipsoid(parts,"thigh",side*.185f,-.96f,.13f,
                .100f,.237f,.048f,"muscle",latitudes=8,segments=12)
            ellipsoid(parts,"calf",side*.195f,-1.43f,.105f,
                .079f,.155f,.04f,"muscle",latitudes=8,segments=12)
            for(y in listOf(-.012f,-.15f,-.28f)) {
                ellipsoid(parts,"abdomen",side*.101f,y,.209f,
                    .080f,.057f,.030f,"muscle",latitudes=6,segments=10)
            }
            ellipsoid(parts,"chest",side*.18f,.29f,-.17f,
                .13f,.21f,.046f,"muscle",latitudes=8,segments=12)
        }
    }
    return parts
}

/** Shared renderer coordinates used for both drawing and tap regions. */
internal fun bodyProjectionScale(width:Float,height:Float):Float =
    min(width/1.75f,height/3.50f).coerceAtLeast(1f)

internal fun bodyProject(
    p:BodyPoint3D,yawDegrees:Float,width:Float,height:Float
):Pair<Float,Float> {
    val angle=yawDegrees*PI/180.0
    val cosYaw=cos(angle).toFloat()
    val sinYaw=sin(angle).toFloat()
    val x=p.x*cosYaw+p.z*sinYaw
    val z=p.z*cosYaw-p.x*sinYaw
    val factor=3.7f/(3.7f-z)
    val scale=bodyProjectionScale(width,height)
    return Pair(width*.5f+x*scale*factor,height*.415f-p.y*scale*factor)
}

private data class RegionAnchor(val name:String,val position:BodyPoint3D)
private val selectableAnchors=listOf(
    RegionAnchor("الصدر",BodyPoint3D(0f,.31f,.22f)),
    RegionAnchor("البطن",BodyPoint3D(0f,-.12f,.23f)),
    RegionAnchor("الوسط",BodyPoint3D(0f,-.36f,.23f)),
    RegionAnchor("الأرداف",BodyPoint3D(0f,-.59f,.23f)),
    RegionAnchor("الذراع",BodyPoint3D(-.53f,-.15f,0f)),
    RegionAnchor("الذراع",BodyPoint3D(.53f,-.15f,0f)),
    RegionAnchor("الفخذ",BodyPoint3D(-.18f,-1.02f,.13f)),
    RegionAnchor("الفخذ",BodyPoint3D(.18f,-1.02f,.13f)),
    RegionAnchor("الساق",BodyPoint3D(-.20f,-1.48f,.10f)),
    RegionAnchor("الساق",BodyPoint3D(.20f,-1.48f,.10f))
)

/**
 * Tap nearest rotated anatomical anchor; reject empty background taps.
 * Does not infer fat distribution from where a user touches.
 */
internal fun bodyRegionAtTap(
    tapX:Float,tapY:Float,
    width:Float,height:Float,yawDegrees:Float
):String? {
    if(width<=0f || height<=0f || !tapX.isFinite() || !tapY.isFinite())return null
    val threshold=bodyProjectionScale(width,height)*.31f
    val nearest=selectableAnchors.map{ anchor ->
        val xy=bodyProject(anchor.position,yawDegrees,width,height)
        val dx=tapX-xy.first
        val dy=tapY-xy.second
        anchor.name to dx*dx+dy*dy
    }.minByOrNull { it.second } ?: return null
    return nearest.first.takeIf { nearest.second <= threshold*threshold }
}
