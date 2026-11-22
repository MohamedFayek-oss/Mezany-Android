package com.example.mezany

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.max

/**
 * Visual differences from comparable, dated readings, NOT reconstructed body
 * shape, fat location or measured circumferences of a reference photograph.
 *
 * A single weight or body-fat percentage never changes any body region.
 * Only paired weights change overall reference width; paired manual
 * circumferences permit limited, local silhouette-width changes.
 */
internal data class BodyVisualChange(
    val overall:Float=0f,
    val chest:Float=0f,
    val waist:Float=0f,
    val hips:Float=0f,
    val arm:Float=0f,
    val thigh:Float=0f,
    val weightDeltaKg:Double?=null,
    val weightDates:String?=null,
    val perimeterDates:String?=null
) {
    val hasComparableMeasurements:Boolean
        get()=weightDates!=null || perimeterDates!=null

    val hasVisibleDifference:Boolean
        get()=listOf(overall,chest,waist,hips,arm,thigh).any { abs(it)>=.0005f }
}

internal object BodyVisualMath {
    const val MAX_GLOBAL=0.045f
    const val MAX_REGIONAL=0.075f

    /** Physical changes are not linearly related to the picture's width. */
    private fun boundedDelta(
        old:Double?,
        latest:Double?,
        minReading:Double,
        maxReading:Double,
        sensitivity:Double,
        cap:Float
    ):Float {
        if(old==null || latest==null ||
            !old.isFinite() || !latest.isFinite() ||
            old !in minReading..maxReading || latest !in minReading..maxReading) return 0f
        return (((latest / old)-1.0)*sensitivity)
            .coerceIn(-cap.toDouble(),cap.toDouble()).toFloat()
    }

    private fun pairedManual(values:List<Measurement>):Pair<Measurement,Measurement>? {
        if(values.size<2)return null
        val sorted=values.sortedWith(compareBy<Measurement>{it.date}.thenBy{it.id})
        val oldest=sorted.first()
        val latest=sorted.last()
        return if(oldest.date!=latest.date) oldest to latest else null
    }

    private fun pairedHealthWeights(points:List<ScalePoint>):Pair<ScalePoint,ScalePoint>? {
        if(points.size<2)return null
        val sorted=points.sortedWith(compareBy<ScalePoint>{it.day}.thenBy{it.at})
        val old=sorted.first()
        val latest=sorted.last()
        return if(old.day!=latest.day) old to latest else null
    }

    fun fromMeasurements(
        manual:List<Measurement>,
        healthWeightHistory:List<ScalePoint>
    ):BodyVisualChange? {
        val manualPair=pairedManual(manual)
        val scalePair=pairedHealthWeights(healthWeightHistory)

        // Prefer the pair with the more recent endpoint. If tied, Health
        // Connect is the source of truth already used by the weight charts.
        val manualWeight=manualPair?.takeIf {
            it.first.weight.isFinite() && it.second.weight.isFinite() &&
                it.first.weight in 20.0..450.0 && it.second.weight in 20.0..450.0
        }
        val scaleWeight=scalePair?.takeIf {
            it.first.value in 20.0..450.0 && it.second.value in 20.0..450.0
        }
        val chooseScale=scaleWeight!=null &&
            (manualWeight==null || scaleWeight.second.day>=manualWeight.second.date)
        val oldKg=if(chooseScale)scaleWeight?.first?.value else manualWeight?.first?.weight
        val newKg=if(chooseScale)scaleWeight?.second?.value else manualWeight?.second?.weight
        val weightDates=when {
            chooseScale && scaleWeight!=null ->
                "${scaleWeight.first.day} — ${scaleWeight.second.day} (Health Connect)"
            manualWeight!=null ->
                "${manualWeight.first.date} — ${manualWeight.second.date} (يدوي)"
            else ->null
        }
        // A single BIA body fat percentage supplies no spatial information.
        val global=boundedDelta(oldKg,newKg,20.0,450.0,.35,MAX_GLOBAL)

        val old=manualPair?.first
        val latest=manualPair?.second
        val chest=boundedDelta(old?.chest,latest?.chest,30.0,220.0,.70,MAX_REGIONAL)
        // Do not silently compare waist in one record with navel in another.
        val waistPair=when {
            old?.waist!=null && latest?.waist!=null -> old.waist to latest.waist
            old?.navel!=null && latest?.navel!=null -> old.navel to latest.navel
            else -> null
        }
        val waist=boundedDelta(
            waistPair?.first,waistPair?.second,30.0,250.0,.70,MAX_REGIONAL
        )
        val hips=boundedDelta(old?.hips,latest?.hips,30.0,250.0,.70,MAX_REGIONAL)
        val arm=boundedDelta(old?.arm,latest?.arm,15.0,100.0,.70,MAX_REGIONAL)
        val thigh=boundedDelta(old?.thigh,latest?.thigh,20.0,160.0,.70,MAX_REGIONAL)
        val regionDates=if(listOf(chest,waist,hips,arm,thigh).any{abs(it)>.00001f})
            "${old!!.date} — ${latest!!.date}" else null

        if(weightDates==null && regionDates==null)return null
        return BodyVisualChange(
            overall=global,chest=chest,waist=waist,hips=hips,arm=arm,thigh=thigh,
            weightDeltaKg=if(weightDates!=null) newKg!!-oldKg!! else null,
            weightDates=weightDates,perimeterDates=regionDates
        )
    }

    private fun gaussian(y:Float,center:Double,spread:Double):Float {
        val x=((y-center)/spread).toDouble()
        return exp(-x*x).toFloat()
    }

    private fun fadeOutsideBody(x:Float):Float {
        val distance=abs(x-.5f)
        return when {
            distance<=.25f -> 1f
            distance>=.44f -> 0f
            else -> {
                val t=((distance-.25f)/.19f).coerceIn(0f,1f)
                val smooth=t*t*(3f-2f*t)
                1f-smooth
            }
        }
    }

    /**
     * Warp reference photo pixels in place. No inferred anatomy: local
     * deformation is tightly capped and smooth, avoiding mesh foldovers.
     * Mesh vertices are normalized in [0,1]. No IO or camera is required.
     */
    fun shiftedX(x:Float,y:Float,diff:BodyVisualChange):Float {
        val global=diff.overall * gaussian(y,.49,.33)
        val chest=diff.chest * gaussian(y,.31,.11)
        val waist=diff.waist * gaussian(y,.48,.105)
        val hips=diff.hips * gaussian(y,.585,.095)
        val thigh=diff.thigh * gaussian(y,.735,.12)
        val bodyEffect=(global+chest+waist+hips+thigh)
            .coerceIn(-.09f,.09f)
        val bodyOffset=(x-.5f)*bodyEffect*fadeOutsideBody(x)

        // The arm is warped about its OWN axis, not pushed outward as part
        // of the torso. Smoothly fall off before the torso starts.
        val leftArm=x in 0.14f..0.36f
        val rightArm=x in 0.64f..0.86f
        val armCenter=if(leftArm)0.257f else 0.743f
        val armInfluence=if(leftArm||rightArm)
            diff.arm*gaussian(y,.42,.22) else 0f
        val armOffset=(x-armCenter)*armInfluence

        return (x+bodyOffset+armOffset).coerceIn(0f,1f)
    }

    fun meshPoints(
        width:Int,height:Int,
        diff:BodyVisualChange,
        meshWidth:Int=20,meshHeight:Int=30
    ):FloatArray {
        require(width>0 && height>0 && meshWidth>0 && meshHeight>0)
        val output=FloatArray((meshWidth+1)*(meshHeight+1)*2)
        var p=0
        for(row in 0..meshHeight) {
            val y=row.toFloat()/meshHeight
            for(col in 0..meshWidth) {
                val x=col.toFloat()/meshWidth
                output[p++]=shiftedX(x,y,diff)*width
                output[p++]=y*height
            }
        }
        return output
    }
}
