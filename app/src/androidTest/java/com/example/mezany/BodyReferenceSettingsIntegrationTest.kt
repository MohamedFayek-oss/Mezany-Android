package com.example.mezany

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Choosing a reference is a local settings write. Neither image selection nor
 * restoring this setting changes logged meals, food calories or measurements.
 */
class BodyReferenceSettingsIntegrationTest {
    private lateinit var context:Context
    private lateinit var db:AppDatabase
    private val dbName="mezany_reference_choice_qa.db"

    @Before fun setup() {
        context=ApplicationProvider.getApplicationContext()
        context.deleteDatabase(dbName)
        db=AppDatabase(context,dbName)
        db.writableDatabase
    }
    @After fun cleanup() {
        db.close()
        context.deleteDatabase(dbName)
    }

    @Test fun referenceChoiceIsOptionalAndSurvivesBackupWithoutDataLoss() {
        assertNull(db.setting(BodyReferenceChoice.KEY))
        assertNull(BodyReferenceChoice.normalize(db.setting(BodyReferenceChoice.KEY)))

        db.saveMeal("2026-11-19","غداء","أكل قديم",100.0,130.0,2.7,"يدوي")
        db.addMeasurement(Measurement(
            0L,"2026-11-18",82.5,27.5,92.0,96.0,null,null,null,null
        ))
        val before=db.meals("2026-11-19").single()
        val measured=db.measurements().single()
        db.setSetting(BodyReferenceChoice.KEY,BodyReferenceChoice.MALE)
        db.setSetting(BodyReferenceChoice.CHANGE_KEY,"off")
        assertEquals("male",db.setting(BodyReferenceChoice.KEY))
        val backup=db.exportJson()

        db.setSetting(BodyReferenceChoice.KEY,BodyReferenceChoice.FEMALE)
        db.setSetting(BodyReferenceChoice.CHANGE_KEY,"on")
        assertEquals("female",db.setting(BodyReferenceChoice.KEY))
        assertEquals(before,db.meals("2026-11-19").single())
        assertEquals(measured,db.measurements().single())

        // Only disposable test data is ever restored by an instrumentation test.
        db.restoreJson(backup)
        assertEquals("male",db.setting(BodyReferenceChoice.KEY))
        assertEquals("off",db.setting(BodyReferenceChoice.CHANGE_KEY))
        assertEquals(before,db.meals("2026-11-19").single())
        assertEquals(measured,db.measurements().single())

        db.deleteSetting(BodyReferenceChoice.KEY)
        assertNull(db.setting(BodyReferenceChoice.KEY))
        assertEquals(1,db.meals("2026-11-19").size)
        assertEquals(1,db.measurements().size)
    }

    @Test fun unknownPreferenceDoesNotGuessUserGender() {
        assertNull(BodyReferenceChoice.normalize(null))
        assertNull(BodyReferenceChoice.normalize("other"))
        assertNull(BodyReferenceChoice.normalize(""))
        assertNull(BodyReferenceChoice.imageFor(null))
    }
}
