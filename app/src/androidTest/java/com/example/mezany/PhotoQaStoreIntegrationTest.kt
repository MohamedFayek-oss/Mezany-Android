package com.example.mezany

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Uses a separate test database; never touches the real user's records. */
@RunWith(AndroidJUnit4::class)
class PhotoQaStoreIntegrationTest {
    private lateinit var context:Context
    private lateinit var db:AppDatabase
    private val dbName="mezany_photo_qa_isolation.db"
    private val day="2026-11-19"

    @Before fun setup() {
        context=ApplicationProvider.getApplicationContext()
        context.deleteDatabase(dbName)
        db=AppDatabase(context,dbName)
        db.writableDatabase
        PhotoQaStore.clear(context)
    }

    @After fun cleanup() {
        db.close()
        context.deleteDatabase(dbName)
        PhotoQaStore.clear(context)
    }

    @Test fun qaResultsSurviveReopenAndNeverTouchMealOrNationality() {
        val id=db.saveMeal(day,"غداء","فول",100.0,110.0,7.0,"مدخل يدوي")
        db.setSetting(NationalityProfile.KEY,"مصري، إيطالي")
        val item=PhotoQaSample("كشري",listOf("رز","كشري"),225L,1795000000000L)
        assertTrue(PhotoQaStore.load(context).isEmpty())
        PhotoQaStore.add(context,item)
        assertEquals(listOf(item),PhotoQaStore.load(context))
        db.close()
        db=AppDatabase(context,dbName)
        assertEquals(listOf(item),PhotoQaStore.load(context))
        assertEquals(id,db.meals(day).single().id)
        assertEquals(110.0,db.meals(day).single().kcal,1e-6)
        assertEquals("مصري، إيطالي",db.setting(NationalityProfile.KEY))

        PhotoQaStore.clear(context)
        assertTrue(PhotoQaStore.load(context).isEmpty())
        assertEquals(1,db.meals(day).size)
        assertEquals("مصري، إيطالي",db.setting(NationalityProfile.KEY))
    }

    @Test fun sessionImageFingerprintNeverLandsInPersistentQaOrCsv() {
        val fingerprint="a".repeat(64)
        val tracker=PhotoQaSessionDedup()
        val sample=PhotoQaSample("فول",listOf("فول"),88L,1795000000000L)
        assertTrue(maySavePhotoQaResult(sample,true,fingerprint,tracker))
        val persisted=PhotoQaStore.add(context,sample)
        assertTrue(tracker.acceptSaved(fingerprint))
        val json=context.getSharedPreferences(
            "mezany_photo_qa_local_results_v1",Context.MODE_PRIVATE
        ).getString("results","")!!
        val csv=photoQaCsv(persisted)
        assertFalse(json.contains(fingerprint))
        assertFalse(csv.contains(fingerprint))
        assertFalse(json.contains("content://"))
        assertFalse(csv.contains("nationality"))
        assertTrue(db.meals(day).isEmpty())
    }

    @Test fun corruptedQaStorageIsRejectedNotSilentlyOverwritten() {
        val prefs=context.getSharedPreferences(
            "mezany_photo_qa_local_results_v1",Context.MODE_PRIVATE)
        prefs.edit().putString("results","not JSON").commit()
        try {PhotoQaStore.load(context);fail("Malformed QA JSON must be rejected")}
        catch (_:Exception) {}
        try {
            PhotoQaStore.add(context,PhotoQaSample(
                PhotoQaTruth.NOT_FOOD,emptyList(),10L,1795000000000L))
            fail("Malformed data must not be silently overwritten")
        } catch (_:Exception) {}
        assertEquals("not JSON",prefs.getString("results",null))
        PhotoQaStore.clear(context)
        assertTrue(PhotoQaStore.load(context).isEmpty())
    }

    @Test fun sampleLimitCannotOverwriteEarlierRecords() {
        val sample=PhotoQaSample("فلافل",emptyList(),12L,1795000000000L)
        // Seed an at-limit fixture in one transaction, not 500 slow disk commits.
        val item=org.json.JSONObject()
            .put("truth",sample.truth)
            .put("queries",org.json.JSONArray())
            .put("elapsed_ms",sample.elapsedMs)
            .put("reviewed_at",sample.reviewedAtMs)
            .put("rule_version",sample.ruleVersion)
        val rows=org.json.JSONArray()
        repeat(PHOTO_QA_LIMIT) { rows.put(item) }
        val payload=org.json.JSONObject().put("schema",1).put("samples",rows)
        context.getSharedPreferences(
            "mezany_photo_qa_local_results_v1",Context.MODE_PRIVATE)
            .edit().putString("results",payload.toString()).commit()
        assertEquals(PHOTO_QA_LIMIT,PhotoQaStore.load(context).size)
        try {
            PhotoQaStore.add(context,sample)
            fail("Limit was ignored")
        } catch (_:IllegalArgumentException) {}
        assertEquals(PHOTO_QA_LIMIT,PhotoQaStore.load(context).size)
    }
}
