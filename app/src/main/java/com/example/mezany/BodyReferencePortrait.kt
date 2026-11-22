package com.example.mezany

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * User-selected visual reference only. The images supplied by the user are
 * bundled in drawable-nodpi, never fetched from a remote host. No gender is
 * inferred from health, nationality, body measurements or photo analysis.
 */
internal object BodyReferenceChoice {
    const val KEY="body_reference_model"
    const val CHANGE_KEY="body_reference_change_enabled"
    const val MALE="male"
    const val FEMALE="female"

    fun normalize(value:String?):String?=when(value) {
        MALE, FEMALE -> value
        else -> null
    }

    fun imageFor(value:String?):Int?=when(normalize(value)) {
        MALE -> R.drawable.body_reference_male
        FEMALE -> R.drawable.body_reference_female
        else -> null
    }
}

/**
 * A front-facing image, NOT a rotatable 3D body, a representation of the user's
 * own anatomy, or a prediction of regional fat or muscle measurements.
 */
@Composable
internal fun BodyReferencePortrait(
    choice:String?,
    onChoice:(String?)->Unit,
    visualChange:BodyVisualChange?=null,
    changeEnabled:Boolean=true,
    onChangeEnabled:(Boolean)->Unit={}
) {
    val active=BodyReferenceChoice.normalize(choice)
    Card(
        modifier=Modifier.fillMaxWidth().testTag("body_reference_card"),
        shape=RoundedCornerShape(22.dp),
        colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier=Modifier.fillMaxWidth().padding(14.dp),
            horizontalAlignment=Alignment.CenterHorizontally,
            verticalArrangement=Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "نموذج الجسم",
                fontWeight=FontWeight.Bold,
                style=MaterialTheme.typography.titleLarge,
                color=MaterialTheme.colorScheme.primary
            )
            Text(
                "اختار النوع لعرض النموذج المرجعي",
                style=MaterialTheme.typography.bodyMedium,
                textAlign=TextAlign.Center
            )
            Row(
                modifier=Modifier.fillMaxWidth(),
                horizontalArrangement=Arrangement.spacedBy(10.dp),
                verticalAlignment=Alignment.CenterVertically
            ) {
                FilterChip(
                    selected=active==BodyReferenceChoice.MALE,
                    onClick={onChoice(BodyReferenceChoice.MALE)},
                    label={Text("ذكر")},
                    modifier=Modifier.weight(1f).testTag("body_reference_male_choice")
                )
                FilterChip(
                    selected=active==BodyReferenceChoice.FEMALE,
                    onClick={onChoice(BodyReferenceChoice.FEMALE)},
                    label={Text("أنثى")},
                    modifier=Modifier.weight(1f).testTag("body_reference_female_choice")
                )
            }
            if(active==null) {
                Surface(
                    modifier=Modifier.fillMaxWidth().testTag("body_reference_unselected"),
                    shape=RoundedCornerShape(18.dp),
                    color=MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        "مفيش نموذج محدد. اختار ذكر أو أنثى علشان يظهر النموذج.",
                        modifier=Modifier.padding(16.dp),
                        style=MaterialTheme.typography.bodyMedium,
                        textAlign=TextAlign.Center
                    )
                }
            } else {
                val picture=BodyReferenceChoice.imageFor(active)!!
                // Maintain the original 3:4 image aspect ratio. Limit the height
                // on compact phones and avoid cropping hands, head or feet.
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val photoHeight=(maxWidth* (4f/3f)).coerceAtMost(480.dp)
                    Box(
                        modifier=Modifier.fillMaxWidth().height(photoHeight)
                            .clip(RoundedCornerShape(18.dp))
                            .testTag("body_reference_picture"),
                        contentAlignment=Alignment.Center
                    ) {
                        if(changeEnabled && visualChange?.hasVisibleDifference==true) {
                            BodyWarpedReferenceImage(
                                pictureRes=picture,
                                difference=visualChange
                            )
                        } else {
                            Image(
                                painter=painterResource(picture),
                                contentDescription=translateUi(
                                    if(active==BodyReferenceChoice.MALE)
                                        "نموذج رجل مرجعي من الأمام"
                                    else "نموذج امرأة مرجعي من الأمام",
                                    LocalMezanyLanguage.current
                                ),
                                modifier=Modifier.fillMaxWidth().height(photoHeight),
                                contentScale=ContentScale.Fit
                            )
                        }
                    }
                }
                if(visualChange?.hasComparableMeasurements==true) {
                    Surface(
                        modifier=Modifier.fillMaxWidth().testTag("body_visual_comparison_card"),
                        color=MaterialTheme.colorScheme.surfaceVariant,
                        shape=RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier=Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement=Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier=Modifier.fillMaxWidth(),
                                horizontalArrangement=Arrangement.spacedBy(10.dp),
                                verticalAlignment=Alignment.CenterVertically
                            ) {
                                Text(
                                    "عرض التغير التقريبي حسب القياسات",
                                    modifier=Modifier.weight(1f),
                                    style=MaterialTheme.typography.bodyMedium
                                )
                                Switch(
                                    checked=changeEnabled,
                                    onCheckedChange=onChangeEnabled,
                                    modifier=Modifier.testTag("body_visual_change_toggle")
                                )
                            }
                            visualChange.weightDeltaKg?.let {
                                Text(
                                    "فرق الوزن بين القراءتين: ${number(it,1)} كجم",
                                    style=MaterialTheme.typography.bodySmall
                                )
                            }
                            visualChange.weightDates?.let {
                                Text("فترة الوزن: $it",style=MaterialTheme.typography.labelSmall)
                            }
                            visualChange.perimeterDates?.let {
                                Text("فترة المحيطات: $it",style=MaterialTheme.typography.labelSmall)
                            }
                            Text(
                                "الفرق البصري تقديري ومحدود، مقارنة بأول قياس محفوظ، وليس شكل جسمك الحقيقي أو خريطة الدهون.",
                                color=MaterialTheme.colorScheme.onSurfaceVariant,
                                style=MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                } else {
                    Text(
                        "التغيير البصري يحتاج قياسين بتاريخين مختلفين. قراءة واحدة أو نسبة الدهون الكلية لا تحدد شكل مناطق الجسم.",
                        modifier=Modifier.fillMaxWidth().testTag("body_visual_no_comparison"),
                        style=MaterialTheme.typography.bodySmall,
                        color=MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick={onChoice(null)},
                    modifier=Modifier.fillMaxWidth().testTag("body_reference_clear")
                ) { Text("عدم تحديد نموذج") }
            }
            Text(
                "الصورة مرجع شكلي فقط، مش صورة جسمك الحقيقي ولا قياس لمكان الدهون أو حجم العضلات. اختيارك اختياري ومحفوظ على جهازك.",
                style=MaterialTheme.typography.bodySmall,
                color=MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign=TextAlign.Center
            )
        }
    }
}
