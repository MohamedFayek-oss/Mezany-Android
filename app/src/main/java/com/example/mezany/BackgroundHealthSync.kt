package com.example.mezany

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.permission.HealthPermission
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.time.Instant
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * Optional local-only sync. Health Connect background access is NEVER requested automatically.
 * Workers are created only after the user explicitly grants the separate background permission.
 * Snapshots are read-only cache; they are not counted as extra exercise or written to manual tables.
 */
internal enum class BackgroundSyncStatus {
    CHECKING, UNSUPPORTED, PERMISSION_REQUIRED, ENABLED
}

internal object HealthSnapshotCache {
    private const val PREFS = "mezany_health_readonly_snapshot"
    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun saveActivity(context: Context, day: String, data: HealthDay) {
        if (day != LocalDate.now().toString() || !data.hasData) return
        val edit = prefs(context).edit()
            .putString("activity_day", day)
            .putLong("activity_updated_at", System.currentTimeMillis())
        // A cache snapshot is not an extra workout and never enters energy accounting.
        if (data.steps == null) edit.remove("activity_steps")
        else edit.putLong("activity_steps", data.steps)
        if (data.activeKcal == null) edit.remove("activity_kcal")
        else edit.putString("activity_kcal", data.activeKcal.toString())
        if (data.distanceMeters == null) edit.remove("activity_distance_meters")
        else edit.putString("activity_distance_meters", data.distanceMeters.toString())
        if (data.exerciseMinutes == null) edit.remove("activity_exercise_minutes")
        else edit.putLong("activity_exercise_minutes", data.exerciseMinutes)
        edit.apply()
    }

    fun saveScale(context: Context, snapshot: ScaleSnapshot) {
        if (!snapshot.hasData) return
        val edit = prefs(context).edit()
            .putLong("scale_updated_at", System.currentTimeMillis())
        val weight = snapshot.lastWeight
        if (weight == null) {
            edit.remove("scale_day").remove("scale_weight").remove("scale_source")
        } else {
            edit.putString("scale_day", weight.day)
                .putString("scale_weight", weight.value.toString())
                .putString("scale_source",weight.sourcePackage)
        }
        val fat = snapshot.bodyFat
        if (fat == null) edit.remove("scale_fat").remove("scale_fat_day")
        else edit.putString("scale_fat",fat.value.toString()).putString("scale_fat_day",fat.day)
        val bmr = snapshot.bmrKcalPerDay
        if (bmr == null) edit.remove("scale_bmr").remove("scale_bmr_day")
        else edit.putString("scale_bmr",bmr.value.toString()).putString("scale_bmr_day",bmr.day)
        edit.apply()
        // Source data stays in Health Connect; this copy is a last-known local snapshot only.
    }

    /**
     * Only WorkManager writes this audit timestamp. Foreground refreshes do not
     * masquerade as completed background reads. No medical data is logged.
     */
    fun recordBackgroundAttempt(context:Context,hadData:Boolean) {
        val now=System.currentTimeMillis()
        val editor=prefs(context).edit().putLong("background_attempt_at",now)
        if(hadData) editor.putLong("background_data_at",now)
        editor.apply()
    }

    fun backgroundSummary(context:Context):String {
        val p=prefs(context)
        val attempt=p.getLong("background_attempt_at",0L)
        if(attempt<=0L) return "لم تُسجل محاولة مزامنة خلفية بعد."
        val format=java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
            .withZone(java.time.ZoneId.systemDefault())
        val lastAttempt=format.format(Instant.ofEpochMilli(attempt))
        val data=p.getLong("background_data_at",0L)
        return if(data<=0L) "آخر محاولة خلفية: $lastAttempt — دون بيانات جديدة مؤكدة"
        else "آخر محاولة خلفية: $lastAttempt | آخر قراءة بها بيانات: "+
            format.format(Instant.ofEpochMilli(data))
    }

    fun activitySummary(context: Context): String? {
        val p=prefs(context)
        val day=p.getString("activity_day",null) ?: return null
        val steps=if(p.contains("activity_steps"))
            p.getLong("activity_steps",0L).toString() + " خطوة" else null
        val kcal=p.getString("activity_kcal",null)?.toDoubleOrNull()
            ?.let { number(it,0)+" سعرة نشاط" }
        val distance=p.getString("activity_distance_meters",null)?.toDoubleOrNull()
            ?.let { number(it/1000,2)+" كم" }
        val parts=listOfNotNull(steps,kcal,distance)
        return if(parts.isEmpty())null else
            "آخر نشاط محفوظ ("+day+"): "+parts.joinToString(" | ")
    }

    fun scaleSummary(context: Context): String? {
        val p=prefs(context)
        val day=p.getString("scale_day",null) ?: return null
        val weight=p.getString("scale_weight",null)?.toDoubleOrNull() ?: return null
        return "آخر وزن محفوظ ("+day+"): "+number(weight,1)+" كجم"
    }

    fun summary(context: Context): String {
        val values=prefs(context)
        val activityAt=values.getLong("activity_updated_at",0L)
        val scaleAt=values.getLong("scale_updated_at",0L)
        val latest=maxOf(activityAt,scaleAt)
        if(latest<=0L) return "لا توجد مزامنة سابقة محفوظة"
        val at=java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
            .withZone(java.time.ZoneId.systemDefault()).format(Instant.ofEpochMilli(latest))
        return "آخر مزامنة محلية: " + at
    }
}

internal object HealthBackgroundSync {
    private const val UNIQUE_WORK = "mezany_health_connect_background_refresh"

    val permission: String = HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND

    private fun isSupported(context: Context): Boolean {
        if (HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return false
        val client=HealthConnectClient.getOrCreate(context)
        return client.features.getFeatureStatus(
            HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_IN_BACKGROUND
        ) == HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
    }

    /**
     * Cancels work after permission revocation and schedules periodic work only on opt-in.
     * Android may delay periodic runs due to Doze, battery optimization, and OEM policies.
     */
    suspend fun reconcile(context: Context): BackgroundSyncStatus {
        return try {
            if (!isSupported(context)) {
                WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK)
                BackgroundSyncStatus.UNSUPPORTED
            } else {
                val granted=HealthConnectClient.getOrCreate(context)
                    .permissionController.getGrantedPermissions()
                if (permission !in granted) {
                    WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK)
                    BackgroundSyncStatus.PERMISSION_REQUIRED
                } else {
                    val periodic=PeriodicWorkRequestBuilder<HealthBackgroundWorker>(
                        30, TimeUnit.MINUTES
                    ).build()
                    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                        UNIQUE_WORK, ExistingPeriodicWorkPolicy.KEEP, periodic
                    )
                    BackgroundSyncStatus.ENABLED
                }
            }
        } catch (_: Exception) {
            BackgroundSyncStatus.UNSUPPORTED
        }
    }

    suspend fun allowed(context:Context): Boolean {
        if (!isSupported(context)) return false
        val granted=HealthConnectClient.getOrCreate(context)
            .permissionController.getGrantedPermissions()
        return permission in granted
    }
}

/**
 * In a mixed-permission state, one source can succeed while another fails.
 * Persist successful read-only snapshots but retry a transient failure up to
 * two times per WorkManager cycle, never creating a manual activity entry.
 */
internal fun shouldRetryBackgroundHealthRead(
    activity:HealthUiState, scale:ScaleState, runAttempt:Int
):Boolean = runAttempt<2 &&
    (activity is HealthUiState.Failed || scale is ScaleState.Failed)

internal class HealthBackgroundWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext,params) {
    override suspend fun doWork(): Result {
        val context=applicationContext
        return try {
            if (!HealthBackgroundSync.allowed(context)) return Result.success()
            val day=LocalDate.now().toString()
            val health=HealthReader.load(context,day)
            if (health is HealthUiState.Ready)
                HealthSnapshotCache.saveActivity(context,day,health.day)
            val scale=ScaleReader.load(context)
            if (scale is ScaleState.Ready)
                HealthSnapshotCache.saveScale(context,scale.data)
            HealthSnapshotCache.recordBackgroundAttempt(
                context,
                (health as? HealthUiState.Ready)?.day?.hasData == true ||
                    (scale as? ScaleState.Ready)?.data?.hasData == true
            )
            if (shouldRetryBackgroundHealthRead(health,scale,runAttemptCount))
                Result.retry()
            else Result.success()
        } catch (_: SecurityException) {
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
