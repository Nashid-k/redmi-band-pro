package com.redmibandpro.apple.data

import android.content.Context
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import club.touchtech.openmemeband.protocol.activity.ActivityFile
import club.touchtech.openmemeband.protocol.activity.ActivityKind
import club.touchtech.openmemeband.protocol.activity.DailyDetailsParser
import club.touchtech.openmemeband.protocol.activity.DailySummaryParser
import club.touchtech.openmemeband.protocol.activity.ManualSamplesParser
import club.touchtech.openmemeband.protocol.activity.SeriesPoint
import club.touchtech.openmemeband.protocol.activity.SleepParsers
import club.touchtech.openmemeband.protocol.activity.SleepScore
import club.touchtech.openmemeband.protocol.activity.SleepStage
import club.touchtech.openmemeband.protocol.activity.WorkoutParsers
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.concurrent.Executors
import kotlin.math.roundToInt
import kotlin.math.abs

data class LiveStats(
    val steps: Int? = null,
    val calories: Int? = null,
    val heartRate: Int? = null,
    val standingHours: Int? = null,
)

data class MinutePoint(
    val time: Long,
    val steps: Int? = null,
    val distanceM: Int? = null,
    val kcal: Int? = null,
    val hr: Int? = null,
    val spo2: Int? = null,
    val stress: Int? = null,
    val bodyEnergy: Int? = null,
    val intensity: Int? = null,
    val activityType: Int? = null,
    val sportType: Int? = null,
    val abnormalHr: Boolean = false,
)

data class DayMetrics(
    val date: String,
    val steps: Int? = null,
    val activeKcal: Int? = null,
    val totalKcal: Int? = null,
    val distanceM: Int? = null,
    val standingHours: Int? = null,
    val restingHr: Int? = null,
    val avgHr: Int? = null,
    val maxHr: Int? = null,
    val minHr: Int? = null,
    val avgSpo2: Int? = null,
    val minSpo2: Int? = null,
    val maxSpo2: Int? = null,
    val avgStress: Int? = null,
    val maxStress: Int? = null,
    val minStress: Int? = null,
    val recoveryHours: Int? = null,
    val trainingLoadDay: Int? = null,
    val trainingLoadWeek: Int? = null,
    val vitalityTotal: Int? = null,
    val bodyEnergy: Int? = null,
    val standingMask: Int? = null,
    val maxHrTime: Long? = null,
    val minHrTime: Long? = null,
    val maxSpo2Time: Long? = null,
    val minSpo2Time: Long? = null,
    val trainingLoadLevel: Int? = null,
    val minutes: List<MinutePoint> = emptyList(),
) {
    /** Hours (0..23) where the band marked a standing hour. */
    val standingHoursList: List<Int>
        get() {
            val m = standingMask ?: return emptyList()
            return (0 until 24).filter { (m shr it) and 1 == 1 }
        }
    /** Active minutes from minute intensity (1 = moderate, 2 = vigorous) - empty until minute data arrives. */
    val activeMinutes: Int
        get() = minutes.count { (it.intensity ?: 0) >= 1 }
    val vigorousMinutes: Int
        get() = minutes.count { (it.intensity ?: 0) >= 2 }
    val minuteSteps: Int? get() = minutes.mapNotNull { it.steps }.takeIf { it.isNotEmpty() }?.sum()
    val minuteKcal: Int? get() = minutes.mapNotNull { it.kcal }.takeIf { it.isNotEmpty() }?.sum()
    val minuteDistanceM: Int? get() = minutes.mapNotNull { it.distanceM }.takeIf { it.isNotEmpty() }?.sum()
    val totalSteps: Int get() = listOfNotNull(steps, minuteSteps).maxOrNull() ?: 0
    val totalActiveKcal: Int get() = listOfNotNull(activeKcal, minuteKcal).maxOrNull() ?: 0
    val totalDistanceM: Int get() = listOfNotNull(distanceM, minuteDistanceM).maxOrNull() ?: 0
    /** True when the band sent no distance and this day's distance is made from steps alone. */
    val distanceIsEstimated: Boolean get() = distanceM == null && minuteDistanceM == null && totalSteps > 0
    /** Real distance from the band, or a height-based step estimate when the band sends none. */
    fun distanceMeters(heightCm: Int): Int =
        listOfNotNull(distanceM, minuteDistanceM).maxOrNull() ?: estimatedDistanceMeters(totalSteps, heightCm)
}

/** Walking distance estimate: step length is about 0.415 x body height. */
fun estimatedDistanceMeters(steps: Int, heightCm: Int): Int {
    if (steps <= 0) return 0
    val strideM = heightCm.coerceIn(100, 230) * 0.00415f
    return (steps * strideM).roundToInt()
}

data class StageSegment(val start: Long, val end: Long, val stage: Int)

data class SleepEntry(
    val start: Long,
    val end: Long,
    val nap: Boolean,
    val source: Int,
    val deepMin: Int? = null,
    val lightMin: Int? = null,
    val remMin: Int? = null,
    val awakeMin: Int? = null,
    val score: Int? = null,
    val avgHr: Int? = null,
    val avgSpo2: Int? = null,
    val segments: List<StageSegment> = emptyList(),
    /** Total asleep minutes the band reported (e.g. an all-day summary without stage records). */
    val sleepMin: Int? = null,
    /** Timed overnight heart-rate samples from the all-day sleep file; empty when the file has none. */
    val hrSeries: List<SeriesPoint> = emptyList(),
    /** Timed overnight SpO₂ samples from the all-day sleep file; empty when the file has none. */
    val spo2Series: List<SeriesPoint> = emptyList(),
) {
    private fun fromSegments(stage: SleepStage): Int =
        (segments.filter { it.stage == stage.ordinal }.sumOf { (it.end - it.start).coerceAtLeast(0) } / 60).toInt()

    /**
     * Minutes in [stage]: a positive report value wins, parsed segments fill in an absent or zero
     * report field, and a null report with no segments means the band did not measure it (0 here).
     */
    fun minutes(stage: SleepStage): Int {
        val reported = when (stage) {
            SleepStage.DEEP -> deepMin
            SleepStage.LIGHT -> lightMin
            SleepStage.REM -> remMin
            SleepStage.AWAKE -> awakeMin
            else -> null
        }
        val segmented = fromSegments(stage)
        return when {
            reported != null && reported > 0 -> reported
            segmented > 0 -> segmented
            reported != null -> reported
            else -> 0
        }
    }

    /** Staged sleep (DEEP + LIGHT + REM) from positive reports or parsed segments; 0 when none exist. */
    val stagedAsleepMin: Int get() = minutes(SleepStage.DEEP) + minutes(SleepStage.LIGHT) + minutes(SleepStage.REM)

    /** True when real DEEP/LIGHT/REM stages exist, so stage legends and tiles are meaningful. */
    val hasSleepStages: Boolean
        get() = stagedAsleepMin > 0 || segments.any {
            it.end > it.start && (it.stage == SleepStage.DEEP.ordinal || it.stage == SleepStage.LIGHT.ordinal || it.stage == SleepStage.REM.ordinal)
        }

    /**
     * Total asleep: the band's reported total, else the staged sum, else unstaged "sleeping"
     * segments. Never derived from bed/wake times alone.
     */
    val asleepMin: Int
        get() = sleepMin?.takeIf { it > 0 } ?: stagedAsleepMin.takeIf { it > 0 } ?: fromSegments(SleepStage.SLEEPING)

    /** True when segments carry stage timing (DEEP/LIGHT/REM/AWAKE), not a generic sleep trace. */
    val hasStageSegments: Boolean
        get() = segments.any {
            it.end > it.start && (it.stage == SleepStage.DEEP.ordinal || it.stage == SleepStage.LIGHT.ordinal ||
                it.stage == SleepStage.REM.ordinal || it.stage == SleepStage.AWAKE.ordinal)
        }

    /** True when there is real sleep/awake data to draw; false for a bed/wake-only stub. */
    val hasTimelineData: Boolean
        get() = asleepMin > 0 || segments.any { it.end > it.start && it.stage != SleepStage.OUT_OF_BED.ordinal }

    /** True when the all-day file carried at least one timed overnight HR or SpO₂ sample. */
    val hasOvernightSeries: Boolean
        get() = hrSeries.isNotEmpty() || spo2Series.isNotEmpty()

    val durationMin: Int get() = ((end - start) / 60).toInt().coerceAtLeast(0)
    val sleepDate: LocalDate get() = Instant.ofEpochSecond(end).atZone(ZoneId.systemDefault()).toLocalDate()
}

data class WorkoutEntry(
    val key: String,
    val start: Long,
    val end: Long,
    val sport: Int,
    val durationS: Int? = null,
    val distanceM: Int? = null,
    val activeKcal: Int? = null,
    val totalKcal: Int? = null,
    val avgHr: Int? = null,
    val maxHr: Int? = null,
    val minHr: Int? = null,
    val steps: Int? = null,
    val avgPaceS: Int? = null,
    val avgSpeedKmh: Float? = null,
    val maxSpeedKmh: Float? = null,
    val avgCadence: Int? = null,
    val ascentM: Float? = null,
    val aerobicEffect: Float? = null,
    val anaerobicEffect: Float? = null,
    val trainingLoad: Int? = null,
    val vo2max: Int? = null,
    val recoveryHours: Int? = null,
    val hrZones: List<Int> = emptyList(),
) {
    val duration: Int get() = durationS ?: ((end - start).toInt().coerceAtLeast(0))
}

data class ManualEntry(val time: Long, val kind: String, val value: Int, val value2: Int? = null)

/** One night's HRV (RMSSD in ms). Only stored when the all-day sleep file sends RR beats. */
data class HrvEntry(val date: String, val rmssdMs: Double)

data class HealthData(
    val days: Map<String, DayMetrics> = emptyMap(),
    val sleep: List<SleepEntry> = emptyList(),
    val workouts: List<WorkoutEntry> = emptyList(),
    val manual: List<ManualEntry> = emptyList(),
    val hrv: List<HrvEntry> = emptyList(),
    val storedFiles: Set<String> = emptySet(),
    val lastSync: Long = 0,
    val hrOffset: Int = 0,
    val spo2Offset: Int = 0,
    val stepMultiplier: Double = 1.0,
) {
    fun day(date: LocalDate): DayMetrics? = days[date.toString()]
    fun today(): DayMetrics? = day(LocalDate.now())
    fun latestSleep(): SleepEntry? = sleep.maxByOrNull { it.end }
    fun manualLatest(kind: String): ManualEntry? = manual.filter { it.kind == kind }.maxByOrNull { it.time }

    fun calibratedHr(raw: Int?): Int? = raw?.let { (it + hrOffset).coerceIn(0, 220) }
    fun calibratedSpo2(raw: Int?): Int? = raw?.let { (it + spo2Offset).coerceIn(0, 100) }
    fun calibratedSteps(raw: Int?): Int = ((raw ?: 0) * stepMultiplier).toInt().coerceAtLeast(0)
}

object SportNames {
    fun name(sport: Int): String = when (sport) {
        1 -> "Outdoor Run"
        2, 0x16 -> "Outdoor Walk"
        3, 333 -> "Indoor Run"
        4 -> "Climbing"
        5 -> "Cross Hiking"
        6, 0x17 -> "Outdoor Cycle"
        7 -> "Indoor Cycle"
        8 -> "Free Training"
        9 -> "Pool Swim"
        10 -> "Open Swim"
        11 -> "Elliptical"
        12 -> "Yoga"
        13 -> "Rowing"
        14 -> "Jump Rope"
        15 -> "Hiking"
        16 -> "HIIT"
        else -> "Workout"
    }

    fun emoji(sport: Int): String = when (sport) {
        1, 3, 333 -> "🏃"
        2, 5, 15, 0x16 -> "🚶"
        6, 7, 0x17 -> "🚴"
        8 -> "🏋️"
        9, 10 -> "🏊"
        11 -> "🏃"
        12 -> "🧘"
        13 -> "🚣"
        14 -> "🤸"
        16 -> "🔥"
        else -> "🏅"
    }

    fun isOutdoorDistance(sport: Int): Boolean = sport in setOf(1, 2, 5, 6, 15, 0x16, 0x17)
}

private fun localDate(timestamp: Long, offsetSeconds: Int): String =
    Instant.ofEpochSecond(timestamp + offsetSeconds).atOffset(ZoneOffset.UTC).toLocalDate().toString()

/** Folds one activity file from the band into the stored health data. */
fun applyActivityFile(data: HealthData, file: ActivityFile, nowSec: Long = System.currentTimeMillis() / 1000): HealthData {
    val id = file.id
    val key = id.key()
    var d = data
    when (id.kind) {
        ActivityKind.DAILY_DETAILS -> {
            val samples = DailyDetailsParser.parse(file)?.value ?: return data
            val date = localDate(id.timestamp, id.zoneOffsetSeconds)
            val day = d.days[date] ?: DayMetrics(date)
            val merged = LinkedHashMap<Long, MinutePoint>()
            day.minutes.forEach { merged[it.time] = it }
            samples.forEach { m ->
                val useful = m.steps != null || m.heartRate != null || m.spo2 != null || m.stress != null ||
                    m.activeKcal != null || m.distanceM != null || m.totalKcal != null || m.bodyEnergy != null ||
                    m.intensity != null || m.activityType != null || m.sportType != null || m.abnormalHr == true
                if (!useful) return@forEach
                val old = merged[m.time]
                merged[m.time] = MinutePoint(
                    time = m.time,
                    steps = m.steps ?: old?.steps,
                    distanceM = m.distanceM ?: old?.distanceM,
                    kcal = m.activeKcal ?: old?.kcal,
                    hr = m.heartRate ?: old?.hr,
                    spo2 = m.spo2 ?: old?.spo2,
                    stress = m.stress ?: old?.stress,
                    bodyEnergy = m.bodyEnergy ?: old?.bodyEnergy,
                    intensity = m.intensity ?: old?.intensity,
                    activityType = m.activityType ?: old?.activityType,
                    sportType = m.sportType ?: old?.sportType,
                    abnormalHr = m.abnormalHr ?: old?.abnormalHr ?: false,
                )
            }
            d = d.copy(days = d.days + (date to day.copy(minutes = merged.values.sortedBy { it.time })))
        }
        ActivityKind.DAILY_SUMMARY -> {
            val s = DailySummaryParser.parse(file)?.value ?: return data
            val date = localDate(s.time, s.zoneOffsetSeconds)
            val day = d.days[date] ?: DayMetrics(date)
            d = d.copy(
                days = d.days + (date to day.copy(
                    steps = s.steps?.toInt() ?: day.steps,
                    activeKcal = s.activeKcal ?: day.activeKcal,
                    totalKcal = s.totalKcal ?: day.totalKcal,
                    standingHours = s.standingHours ?: day.standingHours,
                    restingHr = s.restingHr ?: day.restingHr,
                    avgHr = s.avgHr ?: day.avgHr,
                    maxHr = s.maxHr ?: day.maxHr,
                    minHr = s.minHr ?: day.minHr,
                    avgSpo2 = s.avgSpo2 ?: day.avgSpo2,
                    minSpo2 = s.minSpo2 ?: day.minSpo2,
                    maxSpo2 = s.maxSpo2 ?: day.maxSpo2,
                    avgStress = s.avgStress ?: day.avgStress,
                    maxStress = s.maxStress ?: day.maxStress,
                    minStress = s.minStress ?: day.minStress,
                    recoveryHours = s.recoveryHours ?: day.recoveryHours,
                    trainingLoadDay = s.trainingLoadDay ?: day.trainingLoadDay,
                    trainingLoadWeek = s.trainingLoadWeek ?: day.trainingLoadWeek,
                    vitalityTotal = s.vitalityTotal ?: day.vitalityTotal,
                    bodyEnergy = day.minutes.mapNotNull { it.bodyEnergy }.lastOrNull() ?: day.bodyEnergy,
                    standingMask = s.standingMask ?: day.standingMask,
                    maxHrTime = s.maxHrTime ?: day.maxHrTime,
                    minHrTime = s.minHrTime ?: day.minHrTime,
                    maxSpo2Time = s.maxSpo2Time ?: day.maxSpo2Time,
                    minSpo2Time = s.minSpo2Time ?: day.minSpo2Time,
                    trainingLoadLevel = s.trainingLoadLevel ?: day.trainingLoadLevel,
                ))
            )
        }
        ActivityKind.MANUAL_SAMPLES -> {
            val samples = ManualSamplesParser.parse(file)?.value ?: return data
            val merged = LinkedHashMap<String, ManualEntry>()
            d.manual.forEach { merged["${it.time}-${it.kind}"] = it }
            samples.forEach { s ->
                merged["${s.time}-${s.kind.name}"] = ManualEntry(s.time, s.kind.name, s.value, s.value2)
            }
            d = d.copy(manual = merged.values.sortedByDescending { it.time }.take(300))
        }
        ActivityKind.SLEEP_DETAILS, ActivityKind.SLEEP_STAGES -> {
            val parsed = SleepParsers.parse(file)
            if (parsed == null) {
                // Unsupported layout: keep existing real sleeps but drop legacy empty bed/wake stubs.
                val kept = d.sleep.filterNot { it.hasNoSleepRecord() }
                return if (kept.size == d.sleep.size) data else d.copy(sleep = kept.sortedByDescending { it.end })
            }
            // Zero-data night sessions and legacy bed/wake stubs carry no sleep or awake readings.
            val existing = d.sleep.filterNot { it.hasNoSleepRecord() }.toMutableList()
            parsed.value.forEach { s ->
                val hasSegments = s.segments.isNotEmpty()
                val deep = SleepParsers.stageMinutes(s.deepMin, s.minutes(SleepStage.DEEP), hasSegments)
                val light = SleepParsers.stageMinutes(s.lightMin, s.minutes(SleepStage.LIGHT), hasSegments)
                val rem = SleepParsers.stageMinutes(s.remMin, s.minutes(SleepStage.REM), hasSegments)
                val awake = SleepParsers.stageMinutes(s.awakeMin, s.minutes(SleepStage.AWAKE), hasSegments)
                val stagedTotal = (deep ?: 0) + (light ?: 0) + (rem ?: 0)
                val sleepTotal = s.sleepMin?.takeIf { it > 0 }
                    ?: stagedTotal.takeIf { it > 0 }
                    ?: s.minutes(SleepStage.SLEEPING).takeIf { it > 0 }
                val lastStage = s.segments.lastOrNull()?.stage
                val computedScore = s.score ?: run {
                    if (s.source == SleepParsers.SUB_ALL_DAY && stagedTotal >= SleepScore.MIN_ASLEEP_MIN) {
                        SleepScore.score(
                            SleepScore.Night(
                                deepMin = deep ?: 0,
                                lightMin = light ?: 0,
                                remMin = rem ?: 0,
                                awakeMin = awake ?: 0,
                                wakeCount = s.segments.count { it.stage == SleepStage.AWAKE },
                                bedtime = s.start,
                                zoneOffsetSeconds = s.zoneOffsetSeconds,
                                lastStage = lastStage,
                                previousBedtime = existing.filter { it.start < s.start }.maxByOrNull { it.start }?.start,
                            )
                        )
                    } else null
                }
                val entry = SleepEntry(
                    start = s.start,
                    end = s.end,
                    nap = s.nap,
                    source = s.source,
                    deepMin = deep,
                    lightMin = light,
                    remMin = rem,
                    awakeMin = awake,
                    score = computedScore,
                    avgHr = s.avgHr,
                    avgSpo2 = s.avgSpo2,
                    segments = s.segments.map { StageSegment(it.start, it.end, it.stage.ordinal) },
                    sleepMin = sleepTotal,
                    hrSeries = s.hrSeries,
                    spo2Series = s.spo2Series,
                )
                if (entry.hasNoSleepRecord()) return@forEach
                val idx = existing.indexOfFirst { abs(it.start - entry.start) < 300 && abs(it.end - entry.end) < 300 }
                if (idx >= 0) {
                    val stored = existing[idx]
                    val merged = if (!entry.hasOvernightSeries && stored.hasOvernightSeries && entry.source == stored.source) {
                        entry.copy(hrSeries = stored.hrSeries, spo2Series = stored.spo2Series)
                    } else entry
                    if (preferSleepEntry(merged, stored)) existing[idx] = merged
                } else {
                    existing += entry
                }
            }
            d = d.copy(sleep = existing.sortedByDescending { it.end }.take(730))
        }
        ActivityKind.WORKOUT_SUMMARY -> {
            val s = WorkoutParsers.summary(file)?.value ?: return data
            val entry = WorkoutEntry(
                key = "${s.start}-${s.sport}",
                start = s.start,
                end = s.end,
                sport = s.sport,
                durationS = s.durationS,
                distanceM = s.distanceM,
                activeKcal = s.activeKcal,
                totalKcal = s.totalKcal,
                avgHr = s.avgHr,
                maxHr = s.maxHr,
                minHr = s.minHr,
                steps = s.steps,
                avgPaceS = s.avgPaceS,
                avgSpeedKmh = s.avgSpeedKmh,
                maxSpeedKmh = s.maxSpeedKmh,
                avgCadence = s.avgCadence,
                ascentM = s.ascentM,
                aerobicEffect = s.aerobicEffect,
                anaerobicEffect = s.anaerobicEffect,
                trainingLoad = s.trainingLoad,
                vo2max = s.vo2max,
                recoveryHours = s.recoveryHours,
                hrZones = s.hrZones.orEmpty(),
            )
            val existing = d.workouts.filterNot { it.key == entry.key } + entry
            d = d.copy(workouts = existing.sortedByDescending { it.start }.take(500))
        }
        else -> return data
    }
    return d.copy(
        storedFiles = d.storedFiles + key,
        lastSync = nowSec * 1000,
    ).trimmed()
}

/** No asleep, awake or staged minutes were measured, so the entry is only a time span. */
private fun SleepEntry.hasNoSleepRecord(): Boolean =
    asleepMin <= 0 && !hasSleepStages && minutes(SleepStage.AWAKE) <= 0

/** Most complete real sleep data wins: sleep total, stage segments, stage split, then generic total and score. */
private fun sleepRank(s: SleepEntry): IntArray = intArrayOf(
    if (s.asleepMin > 0) 1 else 0,
    s.segments.size,
    if (s.hasSleepStages) 1 else 0,
    s.stagedAsleepMin,
    if (s.sleepMin != null) 1 else 0,
    if (s.score != null) 1 else 0,
    (if (s.hrSeries.isNotEmpty()) 1 else 0) + (if (s.spo2Series.isNotEmpty()) 1 else 0),
    s.hrSeries.size + s.spo2Series.size,
)

private fun sleepRicher(a: SleepEntry, b: SleepEntry): Boolean {
    val ra = sleepRank(a)
    val rb = sleepRank(b)
    for (i in ra.indices) if (ra[i] != rb[i]) return ra[i] > rb[i]
    return false
}

/** A night file wins over an all-day file for the same sleep unless the night copy has no sleep data at all. */
private fun preferSleepEntry(incoming: SleepEntry, stored: SleepEntry): Boolean {
    val nightIncoming = incoming.source == SleepParsers.SUB_NIGHT
    val nightStored = stored.source == SleepParsers.SUB_NIGHT
    if (nightIncoming != nightStored) {
        return if (nightIncoming) incoming.asleepMin > 0 || stored.asleepMin <= 0
        else stored.asleepMin <= 0 && incoming.asleepMin > 0
    }
    return sleepRicher(incoming, stored)
}

/** Folds a Mi account cloud snapshot into stored data. Cloud values fill or replace band values; history is kept beyond 730 days. */
fun HealthData.applyCloudSnapshot(
    cloudDays: List<DayMetrics>,
    cloudSleep: List<SleepEntry>,
    cloudWorkouts: List<WorkoutEntry>,
    cloudMinutes: Map<String, List<MinutePoint>> = emptyMap(),
): HealthData {
    val mergedDays = LinkedHashMap(days)
    val cloudByDate = cloudDays.associateBy { it.date }
    cloudByDate.forEach { (date, c) ->
        val e = mergedDays[date]
        if (e == null) {
            mergedDays[date] = c
        } else {
            mergedDays[date] = e.copy(
                steps = c.steps ?: e.steps,
                activeKcal = c.activeKcal ?: e.activeKcal,
                totalKcal = c.totalKcal ?: e.totalKcal,
                distanceM = c.distanceM ?: e.distanceM,
                standingHours = c.standingHours ?: e.standingHours,
                restingHr = c.restingHr ?: e.restingHr,
                avgHr = c.avgHr ?: e.avgHr,
                maxHr = c.maxHr ?: e.maxHr,
                minHr = c.minHr ?: e.minHr,
                avgSpo2 = c.avgSpo2 ?: e.avgSpo2,
                minSpo2 = c.minSpo2 ?: e.minSpo2,
                maxSpo2 = c.maxSpo2 ?: e.maxSpo2,
                avgStress = c.avgStress ?: e.avgStress,
                maxStress = c.maxStress ?: e.maxStress,
                minStress = c.minStress ?: e.minStress,
            )
        }
    }
    cloudMinutes.forEach { (date, points) ->
        if (points.isEmpty()) return@forEach
        val e = mergedDays[date]
        mergedDays[date] = if (e == null) DayMetrics(date, minutes = points.sortedBy { it.time })
            else e.copy(minutes = mergeMinutePoints(e.minutes, points))
    }
    val mergedSleep = ArrayList(sleep)
    cloudSleep.forEach { incoming ->
        val idx = mergedSleep.indexOfFirst { old ->
            (abs(old.start - incoming.start) <= 120 && abs(old.end - incoming.end) <= 120) ||
                overlapsEnough(old, incoming)
        }
        if (idx < 0) mergedSleep += incoming
        else if (preferSleepEntry(incoming, mergedSleep[idx])) mergedSleep[idx] = incoming
    }
    val mergedWorkouts = ArrayList(workouts)
    cloudWorkouts.forEach { incoming ->
        val idx = mergedWorkouts.indexOfFirst { abs(it.start - incoming.start) <= 120 }
        if (idx < 0) mergedWorkouts += incoming else mergedWorkouts[idx] = incoming
    }
    val cutoff = LocalDate.now().minusDays(7).toString()
    val keptDays = mergedDays.entries.sortedByDescending { it.key }.take(6000)
        .associate { (k, v) -> k to (if (k < cutoff) v.copy(minutes = emptyList()) else v) }
    return copy(
        days = keptDays,
        sleep = mergedSleep.filterNot { it.hasNoSleepRecord() }.sortedBy { it.end },
        workouts = mergedWorkouts.sortedByDescending { it.start }.take(3000),
    )
}

private fun overlapsEnough(a: SleepEntry, b: SleepEntry): Boolean {
    val start = maxOf(a.start, b.start)
    val end = minOf(a.end, b.end)
    if (end <= start) return false
    val overlap = end - start
    val shorter = minOf(a.end - a.start, b.end - b.start).coerceAtLeast(1)
    return overlap * 2 >= shorter
}

private fun mergeMinutePoints(a: List<MinutePoint>, b: List<MinutePoint>): List<MinutePoint> {
    val map = LinkedHashMap<Long, MinutePoint>()
    a.forEach { map[it.time] = it }
    b.forEach { p ->
        val old = map[p.time]
        map[p.time] = if (old == null) p else old.copy(
            hr = old.hr ?: p.hr, spo2 = old.spo2 ?: p.spo2, stress = old.stress ?: p.stress,
            steps = old.steps ?: p.steps, distanceM = old.distanceM ?: p.distanceM, kcal = old.kcal ?: p.kcal,
        )
    }
    return map.values.sortedBy { it.time }
}

private fun HealthData.trimmed(): HealthData {
    val cutoff = LocalDate.now().minusDays(7).toString()
    val keptDays = days.entries
        .sortedByDescending { it.key }
        .take(730)
        .associate { (k, v) -> k to (if (k < cutoff) v.copy(minutes = emptyList()) else v) }
    return copy(days = keptDays)
}

/** Stores health records in transactional SQLite tables, migrating the old preference JSON once. */
class HealthStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("band_health", Context.MODE_PRIVATE)
    private val database = HealthDatabase(appContext)
    private val io = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "band-health-store").apply { isDaemon = true }
    }
    @Volatile var lastError: String? = null
        private set

    fun load(): HealthData {
        val stored = runCatching { readDatabase()?.let { parseHealth(it) } }
            .onFailure { lastError = "Saved health history could not be read: ${it.message}" }
            .getOrNull()
        val data = stored ?: loadLegacy()
        return refreshStoredFilesAfterUpdate(data)
    }

    private fun loadLegacy(): HealthData {
        val legacy = prefs.getString("data", null) ?: return HealthData()
        return runCatching { parseHealth(JSONObject(legacy)) }
            .onSuccess { data ->
                // Preserve the legacy value until the atomic file write succeeds.
                save(data)
            }
            .onFailure { lastError = "Legacy health history could not be read: ${it.message}" }
            .getOrElse { HealthData() }
    }

    /**
     * The band updates its activity files in place after the app first sees them. When the app is
     * updated over an older install, the old stored-file keys would make the new sync skip files
     * that changed (SpO2, last night's sleep, updated heart-rate totals). Clear the stored-file list
     * once per app version so the next sync re-reads the band files. The band keeps its files
     * because the app never acknowledges/deletes them, and merging old and new data is safe.
     */
    private fun refreshStoredFilesAfterUpdate(data: HealthData): HealthData {
        val meta = appContext.getSharedPreferences("band_store_meta", Context.MODE_PRIVATE)
        val current = runCatching {
            val info = appContext.packageManager.getPackageInfo(appContext.packageName, 0)
            info.longVersionCode
        }.getOrDefault(0L)
        if (current <= 0L) return data
        val saved = meta.getLong("app_version_code", -1L)
        if (saved == current) return data
        meta.edit().putLong("app_version_code", current).apply()
        if (data.storedFiles.isEmpty()) return data
        val refreshed = data.copy(storedFiles = emptySet())
        save(refreshed)
        return refreshed
    }

    fun save(data: HealthData, onComplete: (Throwable?) -> Unit = {}) {
        io.execute {
            val error = runCatching { writeDatabase(data) }.exceptionOrNull()
            if (error == null) prefs.edit().remove("data").apply()
            runCatching { onComplete(error) }
        }
    }

    /** Full JSON backup of stored health data. */
    fun exportJson(): String = healthJson(load()).toString(2)

    /** Restore health data from a backup JSON string. Returns false if the file is invalid. */
    fun importJson(text: String): Boolean {
        return runCatching {
            val data = parseHealth(JSONObject(text))
            writeDatabase(data)
            prefs.edit().remove("data").apply()
            true
        }.getOrDefault(false)
    }

    private fun writeDatabase(data: HealthData) {
        val root = healthJson(data)
        val db = database.writableDatabase
        db.beginTransaction()
        try {
            db.delete("health_meta", null, null)
            db.delete("health_days", null, null)
            db.delete("health_items", null, null)
            listOf("lastSync", "hrOffset", "spo2Offset", "stepMultiplier").forEach { key ->
                db.insertOrThrow("health_meta", null, ContentValues().apply {
                    put("key", key)
                    put("value", root.opt(key).toString())
                })
            }
            val days = root.optJSONObject("days") ?: JSONObject()
            days.keys().forEach { date ->
                val value = days.optJSONObject(date) ?: return@forEach
                db.insertOrThrow("health_days", null, ContentValues().apply {
                    put("date", date)
                    put("payload", value.toString())
                })
            }
            val categories = listOf("sleep", "workouts", "manual", "hrv", "storedFiles")
            categories.forEach { category ->
                val values = root.optJSONArray(category) ?: JSONArray()
                for (i in 0 until values.length()) {
                    val value = values.get(i)
                    val payload = if (value is JSONObject) value.toString() else JSONObject().put("value", value).toString()
                    db.insertOrThrow("health_items", null, ContentValues().apply {
                        put("category", category)
                        put("item_id", i)
                        put("payload", payload)
                    })
                }
            }
            db.setTransactionSuccessful()
            lastError = null
        } catch (error: Throwable) {
            lastError = "Health history could not be saved: ${error.message}"
            throw error
        } finally {
            db.endTransaction()
        }
    }

    private fun readDatabase(): JSONObject? {
        val db = database.readableDatabase
        val root = JSONObject()
        val metadata = mutableMapOf<String, String>()
        db.query("health_meta", arrayOf("key", "value"), null, null, null, null, null).use { cursor ->
            while (cursor.moveToNext()) metadata[cursor.getString(0)] = cursor.getString(1)
        }
        if (metadata.isEmpty()) return null
        root.put("lastSync", metadata["lastSync"]?.toLongOrNull() ?: 0L)
        root.put("hrOffset", metadata["hrOffset"]?.toIntOrNull() ?: 0)
        root.put("spo2Offset", metadata["spo2Offset"]?.toIntOrNull() ?: 0)
        root.put("stepMultiplier", metadata["stepMultiplier"]?.toDoubleOrNull() ?: 1.0)
        val days = JSONObject()
        db.query("health_days", arrayOf("date", "payload"), null, null, null, null, "date").use { cursor ->
            while (cursor.moveToNext()) days.put(cursor.getString(0), JSONObject(cursor.getString(1)))
        }
        root.put("days", days)
        val arrays = mapOf(
            "sleep" to JSONArray(), "workouts" to JSONArray(), "manual" to JSONArray(),
            "hrv" to JSONArray(), "storedFiles" to JSONArray(),
        )
        db.query("health_items", arrayOf("category", "payload"), null, null, null, null, "category, item_id").use { cursor ->
            while (cursor.moveToNext()) {
                val array = arrays[cursor.getString(0)] ?: continue
                val row = JSONObject(cursor.getString(1))
                if (cursor.getString(0) == "storedFiles") array.put(row.opt("value")) else array.put(row)
            }
        }
        arrays.forEach(root::put)
        return root
    }
}

private class HealthDatabase(context: Context) : SQLiteOpenHelper(context, "band-health.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE health_meta (key TEXT PRIMARY KEY NOT NULL, value TEXT NOT NULL)")
        db.execSQL("CREATE TABLE health_days (date TEXT PRIMARY KEY NOT NULL, payload TEXT NOT NULL)")
        db.execSQL("CREATE TABLE health_items (category TEXT NOT NULL, item_id INTEGER NOT NULL, payload TEXT NOT NULL, PRIMARY KEY(category, item_id))")
        db.execSQL("CREATE INDEX health_items_category_idx ON health_items(category, item_id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
}

private fun JSONObject.putNullable(key: String, value: Any?) {
    put(key, value ?: JSONObject.NULL)
}

private fun JSONObject.optNullableInt(key: String): Int? = if (has(key) && !isNull(key)) optInt(key) else null
private fun JSONObject.optNullableLong(key: String): Long? = if (has(key) && !isNull(key)) optLong(key) else null
private fun JSONObject.optNullableDouble(key: String): Double? = if (has(key) && !isNull(key)) optDouble(key) else null

private fun healthJson(data: HealthData): JSONObject {
    val root = JSONObject()
    val days = JSONObject()
    data.days.forEach { (date, d) ->
        val o = JSONObject()
        o.put("date", d.date)
        o.putNullable("steps", d.steps)
        o.putNullable("activeKcal", d.activeKcal)
        o.putNullable("totalKcal", d.totalKcal)
        o.putNullable("distanceM", d.distanceM)
        o.putNullable("standingHours", d.standingHours)
        o.putNullable("restingHr", d.restingHr)
        o.putNullable("avgHr", d.avgHr)
        o.putNullable("maxHr", d.maxHr)
        o.putNullable("minHr", d.minHr)
        o.putNullable("avgSpo2", d.avgSpo2)
        o.putNullable("minSpo2", d.minSpo2)
        o.putNullable("maxSpo2", d.maxSpo2)
        o.putNullable("avgStress", d.avgStress)
        o.putNullable("maxStress", d.maxStress)
        o.putNullable("minStress", d.minStress)
        o.putNullable("recoveryHours", d.recoveryHours)
        o.putNullable("trainingLoadDay", d.trainingLoadDay)
        o.putNullable("trainingLoadWeek", d.trainingLoadWeek)
        o.putNullable("vitalityTotal", d.vitalityTotal)
        o.putNullable("bodyEnergy", d.bodyEnergy)
        o.putNullable("standingMask", d.standingMask)
        o.putNullable("maxHrTime", d.maxHrTime)
        o.putNullable("minHrTime", d.minHrTime)
        o.putNullable("maxSpo2Time", d.maxSpo2Time)
        o.putNullable("minSpo2Time", d.minSpo2Time)
        o.putNullable("trainingLoadLevel", d.trainingLoadLevel)
        val minutes = JSONArray()
        d.minutes.forEach { m ->
            val a = JSONArray()
            a.put(m.time)
            a.put(m.steps ?: JSONObject.NULL)
            a.put(m.distanceM ?: JSONObject.NULL)
            a.put(m.kcal ?: JSONObject.NULL)
            a.put(m.hr ?: JSONObject.NULL)
            a.put(m.spo2 ?: JSONObject.NULL)
            a.put(m.stress ?: JSONObject.NULL)
            a.put(m.bodyEnergy ?: JSONObject.NULL)
            a.put(m.intensity ?: JSONObject.NULL)
            a.put(m.activityType ?: JSONObject.NULL)
            a.put(m.sportType ?: JSONObject.NULL)
            a.put(if (m.abnormalHr) 1 else 0)
            minutes.put(a)
        }
        o.put("minutes", minutes)
        days.put(date, o)
    }
    root.put("days", days)

    val sleep = JSONArray()
    data.sleep.forEach { s ->
        val o = JSONObject()
        o.put("start", s.start); o.put("end", s.end); o.put("nap", s.nap); o.put("source", s.source)
        o.putNullable("deepMin", s.deepMin); o.putNullable("lightMin", s.lightMin)
        o.putNullable("remMin", s.remMin); o.putNullable("awakeMin", s.awakeMin)
        o.putNullable("score", s.score); o.putNullable("avgHr", s.avgHr); o.putNullable("avgSpo2", s.avgSpo2)
        o.putNullable("sleepMin", s.sleepMin)
        val segs = JSONArray()
        s.segments.forEach { seg ->
            segs.put(JSONArray().put(seg.start).put(seg.end).put(seg.stage))
        }
        o.put("segments", segs)
        fun seriesArray(points: List<SeriesPoint>): JSONArray {
            val arr = JSONArray()
            points.forEach { p -> arr.put(JSONArray().put(p.time).put(p.value)) }
            return arr
        }
        o.put("hrSeries", seriesArray(s.hrSeries))
        o.put("spo2Series", seriesArray(s.spo2Series))
        sleep.put(o)
    }
    root.put("sleep", sleep)

    val workouts = JSONArray()
    data.workouts.forEach { w ->
        val o = JSONObject()
        o.put("key", w.key); o.put("start", w.start); o.put("end", w.end); o.put("sport", w.sport)
        o.putNullable("durationS", w.durationS); o.putNullable("distanceM", w.distanceM)
        o.putNullable("activeKcal", w.activeKcal); o.putNullable("totalKcal", w.totalKcal)
        o.putNullable("avgHr", w.avgHr); o.putNullable("maxHr", w.maxHr); o.putNullable("minHr", w.minHr)
        o.putNullable("steps", w.steps); o.putNullable("avgPaceS", w.avgPaceS)
        o.putNullable("avgSpeedKmh", w.avgSpeedKmh?.toDouble()); o.putNullable("maxSpeedKmh", w.maxSpeedKmh?.toDouble())
        o.putNullable("avgCadence", w.avgCadence); o.putNullable("ascentM", w.ascentM?.toDouble())
        o.putNullable("aerobicEffect", w.aerobicEffect?.toDouble()); o.putNullable("anaerobicEffect", w.anaerobicEffect?.toDouble())
        o.putNullable("trainingLoad", w.trainingLoad); o.putNullable("vo2max", w.vo2max)
        o.putNullable("recoveryHours", w.recoveryHours)
        o.put("hrZones", JSONArray(w.hrZones))
        workouts.put(o)
    }
    root.put("workouts", workouts)

    val manual = JSONArray()
    data.manual.forEach { m ->
        manual.put(JSONObject().put("time", m.time).put("kind", m.kind).put("value", m.value).putNullable("value2", m.value2))
    }
    root.put("manual", manual)
    root.put("hrv", JSONArray().also { arr -> data.hrv.forEach { h -> arr.put(JSONObject().put("date", h.date).put("rmssd", h.rmssdMs)) } })
    root.put("storedFiles", JSONArray(data.storedFiles.toList()))
    root.put("lastSync", data.lastSync)
    root.put("hrOffset", data.hrOffset)
    root.put("spo2Offset", data.spo2Offset)
    root.put("stepMultiplier", data.stepMultiplier)
    return root
}

private fun parseHealth(root: JSONObject): HealthData {
    val days = LinkedHashMap<String, DayMetrics>()
    val daysObj = root.optJSONObject("days") ?: JSONObject()
    daysObj.keys().forEach { date ->
        val o = daysObj.optJSONObject(date) ?: return@forEach
        val minutes = ArrayList<MinutePoint>()
        val arr = o.optJSONArray("minutes") ?: JSONArray()
        for (i in 0 until arr.length()) {
            val a = arr.optJSONArray(i) ?: continue
            fun v(idx: Int): Int? = if (idx < a.length() && !a.isNull(idx)) a.optInt(idx) else null
            minutes += MinutePoint(
                time = a.optLong(0),
                steps = v(1), distanceM = v(2), kcal = v(3), hr = v(4), spo2 = v(5), stress = v(6), bodyEnergy = v(7),
                intensity = v(8), activityType = v(9), sportType = v(10), abnormalHr = (if (a.length() > 11 && !a.isNull(11)) a.optInt(11) else 0) == 1,
            )
        }
        days[date] = DayMetrics(
            date = o.optString("date", date),
            steps = o.optNullableInt("steps"),
            activeKcal = o.optNullableInt("activeKcal"),
            totalKcal = o.optNullableInt("totalKcal"),
            distanceM = o.optNullableInt("distanceM"),
            standingHours = o.optNullableInt("standingHours"),
            restingHr = o.optNullableInt("restingHr"),
            avgHr = o.optNullableInt("avgHr"),
            maxHr = o.optNullableInt("maxHr"),
            minHr = o.optNullableInt("minHr"),
            avgSpo2 = o.optNullableInt("avgSpo2"),
            minSpo2 = o.optNullableInt("minSpo2"),
            maxSpo2 = o.optNullableInt("maxSpo2"),
            avgStress = o.optNullableInt("avgStress"),
            maxStress = o.optNullableInt("maxStress"),
            minStress = o.optNullableInt("minStress"),
            recoveryHours = o.optNullableInt("recoveryHours"),
            trainingLoadDay = o.optNullableInt("trainingLoadDay"),
            trainingLoadWeek = o.optNullableInt("trainingLoadWeek"),
            vitalityTotal = o.optNullableInt("vitalityTotal"),
            bodyEnergy = o.optNullableInt("bodyEnergy"),
            standingMask = o.optNullableInt("standingMask"),
            maxHrTime = o.optNullableLong("maxHrTime"),
            minHrTime = o.optNullableLong("minHrTime"),
            maxSpo2Time = o.optNullableLong("maxSpo2Time"),
            minSpo2Time = o.optNullableLong("minSpo2Time"),
            trainingLoadLevel = o.optNullableInt("trainingLoadLevel"),
            minutes = minutes,
        )
    }

    val sleep = ArrayList<SleepEntry>()
    val sleepArr = root.optJSONArray("sleep") ?: JSONArray()
    for (i in 0 until sleepArr.length()) {
        val o = sleepArr.optJSONObject(i) ?: continue
        val segs = ArrayList<StageSegment>()
        val segArr = o.optJSONArray("segments") ?: JSONArray()
        for (j in 0 until segArr.length()) {
            val s = segArr.optJSONArray(j) ?: continue
            segs += StageSegment(s.optLong(0), s.optLong(1), s.optInt(2))
        }
        fun seriesPoints(name: String): List<SeriesPoint> {
            val arr = o.optJSONArray(name) ?: return emptyList()
            val out = ArrayList<SeriesPoint>(arr.length())
            for (j in 0 until arr.length()) {
                val p = arr.optJSONArray(j) ?: continue
                out += SeriesPoint(p.optLong(0), p.optInt(1))
            }
            return out
        }
        sleep += SleepEntry(
            start = o.optLong("start"), end = o.optLong("end"), nap = o.optBoolean("nap"), source = o.optInt("source"),
            deepMin = o.optNullableInt("deepMin"), lightMin = o.optNullableInt("lightMin"),
            remMin = o.optNullableInt("remMin"), awakeMin = o.optNullableInt("awakeMin"),
            score = o.optNullableInt("score"), avgHr = o.optNullableInt("avgHr"), avgSpo2 = o.optNullableInt("avgSpo2"),
            segments = segs, sleepMin = o.optNullableInt("sleepMin"),
            hrSeries = seriesPoints("hrSeries"), spo2Series = seriesPoints("spo2Series"),
        )
    }
    // Older builds stored bed/wake-only and all-zero entries that carried no sleep reading.
    val storedSleep = sleep.filterNot { it.hasNoSleepRecord() }

    val workouts = ArrayList<WorkoutEntry>()
    val workoutArr = root.optJSONArray("workouts") ?: JSONArray()
    for (i in 0 until workoutArr.length()) {
        val o = workoutArr.optJSONObject(i) ?: continue
        val zones = ArrayList<Int>()
        val zArr = o.optJSONArray("hrZones") ?: JSONArray()
        for (j in 0 until zArr.length()) zones += zArr.optInt(j)
        workouts += WorkoutEntry(
            key = o.optString("key"), start = o.optLong("start"), end = o.optLong("end"), sport = o.optInt("sport"),
            durationS = o.optNullableInt("durationS"), distanceM = o.optNullableInt("distanceM"),
            activeKcal = o.optNullableInt("activeKcal"), totalKcal = o.optNullableInt("totalKcal"),
            avgHr = o.optNullableInt("avgHr"), maxHr = o.optNullableInt("maxHr"), minHr = o.optNullableInt("minHr"),
            steps = o.optNullableInt("steps"), avgPaceS = o.optNullableInt("avgPaceS"),
            avgSpeedKmh = o.optNullableDouble("avgSpeedKmh")?.toFloat(),
            maxSpeedKmh = o.optNullableDouble("maxSpeedKmh")?.toFloat(),
            avgCadence = o.optNullableInt("avgCadence"), ascentM = o.optNullableDouble("ascentM")?.toFloat(),
            aerobicEffect = o.optNullableDouble("aerobicEffect")?.toFloat(),
            anaerobicEffect = o.optNullableDouble("anaerobicEffect")?.toFloat(),
            trainingLoad = o.optNullableInt("trainingLoad"), vo2max = o.optNullableInt("vo2max"),
            recoveryHours = o.optNullableInt("recoveryHours"), hrZones = zones,
        )
    }

    val manual = ArrayList<ManualEntry>()
    val manualArr = root.optJSONArray("manual") ?: JSONArray()
    for (i in 0 until manualArr.length()) {
        val o = manualArr.optJSONObject(i) ?: continue
        manual += ManualEntry(o.optLong("time"), o.optString("kind"), o.optInt("value"), o.optNullableInt("value2"))
    }

    val hrv = ArrayList<HrvEntry>()
    val hrvArr = root.optJSONArray("hrv") ?: JSONArray()
    for (i in 0 until hrvArr.length()) {
        val o = hrvArr.optJSONObject(i) ?: continue
        hrv += HrvEntry(o.optString("date"), o.optDouble("rmssd", 0.0))
    }

    val stored = HashSet<String>()
    val storedArr = root.optJSONArray("storedFiles") ?: JSONArray()
    for (i in 0 until storedArr.length()) stored += storedArr.optString(i)

    return HealthData(
        days = days,
        sleep = storedSleep,
        workouts = workouts,
        manual = manual,
        hrv = hrv,
        storedFiles = stored,
        lastSync = root.optLong("lastSync", 0),
        hrOffset = root.optInt("hrOffset", 0),
        spo2Offset = root.optInt("spo2Offset", 0),
        stepMultiplier = root.optDouble("stepMultiplier", 1.0),
    )
}
