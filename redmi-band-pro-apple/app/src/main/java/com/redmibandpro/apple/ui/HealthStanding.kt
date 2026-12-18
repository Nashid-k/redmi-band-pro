package com.redmibandpro.apple.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Activity
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.PersonStanding
import com.composables.icons.lucide.Sparkles
import com.redmibandpro.apple.band.BandUiState
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/** Standing hours page: daily timeline, week and month view and a goal summary. */
@Composable
internal fun StandingDetail(state: BandUiState, onBack: () -> Unit) {
    val health = state.health
    var range by remember { mutableStateOf(Range.DAY) }
    var anchor by remember { mutableStateOf(LocalDate.now()) }
    val dates = periodDates(range, anchor)
    val days = dates.map { health.day(it) }
    val nonNull = days.filterNotNull()
    val anchorDay = health.day(anchor)
    val total = nonNull.sumOf { it.standingHours ?: 0 }
    val heroValue = if (range == Range.DAY) anchorDay?.standingHours ?: 0 else total
    val goal = GOAL_STANDING.toFloat() * dates.size.coerceAtLeast(1)
    val hasData: (LocalDate) -> Boolean = { d -> (health.day(d)?.standingHours ?: 0) > 0 }
    val dayFmt = remember { DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()) }

    DetailScaffold("Standing", "Standing hours by day, week and month", OxygenTeal, Lucide.PersonStanding, onBack) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HeroCard(
                    OxygenTeal, Lucide.PersonStanding, periodLabel(range, anchor), heroValue.toString(), "h",
                    progress = heroValue / goal, ringLabel = "${(heroValue * 100f / goal).roundToInt()}%",
                )
                PeriodSelector(range, anchor, OxygenTeal, hasData, { range = it }, { anchor = it })
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(
                        Lucide.PersonStanding, OxygenTeal, "Standing by hour",
                        if (range == Range.DAY) "${periodLabel(range, anchor)} · one block per hour" else "Hours stood per day · ${periodLabel(range, anchor)}",
                    )
                    if (range == Range.DAY) {
                        StandingTimeline(anchorDay)
                    } else {
                        val values = days.map { it?.standingHours?.toFloat() }
                        if (values.any { (it ?: 0f) > 0f }) {
                            BarChart(
                                values, periodLabels(dates, range), OxygenTeal,
                                Modifier.fillMaxWidth().height(160.dp), goal = GOAL_STANDING.toFloat(),
                                valueLabel = if (range == Range.WEEK) ({ "${it.roundToInt()}h" }) else null,
                            )
                        } else {
                            EmptyState("No standing data for this period.")
                        }
                    }
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(
                        Lucide.Activity, StepsGreen, "Summary",
                        if (range == Range.DAY) "Goal: standing in $GOAL_STANDING hours a day" else "Goal: standing in $GOAL_STANDING hours a day",
                    )
                    val avg = nonNull.mapNotNull { it.standingHours }.takeIf { it.isNotEmpty() }?.average()?.roundToInt()
                    val onGoal = nonNull.count { (it.standingHours ?: 0) >= GOAL_STANDING }
                    val best = nonNull.maxByOrNull { it.standingHours ?: 0 }
                    StatGrid(
                        listOf(
                            Triple(if (range == Range.DAY) "Stood" else "Total stood", "$heroValue h", OxygenTeal),
                            Triple("Daily average", avg?.let { "$it h" } ?: "–", StepsGreen),
                            Triple("Days on goal", if (range == Range.DAY) (if ((anchorDay?.standingHours ?: 0) >= GOAL_STANDING) "Yes" else "No") else "$onGoal / ${nonNull.size}", SleepIndigo),
                            Triple(
                                "Best day",
                                best?.let { d ->
                                    val date = runCatching { LocalDate.parse(d.date).format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())) }.getOrDefault(d.date)
                                    "${d.standingHours ?: 0} h · $date"
                                } ?: "–",
                                MoveOrange,
                            ),
                        ),
                    )
                    if (range == Range.DAY) {
                        val stood = anchorDay?.standingHours ?: 0
                        Text(
                            when {
                                anchorDay?.standingMask == null -> "Standing hours appear after the next band sync."
                                stood >= GOAL_STANDING -> "You reached the $GOAL_STANDING hour goal today."
                                else -> "${(GOAL_STANDING - stood).coerceAtLeast(0)} more standing hour${if (GOAL_STANDING - stood == 1) "" else "s"} to reach the daily goal."
                            },
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardHeader(Lucide.Sparkles, SleepIndigo, "How standing is counted", null)
                    Text(
                        "The band counts one standing hour when you stand and move for at least one minute in that hour. Open the standing reminder setting in Band settings to get a buzz when you sit too long.",
                        fontSize = 12.sp, lineHeight = 17.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item { SectionTitle("Daily history", "Last 30 days") }
        val history = lastDays(health, 30).filterNotNull().filter { it.standingMask != null || (it.standingHours ?: 0) > 0 }.reversed()
        if (history.isEmpty()) {
            item { HealthCard { Column(Modifier.padding(18.dp)) { EmptyState("Daily standing totals appear after a band sync.") } } }
        } else {
            items(history, key = { "standing-${it.date}" }) { d ->
                HealthCard(Modifier.animateItem()) {
                    Row(Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                runCatching { LocalDate.parse(d.date).format(dayFmt) }.getOrDefault(d.date),
                                fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                if ((d.standingHours ?: 0) >= GOAL_STANDING) "Goal reached" else "${(GOAL_STANDING - (d.standingHours ?: 0)).coerceAtLeast(0)} h short of goal",
                                fontSize = 11.sp,
                                color = if ((d.standingHours ?: 0) >= GOAL_STANDING) StepsGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text("${d.standingHours ?: 0} of 24 h", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = OxygenTeal)
                    }
                }
            }
        }
    }
}
