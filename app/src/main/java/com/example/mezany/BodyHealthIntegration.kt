package com.example.mezany

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.BasalMetabolicRateRecord
import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.coroutines.coroutineContext

/** Read-only live measurements; deliberately NOT inserted into local manual measurement DB.
 * This avoids duplicate measurements across refreshes, backup/restore and re-permission.
 * Manual history stays untouched. No Health Connect write permissions are requested.
 */
internal data class ScalePoint(
    val day: String,
    val at: Instant,
    val value: Double,
    val sourcePackage: String
)

internal data class ScaleSnapshot(
    val weights: List<ScalePoint>,
    val bodyFat: ScalePoint?,
    val bmrKcalPerDay: ScalePoint?,
    val checkedAt: LocalTime
) {
    val lastWeight: ScalePoint? get() = weights.firstOrNull()
    val hasData get() = lastWeight != null || bodyFat != null || bmrKcalPerDay != null
    /** A single weight per local calendar day, newest reading wins (no duplicate chart points). */
    val dailyWeights: List<ScalePoint> get() = weights.distinctBy { it.day }
}

internal sealed interface ScaleState {
    data object Loading : ScaleState
    data object Unavailable : ScaleState
    data object UpdateNeeded : ScaleState
    data object NeedsPermission : ScaleState
    data class Ready(val data: ScaleSnapshot, val missingPermissions: Boolean) : ScaleState
    data class Failed(val message: String) : ScaleState
}

internal object ScaleReader {
    private val weightPermission = HealthPermission.getReadPermission(WeightRecord::class)
    private val fatPermission = HealthPermission.getReadPermission(BodyFatRecord::class)
    private val bmrPermission = HealthPermission.getReadPermission(BasalMetabolicRateRecord::class)
    val requestedPermissions: Set<String> = setOf(weightPermission, fatPermission, bmrPermission)

    /** Health Connect ordinarily exposes other apps' records from the permission-history window.
     * Restrict reads to the most recent 30 days to avoid requesting broader history access.
     */
    suspend fun load(context: Context): ScaleState {
        return try {
            when (HealthConnectClient.getSdkStatus(context)) {
                HealthConnectClient.SDK_UNAVAILABLE -> return ScaleState.Unavailable
                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> return ScaleState.UpdateNeeded
            }
            val client = HealthConnectClient.getOrCreate(context)
            val permissions = client.permissionController.getGrantedPermissions()
            if (permissions.intersect(requestedPermissions).isEmpty()) return ScaleState.NeedsPermission
            val zone = ZoneId.systemDefault()
            val end = Instant.now()
            val start = LocalDate.now(zone).minusDays(29).atStartOfDay(zone).toInstant()
            val interval = TimeRangeFilter.between(start, end)
            fun dateOf(time: Instant) = time.atZone(zone).toLocalDate().toString()

            // Only read data types the user has actually granted (partial consent is valid).
            val weights = if (weightPermission in permissions) {
                val records = mutableListOf<WeightRecord>()
                var token: String? = null
                val seenTokens=mutableSetOf<String>()
                do {
                    val response = client.readRecords(
                        ReadRecordsRequest(recordType = WeightRecord::class, timeRangeFilter = interval,
                            pageSize = 500, pageToken = token)
                    )
                    records.addAll(response.records)
                    token = nextHealthPageToken(response.pageToken,response.records.size,seenTokens)
                } while (token != null && records.size < 3000)
                records.asSequence()
                    .filter { it.weight.inKilograms.isFinite() && it.weight.inKilograms > 0 }
                    .map { ScalePoint(dateOf(it.time), it.time, it.weight.inKilograms,
                        it.metadata.dataOrigin.packageName) }
                    .sortedByDescending { it.at }
                    .toList()
            } else emptyList()

            val fat = if (fatPermission in permissions) {
                val records = mutableListOf<BodyFatRecord>()
                var token: String? = null
                val seenTokens=mutableSetOf<String>()
                do {
                    val response = client.readRecords(
                        ReadRecordsRequest(recordType = BodyFatRecord::class, timeRangeFilter = interval,
                            pageSize = 500, pageToken = token)
                    )
                    records.addAll(response.records)
                    token = nextHealthPageToken(response.pageToken,response.records.size,seenTokens)
                } while (token != null && records.size < 3000)
                records.asSequence()
                    .filter { it.percentage.value.isFinite() && it.percentage.value in 0.0..100.0 }
                    .maxByOrNull { it.time }
                    ?.let { ScalePoint(dateOf(it.time), it.time, it.percentage.value,
                        it.metadata.dataOrigin.packageName) }
            } else null

            val bmr = if (bmrPermission in permissions) {
                val records = mutableListOf<BasalMetabolicRateRecord>()
                var token: String? = null
                val seenTokens=mutableSetOf<String>()
                do {
                    val response = client.readRecords(
                        ReadRecordsRequest(recordType = BasalMetabolicRateRecord::class, timeRangeFilter = interval,
                            pageSize = 500, pageToken = token)
                    )
                    records.addAll(response.records)
                    token = nextHealthPageToken(response.pageToken,response.records.size,seenTokens)
                } while (token != null && records.size < 3000)
                records.asSequence()
                    .filter { it.basalMetabolicRate.inKilocaloriesPerDay.isFinite() &&
                        it.basalMetabolicRate.inKilocaloriesPerDay > 0 }
                    .maxByOrNull { it.time }
                    ?.let { ScalePoint(dateOf(it.time), it.time,
                        it.basalMetabolicRate.inKilocaloriesPerDay,
                        it.metadata.dataOrigin.packageName) }
            } else null

            ScaleState.Ready(
                ScaleSnapshot(weights, fat, bmr, LocalTime.now()),
                missingPermissions = !permissions.containsAll(requestedPermissions)
            )
        } catch (_: SecurityException) {
            ScaleState.NeedsPermission
        } catch (e: Exception) {
            ScaleState.Failed(e.message ?: "تعذر قراءة قياسات الجسم من Health Connect")
        }
    }
}

internal data class ScaleConnection(val state: ScaleState, val requestPermission: () -> Unit)

@Composable
internal fun rememberScaleConnection(): ScaleConnection {
    val context = LocalContext.current.applicationContext
    val owner = LocalLifecycleOwner.current
    var active by remember(owner) {
        mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    var epoch by remember { mutableIntStateOf(0) }
    var state by remember { mutableStateOf<ScaleState>(ScaleState.Loading) }
    val launcher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { epoch++ }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) { active = true; epoch++ }
            if (event == Lifecycle.Event.ON_STOP) active = false
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(epoch, active) {
        if (!active) return@LaunchedEffect
        while (coroutineContext.isActive) {
            val updated = withContext(Dispatchers.IO) { ScaleReader.load(context) }
            state = updated
            if (updated is ScaleState.Ready) withContext(Dispatchers.IO) {
                HealthSnapshotCache.saveScale(context, updated.data)
            }
            delay(90_000L)
        }
    }
    return ScaleConnection(state) { launcher.launch(ScaleReader.requestedPermissions) }
}

/** Source labels are informative, not verified device identities. */
internal fun scaleSourceLabel(pkg: String): String = when {
    pkg.contains("daxinhealth", ignoreCase = true) -> "ehealth scale"
    pkg.isBlank() -> "مصدر غير محدد"
    else -> pkg
}

@Composable
internal fun ScaleConnectionCard(state: ScaleState, requestPermission: () -> Unit) {
    InfoCard("قياسات الميزان — Health Connect") {
        when (state) {
            ScaleState.Loading -> Text("جاري فحص قياسات الجسم...")
            ScaleState.Unavailable -> Text("Health Connect غير متاح على هذا الجهاز.")
            ScaleState.UpdateNeeded -> Text("يجب تحديث Health Connect قبل قراءة قياسات الميزان.")
            ScaleState.NeedsPermission -> {
                Text("لتظهر قياسات الميزان تلقائيًا، اسمح لميزاني بقراءة الوزن ونسبة الدهون وBMR.")
                Button(onClick = requestPermission) { Text("السماح بقراءة قياسات الجسم") }
            }
            is ScaleState.Failed -> {
                Text("تعذر قراءة قياسات الميزان: ${state.message}")
                Hint("راجع أذونات ميزاني في Health Connect أو أعد فتح التطبيق.")
            }
            is ScaleState.Ready -> {
                val data = state.data
                if (!data.hasData) {
                    Text("الاتصال جاهز لكن لم تصل قياسات من Health Connect خلال آخر 30 يومًا.")
                    Hint("فعّل إرسال القياسات من ehealth scale، ثم اعمل قياسًا جديدًا عند وصولك للميزان.")
                } else {
                    val last = data.lastWeight
                    if (last != null) {
                        LabeledNumber("الوزن التلقائي", "${number(last.value)} كجم", "${last.day} • ${scaleSourceLabel(last.sourcePackage)}")
                    } else Text("الوزن: لم يصل")
                    data.bodyFat?.let {
                        Text("نسبة الدهون: ${number(it.value)}% — ${it.day} (${scaleSourceLabel(it.sourcePackage)})")
                    } ?: Text("نسبة الدهون: لم تصل")
                    data.bmrKcalPerDay?.let {
                        Text("BMR: ${number(it.value, 0)} سعرة/يوم — ${it.day} (${scaleSourceLabel(it.sourcePackage)})")
                    } ?: Text("BMR: لم يصل")
                    Hint("كل قراءة تظهر بتاريخها ومصدرها؛ قد تكون من أيام مختلفة. لا نكررها داخل القياسات اليدوية.")
                }
                if (state.missingPermissions) {
                    Hint("بعض أذونات قراءة قياسات الجسم لم تُمنح بعد.")
                    OutlinedButton(onClick = requestPermission) { Text("استكمال أذونات قياسات الجسم") }
                }
            }
        }
        HealthSnapshotCache.scaleSummary(LocalContext.current)?.let {
            Hint(it + " — نسخة محفوظة، وليست قراءة جديدة")
        }
        Hint("القراءة محلية فقط؛ البيانات اليدوية القديمة محفوظة، والمزامنة تتجدد عند فتح التطبيق.")
    }
}
