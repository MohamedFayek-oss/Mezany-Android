package com.example.mezany

import android.content.Context
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period
import java.time.YearMonth
import kotlin.coroutines.coroutineContext

/** Live grouped aggregates only. Health Connect resolves source priority for steps.
 * Missing metrics remain null: missing data is never represented as zero activity.
 */
internal data class HealthMonthSummary(
    val from: LocalDate,
    val through: LocalDate,
    val daysWithRecords: Int,
    val steps: Long?,
    val activeKcal: Double?,
    val distanceMeters: Double?,
    val exerciseMinutes: Long?
)

internal sealed interface HealthMonthUiState {
    data object Loading : HealthMonthUiState
    data object Unavailable : HealthMonthUiState
    data object NeedsPermission : HealthMonthUiState
    data object OutOfRange : HealthMonthUiState
    data class Ready(val summary: HealthMonthSummary, val incompletePermissions: Boolean) : HealthMonthUiState
    data class Failed(val detail: String) : HealthMonthUiState
}

internal object HealthMonthReader {
    suspend fun load(context: Context, month: YearMonth): HealthMonthUiState {
        try {
            if (HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) {
                return HealthMonthUiState.Unavailable
            }
            val client = HealthConnectClient.getOrCreate(context)
            val permissions = client.permissionController.getGrantedPermissions()
            val steps = HealthPermission.getReadPermission(StepsRecord::class)
            val calories = HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class)
            val distance = HealthPermission.getReadPermission(DistanceRecord::class)
            val exercise = HealthPermission.getReadPermission(ExerciseSessionRecord::class)
            val expected = setOf(steps, calories, distance, exercise)
            if (permissions.intersect(expected).isEmpty()) return HealthMonthUiState.NeedsPermission

            // Conservative recent window; no READ_HEALTH_DATA_HISTORY permission requested.
            val today = LocalDate.now()
            val window = HealthMonthRange.available(month, today)
                ?: return HealthMonthUiState.OutOfRange
            val first = window.from
            val last = window.through
            val start = first.atStartOfDay()
            val end = if (last == today) LocalDateTime.now() else last.plusDays(1).atStartOfDay()
            if (!end.isAfter(start)) return HealthMonthUiState.OutOfRange

            val metrics = mutableSetOf<AggregateMetric<*>>()
            if (steps in permissions) metrics.add(StepsRecord.COUNT_TOTAL)
            if (calories in permissions) metrics.add(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)
            if (distance in permissions) metrics.add(DistanceRecord.DISTANCE_TOTAL)
            if (exercise in permissions) metrics.add(ExerciseSessionRecord.EXERCISE_DURATION_TOTAL)
            val rows = client.aggregateGroupByPeriod(
                AggregateGroupByPeriodRequest(
                    metrics = metrics,
                    timeRangeFilter = TimeRangeFilter.between(start, end),
                    timeRangeSlicer = Period.ofDays(1)
                )
            )

            val stepValues = rows.mapNotNull { it.result[StepsRecord.COUNT_TOTAL] }
            val calorieValues = rows.mapNotNull { it.result[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories }
            val distanceValues = rows.mapNotNull { it.result[DistanceRecord.DISTANCE_TOTAL]?.inMeters }
            val exerciseValues = rows.mapNotNull { it.result[ExerciseSessionRecord.EXERCISE_DURATION_TOTAL] }
            return HealthMonthUiState.Ready(
                HealthMonthSummary(
                    from = first,
                    through = last,
                    daysWithRecords = rows.count { row ->
                        row.result[StepsRecord.COUNT_TOTAL] != null ||
                        row.result[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL] != null ||
                        row.result[DistanceRecord.DISTANCE_TOTAL] != null ||
                        row.result[ExerciseSessionRecord.EXERCISE_DURATION_TOTAL] != null
                    },
                    steps = stepValues.takeIf { it.isNotEmpty() }?.sum(),
                    activeKcal = calorieValues.takeIf { it.isNotEmpty() }?.sum(),
                    distanceMeters = distanceValues.takeIf { it.isNotEmpty() }?.sum(),
                    exerciseMinutes = exerciseValues.takeIf { it.isNotEmpty() }?.sumOf { it.toMinutes() }
                ),
                incompletePermissions = !permissions.containsAll(expected)
            )
        } catch (_: SecurityException) {
            return HealthMonthUiState.NeedsPermission
        } catch (error: Exception) {
            return HealthMonthUiState.Failed(error.message ?: "تعذر تجميع بيانات الشهر")
        }
    }
}

@Composable
internal fun rememberHealthMonth(month: String): HealthMonthUiState {
    val context = LocalContext.current.applicationContext
    val owner = LocalLifecycleOwner.current
    var active by remember(owner) {
        mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    var refresh by remember { mutableIntStateOf(0) }
    var state by remember(month) { mutableStateOf<HealthMonthUiState>(HealthMonthUiState.Loading) }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) { active = true; refresh++ }
            if (event == Lifecycle.Event.ON_STOP) active = false
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(month, refresh, active) {
        if (!active) return@LaunchedEffect
        while (coroutineContext.isActive) {
            val selected = runCatching { YearMonth.parse(month) }.getOrElse { YearMonth.now() }
            state = withContext(Dispatchers.IO) { HealthMonthReader.load(context, selected) }
            delay(90_000L)
        }
    }
    return state
}
