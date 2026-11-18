package com.example.mezany

import kotlin.math.abs

/**
 * Joint-center horizontal width ratio from a near-frontal photograph.
 * This is not the external silhouette, a waist measurement or a fat estimate.
 */
internal fun shoulderToHipJointRatio(
    leftShoulderX: Float, rightShoulderX: Float,
    leftHipX: Float, rightHipX: Float
): Float? {
    if(!listOf(leftShoulderX,rightShoulderX,leftHipX,rightHipX).all{it.isFinite()}) return null
    val shoulders=abs(leftShoulderX-rightShoulderX)
    val hips=abs(leftHipX-rightHipX)
    if(shoulders < .04f || hips < .04f) return null
    val ratio=shoulders/hips
    // Extreme apparent ratios often indicate sideways posture or bad detection.
    return ratio.takeIf{it in .7f..2.0f}
}

/** Small cosmetic adjustment to generic shoulder/chest mesh ONLY. */
internal fun shoulderMeshScale(jointRatio:Float):Float =
    (1f+(jointRatio-1.25f)*.20f).coerceIn(.90f,1.12f)
