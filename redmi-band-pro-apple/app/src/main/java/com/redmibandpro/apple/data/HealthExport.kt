package com.redmibandpro.apple.data

import android.content.ContentValues
import android.content.Context
import android.os.Environment
import android.provider.MediaStore
import com.redmibandpro.apple.band.GpsPoint
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Writes the synced health data to a CSV file in Downloads/BandPro. */
object HealthExport {
    fun csv(data: HealthData): String {
        val sb = StringBuilder()
        sb.appendLine("section,date,time,metric,value,unit")
        data.days.toSortedMap().forEach { (date, d) ->
            sb.appendLine("day,$date,,steps,${d.totalSteps},steps")
            sb.appendLine("day,$date,,active_kcal,${d.totalActiveKcal},kcal")
            sb.appendLine("day,$date,,total_kcal,${d.totalKcal ?: ""},kcal")
            sb.appendLine("day,$date,,distance,${d.totalDistanceM},m")
            sb.appendLine("day,$date,,standing,${d.standingHours ?: ""},h")
            sb.appendLine("day,$date,,resting_hr,${d.restingHr ?: ""},bpm")
            sb.appendLine("day,$date,,avg_hr,${d.avgHr ?: ""},bpm")
            sb.appendLine("day,$date,,min_hr,${d.minHr ?: ""},bpm")
            sb.appendLine("day,$date,,max_hr,${d.maxHr ?: ""},bpm")
            sb.appendLine("day,$date,,avg_spo2,${d.avgSpo2 ?: ""},%")
            sb.appendLine("day,$date,,avg_stress,${d.avgStress ?: ""},score")
            d.minutes.forEach { m ->
                val time = java.time.Instant.ofEpochSecond(m.time).atZone(java.time.ZoneId.systemDefault()).toLocalTime().toString()
                m.steps?.let { sb.appendLine("minute,$date,$time,steps,$it,steps") }
                m.hr?.let { sb.appendLine("minute,$date,$time,hr,$it,bpm") }
                m.spo2?.let { sb.appendLine("minute,$date,$time,spo2,$it,%") }
                m.stress?.let { sb.appendLine("minute,$date,$time,stress,$it,score") }
            }
        }
        data.sleep.forEach { s ->
            val date = s.sleepDate.toString()
            sb.appendLine("sleep,$date,,asleep,${s.asleepMin},min")
            sb.appendLine("sleep,$date,,deep,${s.deepMin ?: ""},min")
            sb.appendLine("sleep,$date,,light,${s.lightMin ?: ""},min")
            sb.appendLine("sleep,$date,,rem,${s.remMin ?: ""},min")
            sb.appendLine("sleep,$date,,awake,${s.awakeMin ?: ""},min")
            sb.appendLine("sleep,$date,,score,${s.score ?: ""},score")
            sb.appendLine("sleep,$date,,avg_hr,${s.avgHr ?: ""},bpm")
            sb.appendLine("sleep,$date,,avg_spo2,${s.avgSpo2 ?: ""},%")
        }
        data.workouts.forEach { w ->
            val date = java.time.Instant.ofEpochSecond(w.start).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()
            sb.appendLine("workout,$date,,sport,${SportNames.name(w.sport)},")
            sb.appendLine("workout,$date,,duration,${w.duration},s")
            sb.appendLine("workout,$date,,distance,${w.distanceM ?: ""},m")
            sb.appendLine("workout,$date,,active_kcal,${w.activeKcal ?: ""},kcal")
            sb.appendLine("workout,$date,,avg_hr,${w.avgHr ?: ""},bpm")
            sb.appendLine("workout,$date,,max_hr,${w.maxHr ?: ""},bpm")
            sb.appendLine("workout,$date,,training_load,${w.trainingLoad ?: ""},")
        }
        data.manual.forEach { m ->
            val date = java.time.Instant.ofEpochSecond(m.time).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()
            sb.appendLine("manual,$date,,${m.kind},${m.value},")
        }
        return sb.toString()
    }

    fun saveCsv(context: Context, data: HealthData): String? {
        val name = "BandPro-health-${SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())}.csv"
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, name)
            put(MediaStore.Downloads.MIME_TYPE, "text/csv")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/BandPro")
        }
        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
        context.contentResolver.openOutputStream(uri)?.use { it.write(csv(data).toByteArray()) }
        return "Downloads/BandPro/$name"
    }

    /** GPX 1.1 track for a connected-GPS workout. Points come only from real phone fixes. */
    fun gpx(route: List<GpsPoint>, startedAtMs: Long): String {
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine("""<gpx version="1.1" creator="BandPro" xmlns="http://www.topografix.com/GPX/1/1">""")
        sb.appendLine("  <trk><name>BandPro workout</name><trkseg>")
        route.forEach { p ->
            sb.append("    <trkpt lat=\"").append(String.format(Locale.US, "%.7f", p.lat))
                .append("\" lon=\"").append(String.format(Locale.US, "%.7f", p.lon)).append("\">")
            p.altitudeM?.let { sb.append("<ele>").append(String.format(Locale.US, "%.2f", it)).append("</ele>") }
            sb.append("<time>").append(iso.format(Date(p.timeMs))).append("</time></trkpt>").appendLine()
        }
        sb.appendLine("  </trkseg></trk>")
        sb.appendLine("</gpx>")
        return sb.toString()
    }

    fun saveGpx(context: Context, route: List<GpsPoint>, startedAtMs: Long): String? {
        if (route.isEmpty()) return null
        val name = "BandPro-workout-${SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(startedAtMs))}.gpx"
        return saveFile(context, name, "application/gpx+xml", gpx(route, startedAtMs))
    }

    /** TCX 2.0 only knows Running, Biking and Other. */
    private fun tcxSport(sport: Int): String = when (sport) {
        1, 3, 333 -> "Running"
        6, 7, 0x17 -> "Biking"
        else -> "Other"
    }

    private fun xmlText(value: String): String = buildString(value.length) {
        value.forEach { c ->
            when (c) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                else -> append(c)
            }
        }
    }

    private fun tcxHeader(iso: SimpleDateFormat, startMs: Long, sport: Int): String {
        val stamp = iso.format(Date(startMs))
        return buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
            appendLine("""<TrainingCenterDatabase xmlns="http://www.garmin.com/xmlschemas/TrainingCenterDatabase/v2" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xsi:schemaLocation="http://www.garmin.com/xmlschemas/TrainingCenterDatabase/v2 http://www.garmin.com/xmlschemas/TrainingCenterDatabasev2.xsd">""")
            appendLine("  <Activities>")
            appendLine("    <Activity Sport=\"${tcxSport(sport)}\">")
            appendLine("      <Id>$stamp</Id>")
            appendLine("      <Lap StartTime=\"$stamp\">")
        }
    }

    /** Training Center XML (TCX 2.0) for a band workout. Only real fields are written. */
    fun tcx(workout: WorkoutEntry): String {
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val startMs = workout.start.coerceAtLeast(0) * 1000
        val sb = StringBuilder(tcxHeader(iso, startMs, workout.sport))
        sb.appendLine("        <TotalTimeSeconds>${workout.duration.coerceAtLeast(0)}</TotalTimeSeconds>")
        workout.distanceM?.takeIf { it > 0 }?.let { sb.appendLine("        <DistanceMeters>$it</DistanceMeters>") }
        (workout.activeKcal ?: workout.totalKcal)?.takeIf { it > 0 }?.let { sb.appendLine("        <Calories>$it</Calories>") }
        workout.avgHr?.takeIf { it > 0 }?.let {
            sb.appendLine("        <AverageHeartRateBpm xsi:type=\"HeartRateInBeatsPerMinute_t\"><Value>$it</Value></AverageHeartRateBpm>")
        }
        workout.maxHr?.takeIf { it > 0 }?.let {
            sb.appendLine("        <MaximumHeartRateBpm xsi:type=\"HeartRateInBeatsPerMinute_t\"><Value>$it</Value></MaximumHeartRateBpm>")
        }
        sb.appendLine("        <Intensity>Active</Intensity>")
        sb.appendLine("        <TriggerMethod>Manual</TriggerMethod>")
        sb.appendLine("      </Lap>")
        sb.appendLine("      <Notes>${xmlText("${SportNames.name(workout.sport)} · BandPro")}</Notes>")
        sb.appendLine("    </Activity>")
        sb.appendLine("  </Activities>")
        sb.appendLine("</TrainingCenterDatabase>")
        return sb.toString()
    }

    fun saveTcx(context: Context, workout: WorkoutEntry): String? {
        if (workout.duration <= 0 && workout.end <= workout.start) return null
        val name = "BandPro-workout-${SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(workout.start * 1000))}.tcx"
        return saveFile(context, name, "application/vnd.garmin.tcx+xml", tcx(workout))
    }

    /** TCX for the finished connected-GPS workout, with real phone trackpoints when a route exists. */
    fun tcxLive(live: com.redmibandpro.apple.band.LiveWorkoutState): String {
        val startMs = live.startedAtMs ?: live.route.firstOrNull()?.timeMs ?: return ""
        val endMs = live.endedAtMs ?: live.route.lastOrNull()?.timeMs ?: startMs
        val sport = live.sport ?: live.mainSport ?: 0
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val sb = StringBuilder(tcxHeader(iso, startMs, sport))
        sb.appendLine("        <TotalTimeSeconds>${((endMs - startMs) / 1000).coerceAtLeast(0)}</TotalTimeSeconds>")
        live.distanceM.takeIf { it > 0 }?.let { sb.appendLine("        <DistanceMeters>$it</DistanceMeters>") }
        live.calories?.takeIf { it > 0 }?.let { sb.appendLine("        <Calories>$it</Calories>") }
        sb.appendLine("        <Intensity>Active</Intensity>")
        sb.appendLine("        <TriggerMethod>Manual</TriggerMethod>")
        if (live.route.isNotEmpty()) {
            sb.appendLine("        <Track>")
            live.route.forEach { p ->
                sb.appendLine("          <Trackpoint>")
                sb.appendLine("            <Time>${iso.format(Date(p.timeMs))}</Time>")
                sb.appendLine("            <Position><LatitudeDegrees>${String.format(Locale.US, "%.7f", p.lat)}</LatitudeDegrees><LongitudeDegrees>${String.format(Locale.US, "%.7f", p.lon)}</LongitudeDegrees></Position>")
                p.altitudeM?.let { sb.appendLine("            <AltitudeMeters>${String.format(Locale.US, "%.2f", it)}</AltitudeMeters>") }
                sb.appendLine("          </Trackpoint>")
            }
            sb.appendLine("        </Track>")
        }
        sb.appendLine("      </Lap>")
        sb.appendLine("      <Notes>${xmlText("${SportNames.name(sport)} · BandPro connected GPS")}</Notes>")
        sb.appendLine("    </Activity>")
        sb.appendLine("  </Activities>")
        sb.appendLine("</TrainingCenterDatabase>")
        return sb.toString()
    }

    fun saveLiveTcx(context: Context, live: com.redmibandpro.apple.band.LiveWorkoutState): String? {
        val startMs = live.startedAtMs ?: live.route.firstOrNull()?.timeMs ?: return null
        val name = "BandPro-workout-${SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(startMs))}.tcx"
        return saveFile(context, name, "application/vnd.garmin.tcx+xml", tcxLive(live))
    }

    /** Writes a JSON backup of all health data to Downloads/BandPro. */
    fun saveJsonBackup(context: Context, json: String): String? {
        val name = "BandPro-backup-${SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())}.json"
        return saveFile(context, name, "application/json", json)
    }

    private fun saveFile(context: Context, name: String, mime: String, text: String): String? {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, name)
            put(MediaStore.Downloads.MIME_TYPE, mime)
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/BandPro")
        }
        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
        context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }
        return "Downloads/BandPro/$name"
    }
}
