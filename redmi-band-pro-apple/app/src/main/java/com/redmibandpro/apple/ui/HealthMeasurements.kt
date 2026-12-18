package com.redmibandpro.apple.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Activity
import com.composables.icons.lucide.Brain
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Droplets
import com.composables.icons.lucide.HeartPulse
import com.composables.icons.lucide.Lucide
import com.redmibandpro.apple.band.BandUiState
import com.redmibandpro.apple.data.ManualEntry
import java.time.LocalDate
import kotlin.math.roundToInt

internal fun manualAccent(kind: String): Color = when (kind) {
    "HEART_RATE" -> HeartRed
    "SPO2" -> OxygenTeal
    "STRESS" -> StressOrange
    "TEMPERATURE" -> MoveOrange
    "BLOOD_PRESSURE" -> HeartRed
    else -> OxygenTeal
}

internal fun manualIcon(kind: String): ImageVector = when (kind) {
    "HEART_RATE" -> Lucide.HeartPulse
    "SPO2" -> Lucide.Droplets
    "STRESS" -> Lucide.Brain
    else -> Lucide.Activity
}

internal fun manualRange(kind: String): String = when (kind) {
    "HEART_RATE" -> "Normal resting range: 60 to 100 bpm"
    "SPO2" -> "Normal range: 95 to 100%"
    "STRESS" -> "0 to 29 low, 30 to 59 medium, 60 to 100 high"
    else -> ""
}

internal fun manualNote(kind: String): String = when (kind) {
    "HEART_RATE" -> "One pulse check from the phone button or the band heart rate screen. A wellness reading, not a medical result."
    "SPO2" -> "Blood oxygen check made on the band. Wear the band snug on the wrist and keep still during the check."
    "STRESS" -> "Stress check made on the band. The score comes from heart-rate variability."
    else -> "On-demand reading sent by the band."
}

/** Status label and color for one manual reading. */
internal fun manualStatus(m: ManualEntry): Pair<String, Color> = when (m.kind) {
    "HEART_RATE" -> when {
        m.value < 60 -> "Low" to OxygenTeal
        m.value > 100 -> "High" to HeartRed
        else -> "Normal" to StepsGreen
    }
    "SPO2" -> if (m.value < 95) "Low" to MoveOrange else "Normal" to StepsGreen
    "STRESS" -> when {
        m.value < 30 -> "Low" to StepsGreen
        m.value < 60 -> "Medium" to MoveOrange
        else -> "High" to HeartRed
    }
    else -> "Reading" to OxygenTeal
}

internal fun shortKind(kind: String): String = when (kind) {
    "HEART_RATE" -> "Heart"
    "SPO2" -> "SpO₂"
    "STRESS" -> "Stress"
    else -> kind.lowercase().replace('_', ' ')
}

internal fun manualKey(m: ManualEntry): String = "${m.kind}-${m.time}"

/** One measurement row. Tap it to open the detail area below the row. */
@Composable
internal fun MeasurementRow(
    m: ManualEntry,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = manualAccent(m.kind)
    val icon = manualIcon(m.kind)
    val (status, statusColor) = manualStatus(m)
    HealthCard(modifier, onClick = onToggle) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IconBadge(icon, color, 36.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(manualTitle(m), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    Text(formatDateTime(m.time), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(manualValue(m), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = color)
                    Text(status, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = statusColor)
                }
                val chevronRot by animateFloatAsState(
                    targetValue = if (expanded) 90f else 0f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                    label = "measureChevron",
                )
                Icon(
                    Lucide.ChevronRight,
                    contentDescription = if (expanded) "Hide details" else "Show details",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp).graphicsLayer { rotationZ = chevronRot },
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(180)),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    StatTiles(
                        listOf(
                            Triple("Reading", manualValue(m), color),
                            Triple("Status", status, statusColor),
                        ),
                    )
                    val range = manualRange(m.kind)
                    if (range.isNotBlank()) {
                        Text(range, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(manualNote(m.kind), fontSize = 11.sp, lineHeight = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

private enum class MeasurePeriod(val label: String) {
    TODAY("Today"), WEEK("Week"), MONTH("Month"), ALL("All")
}

private const val MEASURE_PAGE_SIZE = 6

/** Full list of on-demand readings with period and kind filters, pages and row details. */
@Composable
internal fun MeasurementsDetail(state: BandUiState, onBack: () -> Unit) {
    val health = state.health
    val today = LocalDate.now()
    var period by remember { mutableStateOf(MeasurePeriod.WEEK) }
    var kind by remember { mutableStateOf("ALL") }
    var page by remember { mutableStateOf(0) }
    var expandedKey by remember { mutableStateOf<String?>(null) }
    val all = remember(health) { health.manual.filter { it.kind != "BLOOD_PRESSURE" }.sortedByDescending { it.time } }
    val startSec = when (period) {
        MeasurePeriod.TODAY -> dayStartSec(today)
        MeasurePeriod.WEEK -> dayStartSec(today.startOfWeek())
        MeasurePeriod.MONTH -> dayStartSec(today.withDayOfMonth(1))
        MeasurePeriod.ALL -> 0L
    }
    val endSec = nextDayStartSec(today)
    val filtered = all.filter { m ->
        (period == MeasurePeriod.ALL || (m.time >= startSec && m.time < endSec)) &&
            (kind == "ALL" || m.kind == kind)
    }
    val pages = ((filtered.size + MEASURE_PAGE_SIZE - 1) / MEASURE_PAGE_SIZE).coerceAtLeast(1)
    val safePage = page.coerceIn(0, pages - 1)
    val shown = filtered.drop(safePage * MEASURE_PAGE_SIZE).take(MEASURE_PAGE_SIZE)
    val kindsPresent = remember(all) { listOf("HEART_RATE", "SPO2", "STRESS").filter { k -> all.any { it.kind == k } } }

    DetailScaffold("Measurements", "All on-demand readings", OxygenTeal, Lucide.Activity, onBack) {
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(
                        Lucide.Activity, OxygenTeal, "Measurements",
                        if (all.isEmpty()) "On-demand readings" else "${all.size} reading${if (all.size == 1) "" else "s"} saved",
                    )
                    if (all.isEmpty()) {
                        EmptyState("No on-demand readings yet. Tap Measure heart rate on the Heart rate page. For SpO₂ and stress, start the check on the band, then sync.")
                    } else {
                        StatTiles(
                            listOf(
                                Triple("Total", all.size.toString(), OxygenTeal),
                                Triple("Today", all.count { it.time in dayStartSec(today) until endSec }.toString(), StepsGreen),
                                Triple("Latest", all.firstOrNull()?.let { formatDateTime(it.time) } ?: "–", MoveOrange),
                            ),
                        )
                    }
                }
            }
        }
        if (all.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChips(
                        listOf(
                            MeasurePeriod.TODAY to "Today",
                            MeasurePeriod.WEEK to "Week",
                            MeasurePeriod.MONTH to "Month",
                            MeasurePeriod.ALL to "All",
                        ),
                        period, OxygenTeal,
                    ) { period = it; page = 0; expandedKey = null }
                    if (kindsPresent.isNotEmpty()) {
                        ChoiceChips(
                            listOf("ALL" to "All") + kindsPresent.map { it to shortKind(it) },
                            kind, SleepIndigo,
                        ) { kind = it; page = 0; expandedKey = null }
                    }
                }
            }
            item {
                Column(
                    Modifier.fillMaxWidth().padding(top = 4.dp, start = 4.dp, end = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SectionTitle(
                        "History",
                        if (filtered.isEmpty()) "No readings for ${period.label.lowercase()}" + (if (kind != "ALL") " · ${shortKind(kind)}" else "")
                        else "${filtered.size} reading${if (filtered.size == 1) "" else "s"} · showing ${safePage * MEASURE_PAGE_SIZE + 1}–${safePage * MEASURE_PAGE_SIZE + shown.size}",
                    )
                    if (filtered.isNotEmpty() && kind != "ALL") {
                        val avg = filtered.map { it.value }.average().roundToInt()
                        Text(
                            "Average ${shortKind(kind)}: $avg",
                            fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = manualAccent(kind),
                        )
                    }
                }
            }
            if (shown.isEmpty()) {
                item {
                    HealthCard {
                        Column(Modifier.padding(18.dp)) {
                            EmptyState("No readings in this filter. Pick a wider period or another kind.")
                        }
                    }
                }
            } else {
                items(shown, key = { manualKey(it) }) { m ->
                    val key = manualKey(m)
                    Box(Modifier.animateItem()) {
                        MeasurementRow(m, expanded = expandedKey == key, onToggle = {
                            expandedKey = if (expandedKey == key) null else key
                        })
                    }
                }
            }
            if (pages > 1) {
                item {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedPill(
                            "Previous", { page = (safePage - 1).coerceAtLeast(0); expandedKey = null },
                            Modifier.weight(1f), enabled = safePage > 0,
                        )
                        Text(
                            "${safePage + 1} / $pages", fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedPill(
                            "Next", { page = (safePage + 1).coerceAtMost(pages - 1); expandedKey = null },
                            Modifier.weight(1f), enabled = safePage < pages - 1,
                        )
                    }
                }
            }
        }
    }
}
