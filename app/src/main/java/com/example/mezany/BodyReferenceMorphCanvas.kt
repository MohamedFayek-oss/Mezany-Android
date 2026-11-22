package com.example.mezany

import android.graphics.BitmapFactory
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.min

/**
 * Small, offline mesh warp of the TWO original user-provided static portraits.
 * This isn't a scanned body or a 3D reconstruction. Every source pixel stays
 * local, the transformation is reversible, and no new image is saved.
 */
@Composable
internal fun BodyWarpedReferenceImage(
    pictureRes:Int,
    difference:BodyVisualChange,
    modifier:Modifier=Modifier
) {
    val ctx=LocalContext.current
    val altText=translateUi(
        if(pictureRes==R.drawable.body_reference_male)
            "نموذج رجل مرجعي من الأمام"
        else "نموذج امرأة مرجعي من الأمام",
        LocalMezanyLanguage.current
    )
    val bitmap=remember(pictureRes) {
        BitmapFactory.decodeResource(
            ctx.resources,pictureRes,
            BitmapFactory.Options().apply { inScaled=false }
        ) ?: error("Bundled body reference image could not be decoded")
    }
    val gridW=20
    val gridH=30
    val vertices=remember(bitmap,difference) {
        BodyVisualMath.meshPoints(bitmap.width,bitmap.height,difference,gridW,gridH)
    }
    val paint=remember {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    }
    Canvas(modifier.fillMaxSize().testTag("body_reference_morphed_image")
        .semantics { contentDescription=altText }) {
        val scale=min(size.width/bitmap.width,size.height/bitmap.height)
        val x=(size.width-bitmap.width*scale)/2f
        val y=(size.height-bitmap.height*scale)/2f
        drawIntoCanvas {
            val canvas=it.nativeCanvas
            canvas.save()
            canvas.translate(x,y)
            canvas.scale(scale,scale)
            @Suppress("DEPRECATION")
            canvas.drawBitmapMesh(bitmap,gridW,gridH,vertices,0,null,0,paint)
            canvas.restore()
        }
    }
}
