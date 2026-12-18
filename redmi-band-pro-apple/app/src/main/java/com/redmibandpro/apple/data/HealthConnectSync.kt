package com.redmibandpro.apple.data

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Percentage
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale

/** Writes synced band data to Health Connect. Needs the Health Connect app on the phone. */
object HealthConnectSync {
    private val writeClasses = listOf(
        StepsRecord::class,
        ActiveCaloriesBurnedRecord::class,
        HeartRateRecord::class,
        OxygenSaturationRecord::class,
        SleepSessionRecord::class,
        ExerciseSessionRecord::class,
    )

    private fun exerciseType(sport: Int): Int = when (sport) {
        1 -> ExerciseSessionRecord.EXERCISE_TYPE_RUNNING
        3, 333 -> ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL
        2, 0x16 -> ExerciseSessionRecord.EXERCISE_TYPE_WALKING
        4 -> ExerciseSessionRecord.EXERCISE_TYPE_ROCK_CLIMBING
        5 -> ExerciseSessionRecord.EXERCISE_TYPE_HIKING
        6, 0x17 -> ExerciseSessionRecord.EXERCISE_TYPE_BIKING
        7 -> ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY
        8 -> ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING
        9 -> ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL
        10 -> ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER
        11 -> ExerciseSessionRecord.EXERCISE_TYPE_ELLIPTICAL
        12 -> ExerciseSessionRecord.EXERCISE_TYPE_YOGA
        13 -> ExerciseSessionRecord.EXERCISE_TYPE_ROWING_MACHINE
        15 -> ExerciseSessionRecord.EXERCISE_TYPE_HIKING
        16 -> ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING
        else -> ExerciseSessionRecord.EXERCISE_TYPE_OTHER_WORKOUT
    }

    fun permissions(): Set<String> = writeClasses.map { HealthPermission.getWritePermission(it) }.toSet()

    suspend fun hasPermissions(context: Context): Boolean {
        if (HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return false
        val client = HealthConnectClient.getOrCreate(context)
        val granted = client.permissionController.getGrantedPermissions()
        return granted.containsAll(permissions())
    }

    /** Returns a message for the user. Throws if Health Connect is missing. */
    suspend fun sync(context: Context, data: HealthData): String {
        if (HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) {
            return "Health Connect is not installed on this phone. Install it from the Play Store first."
        }
        val client = HealthConnectClient.getOrCreate(context)
        val granted = client.permissionController.getGrantedPermissions()
        if (!granted.containsAll(permissions())) return "Health Connect permission is needed. Tap the button again and allow it."

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now()
        val days = (0 until 30).mapNotNull { data.day(today.minusDays(it.toLong())) }.filter { it.totalSteps > 0 || it.totalActiveKcal > 0 }
        val records = ArrayList<androidx.health.connect.client.records.Record>()

        days.forEach { d ->
            val date = runCatching { LocalDate.parse(d.date) }.getOrNull() ?: return@forEach
            val start = date.atStartOfDay(zone).toInstant()
            val end = date.plusDays(1).atStartOfDay(zone).toInstant()
            val offset = zone.rules.getOffset(start)
            if (d.totalSteps > 0) {
                records += StepsRecord(start, offset, end, offset, d.totalSteps.toLong())
            }
            if (d.totalActiveKcal > 0) {
                records += ActiveCaloriesBurnedRecord(start, offset, end, offset, Energy.kilocalories(d.totalActiveKcal.toDouble()))
            }
            val hrPoints = d.minutes.filter { it.hr != null }
            if (hrPoints.isNotEmpty()) {
                records += HeartRateRecord(
                    startTime = Instant.ofEpochSecond(hrPoints.first().time),
                    startZoneOffset = offset,
                    endTime = Instant.ofEpochSecond(hrPoints.last().time + 60),
                    endZoneOffset = offset,
                    samples = hrPoints.map { HeartRateRecord.Sample(Instant.ofEpochSecond(it.time), it.hr!!.toLong()) },
                )
            } else if (d.avgHr != null) {
                val t = Instant.ofEpochSecond(d.minutes.lastOrNull()?.time?.plus(60) ?: (date.atTime(12, 0).atZone(zone).toEpochSecond()))
                records += HeartRateRecord(t, offset, t.plusSeconds(60), offset, listOf(HeartRateRecord.Sample(t, d.avgHr!!.toLong())))
            }
            val spo2 = d.minutes.filter { it.spo2 != null }
            spo2.take(200).forEach { m ->
                records += OxygenSaturationRecord(
                    time = Instant.ofEpochSecond(m.time),
                    zoneOffset = offset,
                    percentage = Percentage(m.spo2!!.toDouble()),
                )
            }
        }

        data.sleep.filter { !it.nap }.take(30).forEach { s ->
            val start = Instant.ofEpochSecond(s.start)
            val end = Instant.ofEpochSecond(s.end)
            val offset = zone.rules.getOffset(start.atZone(zone).toLocalDateTime())
            val stages = s.segments.map { seg ->
                val type = when (seg.stage) {
                    club.touchtech.openmemeband.protocol.activity.SleepStage.AWAKE.ordinal -> SleepSessionRecord.STAGE_TYPE_AWAKE
                    club.touchtech.openmemeband.protocol.activity.SleepStage.LIGHT.ordinal -> SleepSessionRecord.STAGE_TYPE_LIGHT
                    club.touchtech.openmemeband.protocol.activity.SleepStage.DEEP.ordinal -> SleepSessionRecord.STAGE_TYPE_DEEP
                    club.touchtech.openmemeband.protocol.activity.SleepStage.REM.ordinal -> SleepSessionRecord.STAGE_TYPE_REM
                    else -> SleepSessionRecord.STAGE_TYPE_UNKNOWN
                }
                SleepSessionRecord.Stage(startTime = Instant.ofEpochSecond(seg.start), endTime = Instant.ofEpochSecond(seg.end), stage = type)
            }
            records += SleepSessionRecord(start, offset, end, offset, title = "Band sleep", notes = null, stages = stages)
        }

        data.workouts.filter { it.duration >= 60 || it.end > it.start }.take(60).forEach { w ->
            val start = Instant.ofEpochSecond(w.start)
            val bandEnd = Instant.ofEpochSecond(w.end)
            val end = if (bandEnd.isAfter(start)) bandEnd else start.plusSeconds(w.duration.toLong().coerceAtLeast(60))
            val offset = zone.rules.getOffset(start.atZone(zone).toLocalDateTime())
            val details = buildList {
                w.distanceM?.takeIf { it > 0 }?.let { add(String.format(Locale.US, "distance %.2f km", it / 1000.0)) }
                w.avgHr?.takeIf { it > 0 }?.let { add("avg HR $it bpm") }
                w.activeKcal?.takeIf { it > 0 }?.let { add("$it kcal") }
                w.trainingLoad?.takeIf { it > 0 }?.let { add("load $it") }
            }
            val notes = "BandPro" + if (details.isNotEmpty()) " · " + details.joinToString(", ") else ""
            records += ExerciseSessionRecord(
                startTime = start,
                startZoneOffset = offset,
                endTime = end,
                endZoneOffset = offset,
                exerciseType = exerciseType(w.sport),
                title = SportNames.name(w.sport),
                notes = notes,
            )
        }

        if (records.isEmpty()) return "No health data to sync yet."
        runCatching { client.insertRecords(records) }.getOrElse { return "Health Connect sync failed: ${it.message}" }
        return "Sent ${records.size} records to Health Connect"
    }
}
