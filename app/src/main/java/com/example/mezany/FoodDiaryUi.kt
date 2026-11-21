package com.example.mezany

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalDate

/**
 * The day is owned by the parent activity: choosing a meal date also updates
 * the day shown on Home. This navigator never changes meals or SQLite itself.
 */
@Composable
internal fun FoodDateNavigator(
    day: String,
    latestMealDate: String?,
    onDate: (String) -> Unit,
    today: String = LocalDate.now().toString()
) {
    Card(
        modifier = Modifier.fillMaxWidth().testTag("food_date_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "تاريخ الوجبات",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        day,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.testTag("food_selected_day")
                    )
                }
                // Keep the badge short at 320dp and with large system text.
                Text(
                    if (day == today) "اليوم" else "يوم سابق",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onDate(LocalDate.parse(day).minusDays(1).toString()) },
                    modifier = Modifier.weight(1f).testTag("food_day_previous"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("‹ السابق",maxLines=1,overflow=TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { onDate(LocalDate.parse(day).plusDays(1).toString()) },
                    modifier = Modifier.weight(1f).testTag("food_day_next"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("التالي ›",maxLines=1,overflow=TextOverflow.Ellipsis)
                }
            }
            if (day != today) {
                TextButton(
                    onClick = { onDate(today) },
                    modifier = Modifier.fillMaxWidth().testTag("food_day_today")
                ) { Text("العودة لليوم") }
            }
            if (latestMealDate != null && latestMealDate != day) {
                FilledTonalButton(
                    onClick = { onDate(latestMealDate) },
                    modifier = Modifier.fillMaxWidth().testTag("food_last_meal_day")
                ) {
                    Text("آخر يوم مسجل",maxLines=2)
                    Text(" · $latestMealDate")
                }
            }
        }
    }
}

@Composable
private fun FoodDiaryMetric(
    label: String,
    value: String,
    unit: String,
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(modifier = modifier,shape = RoundedCornerShape(16.dp),color = tint) {
        Column(Modifier.padding(14.dp),verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label,style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value,style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,color = MaterialTheme.colorScheme.onSurface)
            Text(unit,style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Stacks metrics at 320dp or when font scale is enlarged. */
@Composable
internal fun FoodDiarySummary(kcal: Double,protein: Double) {
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
        val compact = maxWidth < 380.dp ||
            androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.3f
        if (compact) {
            Column(Modifier.fillMaxWidth(),verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FoodDiaryMetric("السعرات المسجلة",number(kcal,0),"سعرة",
                    MaterialTheme.colorScheme.primaryContainer,Modifier.fillMaxWidth())
                FoodDiaryMetric("البروتين",number(protein),"جم",
                    MaterialTheme.colorScheme.secondaryContainer,Modifier.fillMaxWidth())
            }
        } else {
            Row(Modifier.fillMaxWidth(),horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FoodDiaryMetric("السعرات المسجلة",number(kcal,0),"سعرة",
                    MaterialTheme.colorScheme.primaryContainer,Modifier.weight(1f))
                FoodDiaryMetric("البروتين",number(protein),"جم",
                    MaterialTheme.colorScheme.secondaryContainer,Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun FoodDiaryEmpty(onAddMeal: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("لا توجد وجبات للتاريخ المختار",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold)
            Text(
                "الوجبات القديمة بتظهر لما تختار تاريخ تسجيلها. تقدر ترجع لآخر يوم مسجل من الزر اللي فوق.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onAddMeal,
                modifier = Modifier.fillMaxWidth().testTag("food_empty_add")
            ) { Text("+ وجبة") }
        }
    }
}
