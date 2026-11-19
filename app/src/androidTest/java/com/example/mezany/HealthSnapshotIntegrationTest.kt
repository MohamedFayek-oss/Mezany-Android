package com.example.mezany

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalTime

/**
 * Isolated emulator-level SharedPreferences + SQLite checks.
 * Does not pretend to emulate a real CardoO watch/Health Connect provider.
 */
@RunWith(AndroidJUnit4::class)
class HealthSnapshotIntegrationTest {
    private lateinit var context:Context
    private lateinit var db:AppDatabase
    private val dbName="mezany_health_cache_qa.db"
    private val preferences="mezany_health_readonly_snapshot"

    private fun clearPrefs() {
        context.getSharedPreferences(preferences,Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Before fun setup() {
        context=ApplicationProvider.getApplicationContext()
        clearPrefs()
        context.deleteDatabase(dbName)
        db=AppDatabase(context,dbName)
        db.writableDatabase
    }

    @After fun cleanup() {
        db.close()
        context.deleteDatabase(dbName)
        clearPrefs()
    }

    @Test fun backgroundAuditDistinguishesForegroundAndNeverInventsActivity() {
        val date=LocalDate.now().toString()
        val snapshot=HealthDay(3210L,184.0,2500.0,37L,LocalTime.NOON)
        assertTrue(HealthSnapshotCache.backgroundSummary(context).contains("لم تُسجل"))
        assertNull(HealthSnapshotCache.activitySummary(context))
        HealthSnapshotCache.saveActivity(context,date,snapshot)
        assertTrue(HealthSnapshotCache.activitySummary(context)!!.contains("3210"))
        assertTrue(HealthSnapshotCache.backgroundSummary(context).contains("لم تُسجل"))
        assertTrue(db.activities(date).isEmpty())
        assertTrue(db.meals(date).isEmpty())

        HealthSnapshotCache.recordBackgroundAttempt(context,hadData=false)
        assertTrue(HealthSnapshotCache.backgroundSummary(context).contains("دون بيانات جديدة مؤكدة"))
        HealthSnapshotCache.recordBackgroundAttempt(context,hadData=true)
        assertTrue(HealthSnapshotCache.backgroundSummary(context).contains("آخر قراءة بها بيانات"))
        assertEquals(0,db.activities(date).size)
        assertEquals(0,db.meals(date).size)
    }

    @Test fun emptyOrWrongDayActivityCannotReplaceLastKnownSnapshot() {
        val today=LocalDate.now()
        HealthSnapshotCache.saveActivity(context,today.toString(),HealthDay(1000L,70.0,500.0,10L,LocalTime.NOON))
        val before=HealthSnapshotCache.activitySummary(context)
        HealthSnapshotCache.saveActivity(context,today.minusDays(1).toString(),
            HealthDay(8000L,900.0,8000.0,200L,LocalTime.NOON))
        HealthSnapshotCache.saveActivity(context,today.toString(),
            HealthDay(null,null,null,null,LocalTime.NOON))
        assertEquals(before,HealthSnapshotCache.activitySummary(context))
        assertTrue(db.activities(today.toString()).isEmpty())
    }
}
