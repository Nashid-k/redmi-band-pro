package com.redmibandpro.apple.data

import club.touchtech.openmemeband.protocol.activity.SleepStage
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class Tone { GOOD, WARN, INFO }

data class Insight(val title: String, val detail: String, val tone: Tone)

data class ReadinessComponent(val label: String, val score: Int, val weight: Double, val detail: String)

/** Daily wellness estimate from measured sleep and resting pulse; not a medical assessment. */
data class Readiness(
    val score: Int,
    val level: String,
    val reason: String,
    val components: List<ReadinessComponent>,
    val missing: List<String>,
    val sleepDate: LocalDate?,
)

enum class BaselineStatus { NORMAL, HIGH, LOW, BUILDING, NO_DATA }

data class BaselineRow(
    val key: String,
    val label: String,
    val unit: String,
    val average: Double?,
    val low: Double?,
    val high: Double?,
    val latest: Double?,
    val latestDate: LocalDate?,
    val samples: Int,
    val status: BaselineStatus,
    val deltaPct: Int?,
    val duration: Boolean = false,
)

data class PatternInsight(val title: String, val detail: String, val strength: Double, val days: Int)

data class SmartAlert(val id: String, val title: String, val detail: String, val tone: Tone)

data class MorningBriefing(
    val date: LocalDate,
    val lines: List<String>,
    val alerts: List<SmartAlert>,
    val readiness: Readiness?,
    val sleep: SleepEntry?,
)

data class SleepTrendNight(
    val date: LocalDate,
    val asleepMin: Int,
    val inBedMin: Int,
    val efficiencyPct: Int?,
    val deepMin: Int?,
    val lightMin: Int?,
    val remMin: Int?,
    val score: Int?,
)

data class SleepTrend(
    val nights: List<SleepTrendNight>,
    val efficiencyPct: Int?,
    val avgAsleepMin: Int,
    val avgDeepMin: Int?,
    val avgLightMin: Int?,
    val avgRemMin: Int?,
    val deepPct: Int?,
    val lightPct: Int?,
    val remPct: Int?,
    val stageNights: Int,
    val efficiencyDelta: Int?,
    val asleepDeltaMin: Int?,
)

data class NightReport(
    val date: LocalDate?,
    val sleep: SleepEntry?,
    val score: Int?,
    val avgSpo2: Int?,
    val minSpo2: Int?,
    val maxSpo2: Int?,
    val avgHr: Int?,
    val restingBaseline: Int?,
    val notes: List<Insight>,
)

data class WorkoutCluster(val workouts: List<WorkoutEntry>, val reason: String)

/** Small calculations shared by the UI. All are safe with missing data (return null / empty). */
object HealthInsights {
    fun avgResting(health: HealthData, days: Int = 7, excludeToday: Boolean = false): Int? {
        val today = LocalDate.now()
        val start = if (excludeToday) 1 else 0
        val values = (start until days).mapNotNull { offset -> health.day(today.minusDays(offset.toLong()))?.restingHr }
        return values.takeIf { it.isNotEmpty() }?.average()?.roundToInt()
    }

    fun restingDelta(health: HealthData, todayHr: Int? = null): Int? {
        val today = health.today()?.restingHr ?: todayHr ?: return null
        val base = avgResting(health, 7, excludeToday = true) ?: return null
        return today - base
    }

    fun sleepDebt(health: HealthData, goalMin: Int = 480, nights: Int = 7): Int {
        val today = LocalDate.now()
        val slept = (0 until nights).mapNotNull { offset ->
            val date = today.minusDays(offset.toLong())
            health.sleep.filter { !it.nap && it.sleepDate == date }.maxByOrNull { it.asleepMin }?.asleepMin
        }
        if (slept.isEmpty()) return 0
        return (slept.size * goalMin - slept.sum()).coerceAtLeast(0)
    }

    /** Standard deviation of bedtime in minutes over recent nights; lower = more regular. */
    fun bedtimeRegularity(health: HealthData, nights: Int = 7): Double? {
        val entries = health.sleep.filter { !it.nap }.sortedByDescending { it.end }.take(nights)
        if (entries.size < 3) return null
        val minutes = entries.map { s ->
            val z = java.time.Instant.ofEpochSecond(s.start).atZone(ZoneId.systemDefault())
            // Shift so late evening (for example 23:30) and early morning (00:30) are close.
            val m = z.hour * 60 + z.minute
            if (m < 12 * 60) m + 24 * 60 else m
        }
        val mean = minutes.average()
        return sqrt(minutes.sumOf { (it - mean) * (it - mean) } / minutes.size)
    }

    fun activeMinutesWeek(health: HealthData): Int {
        val today = LocalDate.now()
        return (0 until 7).sumOf { offset -> health.day(today.minusDays(offset.toLong()))?.activeMinutes ?: 0 }
    }

    /** Latest real night plus oxygen and pulse data. Null when there is no sleep and no SpO2 yet. */
    fun nightReport(health: HealthData): NightReport? {
        val sleep = health.sleep.filter { !it.nap && it.asleepMin > 0 }.maxByOrNull { it.end }
        val day = sleep?.let { health.day(it.sleepDate) } ?: health.today()
        val avgSpo2 = health.calibratedSpo2(sleep?.avgSpo2 ?: day?.avgSpo2)
        val minSpo2 = health.calibratedSpo2(day?.minSpo2)
        val maxSpo2 = health.calibratedSpo2(day?.maxSpo2)
        if (sleep == null && avgSpo2 == null && minSpo2 == null) return null
        val notes = ArrayList<Insight>()
        val baseline = avgResting(health, 7, excludeToday = false)
        val hr = health.calibratedHr(sleep?.avgHr)
        if (minSpo2 != null) {
            when {
                minSpo2 < 90 -> notes += Insight(
                    "Lowest SpO₂ $minSpo2%",
                    "The lowest overnight reading was below 90%. Check the band fit and repeat the reading. Talk to a doctor if it happens often.",
                    Tone.WARN,
                )
                minSpo2 < 95 -> notes += Insight(
                    "SpO₂ dip to $minSpo2%",
                    "A brief dip below 95%. A loose fit or arm position can lower the reading. Watch the trend over several nights.",
                    Tone.INFO,
                )
            }
        }
        if (avgSpo2 != null && avgSpo2 >= 95) {
            notes += Insight("Average SpO₂ $avgSpo2%", "Average overnight blood oxygen stayed in the usual 95–100% range.", Tone.GOOD)
        }
        if (hr != null && baseline != null) {
            val diff = hr - baseline
            when {
                diff >= 8 -> notes += Insight(
                    "Sleeping heart rate elevated",
                    "Average $hr bpm in sleep, $diff bpm above your 7-day resting average of $baseline bpm.",
                    Tone.WARN,
                )
                diff <= -3 -> notes += Insight(
                    "Restful sleeping heart rate",
                    "Average $hr bpm in sleep, below your resting average of $baseline bpm.",
                    Tone.GOOD,
                )
            }
        }
        if (sleep != null && sleep.score != null && sleep.score >= 80) {
            notes += Insight("Sleep score ${sleep.score}", "A strong night by the band's sleep score.", Tone.GOOD)
        }
        if (sleep != null && sleep.asleepMin in 1 until 360) {
            notes += Insight("Short sleep", "You slept ${sleep.asleepMin / 60} h ${sleep.asleepMin % 60} min.", Tone.WARN)
        }
        return NightReport(sleep?.sleepDate, sleep, sleep?.score, avgSpo2, minSpo2, maxSpo2, hr, baseline, notes)
    }

    /** Overlapping sessions and very short auto-detected workouts that deserve a review. */
    fun workoutReview(health: HealthData): List<WorkoutCluster> {
        val sorted = health.workouts.sortedWith(compareBy({ it.start }, { it.end }))
        val clusters = ArrayList<MutableList<WorkoutEntry>>()
        for (w in sorted) {
            val last = clusters.lastOrNull()
            val maxEnd = last?.maxOfOrNull { it.end } ?: Long.MIN_VALUE
            if (last != null && w.start < maxEnd) last += w else clusters += mutableListOf(w)
        }
        val result = ArrayList<WorkoutCluster>()
        val used = HashSet<String>()
        for (c in clusters) {
            if (c.size < 2) continue
            val kinds = c.map { SportNames.name(it.sport) }.distinct()
            result += WorkoutCluster(
                workouts = c.sortedBy { it.start },
                reason = if (kinds.size == 1) "Overlapping ${kinds.first()} sessions" else "Overlapping sessions (${kinds.joinToString(" + ")})",
            )
            c.forEach { used += it.key }
        }
        for (w in sorted) {
            if (w.key in used) continue
            if (w.sport == 8 && w.duration in 1..179) {
                result += WorkoutCluster(listOf(w), "Very short Free Training · possible auto-detection")
            }
        }
        return result.sortedByDescending { it.workouts.maxOf { w -> w.start } }
    }

    /**
     * Combines overlapping recordings of one session. Additive fields take the largest value
     * instead of the sum so a duplicate recording does not inflate distance or calories.
     */
    fun mergeWorkouts(workouts: List<WorkoutEntry>): WorkoutEntry? {
        if (workouts.isEmpty()) return null
        if (workouts.size == 1) return workouts.first()
        val base = workouts.maxByOrNull { it.duration } ?: return null
        val start = workouts.minOf { it.start }
        val end = workouts.maxOf { it.end }
        val span = (end - start).toInt().coerceAtLeast(1)
        val sport = workouts.firstOrNull { it.sport != 8 }?.sport ?: base.sport
        val withHr = workouts.filter { it.avgHr != null }
        val hrWeight = withHr.sumOf { it.duration.coerceAtLeast(1) }
        val avgHr = if (withHr.isNotEmpty() && hrWeight > 0) {
            (withHr.sumOf { (it.avgHr ?: 0) * it.duration.coerceAtLeast(1) }.toDouble() / hrWeight).roundToInt()
        } else null
        fun maxInt(sel: (WorkoutEntry) -> Int?): Int? = workouts.mapNotNull(sel).maxOrNull()
        fun maxFloat(sel: (WorkoutEntry) -> Float?): Float? = workouts.mapNotNull(sel).maxOrNull()
        val zones = (0 until (workouts.maxOfOrNull { it.hrZones.size } ?: 0)).map { i ->
            workouts.mapNotNull { it.hrZones.getOrNull(i) }.maxOrNull() ?: 0
        }
        val distance = maxInt { it.distanceM }
        val avgSpeed = if (distance != null && distance > 0) (distance.toDouble() / span * 3.6).toFloat() else maxFloat { it.avgSpeedKmh }
        val avgPace = if (distance != null && distance > 0) (span * 1000.0 / distance).roundToInt() else maxInt { it.avgPaceS }
        return base.copy(
            key = "$start-$sport",
            start = start,
            end = end,
            sport = sport,
            durationS = span,
            distanceM = distance,
            activeKcal = maxInt { it.activeKcal },
            totalKcal = maxInt { it.totalKcal },
            avgHr = avgHr,
            maxHr = maxInt { it.maxHr },
            minHr = workouts.mapNotNull { it.minHr }.minOrNull(),
            steps = maxInt { it.steps },
            avgPaceS = avgPace,
            avgSpeedKmh = avgSpeed,
            maxSpeedKmh = maxFloat { it.maxSpeedKmh },
            avgCadence = maxInt { it.avgCadence },
            ascentM = maxFloat { it.ascentM },
            aerobicEffect = maxFloat { it.aerobicEffect },
            anaerobicEffect = maxFloat { it.anaerobicEffect },
            trainingLoad = maxInt { it.trainingLoad },
            vo2max = maxInt { it.vo2max },
            recoveryHours = maxInt { it.recoveryHours },
            hrZones = zones,
        )
    }

    fun insights(health: HealthData, goalSteps: Int = 8000): List<Insight> {
        val list = ArrayList<Insight>()
        val today = health.today()

        val sleep = health.latestSleep()
        if (sleep != null) {
            val debt = sleepDebt(health)
            when {
                debt >= 120 -> list += Insight("Sleep debt ${debt / 60}h ${debt % 60}m", "Last 7 nights are below your 8-hour goal.", Tone.WARN)
                sleep.score != null && sleep.score >= 80 -> list += Insight("Good sleep", "Sleep score ${sleep.score}. Nice night.", Tone.GOOD)
                sleep.asleepMin < 360 -> list += Insight("Short sleep", "You slept ${sleep.asleepMin / 60}h ${sleep.asleepMin % 60}m last night.", Tone.WARN)
            }
        }

        val lowSpo2 = (0 until 7).mapNotNull { offset -> health.day(LocalDate.now().minusDays(offset.toLong())) }
            .mapNotNull { it.minSpo2 }.filter { it < 95 }
        if (lowSpo2.isNotEmpty()) {
            list += Insight("Low SpO₂ reading", "Lowest ${lowSpo2.min()}% in the last 7 days. Check the band fit.", Tone.WARN)
        }

        val stressAvg = (0 until 7).mapNotNull { offset -> health.day(LocalDate.now().minusDays(offset.toLong()))?.avgStress }
        if (stressAvg.isNotEmpty()) {
            val avg = stressAvg.average().roundToInt()
            if (avg >= 60) list += Insight("Stress is high", "7-day average stress $avg. Try a breathing break.", Tone.WARN)
            else if (avg < 30) list += Insight("Stress is low", "7-day average stress $avg. You are relaxed.", Tone.GOOD)
        }

        if (today != null) {
            if (today.totalSteps >= goalSteps) list += Insight("Step goal reached", "${today.totalSteps} steps today. Well done.", Tone.GOOD)
        }

        return list.sortedBy { if (it.tone == Tone.WARN) 0 else if (it.tone == Tone.INFO) 1 else 2 }.take(6)
    }

    /** Share of time in bed spent asleep, from the session's real start/end and asleep totals. */
    fun sleepEfficiency(entry: SleepEntry): Int? {
        if (entry.asleepMin <= 0) return null
        val inBed = entry.durationMin.coerceAtLeast(entry.asleepMin)
        if (inBed <= 0) return null
        return ((entry.asleepMin * 100.0) / inBed).roundToInt().coerceIn(0, 100)
    }

    /** Sleep efficiency and stage mix over the last [nights] nights with real sleep data. */
    fun sleepTrend(health: HealthData, nights: Int = 7, today: LocalDate = LocalDate.now()): SleepTrend? {
        if (nights <= 0) return null
        val start = today.minusDays((nights - 1).toLong())
        val byDate = health.sleep
            .filter { !it.nap && it.asleepMin > 0 && it.sleepDate in start..today }
            .groupBy { it.sleepDate }
            .mapValues { (_, entries) -> entries.maxByOrNull { it.asleepMin }!! }
            .toSortedMap()
        if (byDate.isEmpty()) return null
        val list = byDate.map { (date, entry) ->
            val inBed = entry.durationMin.coerceAtLeast(entry.asleepMin)
            val staged = entry.hasSleepStages
            SleepTrendNight(
                date = date,
                asleepMin = entry.asleepMin,
                inBedMin = inBed,
                efficiencyPct = sleepEfficiency(entry),
                deepMin = if (staged) entry.minutes(SleepStage.DEEP) else null,
                lightMin = if (staged) entry.minutes(SleepStage.LIGHT) else null,
                remMin = if (staged) entry.minutes(SleepStage.REM) else null,
                score = entry.score,
            )
        }
        val totalAsleep = list.sumOf { it.asleepMin }
        val totalInBed = list.sumOf { it.inBedMin }
        val efficiency = if (totalInBed > 0) ((totalAsleep * 100.0) / totalInBed).roundToInt().coerceIn(0, 100) else null
        val stagedNights = list.filter { it.deepMin != null }
        val deepSum = stagedNights.sumOf { it.deepMin ?: 0 }
        val lightSum = stagedNights.sumOf { it.lightMin ?: 0 }
        val remSum = stagedNights.sumOf { it.remMin ?: 0 }
        val stagedTotal = deepSum + lightSum + remSum
        fun pct(v: Int): Int? = if (stagedTotal > 0) ((v * 100.0) / stagedTotal).roundToInt() else null
        val recent = list.takeLast(3)
        val prior = list.dropLast(3).takeLast(3)
        val efficiencyDelta = if (prior.size >= 2 && recent.isNotEmpty()) {
            val now = recent.mapNotNull { it.efficiencyPct }.takeIf { it.isNotEmpty() }?.average()
            val before = prior.mapNotNull { it.efficiencyPct }.takeIf { it.isNotEmpty() }?.average()
            if (now != null && before != null) (now - before).roundToInt() else null
        } else null
        val asleepDelta = if (prior.size >= 2 && recent.isNotEmpty()) {
            recent.map { it.asleepMin }.average().roundToInt() - prior.map { it.asleepMin }.average().roundToInt()
        } else null
        return SleepTrend(
            nights = list,
            efficiencyPct = efficiency,
            avgAsleepMin = (totalAsleep.toDouble() / list.size).roundToInt(),
            avgDeepMin = stagedNights.takeIf { it.isNotEmpty() }?.map { it.deepMin ?: 0 }?.average()?.roundToInt(),
            avgLightMin = stagedNights.takeIf { it.isNotEmpty() }?.map { it.lightMin ?: 0 }?.average()?.roundToInt(),
            avgRemMin = stagedNights.takeIf { it.isNotEmpty() }?.map { it.remMin ?: 0 }?.average()?.roundToInt(),
            deepPct = pct(deepSum),
            lightPct = pct(lightSum),
            remPct = pct(remSum),
            stageNights = stagedNights.size,
            efficiencyDelta = efficiencyDelta,
            asleepDeltaMin = asleepDelta,
        )
    }

    /**
     * Today's readiness (0-100) from the latest night's sleep score and duration, today's resting
     * heart rate against the 7-day baseline and yesterday's activity load against the recent
     * average. Weights are renormalised over components that have real data; null when fewer than
     * two components exist. HRV is never invented.
     */
    fun readiness(health: HealthData, today: LocalDate = LocalDate.now()): Readiness? {
        val sleep = health.sleep
            .filter { !it.nap && it.asleepMin > 0 && it.sleepDate in today.minusDays(1)..today }
            .maxByOrNull { it.end }
        val components = ArrayList<ReadinessComponent>()
        val missing = ArrayList<String>()
        if (sleep != null) {
            sleep.score?.takeIf { it in 1..100 }?.let { s ->
                components += ReadinessComponent("Sleep score", s, 0.35, "Band sleep score $s")
            }
            if (sleep.asleepMin > 0) {
                val score = ((sleep.asleepMin * 100.0) / 480).roundToInt().coerceIn(20, 100)
                components += ReadinessComponent(
                    "Sleep duration", score, 0.20,
                    "${sleep.asleepMin / 60}h ${sleep.asleepMin % 60}m asleep against an 8h goal",
                )
            }
        } else {
            missing += "Last night's sleep"
        }
        val resting = health.day(today)?.restingHr
        val baseline = avgResting(health, 7, excludeToday = true)
        if (resting != null && baseline != null) {
            val delta = resting - baseline
            val score = (80 - delta * 4).coerceIn(20, 100)
            components += ReadinessComponent(
                "Resting heart rate", score, 0.25,
                "$resting bpm, ${if (delta >= 0) "+" else ""}$delta vs 7-day average $baseline bpm",
            )
        } else if (resting == null) {
            missing += "Today's resting heart rate"
        } else {
            missing += "7-day resting heart rate baseline"
        }
        val yesterday = health.day(today.minusDays(1))
        val priorLoads = (2..7).mapNotNull { offset ->
            health.day(today.minusDays(offset.toLong()))?.let { d ->
                d.trainingLoadDay?.takeIf { it > 0 } ?: d.totalActiveKcal.takeIf { it > 0 }
            }
        }
        val load = yesterday?.trainingLoadDay?.takeIf { it > 0 } ?: yesterday?.totalActiveKcal?.takeIf { it > 0 }
        if (load != null && priorLoads.size >= 3) {
            val ratio = load / priorLoads.average()
            val score = when {
                ratio >= 1.6 -> 45
                ratio >= 1.25 -> 65
                ratio >= 0.8 -> 85
                ratio >= 0.4 -> 95
                else -> 90
            }
            val label = if ((yesterday?.trainingLoadDay ?: 0) > 0) "training load" else "active kcal"
            components += ReadinessComponent(
                "Previous-day load", score, 0.20,
                "%.0f %s, %.1f× your recent average".format(Locale.US, load.toDouble(), label, ratio),
            )
        } else {
            missing += "Previous-day activity load"
        }
        if (components.size < 2) return null
        val totalWeight = components.sumOf { it.weight }
        val score = (components.sumOf { it.score * it.weight } / totalWeight).roundToInt().coerceIn(0, 100)
        val level = when {
            score >= 80 -> "Ready"
            score >= 60 -> "Steady"
            else -> "Take it easy"
        }
        val lowest = components.minByOrNull { it.score }!!
        val reason = if (lowest.score >= 80) {
            "All measured signals are in a good range today."
        } else {
            "${lowest.label} is the main drag — ${lowest.detail}."
        }
        return Readiness(score, level, reason, components, missing, sleep?.sleepDate)
    }

    /** Personal 14-day averages and ranges per metric with a simple outside-usual flag. */
    fun baselines(health: HealthData, today: LocalDate = LocalDate.now(), days: Int = 14): List<BaselineRow> {
        if (days < 2) return emptyList()
        val start = today.minusDays((days - 1).toLong())
        val dates = (0 until days).map { today.minusDays(it.toLong()) }
        fun daySeries(sel: (DayMetrics) -> Int?): Map<LocalDate, Int> {
            val out = LinkedHashMap<LocalDate, Int>()
            dates.forEach { d -> health.day(d)?.let(sel)?.let { out[d] = it } }
            return out
        }
        val sleepByDate = health.sleep
            .filter { !it.nap && it.asleepMin > 0 && it.sleepDate in start..today }
            .groupBy { it.sleepDate }
            .mapValues { (_, entries) -> entries.maxOf { it.asleepMin } }
        fun row(
            key: String,
            label: String,
            unit: String,
            duration: Boolean,
            series: Map<LocalDate, Int>,
        ): BaselineRow {
            val ordered = series.toSortedMap()
            val values = ordered.values.map { it.toDouble() }
            if (values.isEmpty()) {
                return BaselineRow(key, label, unit, null, null, null, null, null, 0, BaselineStatus.NO_DATA, null, duration)
            }
            val mean = values.average()
            val low = values.minOrNull()
            val high = values.maxOrNull()
            val latestDate = ordered.keys.lastOrNull()
            val latest = ordered.values.lastOrNull()?.toDouble()
            val deltaPct = if (latest != null && mean > 0) ((latest - mean) / mean * 100).roundToInt() else null
            if (values.size < 5) {
                return BaselineRow(key, label, unit, mean, low, high, latest, latestDate, values.size, BaselineStatus.BUILDING, deltaPct, duration)
            }
            val sd = sqrt(values.sumOf { (it - mean) * (it - mean) } / values.size)
            val band = maxOf(sd * 1.5, mean * 0.05)
            val status = when {
                latest == null -> BaselineStatus.NO_DATA
                latest > mean + band -> BaselineStatus.HIGH
                latest < mean - band -> BaselineStatus.LOW
                else -> BaselineStatus.NORMAL
            }
            return BaselineRow(key, label, unit, mean, low, high, latest, latestDate, values.size, status, deltaPct, duration)
        }
        return listOf(
            row("restingHr", "Resting HR", "bpm", false, daySeries { it.restingHr }),
            row("sleep", "Sleep", "", true, sleepByDate),
            row("steps", "Steps", "steps", false, daySeries { it.steps }),
            row("avgSpo2", "SpO₂", "%", false, daySeries { it.avgSpo2 }),
            row("avgStress", "Stress", "", false, daySeries { it.avgStress }),
        )
    }

    /** Simple Pearson pairings over the last 30 days (at least 7 paired days); patterns, not causes. */
    fun patterns(health: HealthData, today: LocalDate = LocalDate.now(), days: Int = 30): List<PatternInsight> {
        if (days < 7) return emptyList()
        val start = today.minusDays((days - 1).toLong())
        val dates = (0 until days).map { today.minusDays(it.toLong()) }
        fun metric(sel: (DayMetrics) -> Int?): Map<LocalDate, Int> {
            val out = LinkedHashMap<LocalDate, Int>()
            dates.forEach { d -> health.day(d)?.let(sel)?.let { out[d] = it } }
            return out
        }
        val sleep = health.sleep
            .filter { !it.nap && it.asleepMin > 0 && it.sleepDate in start..today }
            .groupBy { it.sleepDate }
            .mapValues { (_, entries) -> entries.maxOf { it.asleepMin } }
        val steps = metric { it.steps }
        val resting = metric { it.restingHr }
        val stress = metric { it.avgStress }
        val activeKcal = metric { it.activeKcal }
        fun correlate(
            title: String,
            positive: String,
            negative: String,
            x: Map<LocalDate, Int>,
            y: Map<LocalDate, Int>,
            shiftY: Long = 0L,
        ): PatternInsight? {
            val pairs = x.mapNotNull { (date, xv) -> y[date.plusDays(shiftY)]?.let { yv -> xv.toDouble() to yv.toDouble() } }
            if (pairs.size < 7) return null
            val xs = pairs.map { it.first }
            val ys = pairs.map { it.second }
            val mx = xs.average()
            val my = ys.average()
            val dx = sqrt(xs.sumOf { (it - mx) * (it - mx) })
            val dy = sqrt(ys.sumOf { (it - my) * (it - my) })
            if (dx <= 0.0 || dy <= 0.0) return null
            val r = pairs.sumOf { (a, b) -> (a - mx) * (b - my) } / (dx * dy)
            if (abs(r) < 0.45) return null
            return PatternInsight(
                title = title,
                detail = "Across ${pairs.size} days, ${if (r > 0) positive else negative}. This is a pattern, not cause.",
                strength = r,
                days = pairs.size,
            )
        }
        val out = listOfNotNull(
            correlate("Sleep and steps", "longer sleep tended to go with more steps", "shorter sleep tended to go with more steps", sleep, steps),
            correlate("Sleep and resting pulse", "longer sleep tended to go with a lower next-day resting HR", "shorter sleep tended to go with a lower next-day resting HR", sleep, resting, shiftY = 1),
            correlate("Activity and resting pulse", "more active calories tended to go with a lower next-day resting HR", "more active calories tended to go with a higher next-day resting HR", activeKcal, resting, shiftY = 1),
            correlate("Stress and steps", "higher stress days tended to have more steps", "higher stress days tended to have fewer steps", stress, steps),
        )
        return out.sortedByDescending { abs(it.strength) }
    }

    /** Rule-based alerts from the latest real sleep, resting HR, SpO₂ and stress; empty when nothing stands out. */
    fun smartAlerts(health: HealthData, today: LocalDate = LocalDate.now()): List<SmartAlert> {
        val out = ArrayList<SmartAlert>()
        val sleep = health.sleep
            .filter { !it.nap && it.asleepMin > 0 && it.sleepDate in today.minusDays(1)..today }
            .maxByOrNull { it.end }
        if (sleep != null) {
            if (sleep.asleepMin < 360) {
                out += SmartAlert("short_sleep", "Short sleep", "You slept ${sleep.asleepMin / 60}h ${sleep.asleepMin % 60}m last night, below your 8h goal.", Tone.WARN)
            }
            val efficiency = sleepEfficiency(sleep)
            if (efficiency != null && efficiency < 75) {
                out += SmartAlert("low_efficiency", "Low sleep efficiency", "You were asleep $efficiency% of your time in bed last night.", Tone.WARN)
            }
            val debt = sleepDebt(health)
            if (debt >= 120) {
                out += SmartAlert("sleep_debt", "Sleep debt", "Your last 7 nights are ${debt / 60}h ${debt % 60}m short of the 8h goal.", Tone.WARN)
            }
            val spo2 = health.calibratedSpo2(sleep.avgSpo2)
            if (spo2 != null && spo2 < 95) {
                out += SmartAlert("sleep_spo2", "Low overnight SpO₂", "Average sleeping SpO₂ was $spo2%.", if (spo2 < 90) Tone.WARN else Tone.INFO)
            }
        }
        val recentDays = (0..1).mapNotNull { offset -> health.day(today.minusDays(offset.toLong())) }
        val resting = recentDays.firstOrNull { it.restingHr != null }?.restingHr
        val baseline = avgResting(health, 7, excludeToday = true)
        if (resting != null && baseline != null && resting - baseline >= 8) {
            out += SmartAlert("resting_hr_up", "Resting heart rate elevated", "$resting bpm, ${resting - baseline} bpm above your 7-day average of $baseline bpm.", Tone.WARN)
        }
        val stress = recentDays.firstOrNull { it.avgStress != null }?.avgStress
        if (stress != null) {
            if (stress >= 60) out += SmartAlert("high_stress", "High stress", "Average stress $stress. Try a breathing break.", Tone.WARN)
            else if (stress < 30) out += SmartAlert("low_stress", "Low stress", "Average stress $stress. You seem relaxed.", Tone.GOOD)
        }
        val lowSpo2 = recentDays.firstOrNull { it.minSpo2 != null }?.minSpo2
        if (lowSpo2 != null && lowSpo2 < 90 && out.none { it.id == "sleep_spo2" }) {
            out += SmartAlert("low_spo2", "Low SpO₂ reading", "Lowest reading $lowSpo2% in your latest daily summary. Check band fit and repeat the reading.", Tone.WARN)
        }
        readiness(health, today)?.let { r ->
            when {
                r.score < 60 -> out += SmartAlert("readiness_low", "Take it easy today", "Readiness ${r.score} (${r.level}). ${r.reason}", Tone.WARN)
                r.score >= 80 -> out += SmartAlert("readiness_ready", "Ready for the day", "Readiness ${r.score} (${r.level}). ${r.reason}", Tone.GOOD)
            }
        }
        return out.sortedBy { when (it.tone) { Tone.WARN -> 0; Tone.INFO -> 1; Tone.GOOD -> 2 } }
    }

    /** Short morning summary built only from real measured values; lines/alerts can be empty. */
    fun morningBriefing(health: HealthData, today: LocalDate = LocalDate.now(), goalSteps: Int = 8000): MorningBriefing {
        val sleep = health.sleep
            .filter { !it.nap && it.asleepMin > 0 && it.sleepDate in today.minusDays(1)..today }
            .maxByOrNull { it.end }
        val readiness = readiness(health, today)
        val alerts = smartAlerts(health, today)
        val lines = ArrayList<String>()
        if (sleep != null) {
            val bits = buildList {
                add("Sleep ${sleep.asleepMin / 60}h ${sleep.asleepMin % 60}m")
                sleepEfficiency(sleep)?.let { add("$it% efficient") }
                sleep.score?.let { add("score $it") }
            }
            lines += bits.joinToString(" · ") + "."
        }
        readiness?.let { lines += "Readiness ${it.score} · ${it.level}. ${it.reason}" }
        val steps = health.day(today)?.totalSteps ?: 0
        if (steps > 0) lines += if (steps >= goalSteps) "Steps today: $steps · goal reached." else "Steps today: $steps of $goalSteps."
        return MorningBriefing(today, lines, alerts, readiness, sleep)
    }
}
