package com.example.mezany

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period
import java.time.YearMonth
import java.time.LocalTime
import java.time.ZoneId
import kotlin.coroutines.coroutineContext

// Do not mix legacy manual activity kcal with Health Connect active kcal.
// Aggregate (not individual records) prevents duplicate step totals from data sources.
internal data class HealthDay(
    val steps: Long?,
    val activeKcal: Double?,
    val distanceMeters: Double?,
    val exerciseMinutes: Long?,
    val updatedAt: LocalTime
) {
    val hasData: Boolean get() = steps != null || activeKcal != null ||
        distanceMeters != null || exerciseMinutes != null
}

internal sealed interface HealthUiState {
    data object Loading : HealthUiState
    data object Unavailable : HealthUiState
    data object UpdateNeeded : HealthUiState
    data object NeedsPermission : HealthUiState
    data class Ready(val day: HealthDay, val incompletePermissions: Boolean) : HealthUiState
    data class Failed(val detail: String) : HealthUiState
}


/** Sparse daily totals: a missing metric is unknown, not a measured zero. */
internal data class HealthMonthDay(
    val date: LocalDate,
    val steps: Long?,
    val activeKcal: Double?,
    val distanceMeters: Double?,
    val exerciseMinutes: Long?
) {
    val hasData: Boolean get() = steps != null || activeKcal != null ||
        distanceMeters != null || exerciseMinutes != null
}

internal sealed interface HealthMonthState {
    data object Loading : HealthMonthState
    data object Unavailable : HealthMonthState
    data object UpdateNeeded : HealthMonthState
    data object NeedsPermission : HealthMonthState
    data class Ready(val days: List<HealthMonthDay>, val incompletePermissions: Boolean) : HealthMonthState
    data class Failed(val detail: String) : HealthMonthState
}

internal object HealthReader {
    private val stepsPermission = HealthPermission.getReadPermission(StepsRecord::class)
    private val kcalPermission = HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class)
    private val distancePermission = HealthPermission.getReadPermission(DistanceRecord::class)
    private val exercisePermission = HealthPermission.getReadPermission(ExerciseSessionRecord::class)

    val requestedPermissions: Set<String> = setOf(
        stepsPermission, kcalPermission, distancePermission, exercisePermission
    )

    suspend fun load(context: Context, date: String): HealthUiState {
        return try {
            when (HealthConnectClient.getSdkStatus(context)) {
                HealthConnectClient.SDK_UNAVAILABLE -> return HealthUiState.Unavailable
                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> return HealthUiState.UpdateNeeded
            }
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            if (granted.intersect(requestedPermissions).isEmpty()) return HealthUiState.NeedsPermission
            val start = LocalDate.parse(date).atStartOfDay(ZoneId.systemDefault()).toInstant()
            val endOfDay = LocalDate.parse(date).plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant()
            val end = minOf(endOfDay, Instant.now())
            if (!end.isAfter(start)) {
                return HealthUiState.Ready(HealthDay(null, null, null, null, LocalTime.now()),
                    !granted.containsAll(requestedPermissions))
            }
            val metrics = mutableSetOf<AggregateMetric<*>>()
            if (stepsPermission in granted) metrics.add(StepsRecord.COUNT_TOTAL)
            if (kcalPermission in granted) metrics.add(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)
            if (distancePermission in granted) metrics.add(DistanceRecord.DISTANCE_TOTAL)
            if (exercisePermission in granted) metrics.add(ExerciseSessionRecord.EXERCISE_DURATION_TOTAL)
            // A single aggregate uses Health Connect's origin de-duplication/prioritization.
            val totals = client.aggregate(AggregateRequest(
                metrics = metrics,
                timeRangeFilter = TimeRangeFilter.between(start, end)
            ))
            HealthUiState.Ready(
                HealthDay(
                    steps = if (stepsPermission in granted) totals[StepsRecord.COUNT_TOTAL] else null,
                    activeKcal = if (kcalPermission in granted)
                        totals[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories else null,
                    distanceMeters = if (distancePermission in granted)
                        totals[DistanceRecord.DISTANCE_TOTAL]?.inMeters else null,
                    exerciseMinutes = if (exercisePermission in granted)
                        totals[ExerciseSessionRecord.EXERCISE_DURATION_TOTAL]?.toMinutes() else null,
                    updatedAt = LocalTime.now()
                ),
                incompletePermissions = !granted.containsAll(requestedPermissions)
            )
        } catch (_: SecurityException) {
            HealthUiState.NeedsPermission
        } catch (e: Exception) {
            HealthUiState.Failed(e.message ?: "تعذر قراءة بيانات النشاط")
        }
    }

    /** Group by local calendar day (not 24-hour intervals) to handle daylight saving time. */
    suspend fun loadMonth(context: Context, month: YearMonth): HealthMonthState {
        return try {
            when (HealthConnectClient.getSdkStatus(context)) {
                HealthConnectClient.SDK_UNAVAILABLE -> return HealthMonthState.Unavailable
                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> return HealthMonthState.UpdateNeeded
            }
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            if (granted.intersect(requestedPermissions).isEmpty()) {
                return HealthMonthState.NeedsPermission
            }
            val start = month.atDay(1).atStartOfDay()
            val end = minOf(month.plusMonths(1).atDay(1).atStartOfDay(), LocalDateTime.now())
            if (!end.isAfter(start)) {
                return HealthMonthState.Ready(emptyList(), !granted.containsAll(requestedPermissions))
            }
            val metrics = mutableSetOf<AggregateMetric<*>>()
            if (stepsPermission in granted) metrics.add(StepsRecord.COUNT_TOTAL)
            if (kcalPermission in granted) metrics.add(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)
            if (distancePermission in granted) metrics.add(DistanceRecord.DISTANCE_TOTAL)
            if (exercisePermission in granted) metrics.add(ExerciseSessionRecord.EXERCISE_DURATION_TOTAL)
            // This is a live read of Health Connect, not a second local activity ledger.
            // Period buckets use LocalDateTime; Instant is not supported by this API.
            val buckets = client.aggregateGroupByPeriod(
                AggregateGroupByPeriodRequest(
                    metrics = metrics,
                    timeRangeFilter = TimeRangeFilter.between(start, end),
                    timeRangeSlicer = Period.ofDays(1)
                )
            )
            val days = buckets.map { bucket ->
                HealthMonthDay(
                    date = bucket.startTime.toLocalDate(),
                    steps = if (stepsPermission in granted) bucket.result[StepsRecord.COUNT_TOTAL] else null,
                    activeKcal = if (kcalPermission in granted)
                        bucket.result[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories else null,
                    distanceMeters = if (distancePermission in granted)
                        bucket.result[DistanceRecord.DISTANCE_TOTAL]?.inMeters else null,
                    exerciseMinutes = if (exercisePermission in granted)
                        bucket.result[ExerciseSessionRecord.EXERCISE_DURATION_TOTAL]?.toMinutes() else null
                )
            }
            HealthMonthState.Ready(days, !granted.containsAll(requestedPermissions))
        } catch (_: SecurityException) {
            HealthMonthState.NeedsPermission
        } catch (e: Exception) {
            HealthMonthState.Failed(e.message ?: "تعذر قراءة التقرير الشهري من Health Connect")
        }
    }
}

internal data class HealthConnection(
    val status: HealthUiState,
    val askPermission: () -> Unit
)

@Composable
internal fun rememberHealthConnection(day: String): HealthConnection {
    val context = LocalContext.current.applicationContext
    val owner = LocalLifecycleOwner.current
    var active by remember(owner) {
        mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    var epoch by remember { mutableIntStateOf(0) }
    var status by remember(day) { mutableStateOf<HealthUiState>(HealthUiState.Loading) }
    val permissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { epoch++ }

    // Refresh on return from CardoO/Health Connect and every 90 seconds while app is visible.
    // Not a background sync: Health Connect background access is a separate opt-in capability.
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) { active = true; epoch++ }
            if (event == Lifecycle.Event.ON_STOP) active = false
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(day, epoch, active) {
        if (!active) return@LaunchedEffect
        while (coroutineContext.isActive) {
            status = withContext(Dispatchers.IO) { HealthReader.load(context, day) }
            delay(90_000L)
        }
    }
    return HealthConnection(status) {
        permissionLauncher.launch(HealthReader.requestedPermissions)
    }
}


/** Screen-scoped refresh: no background permission or database writes. */
@Composable
internal fun rememberHealthMonth(month: YearMonth): HealthMonthState {
    val context = LocalContext.current.applicationContext
    var state by remember(month) { mutableStateOf<HealthMonthState>(HealthMonthState.Loading) }
    LaunchedEffect(month) {
        while (coroutineContext.isActive) {
            state = withContext(Dispatchers.IO) { HealthReader.loadMonth(context, month) }
            delay(90_000L)
        }
    }
    return state
}

@Composable
internal fun HealthConnectionCard(state: HealthUiState, askPermission: () -> Unit) {
    InfoCard("ربط الساعة التلقائي — Health Connect") {
        when (state) {
            HealthUiState.Loading -> Text("جاري قراءة بيانات النشاط تلقائيًا...")
            HealthUiState.Unavailable -> Text("Health Connect غير مدعوم على الجهاز الحالي.")
            HealthUiState.UpdateNeeded -> Text("Health Connect يحتاج تثبيتًا أو تحديثًا على هذا الجهاز.")
            HealthUiState.NeedsPermission -> {
                Text("اسمح لميزاني بقراءة بيانات نشاطك مرة واحدة؛ بعد ذلك تتم القراءة تلقائيًا.")
                Button(onClick = askPermission) { Text("السماح بقراءة نشاط الساعة") }
            }
            is HealthUiState.Failed -> Text("لم تكتمل قراءة بيانات الساعة: ${state.detail}")
            is HealthUiState.Ready -> {
                val data = state.day
                if (data.hasData) {
                    LabeledNumber("الخطوات", data.steps?.toString() ?: "لم تصل")
                    Text("المسافة: ${data.distanceMeters?.let { number(it / 1000, 2) + " كم" } ?: "لم تصل"}")
                    Text("سعرات النشاط: ${data.activeKcal?.let { number(it, 0) + " سعرة" } ?: "لم تصل"}")
                    Text("مدة التمارين: ${data.exerciseMinutes?.let { "$it دقيقة" } ?: "لم تصل"}")
                    Hint("آخر قراءة: ${data.updatedAt.withNano(0)} — من Health Connect، وليس من تقديرات الإدخال اليدوي.")
                } else {
                    Text("الاتصال متاح، لكن لم تصل بيانات نشاط لهذا التاريخ بعد.")
                }
                if (state.incompletePermissions) {
                    Hint("بعض أنواع النشاط غير مسموح بقراءتها بعد.")
                    OutlinedButton(onClick = askPermission) { Text("استكمال أذونات النشاط") }
                }
            }
        }
        Hint("يتم التحديث تلقائيًا عند فتح التطبيق والرجوع إليه وأثناء استخدامه. لن نكرر حساب السعرات المسجلة من الساعة.")
    }
}
