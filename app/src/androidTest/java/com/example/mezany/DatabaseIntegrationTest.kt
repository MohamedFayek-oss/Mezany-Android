package com.example.mezany

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.YearMonth

/** Real Android SQLite, not mocked JVM SQLite. Every test uses its own clean DB. */
@RunWith(AndroidJUnit4::class)
class DatabaseIntegrationTest {
    private lateinit var context:Context
    private lateinit var db:AppDatabase
    private val testDbName="mezany_qa_instrumentation.db"
    private val today="2026-11-18"
    @Before fun setup() {
        context=ApplicationProvider.getApplicationContext()
        context.deleteDatabase(testDbName)
        db=AppDatabase(context,testDbName)
        db.writableDatabase
    }
    @After fun cleanup() {
        db.close()
        context.deleteDatabase(testDbName)
    }
    private inline fun mustReject(block:()->Unit) {
        try {block();fail("Expected rejection")}
        catch (_:IllegalArgumentException) {}
    }
    @Test fun multilingualFoodSearchRetainsLocalNutrition() {
        val rice=db.foods("rice").first{it.name=="ارز ابيض مطبوخ"}
        assertEquals(130.0,rice.kcal100,1e-6)
        assertTrue(db.foods("pollo").any{it.name.contains("فراخ")})
        assertTrue(db.foods("fromage").any{it.name.contains("جبنة")})
        assertTrue(db.foods("lentejas").any{it.name.contains("عدس")})
        assertTrue(db.meals(today).isEmpty())
    }
    @Test fun languageChoiceSurvivesAppDatabaseReopenAndBackupRestore() {
        db.setSetting("ui_language","fr")
        assertEquals("fr",languageCode(db.setting("ui_language")))
        val backup=db.exportJson()
        db.close()
        db=AppDatabase(context,testDbName)
        assertEquals("fr",db.setting("ui_language"))
        db.setSetting("ui_language","en")
        db.restoreJson(backup)
        assertEquals("fr",db.setting("ui_language"))
    }

    @Test fun freshInstallSeedsEgyptianFoodAndSearchesAliases() {
        assertTrue(db.foodCount()>=180)
        assertTrue(db.foods("طعميه").any{it.name.contains("فلافل")})
        assertTrue(db.foods("بشا").any{it.name.contains("بشاميل")})
        val before=db.foodCount()
        db.close()
        db=AppDatabase(context,testDbName)
        assertEquals(before,db.foodCount())
    }
    @Test fun foodEditsAndUserEntriesSurviveReopenWithoutDuplicateSeed() {
        val old=db.foods("عيش بلدي").first()
        db.updateFood(old.id,"عيش بلدي خاص",278.0,9.2)
        db.addFood("أكل البيت",150.0,10.0)
        db.close()
        db=AppDatabase(context,testDbName)
        assertEquals(278.0,db.foods("عيش بلدي خاص").first().kcal100,1e-8)
        assertEquals("user",foodEvidence(db.foods("عيش بلدي خاص").first().source).key)
        assertTrue(db.foods("أكل البيت").isNotEmpty())
    }
    @Test fun latestRecordedMealDayIsReadOnlyAndTracksHistoricalData() {
        assertNull(db.latestMealDate())
        val older=db.saveMeal("2026-11-17","فطار","أكل قديم",100.0,100.0,2.0,"اختبار")
        val newer=db.saveMeal("2026-11-19","غداء","أكل أحدث",100.0,140.0,4.0,"اختبار")
        assertEquals("2026-11-19",db.latestMealDate())
        assertEquals("أكل قديم",db.meals("2026-11-17").single().foodName)
        assertTrue(db.meals("2026-11-21").isEmpty())
        db.deleteMeal(newer)
        assertEquals("2026-11-17",db.latestMealDate())
        db.deleteMeal(older)
        assertNull(db.latestMealDate())
    }

    @Test fun mealAddEditDeleteRestoreAndDuplicateWarnings() {
        val id=db.saveMeal(today,"غداء","تجربة",100.0,130.0,2.7,"مدخل يدوي")
        assertEquals(130.0,db.meals(today).single().kcal,1e-8)
        assertTrue(db.possibleRecentDuplicate(today,"تجربة"))
        val original=db.meals(today).single()
        db.saveMeal(today,"غداء","تجربة",50.0,130.0,2.7,"مدخل يدوي",id=id)
        assertEquals(65.0,db.meals(today).single().kcal,1e-8)
        db.deleteMeal(id)
        assertTrue(db.meals(today).isEmpty())
        db.restoreMeal(original)
        assertEquals(130.0,db.meals(today).single().kcal,1e-8)
        mustReject{db.saveMeal(today,"غداء","خطأ",-10.0,130.0,2.7,"مدخل يدوي")}
    }
    @Test fun smartPanTwoServingsNeverExceedBatch() {
        val recipeId=db.addRecipe("حلة اختبار",listOf(
            RecipeItem(0,0,"رز",100.0,130.0,2.7)))
        val recipe=db.recipes().first{it.id==recipeId}
        db.addBatch(recipe,200.0,false)
        val batch=db.batches().single()
        val m1=db.serveBatch(batch,100.0,today,"غداء")
        val m2=db.serveBatch(batch,100.0,today,"عشاء")
        assertEquals(65.0,db.meals(today).first{it.id==m1}.kcal,1e-7)
        assertEquals(65.0,db.meals(today).first{it.id==m2}.kcal,1e-7)
        assertEquals(0.0,db.remainingBatchGrams(batch),1e-7)
        mustReject{db.serveBatch(batch,1.0,today,"تخاطيف")}
        assertEquals(2,db.meals(today).size)
    }
    @Test fun presetsMeasurementTrendsAndIncompleteDayPolicy() {
        val mealId=db.saveMeal(today,"فطار","فول",100.0,110.0,7.0,"مدخل يدوي")
        val p=db.savePreset(db.meals(today).first{it.id==mealId})
        assertEquals(1,db.presets().size)
        db.deletePreset(p)
        assertTrue(db.presets().isEmpty())
        db.addMeasurement(Measurement(0,"2026-11-17",82.5,27.9,95.0,99.0,null,null,null,null))
        db.addMeasurement(Measurement(0,today,82.0,27.5,94.0,98.0,null,null,null,null))
        assertEquals(2,db.measurementsForMonth(YearMonth.of(2026,11)).size)
        assertFalse(db.isComplete(today))
        db.setComplete(today,true)
        assertTrue(db.isComplete(today))
        mustReject{db.addMeasurement(Measurement(0,today,80.0,110.0,null,null,null,null,null,null))}
    }
    @Test fun backupRejectsInvalidNutritionBeforeTouchingExistingData() {
        db.setSetting("goal_weight","71")
        db.saveMeal(today,"فطار","فول",100.0,110.0,7.0,"مدخل يدوي")
        val originalMeals=db.meals(today).size
        val backup=db.exportJson()
        val broken=JSONObject(backup.toString())
        broken.getJSONArray("foods").getJSONObject(0).put("kcal100","not-a-number")
        mustReject { db.restoreJson(broken) }
        assertEquals(originalMeals,db.meals(today).size)
        assertEquals("71",db.setting("goal_weight"))
        val negative=JSONObject(backup.toString())
        negative.getJSONArray("foods").getJSONObject(0).put("kcal100",-5.0)
        mustReject{db.restoreJson(negative)}
        assertEquals(originalMeals,db.meals(today).size)
    }

    @Test fun backupRestoreIsAtomicAndPreservesRecipeMealAndSettings() {
        db.setSetting("goal_weight","72")
        db.addFood("صنف مخصص",166.0,10.0)
        db.saveMeal(today,"فطار","صنف مخصص",70.0,166.0,10.0,"مدخل يدوي")
        val snapshot=db.exportJson()
        val before=db.meals(today).size
        db.saveMeal(today,"غداء","وجبة هتحذف",100.0,100.0,1.0,"مدخل يدوي")
        db.restoreJson(JSONObject(snapshot.toString()))
        assertEquals(before,db.meals(today).size)
        assertEquals("72",db.setting("goal_weight"))
        assertTrue(db.foods("صنف مخصص").isNotEmpty())
        val invalid=JSONObject(snapshot.toString()).put("schema",999)
        try {db.restoreJson(invalid);fail("Bad backup restored")}
        catch (_:IllegalArgumentException) {}
        assertEquals(before,db.meals(today).size)
    }
    @Test fun photoCandidatesPrepareExplicitPortionWithoutAutoLogging() {
        val suggestions=suggestedFoodsFromPhoto(
            listOf("Rice" to .90f,"Food" to .99f),db::foods)
        assertTrue(suggestions.any{it.name.contains("رز")})
        assertTrue(db.meals(today).isEmpty())
        val chosen=suggestions.first()
        val grams=175.0
        val expected=com.example.mezany.core.FoodMath.portion(
            grams,chosen.kcal100,chosen.protein100)
        val id=db.saveMeal(today,"غداء",chosen.name,grams,
            chosen.kcal100,chosen.protein100,chosen.source)
        val saved=db.meals(today).first{it.id==id}
        assertEquals(expected.kcal,saved.kcal,1e-8)
        assertEquals(expected.protein,saved.protein,1e-8)
        assertEquals(1,db.meals(today).size)
    }

    @Test fun namedEgyptianPhotoLabelsMapToRealFoodsWithoutLoggingOrNationalityBias() {
        val expected=mapOf(
            "Koshari" to "كشري",
            "Falafel" to "فلافل",
            "Molokhia" to "ملوخية",
            "Mahshi" to "محشي",
            "Stuffed grape leaves" to "ورق عنب",
            "Kofta" to "كفتة"
        )
        val initialMeals=db.meals(today).size
        for((label,query) in expected) {
            assertEquals(query,foodSearchFromImageLabel(label))
            val results=suggestedFoodsFromPhoto(listOf(label to .85f),db::foods)
            assertTrue("Catalog missing label: $label => $query",results.isNotEmpty())
            assertTrue("Photo results must be from catalog",results.all{it.name.isNotBlank()})
            assertEquals("Photo suggestions must never save meals",initialMeals,db.meals(today).size)
        }

        val candidates=suggestedFoodsFromPhoto(listOf("Koshari" to .9f),db::foods)
        db.setSetting(NationalityProfile.KEY,"مصري")
        assertEquals(candidates.map{it.id},
            suggestedFoodsFromPhoto(listOf("Koshari" to .9f),db::foods).map{it.id})
        db.setSetting(NationalityProfile.KEY,"إيطالي")
        assertEquals(candidates.map{it.id},
            suggestedFoodsFromPhoto(listOf("Koshari" to .9f),db::foods).map{it.id})
        assertTrue(suggestedFoodsFromPhoto(
            listOf("Koshari" to .54f,"Eggplant" to .99f),db::foods).isEmpty())
        assertEquals(initialMeals,db.meals(today).size)
    }

    @Test fun nationalityIsOptionalPersistsAndRoundTripsEncryptedBackupPayload() {
        val key=NationalityProfile.KEY
        assertNull(db.setting(key))
        val foodCountBefore=db.foodCount()
        val value=NationalityProfile.normalize("  مصري، إيطالي  ")!!
        db.setSetting(key,value)
        db.close()
        db=AppDatabase(context,testDbName)
        assertEquals("مصري، إيطالي",db.setting(key))
        assertEquals(foodCountBefore,db.foodCount())

        val backup=db.exportJson()
        assertTrue(backup.getJSONArray("settings").toString().contains(value))
        db.deleteSetting(key)
        assertNull(db.setting(key))
        db.restoreJson(JSONObject(backup.toString()))
        assertEquals(value,db.setting(key))

        // Invalid profile must be rejected BEFORE the destructive restore transaction.
        val bad=JSONObject(backup.toString())
        val rows=bad.getJSONArray("settings")
        for(i in 0 until rows.length()) {
            val row=rows.getJSONObject(i)
            if(row.getString("key")==key) row.put("value","A".repeat(81))
        }
        mustReject { db.restoreJson(bad) }
        assertEquals(value,db.setting(key))
        assertEquals(foodCountBefore,db.foodCount())

        // A backup made before this optional field existed remains compatible.
        db.deleteSetting(key)
        val legacy=db.exportJson()
        db.setSetting(key,"Temporary value")
        db.restoreJson(legacy)
        assertNull(db.setting(key))
    }

    @Test fun healthCacheNeverCreatesExtraManualMealsOrActivity() {
        val before=db.meals(today).size
        assertTrue(db.activities(today).isEmpty())
        // Health Connect is external, but internal manual log remains untouched.
        val state=HealthDay(5500L,240.0,3100.0,45L,java.time.LocalTime.NOON)
        HealthSnapshotCache.saveActivity(context,java.time.LocalDate.now().toString(),state)
        assertEquals(before,db.meals(today).size)
        assertTrue(db.activities(today).isEmpty())
    }
}
