package com.example.mezany

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Reflow potentially destructive measurement actions and date controls on
 * narrow phones or at large system text sizes. All taps retain full labels.
 */
@Composable
internal fun MeasurementRecordActions(
    summary:String,
    canCompare:Boolean,
    onCompare:()->Unit,
    onDelete:()->Unit
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stacked=mobileLayout(maxWidth.value,LocalDensity.current.fontScale).stackedFoodInputs
        if(stacked) {
            Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Text(summary,modifier=Modifier.fillMaxWidth(),
                    style=MaterialTheme.typography.bodyMedium)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    if(canCompare) {
                        OutlinedButton(onClick=onCompare,modifier=Modifier.weight(1f)
                            .testTag("measure_compare")) { Text("قارن") }
                    }
                    OutlinedButton(onClick=onDelete,modifier=Modifier.weight(1f)
                        .testTag("measure_delete")) { Text("حذف") }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                Text(summary,modifier=Modifier.weight(1f),
                    style=MaterialTheme.typography.bodyMedium)
                if(canCompare)
                    TextButton(onClick=onCompare,
                        modifier=Modifier.testTag("measure_compare")){Text("قارن")}
                TextButton(onClick=onDelete,
                    modifier=Modifier.testTag("measure_delete")){Text("حذف")}
            }
        }
    }
}

@Composable
internal fun ReportMonthNavigation(
    month:String,onPrevious:()->Unit,onNext:()->Unit
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stacked=mobileLayout(maxWidth.value,LocalDensity.current.fontScale).stackedDayHeader
        if(stacked) {
            Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Text(month,style=MaterialTheme.typography.titleMedium,
                    fontWeight=FontWeight.SemiBold,
                    modifier=Modifier.fillMaxWidth().testTag("report_month"))
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick=onPrevious,modifier=Modifier.weight(1f)
                        .testTag("report_prev")){Text("شهر سابق")}
                    OutlinedButton(onClick=onNext,modifier=Modifier.weight(1f)
                        .testTag("report_next")){Text("التالي")}
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick=onPrevious,modifier=Modifier.testTag("report_prev")) {
                    Text("شهر سابق")
                }
                Text(month,modifier=Modifier.weight(1f).testTag("report_month"),
                    style=MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick=onNext,modifier=Modifier.testTag("report_next")) {
                    Text("التالي")
                }
            }
        }
    }
}
