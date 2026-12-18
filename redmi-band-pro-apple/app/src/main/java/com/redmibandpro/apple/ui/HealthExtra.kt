package com.redmibandpro.apple.ui

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.Switch
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Activity
import com.composables.icons.lucide.BadgeCheck
import com.composables.icons.lucide.CalendarDays
import com.composables.icons.lucide.Camera
import com.composables.icons.lucide.ChartColumn
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Clock
import com.composables.icons.lucide.Flame
import com.composables.icons.lucide.Footprints
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Bell
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.CircleCheck
import com.composables.icons.lucide.Coffee
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.GitMerge
import com.composables.icons.lucide.Globe
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.ListTodo
import com.composables.icons.lucide.MapPin
import com.composables.icons.lucide.MessageSquareText
import com.composables.icons.lucide.Pause
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.RotateCcw
import com.composables.icons.lucide.ShieldAlert
import com.composables.icons.lucide.Smartphone
import com.composables.icons.lucide.Square
import com.composables.icons.lucide.SquareCheck
import com.composables.icons.lucide.Sun
import com.composables.icons.lucide.Timer
import com.composables.icons.lucide.TriangleAlert
import com.composables.icons.lucide.Users
import com.composables.icons.lucide.Vibrate
import com.composables.icons.lucide.VolumeX
import com.composables.icons.lucide.Watch
import com.composables.icons.lucide.Waves
import com.composables.icons.lucide.X
import com.composables.icons.lucide.Gauge
import com.composables.icons.lucide.HeartPulse
import com.composables.icons.lucide.Lightbulb
import com.composables.icons.lucide.Sunrise
import com.composables.icons.lucide.TrendingDown
import com.composables.icons.lucide.TrendingUp
import com.composables.icons.lucide.Moon
import com.composables.icons.lucide.PersonStanding
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.Sparkles
import com.composables.icons.lucide.Target
import com.composables.icons.lucide.Trash2
import androidx.core.content.ContextCompat
import com.redmibandpro.apple.band.BandUiState
import com.redmibandpro.apple.band.GpsPoint
import com.redmibandpro.apple.data.BaselineRow
import com.redmibandpro.apple.data.BaselineStatus
import com.redmibandpro.apple.data.DayMetrics
import com.redmibandpro.apple.data.HealthData
import com.redmibandpro.apple.data.HealthInsights
import com.redmibandpro.apple.data.Insight
import com.redmibandpro.apple.data.MorningBriefing
import com.redmibandpro.apple.data.PatternInsight
import com.redmibandpro.apple.data.PhoneCalendar
import com.redmibandpro.apple.data.QuietConfig
import com.redmibandpro.apple.data.QuietSchedule
import com.redmibandpro.apple.data.Readiness
import com.redmibandpro.apple.data.ReadinessComponent
import com.redmibandpro.apple.data.SleepEntry
import com.redmibandpro.apple.data.SleepTrend
import com.redmibandpro.apple.data.SmartAlert
import com.redmibandpro.apple.data.SportNames
import com.redmibandpro.apple.data.Tone
import com.redmibandpro.apple.data.WorkoutEntry
import club.touchtech.openmemeband.protocol.features.BandContact
import club.touchtech.openmemeband.protocol.features.BandTask
import club.touchtech.openmemeband.protocol.features.CalendarEntry
import club.touchtech.openmemeband.protocol.features.EmergencySetup
import club.touchtech.openmemeband.protocol.features.StoredVibration
import club.touchtech.openmemeband.protocol.features.TaskDraft
import club.touchtech.openmemeband.protocol.features.TaskRepeat
import club.touchtech.openmemeband.protocol.features.Tasks
import club.touchtech.openmemeband.protocol.features.Vibration
import club.touchtech.openmemeband.protocol.features.VibrationSettings
import club.touchtech.openmemeband.protocol.features.WorldClocks
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

/** 24 small cells, one per hour. Filled hours are the hours the band counted as standing. */
@Composable
internal fun StandingTimeline(day: DayMetrics?, color: Color = OxygenTeal, modifier: Modifier = Modifier) {
    val hours = day?.standingHoursList.orEmpty()
    val anim = remember { Animatable(0f) }
    LaunchedEffect(hours) {
        anim.snapTo(0f)
        anim.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
    }
    Column(modifier) {
        if (day?.standingMask == null) {
            EmptyState("Standing hours appear after the next band sync.")
            return@Column
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            (0 until 24).forEach { h ->
                val stood = h in hours
                val delay = h / 24f
                val local = ((anim.value - delay * 0.5f) / 0.5f).coerceIn(0f, 1f)
                Box(
                    Modifier.weight(1f).height(26.dp).clip(RoundedCornerShape(4.dp))
                        .background(if (stood) color.copy(alpha = 0.25f + 0.75f * local) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("0", "6", "12", "18", "23").forEach {
                Text(it, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(RoundedCornerShape(50)).background(color))
            Spacer(Modifier.width(5.dp))
            Text("Stood: ${hours.size} of 24 hours", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun InsightCards(insights: List<Insight>, modifier: Modifier = Modifier) {
    if (insights.isEmpty()) return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        insights.take(3).forEachIndexed { index, insight ->
            var shown by remember(insight.title, insight.detail) { mutableStateOf(false) }
            LaunchedEffect(Unit) { shown = true }
            val color = when (insight.tone) {
                Tone.WARN -> MoveOrange
                Tone.GOOD -> StepsGreen
                Tone.INFO -> MaterialTheme.colorScheme.primary
            }
            AnimatedVisibility(
                visible = shown,
                enter = fadeIn(tween(220, delayMillis = index * 70)) + expandVertically(tween(220, delayMillis = index * 70)),
            ) {
                HealthCard {
                    Row(Modifier.padding(14.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(
                            when (insight.tone) {
                                Tone.WARN -> Lucide.Sparkles
                                Tone.GOOD -> Lucide.Target
                                Tone.INFO -> Lucide.Activity
                            },
                            color, 30.dp,
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(insight.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            Text(insight.detail, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 15.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CalendarDetail(state: BandUiState, onBack: () -> Unit, onOpenSteps: () -> Unit) {
    val health = state.health
    val days = remember(health) {
        val today = LocalDate.now()
        (0 until 30).mapNotNull { offset -> health.day(today.minusDays(offset.toLong())) }
    }
    DetailScaffold("Calendar", "Last 30 days", StepsGreen, Lucide.Activity, onBack) {
        if (days.isEmpty()) {
            item { HealthCard { Column(Modifier.padding(18.dp)) { EmptyState("No daily data yet. Connect and sync to fill the calendar.") } } }
        } else {
            items(days, key = { it.date }) { d ->
                HealthCard(Modifier.animateItem(fadeInSpec = tween(220), fadeOutSpec = tween(150), placementSpec = androidx.compose.animation.core.spring()), onClick = onOpenSteps) {
                    Row(Modifier.padding(14.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.width(72.dp)) {
                            Text(
                                runCatching { LocalDate.parse(d.date).format(DateTimeFormatter.ofPattern("EEE d", Locale.getDefault())) }.getOrDefault(d.date),
                                fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(runCatching { LocalDate.parse(d.date).format(DateTimeFormatter.ofPattern("MMM", Locale.getDefault())) }.getOrDefault(""), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(Modifier.weight(1f)) {
                            Text("${d.totalSteps} steps  ·  ${d.totalActiveKcal} kcal", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text("Standing ${d.standingHours ?: 0} h  ·  Resting HR ${d.restingHr ?: "–"}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Lucide.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun CycleDetail(
    state: BandUiState,
    starts: List<LocalDate>,
    onAdd: (LocalDate) -> Unit,
    onRemove: (LocalDate) -> Unit,
    onBack: () -> Unit,
) {
    val latest = starts.maxOrNull()
    val avgCycle = remember(starts) {
        starts.sorted().zipWithNext { a, b -> ChronoUnit.DAYS.between(a, b).toInt() }.filter { it in 18..60 }
            .takeIf { it.isNotEmpty() }?.average()?.roundToInt() ?: 28
    }
    val dayInCycle = latest?.let { ChronoUnit.DAYS.between(it, LocalDate.now()).toInt() + 1 }
    val nextPeriod = latest?.plusDays(avgCycle.toLong())
    DetailScaffold("Cycle", "Private log on this phone", HeartRed, Lucide.Moon, onBack) {
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(if (latest == null) "No period logged" else "Day $dayInCycle of cycle", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            if (latest != null && nextPeriod != null) {
                                val next = nextPeriod
                                Text("Next expected period: ${next.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                val fertileStart = next.minusDays(16)
                                val fertileEnd = next.minusDays(11)
                                Text("Fertile window: ${fertileStart.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))} – ${fertileEnd.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Average cycle from your log: $avgCycle days", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                Text("Log the first day of your period. The app then predicts the next period and fertile window. The band does not measure this; data stays on this phone.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    PrimaryPill("Log period start today", { onAdd(LocalDate.now()) }, Modifier.fillMaxWidth(), enabled = latest != LocalDate.now(), icon = Lucide.Plus)
                }
            }
        }
        if (starts.isNotEmpty()) {
            item { SectionTitle("Logged starts", "${starts.size} entries") }
            items(starts.sortedDescending(), key = { it.toString() }) { date ->
                HealthCard(Modifier.animateItem()) {
                    Row(Modifier.padding(14.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(date.format(DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale.getDefault())), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        TextButton(onClick = { onRemove(date) }) {
                            Text("Remove", color = HeartRed)
                        }
                    }
                }
            }
        }
        item {
            Text("Predictions are estimates for personal tracking only, not medical advice.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun ReportDetail(state: BandUiState, onBack: () -> Unit) {
    val health = state.health
    val context = LocalContext.current
    val report = remember(health) { buildWeeklyReport(health) }
    DetailScaffold("Weekly Report", "Last 7 days vs before", MoveOrange, Lucide.Flame, onBack) {
        if (!report.hasData) {
            item {
                HealthCard {
                    Column(Modifier.padding(18.dp)) {
                        EmptyState("No data for a report yet. Connect and sync first.")
                    }
                }
            }
        } else {
            items(report.rows, key = { it.first }) { (label, text) ->
                HealthCard(Modifier.animateItem()) {
                    Row(Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        Text(text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            item {
                PrimaryPill(
                    "Share report as text",
                    {
                        val text = "Band Pro weekly report\n\n" + report.rows.joinToString("\n") { "${it.first}: ${it.second}" }
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        runCatching { context.startActivity(Intent.createChooser(send, "Share report")) }
                    },
                    Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private data class WeeklyReport(val rows: List<Pair<String, String>>, val hasData: Boolean)

private fun buildWeeklyReport(health: HealthData): WeeklyReport {
    val today = LocalDate.now()
    val thisWeek = (0 until 7).mapNotNull { health.day(today.minusDays(it.toLong())) }
    val prevWeek = (7 until 14).mapNotNull { health.day(today.minusDays(it.toLong())) }
    if (thisWeek.isEmpty()) return WeeklyReport(emptyList(), false)
    fun delta(now: Int, before: Int?): String {
        if (before == null || before == 0) return "$now"
        val pct = ((now - before) * 100f / before).roundToInt()
        return "$now (${if (pct >= 0) "+" else ""}$pct%)"
    }
    val rows = ArrayList<Pair<String, String>>()
    val stepsNow = thisWeek.sumOf { it.totalSteps }
    val stepsPrev = prevWeek.sumOf { it.totalSteps }.takeIf { prevWeek.isNotEmpty() }
    rows += "Steps total" to delta(stepsNow, stepsPrev)
    rows += "Steps average" to (stepsNow / thisWeek.size).toString()
    val kcalNow = thisWeek.sumOf { it.totalActiveKcal }
    rows += "Active calories" to delta(kcalNow, prevWeek.sumOf { it.totalActiveKcal }.takeIf { prevWeek.isNotEmpty() })
    rows += "Standing hours" to thisWeek.sumOf { it.standingHours ?: 0 }.toString()
    rows += "Days with steps" to "${thisWeek.count { it.totalSteps > 0 }}/7"
    val workouts = health.workouts.filter { it.start >= today.minusDays(6).atStartOfDay(ZoneId.systemDefault()).toEpochSecond() }
    rows += "Workouts" to "${workouts.size}"
    if (workouts.isNotEmpty()) rows += "Workout distance" to formatDistance(workouts.sumOf { it.distanceM ?: 0 })
    val sleeps = thisWeek.mapNotNull { d ->
        val date = runCatching { LocalDate.parse(d.date) }.getOrNull() ?: return@mapNotNull null
        health.sleep.filter { !it.nap && it.sleepDate == date }.maxByOrNull { it.asleepMin }
    }
    if (sleeps.isNotEmpty()) rows += "Average sleep" to formatDuration(sleeps.map { it.asleepMin }.average().roundToInt())
    val hr = thisWeek.mapNotNull { it.avgHr }
    if (hr.isNotEmpty()) rows += "Average heart rate" to "${hr.average().roundToInt()} bpm"
    val spo2 = thisWeek.mapNotNull { it.avgSpo2 }
    if (spo2.isNotEmpty()) rows += "Average SpO₂" to "${spo2.average().roundToInt()}%"
    val stress = thisWeek.mapNotNull { it.avgStress }
    if (stress.isNotEmpty()) rows += "Average stress" to stress.average().roundToInt().toString()
    return WeeklyReport(rows, true)
}

private fun fraction(v: Double): String = "${v.roundToInt()}%"

@Composable
internal fun NotificationAppsDetail(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("band_alerts", android.content.Context.MODE_PRIVATE) }
    val apps = remember {
        prefs.getStringSet("known_packages", emptySet()).orEmpty().sortedBy {
            prefs.getString("label:$it", it)?.lowercase().orEmpty()
        }
    }
    DetailScaffold("App alert rules", "Select which app notifications reach your band", LightBlue, Lucide.Bell, onBack) {
        item {
            HealthCard { Text("Apps appear here after they post at least one notification while notification access is enabled. Calls and active music controls use their own handling.", Modifier.padding(16.dp), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        if (apps.isEmpty()) item {
            HealthCard { Text("No apps seen yet. Enable notification access and wait for a phone notification.", Modifier.padding(16.dp), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        apps.forEach { packageName ->
            item(key = "alert-app-$packageName") {
                val checkedState = remember(packageName) { mutableStateOf(prefs.getBoolean("allow:$packageName", true)) }
                HealthCard {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(prefs.getString("label:$packageName", packageName) ?: packageName, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            Text(packageName, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checkedState.value, onCheckedChange = { enabled ->
                            checkedState.value = enabled
                            prefs.edit().putBoolean("allow:$packageName", enabled).apply()
                        })
                    }
                }
            }
        }
    }
}

// ================================================================ Sensor Calibration
// Allows the user to calibrate HR, SpO2 and step readings against a reference device.
// Offsets are stored in HealthData and applied when values are displayed.

@Composable
internal fun CalibrationDetail(
    state: BandUiState,
    onBack: () -> Unit,
    onSaveCalibration: (Int, Int, Double) -> Unit,
) {
    val health = state.health
    var hrRef by remember { mutableStateOf("") }
    var spo2Ref by remember { mutableStateOf("") }
    var stepsRef by remember { mutableStateOf("") }
    val hrBand = health.today()?.avgHr?.toString() ?: "–"
    val spo2Band = health.today()?.avgSpo2?.toString() ?: "–"

    DetailScaffold("Calibration", "Match band readings to a reference device", OxygenTeal, Lucide.Target, onBack) {
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.HeartPulse, HeartRed, "Heart rate", "Band reads: $hrBand bpm")
                    AppleField(hrRef, { hrRef = it }, "Reference pulse (bpm)")
                    if (hrRef.isNotBlank()) {
                        val ref = hrRef.toIntOrNull()
                        val band = health.today()?.avgHr
                        if (ref != null && band != null) {
                            val offset = ref - band
                            Text("Offset: ${if (offset >= 0) "+" else ""}$offset bpm  (saved: ${health.hrOffset})", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    PrimaryPill("Save HR offset", {
                        val ref = hrRef.toIntOrNull() ?: return@PrimaryPill
                        val band = health.today()?.avgHr ?: return@PrimaryPill
                        onSaveCalibration(ref - band, health.spo2Offset, health.stepMultiplier)
                    }, Modifier.fillMaxWidth(), icon = Lucide.Check)
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.Waves, OxygenTeal, "Blood oxygen", "Band reads: $spo2Band%")
                    AppleField(spo2Ref, { spo2Ref = it }, "Reference SpO₂ (%)")
                    if (spo2Ref.isNotBlank()) {
                        val ref = spo2Ref.toIntOrNull()
                        val band = health.today()?.avgSpo2
                        if (ref != null && band != null) {
                            val offset = ref - band
                            Text("Offset: ${if (offset >= 0) "+" else ""}$offset%  (saved: ${health.spo2Offset})", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    PrimaryPill("Save SpO₂ offset", {
                        val ref = spo2Ref.toIntOrNull() ?: return@PrimaryPill
                        val band = health.today()?.avgSpo2 ?: return@PrimaryPill
                        onSaveCalibration(health.hrOffset, ref - band, health.stepMultiplier)
                    }, Modifier.fillMaxWidth(), icon = Lucide.Check)
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.Footprints, StepsGreen, "Steps", "Band reads: ${health.today()?.totalSteps ?: 0}")
                    AppleField(stepsRef, { stepsRef = it }, "Reference steps")
                    if (stepsRef.isNotBlank()) {
                        val ref = stepsRef.toIntOrNull()
                        val band = health.today()?.totalSteps
                        if (ref != null && band != null && band > 0) {
                            val mult = ref.toDouble() / band
                            Text("Multiplier: ×${"%.2f".format(mult)}  (saved: ×${"%.2f".format(health.stepMultiplier)})", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    PrimaryPill("Save step multiplier", {
                        val ref = stepsRef.toIntOrNull() ?: return@PrimaryPill
                        val band = health.today()?.totalSteps
                        if (band != null && band > 0) {
                            onSaveCalibration(health.hrOffset, health.spo2Offset, ref.toDouble() / band)
                        }
                    }, Modifier.fillMaxWidth(), icon = Lucide.Check, enabled = stepsRef.isNotBlank() && health.today()?.totalSteps != null && health.today()!!.totalSteps > 0)
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("Saved offsets", "Stored on this phone only")
                    StatTiles(listOf(
                        Triple("HR", "${if (health.hrOffset >= 0) "+" else ""}${health.hrOffset} bpm", HeartRed),
                        Triple("SpO₂", "${if (health.spo2Offset >= 0) "+" else ""}${health.spo2Offset}%", OxygenTeal),
                        Triple("Steps", "×${"%.2f".format(health.stepMultiplier)}", StepsGreen),
                    ))
                }
            }
        }
    }
}

@Composable
internal fun BreathingDialog(onDismiss: () -> Unit) {
    val total = 12_000
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "breath")
    val phase by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = tween(total, easing = LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart,
        ),
        label = "breathPhase",
    )
    val cycle = phase * total
    val (label, scale) = when {
        cycle < 4000f -> "Inhale" to (1f + 0.35f * (cycle / 4000f))
        cycle < 6000f -> "Hold" to 1.35f
        else -> "Exhale" to (1.35f - 0.35f * ((cycle - 6000f) / 6000f))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Breathing break") },
        text = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(170.dp)) {
                    Box(
                        Modifier.size(100.dp).graphicsLayer { scaleX = scale; scaleY = scale }
                            .clip(RoundedCornerShape(50)).background(OxygenTeal.copy(alpha = 0.22f)),
                    )
                    Box(Modifier.size(60.dp).clip(RoundedCornerShape(50)).background(OxygenTeal.copy(alpha = 0.55f)))
                }
                AnimatedContent(
                    targetState = label,
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },
                    label = "breathLabel",
                ) { text ->
                    Text(text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = OxygenTeal)
                }
                Text("Follow the circle. Inhale 4s, hold 2s, exhale 6s. The band also has a guided breathing app.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Stop") } },
    )
}

private fun minuteLabel(minuteOfDay: Int): String = "%02d:%02d".format(minuteOfDay / 60, minuteOfDay % 60)

private fun quietWindowLength(startMinute: Int, endMinute: Int): String {
    val minutes = (((endMinute - startMinute) % 1440) + 1440) % 1440
    return if (minutes == 0) "Empty window" else "${minutes / 60} h ${minutes % 60} min"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QuietHoursDetail(
    state: BandUiState,
    onBack: () -> Unit,
    onSendSilent: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val ready = state.phase == "Ready"
    var config by remember { mutableStateOf(QuietSchedule.load(context)) }
    var nowTick by remember { mutableStateOf(0) }
    var editing by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(30_000)
            nowTick++
        }
    }
    val quietNow = remember(config, nowTick) {
        val now = java.time.LocalTime.now()
        QuietSchedule.isQuiet(config, now.hour * 60 + now.minute)
    }
    fun update(newConfig: QuietConfig, note: String? = null) {
        config = newConfig
        QuietSchedule.save(context, newConfig)
        onSendSilent(QuietSchedule.isQuietNow(context))
        if (note != null) message = note
    }

    if (editing != null) {
        val isStart = editing == "start"
        val current = if (isStart) config.startMinute else config.endMinute
        val picker = rememberTimePickerState(initialHour = current / 60, initialMinute = current % 60, is24Hour = true)
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (isStart) "Quiet hours start" else "Quiet hours end") },
            text = { TimeInput(state = picker) },
            confirmButton = {
                TextButton(onClick = {
                    val minute = picker.hour * 60 + picker.minute
                    val updated = if (isStart) config.copy(startMinute = minute) else config.copy(endMinute = minute)
                    editing = null
                    update(updated, "Quiet hours updated.")
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } },
        )
    }

    DetailScaffold("Quiet hours", "Hold alerts during bedtime or focus time", SleepIndigo, Lucide.Moon, onBack) {
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IconBadge(Lucide.Moon, if (config.enabled) SleepIndigo else MaterialTheme.colorScheme.onSurfaceVariant, 44.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Quiet hours", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            AnimatedContent(
                                targetState = when {
                                    !config.enabled -> "Off"
                                    quietNow -> "Quiet now · alerts are held"
                                    else -> "Scheduled"
                                },
                                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(140)) },
                                label = "quietState",
                            ) { text ->
                                Text(text, fontSize = 12.sp, color = if (config.enabled && quietNow) SleepIndigo else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = config.enabled, onCheckedChange = { enabled ->
                            update(config.copy(enabled = enabled), if (enabled) "Quiet hours on." else "Quiet hours off.")
                        })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedPill("Starts ${minuteLabel(config.startMinute)}", { editing = "start" }, Modifier.weight(1f), icon = Lucide.Moon)
                        OutlinedPill("Ends ${minuteLabel(config.endMinute)}", { editing = "end" }, Modifier.weight(1f), icon = Lucide.Sun)
                    }
                    Text(quietWindowLength(config.startMinute, config.endMinute), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Allow calls during quiet hours", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                            Text("Incoming calls still alert on the band. Messages and app alerts are held.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = config.allowCalls, onCheckedChange = { update(config.copy(allowCalls = it)) })
                    }
                    AnimatedVisibility(
                        visible = message != null,
                        enter = expandVertically(tween(220)) + fadeIn(tween(200)),
                        exit = shrinkVertically(tween(180)) + fadeOut(tween(140)),
                    ) {
                        Text(message.orEmpty(), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = SleepIndigo)
                    }
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("Band silent state", if (ready) "Connected" else "Not connected")
                    Text("The phone tells the band when it is in silent mode (including quiet hours) so the band can mirror the do-not-disturb indicator. The band can also ask for the current state at any time.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 18.sp)
                    OutlinedPill("Send current state to band", {
                        onSendSilent(quietNow)
                        message = if (quietNow) "Sent: phone is quiet." else "Sent: phone is not quiet."
                    }, Modifier.fillMaxWidth(), enabled = ready, icon = Lucide.Smartphone)
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("What quiet hours do", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    Text("While quiet hours are active, phone notifications are not forwarded to the band, and call alerts are skipped unless calls are allowed above. This works on the phone and does not change the band's own Sleep mode or Do not disturb settings, which you can set in Band settings.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 18.sp)
                }
            }
        }
    }
}

// ================================================================ Night breathing / SpO2 report

@Composable
internal fun NightReportDetail(state: BandUiState, onBack: () -> Unit) {
    val health = state.health
    val report = remember(health) { HealthInsights.nightReport(health) }
    DetailScaffold("Night report", "Breathing, oxygen and heart rate in sleep", OxygenTeal, Lucide.Waves, onBack) {
        if (report == null) {
            item {
                HealthCard {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        EmptyState("No night data yet. Wear the band overnight with sleep and SpO₂ monitoring on, then sync. A night report needs at least one sleep session or an overnight oxygen reading.")
                    }
                }
            }
        } else {
            val sleep = report.sleep
            item {
                HealthCard {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    report.date?.format(DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.getDefault())) ?: "Latest oxygen reading",
                                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (sleep != null) {
                                    AnimatedValueText(formatDuration(sleep.asleepMin), 32.sp, SleepIndigo)
                                    Text("${formatTime(sleep.start)} – ${formatTime(sleep.end)}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    Text("No sleep session recorded", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                            report.score?.let { ScoreRing(it, SleepIndigo) }
                        }
                        if (sleep != null) {
                            SleepStageBar(sleep, 14.dp)
                            SleepLegend(sleep)
                        }
                    }
                }
            }
            item {
                HealthCard {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionTitle("Oxygen & pulse", "Real band readings")
                        StatGrid(listOf(
                            Triple("Avg SpO₂", report.avgSpo2?.let { "$it%" } ?: "–", OxygenTeal),
                            Triple("Lowest SpO₂", report.minSpo2?.let { "$it%" } ?: "–", if ((report.minSpo2 ?: 100) < 90) MoveOrange else OxygenTeal),
                            Triple("Highest SpO₂", report.maxSpo2?.let { "$it%" } ?: "–", OxygenTeal),
                            Triple("Sleeping HR", report.avgHr?.let { "$it bpm" } ?: "–", HeartRed),
                            Triple("Resting baseline", report.restingBaseline?.let { "$it bpm" } ?: "–", HeartRed),
                        ))
                    }
                }
            }
            if (report.notes.isNotEmpty()) {
                item { InsightCards(report.notes) }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Lucide.Waves, contentDescription = null, tint = OxygenTeal, modifier = Modifier.size(18.dp))
                        Text("Breathing quality", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Text("Respiratory rate and breathing-disruption estimates are not in the band's synced summary yet; they need a raw overnight sleep capture to read the breathing fields. This report only shows real values the band already sends: sleep stages, sleeping heart rate and overnight SpO₂.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 18.sp)
                    Text("Wellness tracking only, not a medical test. A loose fit or arm position can lower a reading.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
internal fun WorkoutReviewDetail(
    state: BandUiState,
    onBack: () -> Unit,
    onUpdateWorkouts: (Set<String>, WorkoutEntry?) -> Unit,
) {
    val health = state.health
    val clusters = remember(health) { HealthInsights.workoutReview(health) }
    var dismissed by remember { mutableStateOf(setOf<String>()) }
    var message by remember { mutableStateOf<String?>(null) }
    val visible = clusters.filter { c -> c.workouts.none { it.key in dismissed } }

    DetailScaffold("Workout review", "Check duplicate or overlapping recordings", StepsGreen, Lucide.GitMerge, onBack) {
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Review suggestions", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    Text("Overlapping sessions and very short Free Training entries can be auto-detected duplicates. Merging combines overlapping recordings into one session and keeps the largest value for distance, calories and heart-rate zones instead of adding them together. Changes only affect this phone's stored history, not the band.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 18.sp)
                    AnimatedVisibility(
                        visible = message != null,
                        enter = expandVertically(tween(220)) + fadeIn(tween(200)),
                        exit = shrinkVertically(tween(180)) + fadeOut(tween(140)),
                    ) {
                        Text(message.orEmpty(), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = StepsGreen)
                    }
                }
            }
        }
        if (visible.isEmpty()) {
            item {
                HealthCard {
                    Column(Modifier.padding(18.dp)) {
                        EmptyState("Nothing to review. Overlapping sessions or very short auto-detected Free Training workouts will appear here after a sync.")
                    }
                }
            }
        }
        items(visible, key = { c -> c.workouts.joinToString("|") { it.key } }) { cluster ->
            HealthCard(Modifier.animateItem()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconBadge(Lucide.TriangleAlert, MoveOrange, 30.dp)
                        Text(cluster.reason, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                    }
                    cluster.workouts.forEach { w ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "${SportNames.emoji(w.sport)} ${SportNames.name(w.sport)} · ${formatDuration((w.duration / 60).coerceAtLeast(1))}",
                                fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                buildString {
                                    append(formatDateTime(w.start))
                                    w.distanceM?.takeIf { it > 0 }?.let { append(" · ${formatDistance(it)}") }
                                    w.activeKcal?.let { append(" · $it kcal") }
                                    w.avgHr?.let { append(" · $it bpm") }
                                },
                                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    val keys = cluster.workouts.map { it.key }.toSet()
                    if (cluster.workouts.size > 1) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryPill("Merge", {
                                val merged = HealthInsights.mergeWorkouts(cluster.workouts)
                                if (merged != null) {
                                    onUpdateWorkouts(keys, merged)
                                    message = "Merged ${cluster.workouts.size} recordings into one session."
                                }
                            }, Modifier.weight(1f), icon = Lucide.GitMerge)
                            OutlinedPill("Keep", { dismissed = dismissed + keys }, Modifier.weight(1f), icon = Lucide.X)
                        }
                        OutlinedPill("Keep only the longest", {
                            val longest = cluster.workouts.maxByOrNull { it.duration } ?: cluster.workouts.first()
                            onUpdateWorkouts(keys - longest.key, null)
                            message = "Removed ${cluster.workouts.size - 1} shorter duplicate recording(s)."
                        }, Modifier.fillMaxWidth(), icon = Lucide.Check)
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedPill("Remove", {
                                onUpdateWorkouts(keys, null)
                                message = "Removed the short recording."
                            }, Modifier.weight(1f), icon = Lucide.Trash2)
                            OutlinedPill("Keep", { dismissed = dismissed + keys }, Modifier.weight(1f), icon = Lucide.X)
                        }
                    }
                }
            }
        }
    }
}

// ================================================================ Readiness, briefings, baselines & sleep trends

private fun readinessColor(score: Int): Color = when {
    score >= 80 -> StepsGreen
    score >= 60 -> OxygenTeal
    else -> MoveOrange
}

@Composable
private fun AnimatedProgressBar(progress: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 8.dp) {
    SharedProgressBar(progress = progress, color = color, modifier = modifier, height = height)
}

@Composable
internal fun ReadinessCard(readiness: Readiness?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    HealthCard(modifier, onClick = onClick) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CardHeader(Lucide.Gauge, SleepIndigo, "Readiness", if (readiness == null) "Waiting for sleep & resting HR" else "Daily recovery estimate") {
                Icon(Lucide.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            }
            if (readiness == null) {
                EmptyState("Sync after a night's sleep to unlock your daily readiness score.")
            } else {
                val color = readinessColor(readiness.score)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    ScoreRing(readiness.score, color)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AnimatedValueText(readiness.level, 20.sp, color)
                        Text(readiness.reason, fontSize = 12.sp, lineHeight = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    readiness.components.take(4).forEach { component ->
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                .background(color.copy(alpha = 0.08f)).padding(horizontal = 8.dp, vertical = 7.dp),
                        ) {
                            Text(component.label, fontSize = 10.sp, maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            AnimatedValueText("${component.score}", 15.sp, color, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartAlertRow(alert: SmartAlert) {
    val color = when (alert.tone) {
        Tone.WARN -> MoveOrange
        Tone.GOOD -> StepsGreen
        Tone.INFO -> OxygenTeal
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(color.copy(alpha = 0.10f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            if (alert.tone == Tone.WARN) Lucide.TriangleAlert else Lucide.BadgeCheck,
            contentDescription = null, tint = color, modifier = Modifier.size(16.dp),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(alert.title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = color)
            Text(alert.detail, fontSize = 12.sp, lineHeight = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun MorningBriefingCard(
    briefing: MorningBriefing,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    maxAlerts: Int = 2,
    emptyText: String? = null,
) {
    if (briefing.lines.isEmpty() && briefing.alerts.isEmpty() && emptyText == null) return
    HealthCard(modifier, onClick = onClick) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CardHeader(
                Lucide.Sunrise, MoveOrange, "Morning briefing · ${briefing.date.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))}",
                "Today only · measured values",
            ) {
                if (onClick != null) {
                    Icon(Lucide.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
            if (briefing.lines.isEmpty() && briefing.alerts.isEmpty()) {
                EmptyState(emptyText ?: "No briefing yet. Sync after a night's sleep; it only uses today's measured values.")
            } else {
                briefing.lines.forEach { line ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                        Box(Modifier.padding(top = 6.dp).size(6.dp).clip(RoundedCornerShape(50)).background(MoveOrange))
                        Text(line, fontSize = 13.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                    }
                }
                briefing.alerts.take(maxAlerts).forEach { alert -> SmartAlertRow(alert) }
                if (briefing.alerts.size > maxAlerts) {
                    Text(
                        "+${briefing.alerts.size - maxAlerts} more alert${if (briefing.alerts.size - maxAlerts == 1) "" else "s"}",
                        fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun BaselineRowView(row: BaselineRow, index: Int) {
    val statusColor = when (row.status) {
        BaselineStatus.NORMAL -> StepsGreen
        BaselineStatus.HIGH, BaselineStatus.LOW -> MoveOrange
        BaselineStatus.BUILDING -> MaterialTheme.colorScheme.onSurfaceVariant
        BaselineStatus.NO_DATA -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val statusText = when (row.status) {
        BaselineStatus.NORMAL -> "Within usual"
        BaselineStatus.HIGH -> "Above usual"
        BaselineStatus.LOW -> "Below usual"
        BaselineStatus.BUILDING -> "Building (${row.samples}/5 days)"
        BaselineStatus.NO_DATA -> "No data yet"
    }
    fun fmt(value: Double?): String {
        if (value == null) return "–"
        return if (row.duration) formatDuration(value.roundToInt())
        else "${value.roundToInt()}${if (row.unit.isEmpty()) "" else " ${row.unit}"}"
    }
    val latest = fmt(row.latest)
    val usual = fmt(row.average)
    val rangeText = if (row.low != null && row.high != null) {
        if (row.duration) "${formatDuration(row.low.roundToInt())}–${formatDuration(row.high.roundToInt())}"
        else "${row.low.roundToInt()}–${row.high.roundToInt()}"
    } else "–"
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(statusColor),
            )
            Text(row.label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f).padding(start = 8.dp))
            Box(
                Modifier.clip(RoundedCornerShape(6.dp)).background(statusColor.copy(alpha = 0.10f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(statusText, fontSize = 9.sp, fontWeight = FontWeight.Medium, color = statusColor)
            }
        }
        if (row.status == BaselineStatus.BUILDING) {
            AnimatedProgressBar(row.samples / 5f, SleepIndigo, height = 5.dp)
            Text("${row.samples} of 5 days synced · keep wearing the band to complete your baseline", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else if (row.status == BaselineStatus.NO_DATA) {
            Text("No readings in the last 14 days · baseline appears after your first synced value", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Latest", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    AnimatedValueText(latest, 17.sp, statusColor, fontWeight = FontWeight.SemiBold)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Usual (avg)", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(usual, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Range", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(rangeText, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            row.deltaPct?.let { delta ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        if (delta >= 0) Lucide.TrendingUp else Lucide.TrendingDown,
                        contentDescription = null, tint = if (delta >= 0) StepsGreen else MoveOrange,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        "Latest is ${if (delta >= 0) "+" else ""}$delta% vs your usual${row.latestDate?.let { " (${it.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))})" } ?: ""}",
                        fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun PatternRowView(pattern: PatternInsight, index: Int) {
    val positive = pattern.strength >= 0
    val color = if (positive) OxygenTeal else SleepIndigo
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.08f)).padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        IconBadge(if (positive) Lucide.TrendingUp else Lucide.TrendingDown, color, 26.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(pattern.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Text("r ${"%.2f".format(Locale.US, pattern.strength)} · ${pattern.days}d", fontSize = 10.sp, color = color)
            }
            Text(pattern.detail, fontSize = 12.sp, lineHeight = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun readinessComponentIcon(label: String): ImageVector = when {
    label.contains("heart", ignoreCase = true) -> Lucide.HeartPulse
    label.contains("load", ignoreCase = true) -> Lucide.Activity
    label.contains("sleep", ignoreCase = true) -> Lucide.Moon
    else -> Lucide.Gauge
}

private fun readinessScoreWord(score: Int): String = when {
    score >= 80 -> "Good"
    score >= 60 -> "Fair"
    else -> "Low"
}

@Composable
private fun ReadinessHeroCard(readiness: Readiness?) {
    if (readiness == null) {
        HealthCard {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CardHeader(Lucide.Gauge, SleepIndigo, "Today's readiness", "Daily estimate") {}
                EmptyState("No readiness estimate yet. It needs at least two of: last night's sleep score, sleep duration, today's resting heart rate against a 7-day baseline, or yesterday's activity load. Nothing is estimated when the data is missing.")
            }
        }
        return
    }
    val color = readinessColor(readiness.score)
    val shape = RoundedCornerShape(24.dp)
    Box(
        Modifier.fillMaxWidth().clip(shape)
            .background(Brush.verticalGradient(listOf(color.copy(alpha = 0.20f), color.copy(alpha = 0.04f))))
            .border(1.dp, color.copy(alpha = 0.22f), shape),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("TODAY'S READINESS", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    readiness.sleepDate?.let { date ->
                        Text("Sleep from ${date.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(
                    Modifier.clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.16f)).padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(color))
                    Text(readiness.level, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = color)
                }
            }
            Box(contentAlignment = Alignment.Center) {
                AnimatedRing(readiness.score / 100f, color, 168.dp, strokeFraction = 0.085f)
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    AnimatedValueText(readiness.score.toString(), 48.sp, color)
                    Text("out of 100", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(
                readiness.reason,
                fontSize = 14.sp, lineHeight = 20.sp, textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (readiness.components.isNotEmpty()) {
                Column(
                    Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    readiness.components.sortedByDescending { it.weight }.forEach { component ->
                        val c = readinessColor(component.score)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(c.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(readinessComponentIcon(component.label), contentDescription = null, tint = c, modifier = Modifier.size(14.dp))
                            }
                            Text(component.label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            Text("${component.score} / 100", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadinessComponentCard(component: ReadinessComponent) {
    val c = readinessColor(component.score)
    val icon = readinessComponentIcon(component.label)
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(c.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, contentDescription = null, tint = c, modifier = Modifier.size(19.dp)) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(component.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Text(component.detail, fontSize = 12.sp, lineHeight = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${component.score}", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = c)
                Text("score", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        AnimatedProgressBar(component.score / 100f, c, height = 8.dp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Weight ${(component.weight * 100).roundToInt()}%", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(readinessScoreWord(component.score), fontSize = 11.sp, fontWeight = FontWeight.Medium, color = c)
        }
    }
}

@Composable
internal fun ReadinessDetail(state: BandUiState, onBack: () -> Unit) {
    val health = state.health
    val readiness = remember(health) { HealthInsights.readiness(health) }
    val briefing = remember(health) { HealthInsights.morningBriefing(health) }
    val baselines = remember(health) { HealthInsights.baselines(health) }
    val patterns = remember(health) { HealthInsights.patterns(health) }
    DetailScaffold("Readiness", "Your daily recovery estimate", SleepIndigo, Lucide.Gauge, onBack) {
        item { ReadinessHeroCard(readiness) }
        if (readiness != null && readiness.components.isNotEmpty()) {
            item { SectionTitle("What shaped today's score", "Missing parts are skipped and weights are rebalanced") }
            items(readiness.components.sortedByDescending { it.weight }) { component ->
                ReadinessComponentCard(component)
            }
            if (readiness.missing.isNotEmpty()) {
                item {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)).padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top,
                    ) {
                        Icon(Lucide.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                        Text(
                            "Not included: ${readiness.missing.joinToString(", ")}.",
                            fontSize = 12.sp, lineHeight = 17.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item {
                Text(
                    "Wellness estimate only, not medical advice. HRV is not sent by this band, so it is never shown or invented.",
                    fontSize = 11.sp, lineHeight = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item { SectionTitle("Morning briefing", "Only measured values") }
        item {
            MorningBriefingCard(
                briefing, onClick = null, maxAlerts = 6,
                emptyText = "No briefing yet. Sync after a night's sleep; it only uses measured values.",
            )
        }
        item { SectionTitle("Your normal range", "Last 14 days · latest vs your usual range") }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CardHeader(Lucide.ChartColumn, OxygenTeal, "Personal baselines", "Flags mean outside your own range, not a diagnosis") {}
                    val baselineRows = baselines.filter { it.samples > 0 }
                    if (baselineRows.isEmpty()) {
                        EmptyState("Baselines build from your own synced readings. Nothing is shown until there are real values.")
                    } else {
                        baselineRows.forEachIndexed { index, row -> BaselineRowView(row, index) }
                    }
                }
            }
        }
        item { SectionTitle("Patterns", "Pairings across at least 7 days · not cause") }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CardHeader(Lucide.Lightbulb, MoveOrange, "Your patterns", "Shown only when a relationship is clear") {}
                    if (patterns.isEmpty()) {
                        EmptyState("Patterns appear after at least 7 paired days of real data and only when a relationship is clear. Nothing is shown yet.")
                    } else {
                        patterns.forEachIndexed { index, pattern -> PatternRowView(pattern, index) }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SleepPatternsCard(trend: SleepTrend?, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    HealthCard(modifier, onClick = onClick) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CardHeader(Lucide.ChartColumn, SleepIndigo, "Sleep efficiency & stages", "Recent nights${if (onClick != null) " · tap for details" else ""}") {
                if (onClick != null) {
                    Icon(Lucide.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
            if (trend == null) {
                EmptyState("Sleep efficiency and stage trends appear after a night with real sleep data.")
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                            .background(SleepIndigo.copy(alpha = 0.10f)).padding(10.dp),
                    ) {
                        Text("Efficiency", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        AnimatedValueText(trend.efficiencyPct?.let { "$it%" } ?: "–", 22.sp, SleepIndigo)
                        trend.efficiencyDelta?.let { delta ->
                            Text(
                                if (delta == 0) "No change vs earlier nights" else "${if (delta > 0) "+" else ""}$delta pts vs earlier nights",
                                fontSize = 10.sp, color = if (delta > 0) StepsGreen else if (delta < 0) MoveOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                            .background(SleepIndigo.copy(alpha = 0.10f)).padding(10.dp),
                    ) {
                        Text("Avg asleep", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        AnimatedValueText(formatDuration(trend.avgAsleepMin), 22.sp, SleepIndigo)
                        trend.asleepDeltaMin?.let { delta ->
                            Text(
                                if (delta == 0) "Steady vs earlier nights" else "${if (delta > 0) "+" else "−"}${formatDuration(kotlin.math.abs(delta))} vs earlier nights",
                                fontSize = 10.sp, color = if (delta > 0) StepsGreen else if (delta < 0) MoveOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (trend.stageNights > 0 && trend.deepPct != null && trend.lightPct != null && trend.remPct != null) {
                    Text(
                        "Stage mix · ${trend.stageNights} staged night${if (trend.stageNights == 1) "" else "s"}",
                        fontSize = 12.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp))) {
                        listOf(
                            trend.deepPct to DeepBlue,
                            trend.lightPct to LightBlue,
                            trend.remPct to RemPurple,
                        ).forEach { (pct, color) ->
                            if (pct > 0) Box(Modifier.weight(pct.toFloat()).height(12.dp).background(color))
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf(
                            "Deep ${trend.deepPct}%" to DeepBlue,
                            "Light ${trend.lightPct}%" to LightBlue,
                            "REM ${trend.remPct}%" to RemPurple,
                        ).forEach { (label, color) ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(color))
                                Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    trend.avgDeepMin?.let { deep ->
                        Text(
                            "Average per staged night: Deep ${formatMinutes(deep)} · Light ${formatMinutes(trend.avgLightMin ?: 0)} · REM ${formatMinutes(trend.avgRemMin ?: 0)}",
                            fontSize = 11.sp, lineHeight = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    EmptyState("Deep, light and REM stages were not reported for these nights, so no stage mix is drawn.")
                }
                if (trend.nights.any { it.efficiencyPct != null }) {
                    Text("Efficiency by night", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                    BarChart(
                        trend.nights.map { it.efficiencyPct?.toFloat() },
                        trend.nights.map { it.date.format(DateTimeFormatter.ofPattern("EE", Locale.getDefault())) },
                        SleepIndigo, Modifier.fillMaxWidth().height(120.dp), goal = 100f,
                        valueLabel = { "${it.roundToInt()}%" },
                    )
                }
            }
        }
    }
}

@Composable
internal fun OvernightCurvesCard(entry: SleepEntry, modifier: Modifier = Modifier) {
    HealthCard(modifier) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            CardHeader(Lucide.HeartPulse, HeartRed, "Overnight curves", "Timed pulse and oxygen inside this sleep")
            Text("Heart rate", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
            if (entry.hrSeries.isNotEmpty()) {
                val points = entry.hrSeries.sortedBy { it.time }.map { it.time to it.value.toFloat() }
                val minV = points.minOf { it.second }
                val maxV = points.maxOf { it.second }
                LineChart(
                    points, HeartRed,
                    Modifier.fillMaxWidth().height(160.dp),
                    minY = (minV - 10f).coerceAtLeast(30f),
                    maxY = (maxV + 10f).coerceAtMost(220f),
                    startSec = entry.start,
                    endSec = entry.end,
                    xLabels = listOf(formatTime(entry.start), formatTime((entry.start + entry.end) / 2), formatTime(entry.end)),
                    axisLabels = true,
                    monitorStyle = true,
                )
                StatTiles(listOf(
                    Triple("Average", "${points.map { it.second }.average().roundToInt()} bpm", HeartRed),
                    Triple("Lowest", "${minV.roundToInt()} bpm", HeartRed),
                    Triple("Highest", "${maxV.roundToInt()} bpm", HeartRed),
                ))
                Text("${points.size} timed HR samples from the sleep file.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Optical (PPG) pulse sensing · wellness estimate, not a medical ECG.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 14.sp)
            } else {
                EmptyState("This sleep file carried no timed heart-rate series. Timed overnight HR appears here when the band includes it; average HR is still shown above when reported.")
            }
            Spacer(Modifier.height(2.dp))
            Text("Blood oxygen", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
            if (entry.spo2Series.isNotEmpty()) {
                val points = entry.spo2Series.sortedBy { it.time }.map { it.time to it.value.toFloat() }
                val minV = points.minOf { it.second }
                val maxV = points.maxOf { it.second }
                LineChart(
                    points, OxygenTeal,
                    Modifier.fillMaxWidth().height(160.dp),
                    minY = (minV - 3f).coerceAtLeast(70f),
                    maxY = 100f,
                    startSec = entry.start,
                    endSec = entry.end,
                    xLabels = listOf(formatTime(entry.start), formatTime((entry.start + entry.end) / 2), formatTime(entry.end)),
                    axisLabels = true,
                    labelSuffix = "%",
                )
                StatTiles(listOf(
                    Triple("Average", "${points.map { it.second }.average().roundToInt()}%", OxygenTeal),
                    Triple("Lowest", "${minV.roundToInt()}%", OxygenTeal),
                    Triple("Highest", "${maxV.roundToInt()}%", OxygenTeal),
                ))
                Text("${points.size} timed SpO₂ samples from the sleep file.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                EmptyState("This sleep file carried no timed SpO₂ series. Summary SpO₂ and manual readings stay on the SpO₂ page.")
            }
        }
    }
}

