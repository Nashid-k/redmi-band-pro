package com.redmibandpro.apple.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Activity
import com.composables.icons.lucide.Brain
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Droplets
import com.composables.icons.lucide.Flame
import com.composables.icons.lucide.Footprints
import com.composables.icons.lucide.HeartPulse
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Moon
import com.composables.icons.lucide.PersonStanding
import com.composables.icons.lucide.Sparkles
import club.touchtech.openmemeband.protocol.activity.SleepStage
import com.redmibandpro.apple.band.BandUiState
import com.redmibandpro.apple.data.HealthInsights
import com.redmibandpro.apple.data.ProfileStore
import com.redmibandpro.apple.data.SleepEntry
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

// ---------------------------------------------------------------- shared helpers

private fun periodAvg(days: List<com.redmibandpro.apple.data.DayMetrics?>, pick: (com.redmibandpro.apple.data.DayMetrics) -> Int?): Int? =
    days.filterNotNull().mapNotNull(pick).takeIf { it.isNotEmpty() }?.average()?.roundToInt()

private fun periodSum(days: List<com.redmibandpro.apple.data.DayMetrics?>, pick: (com.redmibandpro.apple.data.DayMetrics) -> Int?): Int =
    days.filterNotNull().mapNotNull(pick).sum()

private val dayFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())

private fun row(label: String, value: String?): Pair<String, String> = label to (value ?: "–")

private fun trendSelectionRows(trendSel: TrendSelection, days: List<com.redmibandpro.apple.data.DayMetrics?>, nights: List<Pair<LocalDate, SleepEntry?>>): List<Pair<String, String>> {
    val day = trendSel.index?.let { days.getOrNull(it) }
    val night = trendSel.index?.let { nights.getOrNull(it)?.second }
    val p = trendSel.point
    return when (trendSel.metric) {
        "steps" -> listOf(
            "Steps" to (day?.totalSteps?.toString() ?: "–"),
            "Active kcal" to (day?.totalActiveKcal?.toString() ?: "–"),
        )
        "calories" -> listOf(
            "Active kcal" to (day?.totalActiveKcal?.toString() ?: "–"),
            "Total kcal" to (day?.totalKcal?.toString() ?: "–"),
        )
        "hr" -> if (p != null) {
            listOf("Heart rate" to "${p.second.roundToInt()} bpm")
        } else {
            listOf("Average" to (day?.avgHr?.let { "$it bpm" } ?: "–"))
        }
        "spo2" -> if (p != null) {
            listOf("SpO₂" to "${p.second.roundToInt()}%")
        } else {
            listOf("Representative" to (day?.let { if (it != null) "$it%" else "–" } ?: "–"))
        }
        "stress" -> listOf("Stress" to (p?.second?.roundToInt()?.toString() ?: "–"))
        else -> listOf("Asleep" to (night?.let { formatDuration(it.asleepMin) } ?: "–"))
    }
}

@Composable
private fun MeasureAction(
    label: String,
    busyLabel: String,
    busy: Boolean,
    enabled: Boolean,
    note: String,
    color: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    HealthCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onClick,
                enabled = enabled && !busy,
                interactionSource = interaction,
                modifier = Modifier.fillMaxWidth().height(46.dp).pressScale(interaction, if (enabled && !busy) 0.96f else 1f),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = color),
            ) { Text(if (busy) busyLabel else label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp) }
            Text(note, fontSize = 12.sp, lineHeight = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ---------------------------------------------------------------- Steps

@Composable
internal fun PeriodStepsDetail(state: BandUiState, onBack: () -> Unit) {
    val health = state.health
    val context = LocalContext.current
    val heightCm = remember { ProfileStore(context).profile().heightCm }
    var range by remember { mutableStateOf(Range.DAY) }
    var anchor by remember { mutableStateOf(LocalDate.now()) }
    var selectedBar by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(range, anchor) { selectedBar = null }
    val dates = periodDates(range, anchor)
    val days = dates.map { health.day(it) }
    val nonNull = days.filterNotNull()
    val anchorDay = health.day(anchor)
    val total = nonNull.sumOf { it.totalSteps }
    val avg = if (nonNull.isNotEmpty()) total / nonNull.size else 0
    val distanceEstimated = nonNull.any { it.distanceIsEstimated }
    val heroValue = if (range == Range.DAY) anchorDay?.totalSteps ?: 0 else total
    val goal = GOAL_STEPS.toFloat() * dates.size.coerceAtLeast(1)
    val hasData: (LocalDate) -> Boolean = { d -> (health.day(d)?.totalSteps ?: 0) > 0 }
    DetailScaffold("Steps", "Movement by day, week and month", StepsGreen, Lucide.Footprints, onBack) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HeroCard(
                    StepsGreen, Lucide.Footprints, periodLabel(range, anchor), heroValue.toString(), "steps",
                    progress = heroValue / goal, ringLabel = "${(heroValue * 100f / goal).roundToInt()}%",
                )
                PeriodSelector(range, anchor, StepsGreen, hasData, { range = it }, { anchor = it })
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.Footprints, StepsGreen, "Steps", periodLabel(range, anchor))
                    val values = days.map { it?.totalSteps?.toFloat() }
                    if (values.any { (it ?: 0f) > 0f }) {
                        BarChart(
                            values, periodLabels(dates, range), StepsGreen,
                            Modifier.fillMaxWidth().height(160.dp), goal = GOAL_STEPS.toFloat(),
                            valueLabel = if (range == Range.WEEK) ({ compactNumber(it.roundToInt()) }) else null,
                            onSelect = { selectedBar = it },
                        )
                    } else EmptyState("No step data for this period.")
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.Activity, StepsGreen, "Summary", periodLabel(range, anchor))
                    if (nonNull.isEmpty()) EmptyState("No data for this period yet.")
                    else StatGrid(listOf(
                        Triple("Total steps", total.toString(), StepsGreen),
                        Triple("Average / day", avg.toString(), StepsGreen),
                        Triple(if (distanceEstimated) "Distance (est.)" else "Distance", formatDistance(nonNull.sumOf { it.distanceMeters(heightCm) }), StepsGreen),
                        Triple("Active kcal", periodSum(days) { it.totalActiveKcal }.toString(), MoveOrange),
                        Triple("Total kcal", nonNull.mapNotNull { it.totalKcal }.takeIf { it.isNotEmpty() }?.sum()?.toString() ?: "–", HeartRed),
                        Triple("Standing", periodAvg(days) { it.standingHours }?.let { "$it h" } ?: "–", OxygenTeal),
                    ))
                }
            }
        }
        if (anchorDay != null && anchorDay.standingMask != null) {
            item {
                HealthCard {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CardHeader(Lucide.PersonStanding, OxygenTeal, "Standing hours", periodLabel(Range.DAY, anchor))
                        StandingTimeline(anchorDay)
                    }
                }
            }
        }
        item { SectionTitle("Daily history", "Last 30 days") }
        val history = lastDays(health, 30).filterNotNull().reversed()
        if (history.isEmpty()) item { EmptyState("Daily totals appear after a sync.") }
        items(history, key = { it.date }) { d ->
            HealthCard(Modifier.animateItem()) {
                Row(Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            runCatching { LocalDate.parse(d.date).format(dayFmt) }.getOrDefault(d.date),
                            fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text("${formatDistance(d.distanceMeters(heightCm))}${if (d.distanceIsEstimated) " (est.)" else ""}  ·  ${d.totalActiveKcal} kcal", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("${d.totalSteps}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = StepsGreen)
                }
            }
        }
    }
    val stepSel = selectedBar?.takeIf { it in dates.indices }
    if (stepSel != null) {
        val d = dates[stepSel]
        val day = days.getOrNull(stepSel)
        ChartDetailDialog(
            title = "Steps · ${d.format(dayFmt)}",
            subtitle = periodLabel(range, anchor),
            rows = buildList {
                add(row("Steps", day?.totalSteps?.toString()))
                add(row("Distance", day?.let { formatDistance(it.distanceMeters(heightCm)) + if (it.distanceIsEstimated) " (est.)" else "" }))
                add(row("Active kcal", day?.totalActiveKcal?.toString()))
                add(row("Total kcal", day?.totalKcal?.toString()))
                add(row("Standing", day?.standingHours?.let { "$it h" }))
                val samples = day?.minutes?.count { it.steps != null } ?: 0
                if (samples > 0) add("Minute samples" to samples.toString())
            },
            onDismiss = { selectedBar = null },
        )
    }
}

// ---------------------------------------------------------------- Calories

@Composable
internal fun PeriodCaloriesDetail(state: BandUiState, onBack: () -> Unit) {
    val health = state.health
    val context = LocalContext.current
    val heightCm = remember { ProfileStore(context).profile().heightCm }
    var range by remember { mutableStateOf(Range.DAY) }
    var anchor by remember { mutableStateOf(LocalDate.now()) }
    var selectedBar by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(range, anchor) { selectedBar = null }
    val dates = periodDates(range, anchor)
    val days = dates.map { health.day(it) }
    val nonNull = days.filterNotNull()
    val anchorDay = health.day(anchor)
    val total = nonNull.sumOf { it.totalActiveKcal }
    val heroValue = if (range == Range.DAY) anchorDay?.totalActiveKcal ?: 0 else total
    val distanceEstimated = nonNull.any { it.distanceIsEstimated }
    val goal = GOAL_KCAL.toFloat() * dates.size.coerceAtLeast(1)
    val hasData: (LocalDate) -> Boolean = { d -> (health.day(d)?.totalActiveKcal ?: 0) > 0 }
    DetailScaffold("Calories", "Active and total energy", MoveOrange, Lucide.Flame, onBack) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HeroCard(
                    MoveOrange, Lucide.Flame, periodLabel(range, anchor), heroValue.toString(), "kcal",
                    progress = heroValue / goal, ringLabel = "${(heroValue * 100f / goal).roundToInt()}%",
                )
                PeriodSelector(range, anchor, MoveOrange, hasData, { range = it }, { anchor = it })
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.Flame, MoveOrange, "Active calories", periodLabel(range, anchor))
                    val values = days.map { it?.totalActiveKcal?.toFloat() }
                    if (values.any { (it ?: 0f) > 0f }) {
                        BarChart(
                            values, periodLabels(dates, range), MoveOrange,
                            Modifier.fillMaxWidth().height(160.dp), goal = GOAL_KCAL.toFloat(),
                            valueLabel = if (range == Range.WEEK) ({ it.roundToInt().toString() }) else null,
                            onSelect = { selectedBar = it },
                        )
                    } else EmptyState("No calorie data for this period.")
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.Activity, MoveOrange, "Summary", periodLabel(range, anchor))
                    if (nonNull.isEmpty()) EmptyState("No data for this period yet.")
                    else StatGrid(listOf(
                        Triple("Active kcal", total.toString(), MoveOrange),
                        Triple("Total kcal", nonNull.mapNotNull { it.totalKcal }.takeIf { it.isNotEmpty() }?.sum()?.toString() ?: "–", HeartRed),
                        Triple("Average / day", if (nonNull.isNotEmpty()) (total / nonNull.size).toString() else "–", MoveOrange),
                        Triple(if (distanceEstimated) "Distance (est.)" else "Distance", formatDistance(nonNull.sumOf { it.distanceMeters(heightCm) }), StepsGreen),
                    ))
                }
            }
        }
    }
    val kcalSel = selectedBar?.takeIf { it in dates.indices }
    if (kcalSel != null) {
        val d = dates[kcalSel]
        val day = days.getOrNull(kcalSel)
        ChartDetailDialog(
            title = "Calories · ${d.format(dayFmt)}",
            subtitle = periodLabel(range, anchor),
            rows = buildList {
                add(row("Active kcal", day?.totalActiveKcal?.toString()))
                add(row("Total kcal", day?.totalKcal?.toString()))
                add(row("Steps", day?.totalSteps?.toString()))
                add(row("Distance", day?.let { formatDistance(it.distanceMeters(heightCm)) + if (it.distanceIsEstimated) " (est.)" else "" }))
            },
            onDismiss = { selectedBar = null },
        )
    }
}

// ---------------------------------------------------------------- Heart rate

@Composable
internal fun PeriodHeartDetail(state: BandUiState, onBack: () -> Unit, onMeasureHr: () -> Unit = {}) {
    val health = state.health
    var range by remember { mutableStateOf(Range.DAY) }
    var anchor by remember { mutableStateOf(LocalDate.now()) }
    var selectedPoint by remember { mutableStateOf<Pair<Long, Float>?>(null) }
    var selectedDay by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(range, anchor) { selectedPoint = null; selectedDay = null }
    val dates = periodDates(range, anchor)
    val days = dates.map { health.day(it) }
    val nonNull = days.filterNotNull()
    val anchorDay = health.day(anchor)
    val live = if (range == Range.DAY && anchor == LocalDate.now()) state.live?.heartRate else null
    val periodAvgHr = periodAvg(days) { it.avgHr }
    val hero = live ?: if (range == Range.DAY) anchorDay?.avgHr else periodAvgHr
    val points = heartRatePointsForDay(health, anchor, state.live?.heartRate)
    val hasData: (LocalDate) -> Boolean = { d ->
        val dm = health.day(d)
        dm?.avgHr != null || dm?.minutes?.any { it.hr != null } == true || health.manual.any { it.kind == "HEART_RATE" && it.time in dayStartSec(d) until nextDayStartSec(d) }
    }
    val weeklyBase = HealthInsights.avgResting(health, 7, excludeToday = true)
    var expandedManual by remember { mutableStateOf<String?>(null) }
    DetailScaffold("Heart Rate", "Pulse by day, week and month", HeartRed, Lucide.HeartPulse, onBack) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HeroCard(
                    HeartRed, Lucide.HeartPulse,
                    if (live != null) "Live · ${periodLabel(range, anchor)}" else periodLabel(range, anchor),
                    hero?.toString() ?: "–", "bpm",
                )
                PeriodSelector(range, anchor, HeartRed, hasData, { range = it }, { anchor = it })
            }
        }
        item {
            val ready = state.phase == "Ready"
            val live = state.live?.heartRate
            MeasureAction(
                label = "Measure heart rate now",
                busyLabel = if (live != null) "Measuring… $live bpm" else "Measuring… keep still",
                busy = state.measuringHr,
                enabled = ready,
                note = when {
                    state.measuringHr -> "The band is measuring your pulse. Keep it snug and still."
                    !ready -> "Connect the band to start a reading."
                    else -> "Starts one pulse check and saves it to today. The band screen does not open for a phone-started check. The live value shows here."
                },
                color = HeartRed,
                onClick = onMeasureHr,
            )
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.HeartPulse, HeartRed, "Heart rate", if (range == Range.DAY) "Recorded samples · ${periodLabel(range, anchor)}" else "Daily average · ${periodLabel(range, anchor)}")
                    if (range == Range.DAY) {
                        if (points.isNotEmpty()) {
                            LineChart(
                                points, HeartRed, Modifier.fillMaxWidth().height(180.dp),
                                minY = 40f, maxY = 180f,
                                startSec = dayStartSec(anchor), endSec = nextDayStartSec(anchor),
                                xLabels = dayHourLabels(), axisLabels = true,
                                monitorStyle = true,
                                onSelectPoint = { selectedPoint = it },
                            )
                        } else EmptyState(if (anchorDay?.avgHr != null) "Daily average is available (${anchorDay.avgHr} bpm), but this sync did not include timed heart-rate samples." else "No heart-rate samples on this day. Sync after the band records some minutes.")
                    } else {
                        val values = days.map { it?.avgHr?.toFloat() }
                        if (values.any { it != null }) {
                            BarChart(
                                values, periodLabels(dates, range), HeartRed,
                                Modifier.fillMaxWidth().height(170.dp),
                                valueLabel = if (range == Range.WEEK) ({ it.roundToInt().toString() }) else null,
                                onSelect = { selectedDay = it },
                            )
                        } else EmptyState("No heart-rate averages for this period.")
                    }
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.Activity, HeartRed, "Summary", periodLabel(range, anchor))
                    if (nonNull.isEmpty()) EmptyState("No data for this period yet.")
                    else {
                        StatGrid(listOf(
                            Triple("Resting", periodAvg(days) { it.restingHr }?.toString() ?: "–", HeartRed),
                            Triple("Average", periodAvg(days) { it.avgHr }?.toString() ?: "–", HeartRed),
                            Triple("Minimum", nonNull.mapNotNull { it.minHr }.minOrNull()?.toString() ?: "–", OxygenTeal),
                            Triple("Maximum", nonNull.mapNotNull { it.maxHr }.maxOrNull()?.toString() ?: "–", MoveOrange),
                        ))
                        if (range == Range.DAY && anchorDay != null) {
                            val parts = listOfNotNull(
                                anchorDay.maxHr?.let { hr -> anchorDay.maxHrTime?.let { "Highest $hr bpm at ${formatTime(it)}" } },
                                anchorDay.minHr?.let { hr -> anchorDay.minHrTime?.let { "Lowest $hr bpm at ${formatTime(it)}" } },
                            )
                            if (parts.isNotEmpty()) Text(parts.joinToString("  ·  "), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.HeartPulse, HeartRed, "Resting heart rate", periodLabel(range, anchor))
                    if (range == Range.DAY) {
                        val todayRest = anchorDay?.restingHr
                        if (todayRest != null) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text("$todayRest", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = HeartRed)
                                Spacer(Modifier.width(6.dp))
                                Text("bpm", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 5.dp))
                            }
                            val delta = if (anchor == LocalDate.now()) HealthInsights.restingDelta(health) else null
                            Text(
                                when {
                                    delta == null -> weeklyBase?.let { "Your recent 7-day normal is around $it bpm." } ?: "More days of data will show your normal resting rate."
                                    delta >= 4 -> "Today is $delta bpm above your recent normal ($weeklyBase bpm)."
                                    delta <= -4 -> "Today is ${-delta} bpm below your recent normal ($weeklyBase bpm)."
                                    else -> "Today is close to your recent normal ($weeklyBase bpm)."
                                },
                                fontSize = 12.sp,
                                color = if (delta != null && delta >= 4) MoveOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else EmptyState("No resting heart rate for this day.")
                    } else {
                        val values = days.map { it?.restingHr?.toFloat() }
                        if (values.any { it != null }) {
                            BarChart(
                                values, periodLabels(dates, range), HeartRed,
                                Modifier.fillMaxWidth().height(140.dp),
                                valueLabel = if (range == Range.WEEK) ({ it.roundToInt().toString() }) else null,
                            )
                            val avg = periodAvg(days) { it.restingHr }
                            if (weeklyBase != null && avg != null) {
                                val delta = avg - weeklyBase
                                Text(
                                    when {
                                        delta >= 4 -> "Period average is $delta bpm above your 6-day normal ($weeklyBase bpm)."
                                        delta <= -4 -> "Period average is ${-delta} bpm below your 6-day normal ($weeklyBase bpm)."
                                        else -> "Period average is close to your normal ($weeklyBase bpm)."
                                    },
                                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else EmptyState("Resting heart rate appears after a band sync.")
                    }
                }
            }
        }
        val abnormal = anchorDay?.minutes.orEmpty().filter { it.abnormalHr }
        if (abnormal.isNotEmpty()) {
            item {
                HealthCard {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitle("Heart alerts", "${abnormal.size} on ${periodLabel(Range.DAY, anchor)}")
                        Text("High heart rate alerts at: " + abnormal.take(10).joinToString(", ") { formatTime(it.time) }, fontSize = 12.sp, color = MoveOrange)
                    }
                }
            }
        }
        val manual = health.manual.filter { it.kind == "HEART_RATE" }.sortedByDescending { it.time }.take(20)
        if (manual.isNotEmpty()) {
            item { SectionTitle("Readings", "On-demand measurements · tap a row for details") }
            items(manual, key = { manualKey(it) }) { m ->
                val key = manualKey(m)
                Box(Modifier.animateItem()) {
                    MeasurementRow(m, expanded = expandedManual == key, onToggle = {
                        expandedManual = if (expandedManual == key) null else key
                    })
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Optical (PPG) pulse sensing · wellness estimate, not a medical ECG.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 14.sp)
                }
            }
        }
    }
    val hrPoint = selectedPoint
    if (hrPoint != null) {
        ChartDetailDialog(
            title = "Heart rate · ${formatTime(hrPoint.first)}",
            subtitle = periodLabel(Range.DAY, anchor) + " · recorded sample",
            rows = buildList {
                add("Heart rate" to "${hrPoint.second.roundToInt()} bpm")
                anchorDay?.avgHr?.let { add("Day average" to "$it bpm") }
                anchorDay?.restingHr?.let { add("Resting" to "$it bpm") }
                anchorDay?.minHr?.let { add("Day minimum" to "$it bpm${anchorDay.minHrTime?.let { t -> " at ${formatTime(t)}" } ?: ""}") }
                anchorDay?.maxHr?.let { add("Day maximum" to "$it bpm${anchorDay.maxHrTime?.let { t -> " at ${formatTime(t)}" } ?: ""}") }
            },
            onDismiss = { selectedPoint = null },
        )
    }
    val hrDay = selectedDay?.takeIf { it in dates.indices }
    if (hrDay != null) {
        val d = dates[hrDay]
        val day = days.getOrNull(hrDay)
        ChartDetailDialog(
            title = "Heart rate · ${d.format(dayFmt)}",
            subtitle = periodLabel(range, anchor),
            rows = buildList {
                add(row("Average", day?.avgHr?.let { "$it bpm" }))
                add(row("Resting", day?.restingHr?.let { "$it bpm" }))
                add(row("Minimum", day?.minHr?.let { "$it bpm" }))
                add(row("Maximum", day?.maxHr?.let { "$it bpm" }))
                day?.maxHrTime?.let { add("Peak at" to formatTime(it)) }
            },
            onDismiss = { selectedDay = null },
        )
    }
}

// ---------------------------------------------------------------- Blood oxygen

@Composable
internal fun PeriodSpo2Detail(state: BandUiState, onBack: () -> Unit, onSyncNow: () -> Unit = {}) {
    val health = state.health
    var range by remember { mutableStateOf(Range.DAY) }
    var anchor by remember { mutableStateOf(LocalDate.now()) }
    var selectedPoint by remember { mutableStateOf<Pair<Long, Float>?>(null) }
    var selectedDay by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(range, anchor) { selectedPoint = null; selectedDay = null }
    val dates = periodDates(range, anchor)
    val days = dates.map { health.day(it) }
    val nonNull = days.filterNotNull()
    val anchorDay = health.day(anchor)
    val points = spo2PointsForDay(health, anchor)
    var expandedManual by remember { mutableStateOf<String?>(null) }
    val manualToday = health.manual
        .filter { it.kind == "SPO2" && it.time in dayStartSec(anchor) until nextDayStartSec(anchor) }
        .sortedByDescending { it.time }
    val effectiveDays = dates.map { bestSpo2ForDay(health, it) }
    val hero = if (range == Range.DAY) bestSpo2ForDay(health, anchor) else effectiveDays.filterNotNull().takeIf { it.isNotEmpty() }?.average()?.roundToInt()
    val hasData: (LocalDate) -> Boolean = { d ->
        val dm = health.day(d)
        dm?.avgSpo2 != null || dm?.minutes?.any { it.spo2 != null } == true || sleepSpo2ForDay(health, d) != null || manualSpo2AvgForDay(health, d) != null
    }
    DetailScaffold("Blood Oxygen", "SpO₂ by day, week and month", OxygenTeal, Lucide.Droplets, onBack) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HeroCard(OxygenTeal, Lucide.Droplets, periodLabel(range, anchor), hero?.let { "$it" } ?: "–", "%")
                PeriodSelector(range, anchor, OxygenTeal, hasData, { range = it }, { anchor = it })
            }
        }
        item {
            val ready = state.phase == "Ready"
            MeasureAction(
                label = "Sync new SpO₂ reading",
                busyLabel = "Syncing…",
                busy = state.syncing,
                enabled = ready,
                note = when {
                    state.syncing -> "Reading the latest SpO₂ from the band."
                    !ready -> "Connect the band, take the check on the band, then sync."
                    else -> "There is no phone-start command for SpO₂. On the band: swipe to Blood oxygen, tap to start, keep still. Then tap here to sync the result."
                },
                color = OxygenTeal,
                onClick = onSyncNow,
            )
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.Droplets, OxygenTeal, "Blood oxygen", if (range == Range.DAY) "${periodLabel(range, anchor)} by minute" else "Daily average · ${periodLabel(range, anchor)}")
                    if (range == Range.DAY) {
                        if (points.isNotEmpty()) {
                            LineChart(
                                points, OxygenTeal, Modifier.fillMaxWidth().height(170.dp),
                                minY = 85f, maxY = 100f, labelSuffix = "%",
                                startSec = dayStartSec(anchor), endSec = nextDayStartSec(anchor),
                                xLabels = dayHourLabels(), axisLabels = true,
                                onSelectPoint = { selectedPoint = it },
                            )
                        } else EmptyState(if (anchorDay?.avgSpo2 != null) "Daily average is available (${anchorDay.avgSpo2}%), but this sync did not include timed SpO₂ samples." else "No blood-oxygen samples on this day.")
                    } else {
                        val values = effectiveDays.map { it?.toFloat() }
                        if (values.any { it != null }) {
                            BarChart(
                                values, periodLabels(dates, range), OxygenTeal,
                                Modifier.fillMaxWidth().height(160.dp),
                                valueLabel = if (range == Range.WEEK) ({ "${it.roundToInt()}" }) else null,
                                onSelect = { selectedDay = it },
                            )
                        } else EmptyState("No blood-oxygen averages for this period.")
                    }
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.Activity, OxygenTeal, "Summary", periodLabel(range, anchor))
                    val dayValues = if (range == Range.DAY) points.map { it.second.roundToInt() } else emptyList()
                    val effectiveAvg = if (range == Range.DAY) {
                        hero
                    } else effectiveDays.filterNotNull().takeIf { it.isNotEmpty() }?.average()?.roundToInt()
                    if (effectiveDays.all { it == null } && dayValues.isEmpty()) EmptyState("No data for this period yet.")
                    else StatGrid(listOf(
                        Triple(
                            "Average",
                            effectiveAvg?.let { "$it%" } ?: "–",
                            OxygenTeal,
                        ),
                        Triple(
                            "Minimum",
                            (nonNull.mapNotNull { it.minSpo2 }.minOrNull() ?: dayValues.minOrNull())?.let { "$it%" } ?: "–",
                            MoveOrange,
                        ),
                        Triple(
                            "Maximum",
                            (nonNull.mapNotNull { it.maxSpo2 }.maxOrNull() ?: dayValues.maxOrNull())?.let { "$it%" } ?: "–",
                            StepsGreen,
                        ),
                    ))
                    if (range == Range.DAY && anchorDay != null) {
                        val parts = listOfNotNull(
                            anchorDay.maxSpo2?.let { v -> anchorDay.maxSpo2Time?.let { "Highest $v% at ${formatTime(it)}" } },
                            anchorDay.minSpo2?.let { v -> anchorDay.minSpo2Time?.let { "Lowest $v% at ${formatTime(it)}" } },
                        )
                        if (parts.isNotEmpty()) Text(parts.joinToString("  ·  "), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        val sleep = health.sleep.filter { !it.nap && it.sleepDate == anchor }.maxByOrNull { it.asleepMin }
        val nightPoints = minuteSpo2Points(anchorDay, true, sleep)
        val dayPoints = (minuteSpo2Points(anchorDay, false, sleep) + spo2PointsForDay(health, anchor))
            .distinctBy { it.first }.sortedBy { it.first }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.Moon, SleepIndigo, "Night and day", periodLabel(Range.DAY, anchor))
                    Text("Night SpO₂ is measured automatically during sleep. Day readings come from manual checks.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (nightPoints.isNotEmpty()) {
                        Text("Night SpO₂ · ${nightPoints.size} samples", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                        LineChart(nightPoints, OxygenTeal, Modifier.fillMaxWidth().height(120.dp), minY = 85f, maxY = 100f, labelSuffix = "%", startSec = dayStartSec(anchor), endSec = nextDayStartSec(anchor), xLabels = dayHourLabels(), axisLabels = true, onSelectPoint = { selectedPoint = it })
                    } else EmptyState("No night SpO₂ samples for this day.")
                    if (dayPoints.isNotEmpty()) {
                        Text("Day SpO₂ · ${dayPoints.size} samples", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                        LineChart(dayPoints, OxygenTeal, Modifier.fillMaxWidth().height(110.dp), minY = 85f, maxY = 100f, labelSuffix = "%", startSec = dayStartSec(anchor), endSec = nextDayStartSec(anchor), xLabels = dayHourLabels(), axisLabels = true, onSelectPoint = { selectedPoint = it })
                    }
                }
            }
        }
        if (manualToday.isNotEmpty()) {
            item { SectionTitle("Manual readings", periodLabel(Range.DAY, anchor) + " · tap a row for details") }
            items(manualToday.take(20), key = { manualKey(it) }) { m ->
                val key = manualKey(m)
                Box(Modifier.animateItem()) {
                    MeasurementRow(m, expanded = expandedManual == key, onToggle = {
                        expandedManual = if (expandedManual == key) null else key
                    })
                }
            }
        }
        val lowDays = lastDays(health, 30).filterNotNull().filter { (it.minSpo2 ?: 100) < 95 }.reversed()
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardHeader(Lucide.Droplets, MoveOrange, "Low readings", "Last 30 days")
                    if (lowDays.isEmpty()) Text("No SpO₂ reading below 95% in the last 30 days.", fontSize = 12.sp, color = StepsGreen)
                    else lowDays.take(10).forEach { d ->
                        Text("${d.date}: lowest ${d.minSpo2}%" + (d.minSpo2Time?.let { " at ${formatTime(it)}" } ?: ""), fontSize = 12.sp, color = MoveOrange)
                    }
                }
            }
        }
    }
    val spo2Sample = selectedPoint
    if (spo2Sample != null) {
        ChartDetailDialog(
            title = "SpO₂ · ${formatTime(spo2Sample.first)}",
            subtitle = periodLabel(Range.DAY, anchor) + " · recorded sample",
            rows = buildList {
                add("Blood oxygen" to "${spo2Sample.second.roundToInt()}%")
                anchorDay?.avgSpo2?.let { add("Day average" to "$it%") }
                anchorDay?.minSpo2?.let { add("Day minimum" to "$it%${anchorDay.minSpo2Time?.let { t -> " at ${formatTime(t)}" } ?: ""}") }
                anchorDay?.maxSpo2?.let { add("Day maximum" to "$it%${anchorDay.maxSpo2Time?.let { t -> " at ${formatTime(t)}" } ?: ""}") }
                sleepSpo2ForDay(health, anchor)?.let { add("Night average" to "$it%") }
            },
            onDismiss = { selectedPoint = null },
        )
    }
    val spo2Day = selectedDay?.takeIf { it in dates.indices }
    if (spo2Day != null) {
        val d = dates[spo2Day]
        val day = days.getOrNull(spo2Day)
        ChartDetailDialog(
            title = "SpO₂ · ${d.format(dayFmt)}",
            subtitle = periodLabel(range, anchor),
            rows = buildList {
                add(row("Representative", effectiveDays.getOrNull(spo2Day)?.let { "$it%" }))
                add(row("Day average", day?.avgSpo2?.let { "$it%" }))
                add(row("Minimum", day?.minSpo2?.let { "$it%" }))
                add(row("Maximum", day?.maxSpo2?.let { "$it%" }))
                sleepSpo2ForDay(health, d)?.let { add("Night average" to "$it%") }
            },
            onDismiss = { selectedDay = null },
        )
    }
}

// ---------------------------------------------------------------- Stress

@Composable
internal fun PeriodStressDetail(state: BandUiState, onBack: () -> Unit, onSyncNow: () -> Unit = {}) {
    val health = state.health
    var range by remember { mutableStateOf(Range.DAY) }
    var anchor by remember { mutableStateOf(LocalDate.now()) }
    var selectedPoint by remember { mutableStateOf<Pair<Long, Float>?>(null) }
    var selectedDay by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(range, anchor) { selectedPoint = null; selectedDay = null }
    val dates = periodDates(range, anchor)
    val days = dates.map { health.day(it) }
    val nonNull = days.filterNotNull()
    val anchorDay = health.day(anchor)
    val points = stressPointsForDay(health, anchor)
    var expandedManual by remember { mutableStateOf<String?>(null) }
    val hero = if (range == Range.DAY) anchorDay?.avgStress else periodAvg(days) { it.avgStress }
    val hasData: (LocalDate) -> Boolean = { d ->
        val dm = health.day(d)
        dm?.avgStress != null || dm?.minutes?.any { it.stress != null } == true || health.manual.any { it.kind == "STRESS" && it.time in dayStartSec(d) until nextDayStartSec(d) }
    }
    var showBreath by remember { mutableStateOf(false) }
    DetailScaffold("Stress", "Body stress by day, week and month", StressOrange, Lucide.Brain, onBack) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HeroCard(
                    StressOrange, Lucide.Brain,
                    "${periodLabel(range, anchor)} · ${stressLevel(hero)}",
                    hero?.toString() ?: "–", "score",
                )
                PeriodSelector(range, anchor, StressOrange, hasData, { range = it }, { anchor = it })
            }
        }
        item {
            val ready = state.phase == "Ready"
            MeasureAction(
                label = "Sync new stress reading",
                busyLabel = "Syncing…",
                busy = state.syncing,
                enabled = ready,
                note = when {
                    state.syncing -> "Reading the latest stress value from the band."
                    !ready -> "Connect the band, take the check on the band, then sync."
                    else -> "There is no phone-start command for stress. On the band: open Stress, tap to start, keep still. Then tap here to sync the result."
                },
                color = StressOrange,
                onClick = onSyncNow,
            )
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.Brain, StressOrange, "Stress", if (range == Range.DAY) "${periodLabel(range, anchor)} by minute" else "Daily average · ${periodLabel(range, anchor)}")
                    if (range == Range.DAY) {
                        if (points.isNotEmpty()) {
                            LineChart(
                                points, StressOrange, Modifier.fillMaxWidth().height(170.dp),
                                minY = 0f, maxY = 100f,
                                startSec = dayStartSec(anchor), endSec = nextDayStartSec(anchor),
                                xLabels = dayHourLabels(), axisLabels = true,
                                onSelectPoint = { selectedPoint = it },
                            )
                        } else EmptyState("No stress samples on this day.")
                    } else {
                        val values = days.map { it?.avgStress?.toFloat() }
                        if (values.any { it != null }) {
                            BarChart(
                                values, periodLabels(dates, range), StressOrange,
                                Modifier.fillMaxWidth().height(160.dp),
                                valueLabel = if (range == Range.WEEK) ({ it.roundToInt().toString() }) else null,
                                onSelect = { selectedDay = it },
                            )
                        } else EmptyState("No stress averages for this period.")
                    }
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.Activity, StressOrange, "Summary", periodLabel(range, anchor))
                    if (nonNull.isEmpty()) EmptyState("No data for this period yet.")
                    else {
                        StatGrid(listOf(
                            Triple("Average", periodAvg(days) { it.avgStress }?.toString() ?: "–", StressOrange),
                            Triple("Minimum", nonNull.mapNotNull { it.minStress }.minOrNull()?.toString() ?: "–", StepsGreen),
                            Triple("Maximum", nonNull.mapNotNull { it.maxStress }.maxOrNull()?.toString() ?: "–", HeartRed),
                        ))
                        val high = points.filter { it.second >= 60f }
                        if (high.isNotEmpty()) {
                            Text("High stress at: " + high.take(8).joinToString(", ") { formatTime(it.first) }, fontSize = 12.sp, color = MoveOrange)
                        }
                    }
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardHeader(Lucide.Sparkles, SleepIndigo, "Relax reminder", "From the band")
                    Text("The band can vibrate to remind you to relax when stress is high. Set it in Band settings > Stress > Relax reminders.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    PrimaryPill("Start breathing break", { showBreath = true }, Modifier.fillMaxWidth(), icon = Lucide.Sparkles)
                }
            }
        }
        val manual = health.manual.filter { it.kind == "STRESS" }.sortedByDescending { it.time }.take(20)
        if (manual.isNotEmpty()) {
            item { SectionTitle("Readings", "On-demand measurements · tap a row for details") }
            items(manual, key = { manualKey(it) }) { m ->
                val key = manualKey(m)
                Box(Modifier.animateItem()) {
                    MeasurementRow(m, expanded = expandedManual == key, onToggle = {
                        expandedManual = if (expandedManual == key) null else key
                    })
                }
            }
        }
    }
    if (showBreath) BreathingDialog { showBreath = false }
    val stressSample = selectedPoint
    if (stressSample != null) {
        ChartDetailDialog(
            title = "Stress · ${formatTime(stressSample.first)}",
            subtitle = periodLabel(Range.DAY, anchor) + " · recorded sample",
            rows = buildList {
                add("Stress score" to "${stressSample.second.roundToInt()} · ${stressLevel(stressSample.second.roundToInt())}")
                anchorDay?.avgStress?.let { add("Day average" to "$it · ${stressLevel(it)}") }
                anchorDay?.minStress?.let { add("Day minimum" to it.toString()) }
                anchorDay?.maxStress?.let { add("Day maximum" to it.toString()) }
            },
            onDismiss = { selectedPoint = null },
        )
    }
    val stressDay = selectedDay?.takeIf { it in dates.indices }
    if (stressDay != null) {
        val d = dates[stressDay]
        val day = days.getOrNull(stressDay)
        ChartDetailDialog(
            title = "Stress · ${d.format(dayFmt)}",
            subtitle = periodLabel(range, anchor),
            rows = buildList {
                add(row("Average", day?.avgStress?.let { "$it · ${stressLevel(it)}" }))
                add(row("Minimum", day?.minStress?.toString()))
                add(row("Maximum", day?.maxStress?.toString()))
                day?.avgHr?.let { add("Avg HR" to "$it bpm") }
            },
            onDismiss = { selectedDay = null },
        )
    }
}

// ---------------------------------------------------------------- Sleep

@Composable
internal fun PeriodSleepDetail(state: BandUiState, selected: SleepEntry?, onBack: () -> Unit) {
    val health = state.health
    var range by remember { mutableStateOf(Range.DAY) }
    var anchor by remember { mutableStateOf(selected?.sleepDate ?: LocalDate.now()) }
    var selectedNight by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(range, anchor) { selectedNight = null }
    val dates = periodDates(range, anchor)
    val nights = periodSleepNights(health, range, anchor)
    val found = nights.mapNotNull { it.second }
    val anchorNight = health.sleep.filter { !it.nap && it.sleepDate == anchor }.maxByOrNull { it.asleepMin }
    val entry = if (range == Range.DAY) selected?.takeIf { it.sleepDate == anchor } ?: anchorNight else selected ?: health.latestSleep()
    val hasData: (LocalDate) -> Boolean = { d -> health.sleep.any { !it.nap && it.sleepDate == d } }
    DetailScaffold("Sleep", "Sleep by day, week and month", SleepIndigo, Lucide.Moon, onBack) {
        item {
            PeriodSelector(range, anchor, SleepIndigo, hasData, { range = it }, { anchor = it })
        }
        if (entry == null) {
            item { HealthCard { Column(Modifier.padding(18.dp)) { EmptyState("No sleep data for this day or period yet. Wear the band to sleep, then tap Sync now.") } } }
        } else {
            item {
                HealthCard {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (entry.nap) "Nap" else "${entry.sleepDate.format(dayFmt)}${if (entry.sleepDate == LocalDate.now()) " · Last night" else ""}",
                                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                AnimatedValueText(formatDuration(entry.asleepMin), 34.sp, SleepIndigo)
                                Text("${formatTime(entry.start)} – ${formatTime(entry.end)}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            entry.score?.let { ScoreRing(it, SleepIndigo) }
                        }
                        SleepStageBar(entry, 18.dp)
                        SleepLegend(entry)
                        if (entry.hasTimelineData) {
                            Text(if (entry.hasStageSegments) "Sleep stages" else "Sleep · 24 hours", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                            Sleep24HourTimeline(entry, entry.sleepDate, Modifier.fillMaxWidth())
                        }
                    }
                }
            }
            item {
                val awakeMin = entry.minutes(SleepStage.AWAKE)
                val detailTiles = buildList {
                    if (entry.hasSleepStages) {
                        add(Triple("Deep", formatMinutes(entry.minutes(SleepStage.DEEP)), DeepBlue))
                        add(Triple("Light", formatMinutes(entry.minutes(SleepStage.LIGHT)), LightBlue))
                        add(Triple("REM", formatMinutes(entry.minutes(SleepStage.REM)), RemPurple))
                    } else if (entry.asleepMin > 0) {
                        add(Triple("Asleep", formatDuration(entry.asleepMin), SleepIndigo))
                    }
                    if (entry.awakeMin != null || awakeMin > 0) add(Triple("Awake", formatMinutes(awakeMin), AwakeOrange))
                    entry.avgHr?.let { add(Triple("Avg HR", it.toString(), HeartRed)) }
                    entry.avgSpo2?.let { add(Triple("Avg SpO₂", "$it%", OxygenTeal)) }
                }
                HealthCard {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CardHeader(Lucide.Moon, SleepIndigo, "Details", entry.sleepDate.format(dayFmt))
                        if (detailTiles.isNotEmpty()) StatGrid(detailTiles)
                        sleepStageNote(entry)?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        val debt = HealthInsights.sleepDebt(health)
                        val reg = HealthInsights.bedtimeRegularity(health)
                        if (debt > 0) Text("Sleep debt this week: ${formatDuration(debt)}", fontSize = 12.sp, color = MoveOrange)
                        if (reg != null) Text("Bedtime regularity: ${reg.roundToInt()} min spread (lower is steadier)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item { OvernightCurvesCard(entry) }
            item {
                val trend = remember(health, anchor, entry.sleepDate, range) {
                    val end = if (range == Range.DAY) entry.sleepDate else anchor.coerceAtMost(LocalDate.now())
                    HealthInsights.sleepTrend(health, if (range == Range.MONTH) 30 else 7, end)
                }
                SleepPatternsCard(trend)
            }
        }
        if (range != Range.DAY) {
            item {
                HealthCard {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CardHeader(Lucide.Moon, SleepIndigo, "Duration", periodLabel(range, anchor))
                        if (found.isNotEmpty()) {
                            BarChart(
                                nights.map { it.second?.asleepMin?.toFloat() },
                                periodLabels(dates, range),
                                SleepIndigo, Modifier.fillMaxWidth().height(150.dp), goal = 480f,
                                valueLabel = if (range != Range.MONTH) ({ formatDuration(it.roundToInt()) }) else null,
                                onSelect = { selectedNight = it },
                            )
                            val avg = found.map { it.asleepMin }.average().roundToInt()
                            val summaryTiles = buildList {
                                add(Triple("Average", formatDuration(avg), SleepIndigo))
                                add(Triple("Best", formatDuration(found.maxOf { it.asleepMin }), SleepIndigo))
                                found.mapNotNull { it.score }.takeIf { it.isNotEmpty() }?.average()?.roundToInt()?.let {
                                    add(Triple("Score", it.toString(), SleepIndigo))
                                }
                                add(Triple("Nights", "${found.size}/${nights.size}", SleepIndigo))
                            }
                            StatGrid(summaryTiles)
                        } else EmptyState("No sleep recorded in this period.")
                    }
                }
            }
        }
        val naps = health.sleep.filter { it.nap }.sortedByDescending { it.end }.take(5)
        if (naps.isNotEmpty()) {
            item { SectionTitle("Naps", "Daytime sleep") }
            items(naps, key = { "nap-${it.start}-${it.end}" }) { nap ->
                HealthCard(Modifier.animateItem()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Nap · ${formatTime(nap.start)}–${formatTime(nap.end)}", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                            Text(formatDuration(nap.asleepMin), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = SleepIndigo)
                        }
                        SleepStageBar(nap, 10.dp)
                    }
                }
            }
        }
        val history = health.sleep.sortedByDescending { it.end }.take(30)
        if (history.isNotEmpty()) {
            item { SectionTitle("History", "Recent nights") }
            items(history, key = { "${it.start}-${it.end}" }) { e -> SleepHistoryCard(e, onClick = null) }
        }
    }
    val nightSel = selectedNight?.takeIf { it in nights.indices }
    if (nightSel != null) {
        val d = dates.getOrNull(nightSel)
        val night = nights.getOrNull(nightSel)?.second
        ChartDetailDialog(
            title = "Sleep · ${d?.format(dayFmt) ?: night?.sleepDate?.format(dayFmt) ?: "Selected night"}",
            subtitle = periodLabel(range, anchor),
            rows = buildList {
                add(row("Asleep", night?.let { formatDuration(it.asleepMin) }))
                if (night != null) add("Time" to "${formatTime(night.start)} – ${formatTime(night.end)}")
                night?.score?.let { add("Score" to it.toString()) }
                if (night?.hasSleepStages == true) {
                    add("Deep" to formatMinutes(night.minutes(SleepStage.DEEP)))
                    add("Light" to formatMinutes(night.minutes(SleepStage.LIGHT)))
                    add("REM" to formatMinutes(night.minutes(SleepStage.REM)))
                    add("Awake" to formatMinutes(night.minutes(SleepStage.AWAKE)))
                }
                night?.avgHr?.let { add("Avg HR" to "$it bpm") }
                night?.avgSpo2?.let { add("Avg SpO₂" to "$it%") }
            },
            onDismiss = { selectedNight = null },
        )
    }
}

// ---------------------------------------------------------------- Trends

private data class TrendSelection(val metric: String, val index: Int? = null, val point: Pair<Long, Float>? = null)

@Composable
internal fun PeriodTrendsDetail(state: BandUiState, onBack: () -> Unit, onOpenDetail: (Detail) -> Unit) {
    val health = state.health
    val context = LocalContext.current
    val heightCm = remember { ProfileStore(context).profile().heightCm }
    var range by remember { mutableStateOf(Range.DAY) }
    var anchor by remember { mutableStateOf(LocalDate.now()) }
    var selection by remember { mutableStateOf<TrendSelection?>(null) }
    LaunchedEffect(range, anchor) { selection = null }
    val dates = periodDates(range, anchor)
    val days = dates.map { health.day(it) }
    val anchorDay = health.day(anchor)
    val labels = periodLabels(dates, range)
    val nights = periodSleepNights(health, range, anchor)
    val anchorNight = nights.firstOrNull { it.first == anchor }?.second
    val hasData: (LocalDate) -> Boolean = { d ->
        val dm = health.day(d)
        (dm?.totalSteps ?: 0) > 0 || dm?.avgHr != null || dm?.avgSpo2 != null || dm?.avgStress != null ||
            health.manual.any { it.time in dayStartSec(d) until nextDayStartSec(d) && it.kind in setOf("HEART_RATE", "SPO2", "STRESS") } ||
            health.sleep.any { !it.nap && it.sleepDate == d }
    }
    val valueLabel = if (range == Range.WEEK) ({ v: Float -> v.roundToInt().toString() }) else null
    DetailScaffold("Trends", "Day, week and month view of all metrics", MaterialTheme.colorScheme.primary, Lucide.Activity, onBack) {
        item { PeriodSelector(range, anchor, MaterialTheme.colorScheme.primary, hasData, { range = it }, { anchor = it }) }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.Footprints, StepsGreen, "Steps", periodLabel(range, anchor)) {
                        Box(Modifier.size(28.dp).clickable { onOpenDetail(Detail.STEPS) }) {
                            Icon(Lucide.ChevronRight, contentDescription = "Open steps detail", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp).align(Alignment.Center))
                        }
                    }
                    val v = days.map { it?.totalSteps?.toFloat() }
                    if (v.any { (it ?: 0f) > 0f }) BarChart(v, labels, StepsGreen, Modifier.fillMaxWidth().height(150.dp), goal = GOAL_STEPS.toFloat(), valueLabel = if (range == Range.WEEK) ({ compactNumber(it.roundToInt()) }) else null, onSelect = { selection = TrendSelection("steps", it) })
                    else EmptyState("No step data for this period.")
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.Flame, MoveOrange, "Active calories", periodLabel(range, anchor)) {
                        Box(Modifier.size(28.dp).clickable { onOpenDetail(Detail.CALORIES) }) {
                            Icon(Lucide.ChevronRight, contentDescription = "Open calories detail", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp).align(Alignment.Center))
                        }
                    }
                    val v = days.map { it?.totalActiveKcal?.toFloat() }
                    if (v.any { (it ?: 0f) > 0f }) BarChart(v, labels, MoveOrange, Modifier.fillMaxWidth().height(150.dp), goal = GOAL_KCAL.toFloat(), valueLabel = valueLabel, onSelect = { selection = TrendSelection("calories", it) })
                    else EmptyState("No calorie data for this period.")
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.HeartPulse, HeartRed, if (range == Range.DAY) "Heart rate" else "Resting heart rate", if (range == Range.DAY) "Recorded samples · ${periodLabel(range, anchor)}" else periodLabel(range, anchor)) {
                        Box(Modifier.size(28.dp).clickable { onOpenDetail(Detail.HEART) }) {
                            Icon(Lucide.ChevronRight, contentDescription = "Open heart rate detail", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp).align(Alignment.Center))
                        }
                    }
                    if (range == Range.DAY) {
                        val points = heartRatePointsForDay(health, anchor, state.live?.heartRate)
                        if (points.isNotEmpty()) LineChart(points, HeartRed, Modifier.fillMaxWidth().height(160.dp), minY = 40f, maxY = 180f, startSec = dayStartSec(anchor), endSec = nextDayStartSec(anchor), xLabels = dayHourLabels(), monitorStyle = true, onSelectPoint = { selection = TrendSelection("hr", point = it) })
                        else EmptyState(if (anchorDay?.avgHr != null) "Daily average is available (${anchorDay.avgHr} bpm), but this sync did not include timed heart-rate samples." else "No heart-rate samples for this day.")
                    } else {
                        val v = days.map { it?.restingHr?.toFloat() }
                        if (v.any { it != null }) BarChart(v, labels, HeartRed, Modifier.fillMaxWidth().height(130.dp), valueLabel = valueLabel, onSelect = { selection = TrendSelection("hr", it) })
                        else EmptyState("Resting heart rate appears after a sync.")
                    }
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.Droplets, OxygenTeal, "Blood oxygen", if (range == Range.DAY) "By minute · ${periodLabel(range, anchor)}" else periodLabel(range, anchor)) {
                        Box(Modifier.size(28.dp).clickable { onOpenDetail(Detail.SPO2) }) {
                            Icon(Lucide.ChevronRight, contentDescription = "Open SpO₂ detail", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp).align(Alignment.Center))
                        }
                    }
                    if (range == Range.DAY) {
                        val points = spo2PointsForDay(health, anchor)
                        if (points.isNotEmpty()) LineChart(points, OxygenTeal, Modifier.fillMaxWidth().height(150.dp), minY = 85f, maxY = 100f, startSec = dayStartSec(anchor), endSec = nextDayStartSec(anchor), xLabels = dayHourLabels(), labelSuffix = "%", onSelectPoint = { selection = TrendSelection("spo2", point = it) })
                        else EmptyState(if (anchorDay?.avgSpo2 != null) "Daily average is available (${anchorDay.avgSpo2}%), but this sync did not include timed SpO₂ samples." else "No SpO₂ samples for this day.")
                    } else {
                        val v = days.map { it?.avgSpo2?.toFloat() }
                        if (v.any { it != null }) BarChart(v, labels, OxygenTeal, Modifier.fillMaxWidth().height(130.dp), valueLabel = valueLabel, onSelect = { selection = TrendSelection("spo2", it) })
                        else EmptyState("SpO₂ appears after a night of sleep or a manual check.")
                    }
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.Brain, StressOrange, "Stress", if (range == Range.DAY) "By minute · ${periodLabel(range, anchor)}" else periodLabel(range, anchor)) {
                        Box(Modifier.size(28.dp).clickable { onOpenDetail(Detail.STRESS) }) {
                            Icon(Lucide.ChevronRight, contentDescription = "Open stress detail", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp).align(Alignment.Center))
                        }
                    }
                    if (range == Range.DAY) {
                        val points = stressPointsForDay(health, anchor)
                        if (points.isNotEmpty()) LineChart(points, StressOrange, Modifier.fillMaxWidth().height(150.dp), minY = 0f, maxY = 100f, startSec = dayStartSec(anchor), endSec = nextDayStartSec(anchor), xLabels = dayHourLabels(), onSelectPoint = { selection = TrendSelection("stress", point = it) })
                        else EmptyState("No stress samples for this day.")
                    } else {
                        val v = days.map { it?.avgStress?.toFloat() }
                        if (v.any { it != null }) BarChart(v, labels, StressOrange, Modifier.fillMaxWidth().height(130.dp), valueLabel = valueLabel, onSelect = { selection = TrendSelection("stress", it) })
                        else EmptyState("Stress values are not in the synced data yet.")
                    }
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.Moon, SleepIndigo, "Sleep", if (range == Range.DAY) "24 hour timeline · ${periodLabel(range, anchor)}" else periodLabel(range, anchor)) {
                        Box(Modifier.size(28.dp).clickable { onOpenDetail(Detail.SLEEP) }) {
                            Icon(Lucide.ChevronRight, contentDescription = "Open sleep detail", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp).align(Alignment.Center))
                        }
                    }
                    if (range == Range.DAY && anchorNight != null && anchorNight.hasTimelineData) {
                        Sleep24HourTimeline(anchorNight, anchor, Modifier.fillMaxWidth())
                        SleepLegend(anchorNight)
                    } else if (range != Range.DAY && nights.any { it.second != null }) {
                        val v = nights.map { it.second?.asleepMin?.toFloat() }
                        BarChart(
                            v,
                            labels,
                            SleepIndigo, Modifier.fillMaxWidth().height(130.dp), goal = GOAL_SLEEP_MIN.toFloat(),
                            valueLabel = if (range == Range.WEEK) ({ formatDuration(it.roundToInt()) }) else null,
                            onSelect = { selection = TrendSelection("sleep", it) },
                        )
                    } else EmptyState("No sleep data for this period.")
                }
            }
        }
    }
    val trendSel = selection
    if (trendSel != null) {
        val title = when (trendSel.metric) {
            "steps" -> "Steps"
            "calories" -> "Calories"
            "hr" -> "Heart rate"
            "spo2" -> "Blood oxygen"
            "stress" -> "Stress"
            else -> "Sleep"
        }
        ChartDetailDialog(
            title = title,
            subtitle = periodLabel(range, anchor),
            rows = trendSelectionRows(trendSel, days, nights),
            onDismiss = { selection = null },
        )
    }
}
