package com.redmibandpro.apple.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import club.touchtech.openmemeband.protocol.activity.SleepStage
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Moon
import com.redmibandpro.apple.band.BandUiState
import com.redmibandpro.apple.data.DayMetrics
import com.redmibandpro.apple.data.HealthData
import com.redmibandpro.apple.data.MinutePoint
import com.redmibandpro.apple.data.SleepEntry
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

internal val HeartRed = Color(0xFFFF2D55)
internal val MoveOrange = Color(0xFFFF9500)
internal val SleepIndigo = Color(0xFF5E5CE6)
internal val OxygenTeal = Color(0xFF30B0C7)
internal val StressOrange = Color(0xFFFF9F0A)
internal val StepsGreen = Color(0xFF34C759)
internal val DeepBlue = Color(0xFF1E3A8A)
internal val LightBlue = Color(0xFF60A5FA)
internal val RemPurple = Color(0xFFA78BFA)
internal val AwakeOrange = Color(0xFFFFB020)

internal const val GOAL_STEPS = 8000
internal const val GOAL_KCAL = 350
internal const val GOAL_STANDING = 12
internal const val GOAL_SLEEP_MIN = 480
internal const val GOAL_ACTIVE_MIN = 150

internal enum class Detail {
    STEPS, HEART, SLEEP, SPO2, STRESS, CALORIES, WORKOUT, BAND_SETTINGS, ALARMS, NOTIFICATION_APPS, PROFILE, EXPORT, LANGUAGE, LOGS,
    CALENDAR, TRENDS, CYCLE, REPORT, CALIBRATION, QUIET_HOURS,
    NIGHT_REPORT, WORKOUT_REVIEW,
    STANDING, MEASUREMENTS, READINESS
}

internal enum class Range(val label: String) {
    DAY("Day"), WEEK("Week"), MONTH("Month")
}

internal fun dayStartSec(day: LocalDate): Long = day.atStartOfDay(ZoneId.systemDefault()).toEpochSecond()
internal fun nextDayStartSec(day: LocalDate): Long = day.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toEpochSecond()
internal fun dayHourLabels(): List<String> = listOf("00", "06", "12", "18", "24")

/** Combines the minute stream with on-demand readings, which the band sends in a separate file. */
internal fun metricPointsForDay(
    health: HealthData,
    day: LocalDate,
    minuteValue: (MinutePoint) -> Int?,
    manualKind: String,
): List<Pair<Long, Float>> {
    val start = dayStartSec(day)
    val end = nextDayStartSec(day)
    val points = linkedMapOf<Long, Float>()
    health.day(day)?.minutes.orEmpty().forEach { minute ->
        minuteValue(minute)?.let { points[minute.time] = it.toFloat() }
    }
    health.manual.asSequence()
        .filter { it.kind == manualKind && it.time in start until end }
        .forEach { points[it.time] = it.value.toFloat() }
    return points.entries.sortedBy { it.key }.map { it.key to it.value }
}

internal fun heartRatePointsForDay(
    health: HealthData,
    day: LocalDate,
    liveHeartRate: Int? = null,
): List<Pair<Long, Float>> {
    val points = linkedMapOf<Long, Float>()
    metricPointsForDay(health, day, { it.hr }, "HEART_RATE").forEach { points[it.first] = it.second }
    val metrics = health.day(day)
    val start = dayStartSec(day)
    val end = nextDayStartSec(day)
    // Daily summaries carry the exact times of the daily high and low. Plot those
    // real samples when minute detail is missing instead of leaving a blank graph.
    listOfNotNull(
        metrics?.minHrTime?.let { time -> metrics.minHr?.let { time to it } },
        metrics?.maxHrTime?.let { time -> metrics.maxHr?.let { time to it } },
    ).filter { (time, _) -> time in start until end }
        .forEach { (time, value) -> points.putIfAbsent(time, value.toFloat()) }
    if (day == LocalDate.now() && liveHeartRate != null) {
        points[System.currentTimeMillis() / 1000] = liveHeartRate.toFloat()
    }
    return points.entries.sortedBy { it.key }.map { it.key to it.value }
}

internal fun spo2PointsForDay(health: HealthData, day: LocalDate): List<Pair<Long, Float>> =
    metricPointsForDay(health, day, { it.spo2 }, "SPO2")

/** Night SpO2 measured in sleep for the night that ends on [day]. */
internal fun sleepSpo2ForDay(health: HealthData, day: LocalDate): Int? =
    health.sleep.filter { !it.nap && it.avgSpo2 != null && it.sleepDate == day }.maxByOrNull { it.end }?.avgSpo2

/** Average of manual SpO2 checks on [day], when the band summary has no SpO2 value. */
internal fun manualSpo2AvgForDay(health: HealthData, day: LocalDate): Int? {
    val values = health.manual
        .filter { it.kind == "SPO2" && it.time in dayStartSec(day) until nextDayStartSec(day) }
        .map { it.value }
    return values.takeIf { it.isNotEmpty() }?.average()?.roundToInt()
}

/** Best SpO2 value for a day: band daily average, then night sleep average, then manual checks. */
internal fun bestSpo2ForDay(health: HealthData, day: LocalDate): Int? =
    health.day(day)?.avgSpo2 ?: sleepSpo2ForDay(health, day) ?: manualSpo2AvgForDay(health, day)

internal fun stressPointsForDay(health: HealthData, day: LocalDate): List<Pair<Long, Float>> =
    metricPointsForDay(health, day, { it.stress }, "STRESS")

internal val AppleEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Composable
internal fun Modifier.pressScale(interactionSource: MutableInteractionSource, pressedScale: Float = 0.965f): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow),
        label = "press",
    )
    return graphicsLayer { scaleX = scale; scaleY = scale }
}

/** Smooth staggered entrance animation for cards and list rows (fade + slight lift). */
@Composable
internal fun StaggeredEntrance(
    index: Int = 0,
    key: Any = Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val progress = remember(key) { Animatable(0f) }
    LaunchedEffect(key) {
        val delay = (index.coerceIn(0, 6) * 40).toLong()
        if (delay > 0L) kotlinx.coroutines.delay(delay)
        progress.animateTo(1f, tween(300, easing = AppleEaseOut))
    }
    Box(
        modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * 20f
        },
    ) { content() }
}

/** Gentle breathing status dot for live / connected states. */
@Composable
internal fun PulsingDot(color: Color, active: Boolean = true, size: Dp = 8.dp) {
    val transition = rememberInfiniteTransition(label = "pulseDot")
    val halo by if (active) {
        transition.animateFloat(
            initialValue = 1f,
            targetValue = 2.1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "pulseHalo",
        )
    } else remember { mutableStateOf(1f) }
    val haloAlpha by if (active) {
        transition.animateFloat(
            initialValue = 0.48f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "pulseAlpha",
        )
    } else remember { mutableStateOf(0f) }
    Box(Modifier.size(size * 2f), contentAlignment = Alignment.Center) {
        if (active) {
            Box(
                Modifier.size(size).graphicsLayer {
                    scaleX = halo
                    scaleY = halo
                    alpha = haloAlpha
                }.clip(CircleShape).background(color),
            )
        }
        Box(Modifier.size(size).clip(CircleShape).background(color))
    }
}

/** Shared smooth animated progress bar used across Summary, Readiness, Sleep and Activity cards. */
@Composable
internal fun SharedProgressBar(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    trackColor: Color = color.copy(alpha = 0.14f),
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(progress) {
        anim.animateTo(progress.coerceIn(0f, 1f), tween(550, easing = AppleEaseOut))
    }
    Box(
        modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(50)).background(trackColor),
    ) {
        if (anim.value > 0.005f) {
            Box(
                Modifier.fillMaxWidth(anim.value.coerceIn(0.01f, 1f)).height(height)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.78f), color))),
            )
        }
    }
}

/** Clean collapsible card with rotating chevron and smooth expand/collapse animation. */
@Composable
internal fun AnimatedExpandableCard(
    icon: ImageVector,
    color: Color,
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val chevronRot by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "expandChevron",
    )
    HealthCard(modifier) {
        Column(Modifier.fillMaxWidth()) {
            val interaction = remember { MutableInteractionSource() }
            Row(
                Modifier.fillMaxWidth()
                    .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IconBadge(icon, color, 34.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(
                    Modifier.size(28.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Lucide.ChevronDown,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp).graphicsLayer { rotationZ = chevronRot },
                    )
                }
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)) + fadeIn(tween(200)),
                exit = shrinkVertically(tween(200)) + fadeOut(tween(140)),
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    content = content,
                )
            }
        }
    }
}

@Composable
internal fun HealthCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val dark = isSystemInDarkTheme()
    val interaction = remember { MutableInteractionSource() }
    val clickModifier = if (onClick != null) {
        Modifier.pressScale(interaction).clickable(
            interactionSource = interaction,
            indication = LocalIndication.current,
            onClick = onClick,
        )
    } else Modifier
    Surface(
        modifier = modifier.fillMaxWidth().then(clickModifier).animateContentSize(
            animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
        ),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (dark) 0.75.dp else 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (dark) 0.55f else 0.42f),
        ),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) { content() }
}

@Composable
internal fun IconBadge(icon: ImageVector, color: Color, size: Dp = 28.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.34f)).background(
            Brush.linearGradient(listOf(color.copy(alpha = 0.20f), color.copy(alpha = 0.10f))),
        ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(size * 0.52f))
    }
}

@Composable
internal fun AnimatedValueText(
    value: String,
    fontSize: TextUnit,
    color: Color,
    fontWeight: FontWeight = FontWeight.Bold,
) {
    AnimatedContent(
        targetState = value,
        transitionSpec = {
            (fadeIn(tween(220)) + slideInVertically { it / 3 }) togetherWith
                (fadeOut(tween(140)) + slideOutVertically { -it / 3 })
        },
        label = "value",
    ) { v ->
        Text(
            v, fontSize = fontSize, fontWeight = fontWeight, color = color,
            letterSpacing = (-0.5).sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun MiniStat(label: String, value: String, color: Color) {
    Column {
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = color)
    }
}

@Composable
internal fun CardHeader(icon: ImageVector, color: Color, title: String, subtitle: String?, trailing: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        IconBadge(icon, color, 34.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, fontSize = 11.sp, lineHeight = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        trailing?.invoke()
    }
}

@Composable
internal fun StatTiles(items: List<Triple<String, String, Color>>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { (label, value, color) ->
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(label, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AnimatedValueText(value, 15.sp, color, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
internal fun BigValue(value: String, color: Color) {
    Text(value, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = color, letterSpacing = (-0.5).sp)
}

@Composable
internal fun SectionTitle(title: String, subtitle: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        if (subtitle != null) {
            Text(subtitle, fontSize = 12.sp, lineHeight = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun EmptyState(text: String) {
    Text(text, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 18.sp)
}

@Composable
internal fun AnimatedRing(
    progress: Float,
    color: Color,
    size: Dp,
    label: String? = null,
    strokeFraction: Float = 0.09f,
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(progress) {
        anim.animateTo(progress.coerceIn(0f, 1f), tween(900, easing = FastOutSlowInEasing))
    }
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = this.size.minDimension * strokeFraction
            val d = this.size.minDimension - stroke
            val topLeft = Offset((this.size.width - d) / 2, (this.size.height - d) / 2)
            drawArc(color.copy(alpha = 0.16f), 0f, 360f, false, topLeft, Size(d, d), style = Stroke(stroke, cap = StrokeCap.Round))
            drawArc(color, -90f, 360f * anim.value, false, topLeft, Size(d, d), style = Stroke(stroke, cap = StrokeCap.Round))
        }
        if (label != null) Text(label, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

/** Ring animation runs once per app session. Later Summary visits show the result at once. */
internal object ActivityRingIntro {
    var played: Boolean = false
}

@Composable
internal fun ActivityRings(steps: Int, kcal: Int, standing: Int, modifier: Modifier = Modifier) {
    val p1 = remember { Animatable(0f) }
    val p2 = remember { Animatable(0f) }
    val p3 = remember { Animatable(0f) }
    LaunchedEffect(steps, kcal, standing) {
        val target1 = (steps / GOAL_STEPS.toFloat()).coerceIn(0f, 1f)
        val target2 = (kcal / GOAL_KCAL.toFloat()).coerceIn(0f, 1f)
        val target3 = (standing / GOAL_STANDING.toFloat()).coerceIn(0f, 1f)
        if (!ActivityRingIntro.played) {
            ActivityRingIntro.played = true
            p1.animateTo(target1, tween(1100, easing = FastOutSlowInEasing))
            p2.animateTo(target2, tween(1100, delayMillis = 120, easing = FastOutSlowInEasing))
            p3.animateTo(target3, tween(1100, delayMillis = 240, easing = FastOutSlowInEasing))
        } else {
            p1.snapTo(target1)
            p2.snapTo(target2)
            p3.snapTo(target3)
        }
    }
    val track = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = this.size.minDimension * 0.095f
            val gap = stroke * 1.36f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val rings = listOf(
                Triple(p1.value, StepsGreen, 0f),
                Triple(p2.value, MoveOrange, gap),
                Triple(p3.value, OxygenTeal, gap * 2),
            )
            rings.forEach { (progress, color, inset) ->
                val d = this.size.minDimension - inset * 2 - stroke
                val topLeft = Offset((this.size.width - d) / 2f, (this.size.height - d) / 2f)
                val ringSize = Size(d, d)
                drawArc(track, 0f, 360f, false, topLeft, ringSize, style = Stroke(stroke, cap = StrokeCap.Round))
                if (progress > 0.005f) {
                    val sweep = 360f * progress
                    // Soft glow under the filled arc.
                    drawArc(color.copy(alpha = 0.22f), -90f, sweep, false, topLeft, ringSize, style = Stroke(stroke * 1.5f, cap = StrokeCap.Round))
                    // Filled arc with a light-to-solid sweep.
                    val brush = Brush.sweepGradient(
                        colors = listOf(color.copy(alpha = 0.5f), color, color.copy(alpha = 0.85f)),
                        center = center,
                    )
                    drawArc(brush, -90f, sweep, false, topLeft, ringSize, style = Stroke(stroke, cap = StrokeCap.Round))
                    // White highlight at the arc tip.
                    val angle = Math.toRadians((-90f + sweep).toDouble())
                    val radius = d / 2f
                    val tip = Offset(
                        center.x + (radius * cos(angle)).toFloat(),
                        center.y + (radius * sin(angle)).toFloat(),
                    )
                    drawCircle(Color.White.copy(alpha = 0.6f), radius = stroke * 0.17f, center = tip)
                }
            }
        }
    }
}

@Composable
internal fun ScoreRing(score: Int, color: Color) {
    Box(Modifier.size(76.dp), contentAlignment = Alignment.Center) {
        AnimatedRing(score / 100f, color, 76.dp, strokeFraction = 0.10f)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedValueText("$score", 20.sp, color, fontWeight = FontWeight.Bold)
            Text("score", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun BarChart(
    values: List<Float?>,
    labels: List<String>,
    color: Color,
    modifier: Modifier = Modifier,
    goal: Float? = null,
    valueLabel: ((Float) -> String)? = null,
    onSelect: ((Int) -> Unit)? = null,
) {
    val maxValue = max(values.filterNotNull().maxOrNull() ?: 0f, goal ?: 0f).coerceAtLeast(1f)
    val anim = remember { Animatable(0f) }
    LaunchedEffect(values, goal) {
        anim.snapTo(0f)
        anim.animateTo(1f, tween(680, easing = AppleEaseOut))
    }
    var selected by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(values.size, values.firstOrNull(), values.lastOrNull()) { selected = null }
    val tipAnim = remember { Animatable(0f) }
    LaunchedEffect(selected) {
        tipAnim.animateTo(if (selected == null) 0f else 1f, tween(180, easing = AppleEaseOut))
    }
    val measurer = rememberTextMeasurer()
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surface
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().weight(1f).pointerInput(values.size, onSelect) {
            detectTapGestures { o ->
                if (values.isEmpty()) return@detectTapGestures
                val slot = size.width / values.size.coerceAtLeast(1)
                val i = (o.x / slot).toInt().coerceIn(0, values.size - 1)
                selected = if (selected == i) null else i
                onSelect?.invoke(i)
            }
        }) {
            val labelSpace = if (valueLabel != null && values.size <= 7) 15.dp.toPx() else 4.dp.toPx()
            val bottom = this.size.height - 2.dp.toPx()
            val top = labelSpace
            val slot = this.size.width / values.size.coerceAtLeast(1)
            val barWidth = (slot * 0.56f).coerceAtLeast(2.dp.toPx())
            if (goal != null && goal > 0f) {
                val y = bottom - (goal / maxValue) * (bottom - top)
                drawLine(color.copy(alpha = 0.35f), Offset(0f, y), Offset(this.size.width, y), strokeWidth = 1.dp.toPx())
            }
            values.forEachIndexed { i, v ->
                val x = slot * i + (slot - barWidth) / 2
                val staggerStart = (i.toFloat() / values.size.coerceAtLeast(1)) * 0.35f
                val localProgress = ((anim.value - staggerStart) / (1f - staggerStart)).coerceIn(0f, 1f)
                val h = ((v ?: 0f) / maxValue) * (bottom - top) * localProgress
                val barHeight = h.coerceAtLeast(if (v == null) 2.dp.toPx() else 3.dp.toPx())
                if (selected == i && v != null) {
                    drawRoundRect(
                        color = color.copy(alpha = 0.14f * tipAnim.value),
                        topLeft = Offset(x - 3.dp.toPx(), bottom - barHeight - 3.dp.toPx()),
                        size = Size(barWidth + 6.dp.toPx(), barHeight + 6.dp.toPx()),
                        cornerRadius = CornerRadius(barWidth / 2 + 3.dp.toPx(), barWidth / 2 + 3.dp.toPx()),
                    )
                }
                if (v == null) {
                    drawRoundRect(
                        color = color.copy(alpha = 0.12f),
                        topLeft = Offset(x, bottom - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 2, barWidth / 2),
                    )
                } else {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(color, color.copy(alpha = 0.58f)),
                            startY = bottom - barHeight, endY = bottom,
                        ),
                        topLeft = Offset(x, bottom - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 2, barWidth / 2),
                    )
                }
                if (valueLabel != null && v != null && values.size <= 7 && localProgress > 0.55f && selected != i) {
                    val layout = measurer.measure(valueLabel(v), style = TextStyle(fontSize = 9.sp, color = labelColor))
                    val tx = (slot * i + slot / 2 - layout.size.width / 2).coerceIn(0f, this.size.width - layout.size.width)
                    val ty = (bottom - h - layout.size.height - 1.dp.toPx()).coerceAtLeast(0f)
                    drawText(layout, topLeft = Offset(tx, ty))
                }
            }
            val tipIndex = selected?.takeIf { it in values.indices }
            val tipValue = tipIndex?.let { values[it] }
            if (tipIndex != null && tipValue != null) {
                val text = (valueLabel?.invoke(tipValue) ?: tipValue.toString()) +
                    (labels.getOrNull(tipIndex)?.takeIf { it.isNotBlank() }?.let { "  ·  $it" } ?: "")
                val layout = measurer.measure(text, style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = labelColor))
                val tw = layout.size.width + 12.dp.toPx()
                val th = layout.size.height + 8.dp.toPx()
                val barH = ((tipValue / maxValue) * (bottom - top)).coerceAtLeast(3.dp.toPx())
                val tx = (slot * tipIndex + slot / 2 - tw / 2).coerceIn(0f, (this.size.width - tw).coerceAtLeast(0f))
                val ty = (bottom - barH - th - 4.dp.toPx()).coerceAtLeast(0f)
                drawRoundRect(color = surfaceColor, topLeft = Offset(tx, ty), size = Size(tw, th), cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()), alpha = tipAnim.value)
                drawRoundRect(color = outlineColor.copy(alpha = 0.6f * tipAnim.value), topLeft = Offset(tx, ty), size = Size(tw, th), cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()), style = Stroke(width = 1.dp.toPx()))
                drawText(layout, topLeft = Offset(tx + 6.dp.toPx(), ty + 4.dp.toPx()), alpha = tipAnim.value)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            labels.forEach { label ->
                Text(
                    label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.weight(1f), maxLines = 1,
                )
            }
        }
    }
}

/** Continuous hospital-monitor scroll progress for live heart-rate charts. */
@Composable
private fun MonitorScrollProgress(): Float {
    val transition = rememberInfiniteTransition(label = "hrScroll")
    val animation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(5000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "hrScroll",
    )
    return animation
}

@Composable
internal fun LineChart(
    points: List<Pair<Long, Float>>,
    color: Color,
    modifier: Modifier = Modifier,
    minY: Float? = null,
    maxY: Float? = null,
    startSec: Long = dayStartSec(LocalDate.now()),
    endSec: Long = nextDayStartSec(LocalDate.now()),
    xLabels: List<String> = emptyList(),
    axisLabels: Boolean = false,
    labelSuffix: String = "",
    monitorStyle: Boolean = false,
    onSelectPoint: ((Pair<Long, Float>) -> Unit)? = null,
) {
    val sorted = points.sortedBy { it.first }
    if (sorted.isEmpty()) return
    val lo = minY ?: (sorted.minOf { it.second } - 5f)
    val hi = maxY ?: (sorted.maxOf { it.second } + 5f)
    val range = (hi - lo).coerceAtLeast(1f)
    val anim = remember { Animatable(0f) }
    LaunchedEffect(points.size, points.firstOrNull()?.first, points.lastOrNull()?.first, points.lastOrNull()?.second, minY, maxY) {
        anim.snapTo(0f)
        anim.animateTo(1f, tween(780, easing = AppleEaseOut))
    }
    var selected by remember { mutableStateOf<Pair<Long, Float>?>(null) }
    LaunchedEffect(points.size, points.firstOrNull()?.first, points.lastOrNull()?.first) { selected = null }
    val tipAnim = remember { Animatable(0f) }
    LaunchedEffect(selected) {
        tipAnim.animateTo(if (selected == null) 0f else 1f, tween(180, easing = AppleEaseOut))
    }
    val measurer = rememberTextMeasurer()
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surface
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val hrScroll = if (monitorStyle) MonitorScrollProgress() else 0f
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().weight(1f).pointerInput(points.size, startSec, endSec, axisLabels) {
            detectTapGestures { o ->
                if (sorted.isEmpty()) return@detectTapGestures
                val left = if (axisLabels) 30.dp.toPx() else 0f
                val usable = (size.width - left).coerceAtLeast(1f)
                val t = startSec + ((o.x - left) / usable).coerceIn(0f, 1f) * (endSec - startSec).coerceAtLeast(1)
                val nearest = sorted.minBy { kotlin.math.abs(it.first - t) }
                selected = if (selected?.first == nearest.first) null else nearest
                onSelectPoint?.invoke(nearest)
            }
        }) {
            val left = if (axisLabels) 30.dp.toPx() else 0f
            val right = this.size.width
            val scrollPx = hrScroll * (right - left)
            val top = if (axisLabels) 8.dp.toPx() else 6.dp.toPx()
            val bottom = this.size.height - 6.dp.toPx()
            repeat(4) { i ->
                val y = top + (bottom - top) * i / 3f
                drawLine(color.copy(alpha = 0.10f), Offset(left, y), Offset(right, y), strokeWidth = 1.dp.toPx())
            }
            if (monitorStyle) {
                val gridColor = color.copy(alpha = 0.07f)
                val step = 14.dp.toPx()
                var gx = left
                while (gx <= right) {
                    drawLine(gridColor, Offset(gx, top), Offset(gx, bottom), strokeWidth = 0.7.dp.toPx())
                    gx += step
                }
                var gy = top
                while (gy <= bottom) {
                    drawLine(gridColor, Offset(left, gy), Offset(right, gy), strokeWidth = 0.7.dp.toPx())
                    gy += step
                }
            }
            if (axisLabels) {
                listOf(hi to top, ((hi + lo) / 2f) to (top + bottom) / 2f, lo to bottom).forEach { (value, y) ->
                    val text = (if (value == value.toInt().toFloat()) value.toInt().toString() else "%.1f".format(value)) + labelSuffix
                    val layout = measurer.measure(text, style = TextStyle(fontSize = 9.sp, color = labelColor))
                    drawText(layout, topLeft = Offset(0f, (y - layout.size.height / 2f).coerceIn(0f, this.size.height - layout.size.height)))
                }
            }
            fun x(t: Long) = left + ((t - startSec).toFloat() / (endSec - startSec).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) * (right - left)
            fun xPos(t: Long) = x(t) - scrollPx
            fun y(v: Float) = bottom - ((v - lo) / range).coerceIn(0f, 1f) * (bottom - top)
            if (sorted.size == 1) {
                val (t, v) = sorted.first()
                val p = Offset(xPos(t), y(v))
                drawCircle(color.copy(alpha = 0.18f * anim.value), radius = 12.dp.toPx(), center = p)
                drawCircle(color, radius = 4.dp.toPx() * anim.value, center = p)
            } else {
                val visible = if (monitorStyle) {
                    // Continuous hospital-monitor scroll: shift every sample left by the scroll offset,
                    // keep only points inside the visible canvas so the trace runs right-to-left endlessly.
                    sorted.filter { (t, _) -> xPos(t) in (left - 20f)..(right + 20f) }
                } else {
                    sorted
                }
                val path = Path()
                val fill = Path()
                visible.forEachIndexed { i, (t, v) ->
                    val px = xPos(t)
                    val py = y(v)
                    if (i == 0) {
                        path.moveTo(px, py)
                        fill.moveTo(px, bottom)
                        fill.lineTo(px, py)
                    } else {
                        path.lineTo(px, py)
                        fill.lineTo(px, py)
                    }
                }
                if (visible.isNotEmpty()) {
                    fill.lineTo(xPos(visible.last().first), bottom)
                    fill.close()
                    drawPath(
                        fill,
                        Brush.verticalGradient(
                            listOf(color.copy(alpha = 0.24f * anim.value), color.copy(alpha = 0f)),
                            startY = top, endY = bottom,
                        ),
                    )
                }
                if (monitorStyle) {
                    // Live monitor style: continuous hospital-monitor scroll, trace runs right to left.
                    drawPath(path, color.copy(alpha = 0.16f), style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(path, color, style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round))
                    visible.forEach { (t, v) ->
                        val p = Offset(xPos(t), y(v))
                        drawCircle(color, radius = 2.dp.toPx(), center = p)
                        drawCircle(Color.White, radius = 1.dp.toPx(), center = p)
                    }
                } else {
                    val measure = PathMeasure()
                    measure.setPath(path, false)
                    val partial = Path()
                    measure.getSegment(0f, measure.length * anim.value, partial, true)
                    drawPath(partial, color.copy(alpha = 0.16f), style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(partial, color, style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round))
                }
                for ((t, v) in visible) {
                    val p = Offset(xPos(t), y(v))
                    if (!monitorStyle) {
                        drawCircle(Color.White, radius = 2.6.dp.toPx(), center = p)
                        drawCircle(color, radius = 2.dp.toPx(), center = p)
                    }
                }
                if (anim.value > 0.02f && !monitorStyle) {
                    val measureEnd = PathMeasure().apply { setPath(path, false) }
                    val pos = measureEnd.getPosition(measureEnd.length * anim.value)
                    drawCircle(color.copy(alpha = 0.22f), radius = 7.dp.toPx(), center = pos)
                    drawCircle(color, radius = 3.5.dp.toPx(), center = pos)
                    if (axisLabels) {
                        val text = (if (sorted.last().second == sorted.last().second.toInt().toFloat()) sorted.last().second.toInt().toString() else "%.1f".format(sorted.last().second)) + labelSuffix
                        val layout = measurer.measure(text, style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = color))
                        drawText(layout, topLeft = Offset((right - layout.size.width).coerceAtLeast(left), (pos.y - layout.size.height - 6.dp.toPx()).coerceAtLeast(0f)))
                    }
                }
            }
            val sel = selected
            if (sel != null) {
                val sx = xPos(sel.first)
                val sy = y(sel.second)
                drawLine(color.copy(alpha = 0.45f * tipAnim.value), Offset(sx, top), Offset(sx, bottom), strokeWidth = 1.dp.toPx())
                drawCircle(color.copy(alpha = 0.22f * tipAnim.value), radius = 9.dp.toPx() * tipAnim.value, center = Offset(sx, sy))
                drawCircle(Color.White.copy(alpha = tipAnim.value), radius = 4.dp.toPx() * tipAnim.value, center = Offset(sx, sy))
                drawCircle(color.copy(alpha = tipAnim.value), radius = 3.dp.toPx() * tipAnim.value, center = Offset(sx, sy))
                val time = Instant.ofEpochSecond(sel.first).atZone(ZoneId.systemDefault()).toLocalTime()
                    .format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()))
                val text = "$time   ${if (sel.second == sel.second.toInt().toFloat()) sel.second.toInt().toString() else "%.1f".format(sel.second)}$labelSuffix"
                val layout = measurer.measure(text, style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = labelColor))
                val tw = layout.size.width + 12.dp.toPx()
                val th = layout.size.height + 8.dp.toPx()
                val tx = (sx - tw / 2).coerceIn(0f, (this.size.width - tw).coerceAtLeast(0f))
                val ty = (sy - th - 8.dp.toPx()).coerceAtLeast(0f)
                drawRoundRect(color = surfaceColor, topLeft = Offset(tx, ty), size = Size(tw, th), cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()), alpha = tipAnim.value)
                drawRoundRect(color = outlineColor.copy(alpha = 0.6f * tipAnim.value), topLeft = Offset(tx, ty), size = Size(tw, th), cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()), style = Stroke(width = 1.dp.toPx()))
                drawText(layout, topLeft = Offset(tx + 6.dp.toPx(), ty + 4.dp.toPx()), alpha = tipAnim.value)
            }
        }
        if (xLabels.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(
                Modifier.fillMaxWidth().padding(start = if (axisLabels) 30.dp else 0.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                xLabels.forEach { label ->
                    Text(label, fontSize = 10.sp, color = labelColor)
                }
            }
        }
    }
}

/** Detail sheet for a tapped bar or line sample. Rows only contain values that exist in synced data. */
@Composable
internal fun ChartDetailDialog(
    title: String,
    subtitle: String = "",
    rows: List<Pair<String, String>>,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (subtitle.isNotBlank()) {
                    Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                rows.forEach { (label, value) ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        Text(
                            value, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.End,
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
    )
}

@Composable
internal fun SleepStageBar(entry: SleepEntry, height: Dp = 14.dp) {
    val parts = if (entry.hasSleepStages) listOf(
        entry.minutes(SleepStage.DEEP) to DeepBlue,
        entry.minutes(SleepStage.LIGHT) to LightBlue,
        entry.minutes(SleepStage.REM) to RemPurple,
        entry.minutes(SleepStage.AWAKE) to AwakeOrange,
    ).filter { it.first > 0 } else emptyList()
    val generic = !entry.hasSleepStages && entry.asleepMin > 0
    if (parts.isEmpty() && !generic) return
    val anim = remember { Animatable(0f) }
    LaunchedEffect(entry.start, entry.end, entry.asleepMin, entry.hasSleepStages) {
        anim.snapTo(0f)
        anim.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
    }
    if (generic) {
        Box(
            Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(50))
                .graphicsLayer { scaleX = anim.value; transformOrigin = TransformOrigin(0f, 0.5f) }
                .background(SleepIndigo.copy(alpha = 0.85f)),
        )
        return
    }
    Row(
        Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(50))
            .graphicsLayer { scaleX = anim.value; transformOrigin = TransformOrigin(0f, 0.5f) },
    ) {
        parts.forEach { (min, color) ->
            Box(Modifier.weight(min.toFloat()).fillMaxSize().background(color))
        }
    }
}

/** Honest one-line note when a sleep carries no deep/light/REM stage breakdown. */
internal fun sleepStageNote(entry: SleepEntry): String? = when {
    entry.hasSleepStages -> null
    entry.asleepMin > 0 -> "Asleep time recorded; deep, light and REM stages were not reported for this session."
    entry.minutes(SleepStage.AWAKE) > 0 -> "Awake time recorded; no asleep stages were reported for this session."
    else -> "No asleep time or sleep stages were reported for this session."
}

@Composable
internal fun SleepLegend(entry: SleepEntry) {
    val note = sleepStageNote(entry)
    if (note != null) {
        Text(note, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        SleepLegendItem("Deep", entry.minutes(SleepStage.DEEP), DeepBlue)
        SleepLegendItem("Light", entry.minutes(SleepStage.LIGHT), LightBlue)
        SleepLegendItem("REM", entry.minutes(SleepStage.REM), RemPurple)
        SleepLegendItem("Awake", entry.minutes(SleepStage.AWAKE), AwakeOrange)
    }
}

@Composable
private fun SleepLegendItem(label: String, minutes: Int, color: Color) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(5.dp))
            Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(formatMinutes(minutes), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
internal fun SleepTimeline(entry: SleepEntry) {
    val segments = entry.segments.filter { it.end > it.start && it.stage != SleepStage.OUT_OF_BED.ordinal }
    val generic = segments.isEmpty() && entry.asleepMin > 0
    if (segments.isEmpty() && !generic) return
    val anim = remember { Animatable(0f) }
    LaunchedEffect(entry.start, entry.end) {
        anim.snapTo(0f)
        anim.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
    }
    Row(
        Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp))
            .graphicsLayer { scaleX = anim.value; transformOrigin = TransformOrigin(0f, 0.5f) },
    ) {
        if (generic) {
            Box(Modifier.weight(1f).fillMaxSize().background(SleepIndigo.copy(alpha = 0.85f)))
        } else {
            segments.forEach { seg ->
                val color = when (seg.stage) {
                    SleepStage.DEEP.ordinal -> DeepBlue
                    SleepStage.LIGHT.ordinal -> LightBlue
                    SleepStage.REM.ordinal -> RemPurple
                    SleepStage.AWAKE.ordinal -> AwakeOrange
                    SleepStage.SLEEPING.ordinal -> SleepIndigo.copy(alpha = 0.85f)
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                Box(Modifier.weight((seg.end - seg.start).coerceAtLeast(1).toFloat()).fillMaxSize().background(color))
            }
        }
    }
}

/**
 * Real sleep positioned on the selected local day's 24-hour axis. Stage sessions draw each stage;
 * a report without stage records draws one generic asleep span; an empty stub draws nothing.
 */
@Composable
internal fun Sleep24HourTimeline(entry: SleepEntry, day: LocalDate, modifier: Modifier = Modifier) {
    if (!entry.hasTimelineData) return
    val start = dayStartSec(day)
    val end = nextDayStartSec(day)
    val duration = (end - start).coerceAtLeast(1).toFloat()
    val track = MaterialTheme.colorScheme.surfaceVariant
    val anim = remember { Animatable(0f) }
    LaunchedEffect(entry.start, entry.end, day) {
        anim.snapTo(0f)
        anim.animateTo(1f, tween(650, easing = AppleEaseOut))
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Canvas(
            Modifier.fillMaxWidth().height(24.dp)
                .graphicsLayer { scaleX = anim.value; transformOrigin = TransformOrigin(0f, 0.5f) },
        ) {
            val trackHeight = 16.dp.toPx()
            val top = (size.height - trackHeight) / 2f
            drawRoundRect(track, Offset(0f, top), Size(size.width, trackHeight), CornerRadius(trackHeight / 2f))
            for (hour in 0..4) {
                val x = size.width * hour / 4f
                drawLine(Color.White.copy(alpha = 0.72f), Offset(x, top), Offset(x, top + trackHeight), 1.dp.toPx())
            }
            val source = entry.segments.filter {
                it.end > it.start && it.stage != SleepStage.OUT_OF_BED.ordinal && it.end > start && it.start < end
            }
            if (source.isEmpty()) {
                if (entry.asleepMin > 0) {
                    val left = ((entry.start - start) / duration).coerceIn(0f, 1f) * size.width
                    val right = ((entry.end - start) / duration).coerceIn(0f, 1f) * size.width
                    if (right > left) drawRoundRect(SleepIndigo, Offset(left, top), Size(right - left, trackHeight), CornerRadius(trackHeight / 2f))
                }
            } else source.forEach { segment ->
                val from = maxOf(segment.start, start)
                val to = minOf(segment.end, end)
                if (to <= from) return@forEach
                val left = (from - start) / duration * size.width
                val right = (to - start) / duration * size.width
                val color = when (segment.stage) {
                    SleepStage.DEEP.ordinal -> DeepBlue
                    SleepStage.LIGHT.ordinal -> LightBlue
                    SleepStage.REM.ordinal -> RemPurple
                    SleepStage.AWAKE.ordinal -> AwakeOrange
                    SleepStage.SLEEPING.ordinal -> SleepIndigo
                    else -> track
                }
                drawRect(color, Offset(left, top), Size((right - left).coerceAtLeast(1f), trackHeight))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            dayHourLabels().forEach { hour -> Text(hour, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

// ---------------------------------------------------------------- helpers

internal fun lastDays(health: HealthData, count: Int): List<DayMetrics?> {
    val today = LocalDate.now()
    return (count - 1 downTo 0).map { offset -> health.day(today.minusDays(offset.toLong())) }
}

internal fun lastDates(count: Int): List<LocalDate> {
    val today = LocalDate.now()
    return (count - 1 downTo 0).map { today.minusDays(it.toLong()) }
}

internal fun dayLabels(dates: List<LocalDate>): List<String> =
    dates.map { it.format(DateTimeFormatter.ofPattern("EE", Locale.getDefault())) }

/** 7 calendar days ending today, with the main night of sleep for each day (null when missing). */
internal fun weekSleepNights(health: HealthData): List<Pair<LocalDate, SleepEntry?>> {
    val today = LocalDate.now()
    val nights = health.sleep.filter { !it.nap }
    return (6 downTo 0).map { offset ->
        val date = today.minusDays(offset.toLong())
        date to nights.filter { it.sleepDate == date }.maxByOrNull { it.asleepMin }
    }
}

/** Weekly values for a metric: all 7 days with null for missing days. */
internal fun weekValues(days: List<DayMetrics?>, pick: (DayMetrics) -> Int?): List<Float?> =
    days.map { d -> d?.let(pick)?.toFloat() }

/** Minute SpO2 readings that fall inside the latest sleep window (night readings). */
internal fun isNightTime(epochSec: Long, sleep: SleepEntry?): Boolean {
    if (sleep == null) return false
    val start = sleep.start - 3600
    val end = sleep.end + 1800
    return epochSec in start..end
}

internal fun minuteSpo2Points(day: DayMetrics?, night: Boolean, sleep: SleepEntry?): List<Pair<Long, Float>> =
    day?.minutes.orEmpty().mapNotNull { m ->
        m.spo2?.takeIf { isNightTime(m.time, sleep) == night }?.let { m.time to it.toFloat() }
    }

internal fun compactNumber(value: Int): String = when {
    value >= 1_000_000 -> "%.1fM".format(value / 1_000_000f)
    value >= 10_000 -> "%dK".format(value / 1000)
    else -> value.toString()
}

internal fun goalProgressPercent(value: Int, goal: Int): String =
    if (goal <= 0) "0%" else "${(value * 100f / goal).roundToInt()}%"

internal fun formatDuration(minutes: Int): String {
    if (minutes <= 0) return "0m"
    val h = minutes / 60
    val m = minutes % 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}

internal fun formatMinutes(minutes: Int): String = formatDuration(minutes)

internal fun formatDistance(meters: Int): String =
    if (meters >= 1000) "%.2f km".format(meters / 1000.0) else "$meters m"

internal fun formatPace(secondsPerKm: Int): String {
    if (secondsPerKm <= 0) return "–"
    return "%d'%02d\"".format(secondsPerKm / 60, secondsPerKm % 60)
}

internal fun formatTime(epochSec: Long): String =
    Instant.ofEpochSecond(epochSec).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()))

internal fun formatDateTime(epochSec: Long): String =
    Instant.ofEpochSecond(epochSec).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.getDefault()))

internal fun lastSyncLabel(ms: Long): String {
    if (ms <= 0) return "Never"
    val minutes = ((System.currentTimeMillis() - ms) / 60_000).coerceAtLeast(0)
    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "$minutes min ago"
        minutes < 1440 -> "${minutes / 60} h ago"
        else -> "${minutes / 1440} d ago"
    }
}

internal fun stressLevel(value: Int?): String = when {
    value == null -> "no reading"
    value < 30 -> "low"
    value < 60 -> "medium"
    else -> "high"
}
