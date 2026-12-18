package com.redmibandpro.apple.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Calendar
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.redmibandpro.apple.data.HealthData
import com.redmibandpro.apple.data.SleepEntry
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/** First day of the week (Monday) for the date. */
internal fun LocalDate.startOfWeek(): LocalDate =
    with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

/** All dates in the selected period. */
internal fun periodDates(range: Range, anchor: LocalDate): List<LocalDate> = when (range) {
    Range.DAY -> listOf(anchor)
    Range.WEEK -> {
        val start = anchor.startOfWeek()
        (0..6).map { start.plusDays(it.toLong()) }
    }
    Range.MONTH -> {
        val ym = YearMonth.from(anchor)
        (1..ym.lengthOfMonth()).map { ym.atDay(it) }
    }
}

internal fun periodDays(health: HealthData, range: Range, anchor: LocalDate): List<com.redmibandpro.apple.data.DayMetrics?> =
    periodDates(range, anchor).map { health.day(it) }

/** 7 or 31 pairs of (date, main night of sleep). */
internal fun periodSleepNights(health: HealthData, range: Range, anchor: LocalDate): List<Pair<LocalDate, SleepEntry?>> {
    val nights = health.sleep.filter { !it.nap }
    return periodDates(range, anchor).map { d ->
        d to nights.filter { it.sleepDate == d }.maxByOrNull { it.asleepMin }
    }
}

/** Short readable label for the selected period. */
internal fun periodLabel(range: Range, anchor: LocalDate): String {
    val locale = Locale.getDefault()
    return when (range) {
        Range.DAY -> when (anchor) {
            LocalDate.now() -> "Today"
            LocalDate.now().minusDays(1) -> "Yesterday"
            else -> anchor.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", locale))
        }
        Range.WEEK -> {
            val dates = periodDates(Range.WEEK, anchor)
            val a = dates.first()
            val b = dates.last()
            if (a.month == b.month) "${a.dayOfMonth}–${b.dayOfMonth} ${a.format(DateTimeFormatter.ofPattern("MMM yyyy", locale))}"
            else "${a.format(DateTimeFormatter.ofPattern("d MMM", locale))} – ${b.format(DateTimeFormatter.ofPattern("d MMM yyyy", locale))}"
        }
        Range.MONTH -> anchor.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
    }
}

internal fun periodLabels(dates: List<LocalDate>, range: Range): List<String> = when (range) {
    Range.WEEK -> dates.map { it.format(DateTimeFormatter.ofPattern("EE", Locale.getDefault())) }
    Range.MONTH -> dates.mapIndexed { i, d -> if (i == 0 || (i + 1) % 5 == 0 || i == dates.lastIndex) d.dayOfMonth.toString() else "" }
    Range.DAY -> dates.map { it.dayOfMonth.toString() }
}

/** Day / Week / Month tabs plus a calendar button that opens a picker. */
@Composable
internal fun PeriodSelector(
    range: Range,
    anchor: LocalDate,
    color: Color,
    hasData: (LocalDate) -> Boolean,
    onRange: (Range) -> Unit,
    onAnchor: (LocalDate) -> Unit,
) {
    var showPicker by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) {
                RangeSelector(range, listOf(Range.DAY, Range.WEEK, Range.MONTH), color, onRange)
            }
            val interaction = remember { MutableInteractionSource() }
            Box(
                Modifier.size(40.dp).pressScale(interaction, 0.90f).clip(RoundedCornerShape(12.dp))
                    .background(color.copy(alpha = 0.14f))
                    .clickable(
                        interactionSource = interaction,
                        indication = androidx.compose.foundation.LocalIndication.current,
                    ) { showPicker = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Lucide.Calendar, contentDescription = "Pick date", tint = color, modifier = Modifier.size(18.dp))
            }
        }
        AnimatedContent(
            targetState = periodLabel(range, anchor),
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
            label = "periodLabel",
        ) { label ->
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (showPicker) {
        PeriodCalendarDialog(
            range = range,
            anchor = anchor,
            color = color,
            hasData = hasData,
            onDismiss = { showPicker = false },
            onSelect = { date ->
                onAnchor(date)
                showPicker = false
            },
        )
    }
}

@Composable
internal fun PeriodCalendarDialog(
    range: Range,
    anchor: LocalDate,
    color: Color,
    hasData: (LocalDate) -> Boolean,
    onDismiss: () -> Unit,
    onSelect: (LocalDate) -> Unit,
) {
    var ym by remember { mutableStateOf(YearMonth.from(anchor)) }
    var showYears by remember { mutableStateOf(false) }
    val title = when (range) {
        Range.DAY -> "Pick a day"
        Range.WEEK -> "Pick a week"
        Range.MONTH -> "Pick a month"
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (range == Range.MONTH) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { ym = ym.minusYears(1) }) {
                            Icon(Lucide.ChevronLeft, contentDescription = "Previous year", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        Text(
                            ym.year.toString(),
                            fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center, modifier = Modifier.weight(1f).clickable { showYears = !showYears },
                        )
                        IconButton(onClick = { ym = ym.plusYears(1) }) {
                            Icon(Lucide.ChevronRight, contentDescription = "Next year", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    if (showYears) {
                        YearGrid(ym.year, color) { year -> ym = ym.withYear(year); showYears = false }
                    } else {
                        MonthGrid(ym, anchor, color, hasData) { month -> onSelect(ym.withMonth(month).atDay(1)) }
                    }
                } else {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { ym = ym.minusMonths(1) }) {
                            Icon(Lucide.ChevronLeft, contentDescription = "Previous month", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        Text(
                            ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())),
                            fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center, modifier = Modifier.weight(1f).clickable { showYears = !showYears },
                        )
                        IconButton(onClick = { ym = ym.plusMonths(1) }) {
                            Icon(Lucide.ChevronRight, contentDescription = "Next month", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    if (showYears) {
                        YearGrid(ym.year, color) { year -> ym = ym.withYear(year); showYears = false }
                    } else {
                        DayGrid(ym, range, anchor, color, hasData) { date -> onSelect(date) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
private fun YearGrid(selectedYear: Int, color: Color, onPick: (Int) -> Unit) {
    val thisYear = LocalDate.now().year
    val years = (thisYear downTo (thisYear - 10)).toList()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        years.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { y ->
                    val sel = y == selectedYear
                    Box(
                        Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(10.dp))
                            .background(if (sel) color else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .clickable { onPick(y) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            y.toString(), fontSize = 13.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                            color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun MonthGrid(ym: YearMonth, anchor: LocalDate, color: Color, hasData: (LocalDate) -> Boolean, onPick: (Int) -> Unit) {
    val names = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val anchorYm = YearMonth.from(anchor)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        (1..12).toList().chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { month ->
                    val m = ym.withMonth(month)
                    val selected = m == anchorYm
                    val has = (1..m.lengthOfMonth()).any { hasData(m.atDay(it)) }
                    Column(
                        Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(10.dp))
                            .background(if (selected) color else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .clickable { onPick(month) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            names[month - 1], fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                        )
                        Box(
                            Modifier.padding(top = 3.dp).size(6.dp).clip(CircleShape)
                                .background(if (has) (if (selected) Color.White else color) else Color.Transparent),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayGrid(
    ym: YearMonth,
    range: Range,
    anchor: LocalDate,
    color: Color,
    hasData: (LocalDate) -> Boolean,
    onPick: (LocalDate) -> Unit,
) {
    val first = ym.atDay(1)
    val leading = first.dayOfWeek.value - 1
    val count = ym.lengthOfMonth()
    val weeks = (leading + count + 6) / 7
    val weekStart = anchor.startOfWeek()
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth()) {
            listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su").forEach { d ->
                Text(
                    d, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
                )
            }
        }
        for (w in 0 until weeks) {
            Row(Modifier.fillMaxWidth()) {
                for (dow in 0 until 7) {
                    val idx = w * 7 + dow
                    val dayNum = idx - leading + 1
                    if (dayNum !in 1..count) {
                        Box(Modifier.weight(1f).height(44.dp))
                    } else {
                        val date = ym.atDay(dayNum)
                        val isAnchor = date == anchor
                        val inSelectedWeek = range == Range.WEEK && date.startOfWeek() == weekStart
                        val cellBg = when {
                            isAnchor -> color
                            inSelectedWeek -> color.copy(alpha = 0.18f)
                            else -> Color.Transparent
                        }
                        Column(
                            Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(8.dp))
                                .background(cellBg).clickable { onPick(date) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                dayNum.toString(), fontSize = 12.sp,
                                fontWeight = if (isAnchor || inSelectedWeek) FontWeight.Bold else FontWeight.Normal,
                                color = if (isAnchor) Color.White else MaterialTheme.colorScheme.onSurface,
                            )
                            Box(
                                Modifier.padding(top = 3.dp).size(5.dp).clip(CircleShape)
                                    .background(if (hasData(date)) color else Color.Transparent),
                            )
                        }
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(color))
            Text("Colored dot = data on that day", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
