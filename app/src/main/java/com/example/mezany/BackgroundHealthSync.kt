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
        prefs(context).edit()
            .putString("activity_day", day)
            .putLong("activity_updated_at", System.currentTimeMillis())
            .apply()
        // The real-time daily aggregate is authoritative in the UI.
        // Do not persist individual calories or steps twice, and do not inflate totals.
    }

    fun saveScale(context: Context, snapshot: ScaleSnapshot) {
        if (!snapshot.hasData) return
        prefs(context).edit()
            .putString("scale_day", snapshot.lastWeight?.day ?: "")
            .putLong("scale_updated_at", System.currentTimeMillis())
            .apply()
        // Source data remains in Health Connect, not duplicated into SQLite.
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
            if (health is HealthUiState.Failed && scale is ScaleState.Failed)
                Result.retry()
            else Result.success()
        } catch (_: SecurityException) {
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
