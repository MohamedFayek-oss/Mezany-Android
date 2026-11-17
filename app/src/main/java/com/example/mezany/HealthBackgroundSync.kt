package com.example.mezany

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/** WorkManager is periodic, not a continuous sensor service. All values stay on-device. */
internal class HealthSnapshotWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        return try {
            val day = LocalDate.now().toString()
            when (val state = HealthReader.load(applicationContext, day)) {
                is HealthUiState.Ready -> {
                    val snapshot = state.day
                    if (snapshot.hasData) {
                        applicationContext.getSharedPreferences("mezany_watch_snapshot", Context.MODE_PRIVATE).edit()
                            .putString("day", day)
                            .putString("steps", snapshot.steps?.toString())
                            .putString("active_kcal", snapshot.activeKcal?.toString())
                            .putString("distance_meters", snapshot.distanceMeters?.toString())
                            .putString("exercise_minutes", snapshot.exerciseMinutes?.toString())
                            .putLong("checked_at", System.currentTimeMillis())
                            .apply()
                    }
                    Result.success()
                }
                is HealthUiState.Failed -> Result.retry()
                else -> Result.success() // No permission: do not retry or manufacture data.
            }
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

private const val WORK_NAME = "mezany-health-background-hourly"

private enum class BackgroundReadState {
    Checking, Unsupported, CanEnable, Enabled, Error
}

private suspend fun prepareBackgroundRead(context: Context): BackgroundReadState {
    return try {
        if (HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) {
            return BackgroundReadState.Unsupported
        }
        val client = HealthConnectClient.getOrCreate(context)
        val supported = client.features.getFeatureStatus(
            HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_IN_BACKGROUND
        ) == HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
        if (!supported) return BackgroundReadState.Unsupported
        val granted = client.permissionController.getGrantedPermissions()
        val work = WorkManager.getInstance(context)
        if (HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND !in granted ||
            granted.intersect(HealthReader.requestedPermissions).isEmpty()
        ) {
            work.cancelUniqueWork(WORK_NAME)
            return BackgroundReadState.CanEnable
        }
        val request = PeriodicWorkRequestBuilder<HealthSnapshotWorker>(1, TimeUnit.HOURS).build()
        work.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        BackgroundReadState.Enabled
    } catch (_: Exception) {
        BackgroundReadState.Error
    }
}

@Composable
internal fun BackgroundSyncCard() {
    val context = LocalContext.current.applicationContext
    var epoch by remember { mutableIntStateOf(0) }
    var state by remember { mutableStateOf(BackgroundReadState.Checking) }
    val launcher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { epoch++ }

    LaunchedEffect(epoch) {
        state = withContext(Dispatchers.IO) { prepareBackgroundRead(context) }
    }
    InfoCard("المزامنة التلقائية في الخلفية") {
        when (state) {
            BackgroundReadState.Checking -> Text("جاري فحص دعم المزامنة في الخلفية...")
            BackgroundReadState.Unsupported ->
                Text("هذا الجهاز أو إصدار Health Connect لا يدعم القراءة في الخلفية. ستظل البيانات تتحدث تلقائيًا عند فتح ميزاني.")
            BackgroundReadState.CanEnable -> {
                Text("اسمح بالقراءة في الخلفية مرة واحدة لتحديث نسخة محلية من أرقام الساعة حتى عندما لا يكون ميزاني مفتوحًا.")
                Button(onClick = {
                    launcher.launch(HealthReader.requestedPermissions +
                        HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND)
                }) { Text("السماح بالمزامنة في الخلفية") }
            }
            BackgroundReadState.Enabled -> {
                Text("المزامنة في الخلفية مفعّلة: تُجدول قراءة تقريبًا كل ساعة.")
                val last = context.getSharedPreferences("mezany_watch_snapshot", Context.MODE_PRIVATE)
                    .getLong("checked_at", 0L)
                if (last > 0L) {
                    val date = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,
                        java.text.DateFormat.SHORT).format(java.util.Date(last))
                    Hint("آخر قراءة خلفية محفوظة: " + date)
                } else {
                    Hint("لم تُحفظ قراءة خلفية بعد. ستبدأ حسب جدولة أندرويد.")
                }
            }
            BackgroundReadState.Error -> Text("تعذر تجهيز المزامنة في الخلفية. القراءة عند فتح ميزاني ما زالت تعمل.")
        }
        Hint("القراءة داخل الجهاز فقط، من غير رفع بيانات للسحابة. أندرويد قد يؤخر العمل للحفاظ على البطارية؛ لا نَعِد بتحديث في دقيقة محددة.")
    }
}
