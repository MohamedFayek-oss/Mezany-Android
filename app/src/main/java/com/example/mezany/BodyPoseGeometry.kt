package com.example.mezany

import kotlin.math.abs

/** Joint-center ratios, NOT external silhouette, localized fat or body composition. */
internal fun shoulderToHipJointRatio(
    leftShoulderX:Float, rightShoulderX:Float,
    leftHipX:Float, rightHipX:Float
):Float? {
    if(!listOf(leftShoulderX,rightShoulderX,leftHipX,rightHipX).all{it.isFinite()})return null
    val shoulders=abs(leftShoulderX-rightShoulderX)
    val hips=abs(leftHipX-rightHipX)
    if(shoulders<.04f || hips<.04f)return null
    return (shoulders/hips).takeIf{it in .7f..2.0f}
}

internal data class JointRatioBlend(
    val ratio:Float?,val usedViews:Int,val conflictingViews:Boolean
)

/** Two views combine only when apparent joint ratios are within 15%. */
internal fun combineJointRatios(front:Float?,back:Float?):JointRatioBlend {
    val a=front?.takeIf{it.isFinite() && it in .7f..2f}
    val b=back?.takeIf{it.isFinite() && it in .7f..2f}
    if(a==null && b==null)return JointRatioBlend(null,0,false)
    if(a==null)return JointRatioBlend(b,1,false)
    if(b==null)return JointRatioBlend(a,1,false)
    val mean=(a+b)/2f
    if(abs(a-b)/mean>.15f)return JointRatioBlend(null,2,true)
    return JointRatioBlend(mean,2,false)
}

/** Small cosmetic adjustment to generic shoulders only. */
internal fun shoulderMeshScale(jointRatio:Float):Float =
    (1f+(jointRatio-1.25f)*.20f).coerceIn(.90f,1.12f)
