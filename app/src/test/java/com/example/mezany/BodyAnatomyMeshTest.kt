package com.example.mezany

import org.junit.Assert.*
import org.junit.Test

/** Geometry is generic: no scale, body-fat, camera or personal data involved. */
class BodyAnatomyMeshTest {

    @Test fun continuousMeshUsesAllMainAnatomicalRegionsAndStaysFinite() {
        val mesh=buildAnatomicalBodyMesh("body",null)
        assertTrue("Continuous anatomical mesh must have detail",mesh.size>600)
        assertTrue("Keep rendering cheap on a compact phone",mesh.size<2600)
        val zones=mesh.map{it.zone}.toSet()
        for(zone in listOf("head","neck","chest","abdomen","waist",
            "hips","arm","hand","thigh","calf","foot")) {
            assertTrue("Missing body region: $zone",zone in zones)
        }
        for(face in mesh) {
            for(point in listOf(face.a,face.b,face.c,face.d)) {
                assertTrue("Invalid 3D coordinate",point.x.isFinite() &&
                    point.y.isFinite() && point.z.isFinite())
                assertTrue("Anatomy width unexpectedly large",point.x in -1.0f..1.0f)
                assertTrue("Anatomy height unexpectedly large",point.y in -2.0f..1.25f)
            }
        }
    }

    @Test fun muscleModeDrawsConceptualOverlayAndFatModeDoesNotChangeGeometry() {
        val base=buildAnatomicalBodyMesh("body",null)
        val fat=buildAnatomicalBodyMesh("fat",null)
        val muscles=buildAnatomicalBodyMesh("muscle",null)
        assertEquals("Fat rendering must not alter anatomical geometry",base,fat)
        assertTrue(muscles.size>base.size)
        assertTrue(muscles.any{it.material=="muscle"})
        assertTrue("Do not grow into a 3D engine-sized mesh",muscles.size<4000)
    }

    @Test fun shoulderHintClampsAndNeverChangesLowerBodyMesh() {
        val base=buildAnatomicalBodyMesh("body",null)
        val adjusted=buildAnatomicalBodyMesh("body",1.12f)
        val extreme=buildAnatomicalBodyMesh("body",5000f)
        assertEquals(adjusted,extreme)
        val lowerBase=base.filter{it.zone=="thigh" || it.zone=="calf"}
        val lowerAdjust=adjusted.filter{it.zone=="thigh" || it.zone=="calf"}
        assertEquals("Shoulder pose cannot reshape the legs",lowerBase,lowerAdjust)
        assertNotEquals(base.filter{it.zone=="chest"},adjusted.filter{it.zone=="chest"})
    }

    @Test fun tapSelectionFollowsActualProjectedAnatomyAndRejectsBackground() {
        val width=320f
        val height=400f
        val spots=listOf(
            "الصدر" to BodyPoint3D(0f,.31f,.22f),
            "البطن" to BodyPoint3D(0f,-.12f,.23f),
            "الوسط" to BodyPoint3D(0f,-.36f,.23f),
            "الأرداف" to BodyPoint3D(0f,-.59f,.23f),
            "الذراع" to BodyPoint3D(.53f,-.15f,0f),
            "الفخذ" to BodyPoint3D(.18f,-1.02f,.13f),
            "الساق" to BodyPoint3D(.20f,-1.48f,.10f)
        )
        for((region,point) in spots) {
            val (x,y)=bodyProject(point,0f,width,height)
            assertEquals("Bad front-view tap for $region",region,
                bodyRegionAtTap(x,y,width,height,0f))
        }
        val (rx,ry)=bodyProject(BodyPoint3D(.53f,-.15f,0f),90f,width,height)
        assertEquals("Rotation should change hit coordinates","الذراع",
            bodyRegionAtTap(rx,ry,width,height,90f))
        assertNull("Tapping empty background must do nothing",
            bodyRegionAtTap(5f,5f,width,height,0f))
    }

    @Test fun scaleAndRotationProjectionsStayFiniteAtPhoneWidths() {
        for(width in listOf(320f,360f,412f,700f)) {
            for(yaw in listOf(0f,90f,180f,270f,360f)) {
                val (x,y)=bodyProject(BodyPoint3D(.28f,-.55f,.18f),
                    yaw,width,400f)
                assertTrue(x.isFinite() && y.isFinite())
                assertTrue(x in 0f..width && y in 0f..400f)
            }
        }
        assertNull(bodyRegionAtTap(Float.NaN,1f,320f,400f,0f))
    }
}
