package club.touchtech.openmemeband.protocol.activity

/** Sleep stages as Health Connect knows them. */
public enum class SleepStage { AWAKE, LIGHT, DEEP, REM, SLEEPING, OUT_OF_BED }

public data class SleepSegment(val start: Long, val end: Long, val stage: SleepStage)

/** One timed sample from a sleep file's HR or SpO2 series. */
public data class SeriesPoint(val time: Long, val value: Int)

/**
 * One sleep, from a night-sleep, nap or all-day sleep file. [source] is the file subtype
 * (3 night, 2 nap, 8 all-day): a night file wins over an all-day file covering the same time.
 * [sleepMin] is the band's total asleep time when stages are not reported (e.g. an all-day 0x10 summary).
 * [hrSeries] and [spo2Series] are the band's timed HR and SpO2 samples inside this session, when the
 * all-day file carries them; they are empty for night/nap files and layouts without series.
 */
public data class SleepSession(
    val start: Long,
    val end: Long,
    val zoneOffsetSeconds: Int,
    val source: Int,
    val nap: Boolean,
    val segments: List<SleepSegment>,
    val score: Int? = null,
    val deepMin: Int? = null,
    val lightMin: Int? = null,
    val remMin: Int? = null,
    val awakeMin: Int? = null,
    val avgHr: Int? = null,
    val avgSpo2: Int? = null,
    val sleepMin: Int? = null,
    val hrSeries: List<SeriesPoint> = emptyList(),
    val spo2Series: List<SeriesPoint> = emptyList(),
) {
    /** Minutes in each stage, from the segments when the report didn't say. */
    public fun minutes(stage: SleepStage): Int = segments.filter { it.stage == stage }.sumOf { (it.end - it.start).toInt() } / 60
}

/**
 * Beat-to-beat (RR) intervals from the all-day sleep file's 0x01 packets, one entry per beat, oldest
 * first. Only beats that could be placed in time are included.
 */
public class RrIntervals(
    /** When each beat ended (its interval's end), Unix milliseconds. */
    public val timesMs: LongArray,
    /** Each beat's interval in milliseconds (the band sends 10 ms units). */
    public val intervalsMs: IntArray,
) {
    init {
        require(timesMs.size == intervalsMs.size)
    }

    public val size: Int get() = intervalsMs.size
}

private typealias Packet = Triple<Int, Long, ByteArray>

/** Sleep files: docs/protocol/spec-activity-sleep-workouts.md §2. */
public object SleepParsers {
    public const val SUB_NAP: Int = 2
    public const val SUB_NIGHT: Int = 3
    public const val SUB_ALL_DAY: Int = 8

    private const val MAX_DAY_MIN = 24 * 60

    public fun parse(file: ActivityFile): Parsed<List<SleepSession>>? = when (file.id.subtype) {
        SUB_NIGHT -> night(file)
        SUB_NAP -> nap(file)
        SUB_ALL_DAY, 7 -> allDay(file)
        else -> null
    }

    /**
     * Effective stage minutes for storage: a positive report value wins, parsed segments fill in
     * an absent or zero report field (some band reports carry zero stage fields alongside real
     * stage records), and null means the stage wasn't measured.
     */
    public fun stageMinutes(reported: Int?, segmentMinutes: Int, hasSegments: Boolean): Int? = when {
        reported != null && reported > 0 -> reported
        segmentMinutes > 0 -> segmentMinutes
        reported != null -> reported
        hasSegments -> 0
        else -> null
    }

    // --- night sleep (subtype 3, v1 and v2) ---

    private val NIGHT_FIELDS = intArrayOf(1, 1, 1, 1, 1, 2, 4, 4, 1, 1, 1, 2, 2, 2, 2, 1)

    private fun night(file: ActivityFile): Parsed<List<SleepSession>>? {
        val v = file.id.version
        if (v !in 1..2) return null
        val p = file.payload
        if (p.size < 2) return null
        val r = Reader(p)
        val validity = r.bytes(2)
        val count = if (v == 2) 16 else 15
        val values = LongArray(count)
        val valid = BooleanArray(count)
        for (i in 0 until count) {
            values[i] = when (NIGHT_FIELDS[i]) {
                1 -> r.u8().toLong()
                2 -> r.u16().toLong()
                else -> r.u32()
            }
            valid[i] = bit(validity, i)
        }
        val records = stateRecords(r)
        fun v(i: Int) = if (i < count && valid[i]) values[i] else null
        fun minutes(i: Int) = v(i)?.toInt()?.takeIf { it in 0..MAX_DAY_MIN }
        val bed = v(6)?.takeIf { it > 0 } ?: records.firstOrNull()?.first ?: return Parsed(emptyList(), listOf("night sleep without times"))
        val wake = v(7)?.takeIf { it > bed } ?: records.lastOrNull()?.first?.takeIf { it > bed } ?: return Parsed(emptyList(), listOf("night sleep without an end"))
        val segments = segments(records, bed, wake, ::nightStage)
        val segmentAsleep = listOf(SleepStage.DEEP, SleepStage.LIGHT, SleepStage.REM, SleepStage.SLEEPING)
            .sumOf { stage -> segments.filter { it.stage == stage }.sumOf { (it.end - it.start).toInt() } } / 60
        val reportedAsleep = minutes(5)?.takeIf { it > 0 }
        val session = SleepSession(
            start = bed,
            end = wake,
            zoneOffsetSeconds = file.id.zoneOffsetSeconds,
            source = SUB_NIGHT,
            nap = false,
            segments = segments,
            score = (v(15) ?: v(0))?.toInt()?.takeIf { it in 1..100 },
            deepMin = minutes(11),
            lightMin = minutes(12),
            remMin = minutes(13),
            awakeMin = minutes(14),
            sleepMin = reportedAsleep ?: segmentAsleep.takeIf { it > 0 },
        )
        val notes = buildList {
            val asleep = reportedAsleep
            val staged = session.minutes(SleepStage.DEEP) + session.minutes(SleepStage.LIGHT) + session.minutes(SleepStage.REM)
            val trace = session.minutes(SleepStage.SLEEPING)
            if (segments.isEmpty()) add("night sleep: no stage records")
            else if (staged == 0 && trace > 0) add("night sleep: sleep trace (${trace} min) without deep/light/REM stages")
            else if (asleep != null && kotlin.math.abs(asleep - staged) > 5) add("night sleep: report says $asleep min asleep, stages add up to $staged")
        }
        return Parsed(listOf(session), notes)
    }

    // --- nap (subtype 2, v2) ---

    private fun nap(file: ActivityFile): Parsed<List<SleepSession>>? {
        if (file.id.version != 2) return null
        val r = Reader(file.payload)
        r.skip(1)
        val minutes = r.u16()
        val records = stateRecords(r)
        if (records.size < 2) return Parsed(emptyList(), listOf("nap without stage records ($minutes min)"))
        val start = records.first().first
        val end = records.last().first
        if (end <= start) return Parsed(emptyList(), listOf("nap without a time span"))
        val stages = segments(records, start, end, ::nightStage)
        val segmentAsleep = listOf(SleepStage.DEEP, SleepStage.LIGHT, SleepStage.REM, SleepStage.SLEEPING)
            .sumOf { stage -> stages.filter { it.stage == stage }.sumOf { (it.end - it.start).toInt() } } / 60
        return Parsed(
            listOf(
                SleepSession(
                    start, end, file.id.zoneOffsetSeconds, SUB_NAP, nap = true,
                    segments = stages,
                    sleepMin = minutes.takeIf { it in 1..MAX_DAY_MIN } ?: segmentAsleep.takeIf { it > 0 },
                ),
            ),
        )
    }

    private fun stateRecords(r: Reader): List<Pair<Long, Int>> {
        val out = ArrayList<Pair<Long, Int>>()
        while (r.remaining >= 5) out += r.u32() to r.u8()
        return out.sortedBy { it.first }
    }

    internal fun nightStage(code: Int): SleepStage = when (code) {
        0, 1 -> SleepStage.OUT_OF_BED
        2 -> SleepStage.DEEP
        3 -> SleepStage.LIGHT
        4 -> SleepStage.REM
        5 -> SleepStage.AWAKE
        6 -> SleepStage.SLEEPING
        else -> SleepStage.OUT_OF_BED
    }

    /** Each record but the last starts a segment that runs to the next one; the last is only an end marker. */
    private fun segments(records: List<Pair<Long, Int>>, start: Long, end: Long, stage: (Int) -> SleepStage): List<SleepSegment> {
        val raw = records.zipWithNext { a, b -> SleepSegment(a.first.coerceIn(start, end), b.first.coerceIn(start, end), stage(a.second)) }
        return merge(raw)
    }

    private fun merge(raw: List<SleepSegment>): List<SleepSegment> {
        val out = ArrayList<SleepSegment>()
        for (s in raw) {
            if (s.end <= s.start) continue
            val last = out.lastOrNull()
            if (last != null && last.stage == s.stage && last.end == s.start) out[out.size - 1] = last.copy(end = s.end) else out += s
        }
        return out
    }

    // --- all-day sleep (subtype 8, also 7) ---

    private val MAGIC = byteArrayOf(0xFB.toByte(), 0xFA.toByte(), 0xFC.toByte(), 0xFF.toByte())

    /** The parts of an all-day sleep file the parsers use; [packets] are the sleep-algorithm packets (§2.5). */
    private class AllDay(
        val finished: Int,
        val bed: Long,
        val wake: Long,
        val series: List<Series>?,
        val packets: List<Packet>,
        val notes: List<String>,
    )

    /** Type 0x10 sleep summary, fields big-endian (spec §2.5). */
    private class Summary(
        val ts: Long,
        val sleepIndex: Int,
        val wakeCount: Int,
        val sleepMin: Int,
        val awakeMin: Int,
        val lightMin: Int,
        val remMin: Int,
        val deepMin: Int,
        val flags: Int,
    )

    private fun readAllDay(file: ActivityFile): AllDay? {
        val v = file.id.version
        if (v !in 1..5) return null
        val p = file.payload
        val validitySize = if (v >= 5) 2 else 1
        if (p.size < validitySize + 9) return null
        val validity = p.copyOfRange(0, validitySize)
        val r = Reader(p, validitySize)
        val finished = r.u8()
        val bed = r.u32()
        val wake = r.u32()
        if (v >= 4) {
            if (r.remaining < 1) return null
            r.u8()
        }
        if (v >= 5) {
            if (r.remaining < 17) return null
            r.skip(17)
        }
        val seriesStart = r.pos
        val notes = ArrayList<String>()

        // Which bit holds the "HR series present" flag isn't certain; take the reading that lines up.
        // The finished flag, bed, wake (+ quality from v4, + five v5 header fields) each take a bit first.
        val base = when { v >= 5 -> 8; v >= 4 -> 3; else -> 2 }
        val candidates = (listOf(base, base + 1) + (base + 2..base + 7)).distinct()
        var series: List<Series>? = null
        var packetsAt = -1
        for (k in candidates) {
            val attempt = readSeries(p, seriesStart, validity, k, v) ?: continue
            series = attempt.first
            packetsAt = attempt.second
            if (k != base) notes += "all-day sleep v$v: series flags at bit $k"
            break
        }
        if (series == null) {
            notes += "all-day sleep v$v: series layout not recognised"
            packetsAt = indexOf(p, MAGIC, seriesStart)
        }
        val packets = if (packetsAt >= 0) packets(p, packetsAt) else emptyList()
        return AllDay(finished, bed, wake, series, packets, notes)
    }

    private fun allDay(file: ActivityFile): Parsed<List<SleepSession>>? {
        val v = file.id.version
        val d = readAllDay(file) ?: return null
        val series = d.series
        val notes = d.notes.toMutableList()
        val finished = d.finished
        val bed = d.bed
        val wake = d.wake
        fun seriesPoints(kind: Int, valid: IntRange): List<SeriesPoint> {
            val s = series?.firstOrNull { it.kind == kind } ?: return emptyList()
            // v2+ carry the first sample's Unix time; v1 starts at bedtime. Some firmware may send ms.
            val first = when {
                s.timestamp in 946_684_800L..4_102_444_800L -> s.timestamp
                s.timestamp in 946_684_800_000L..4_102_444_800_000L -> s.timestamp / 1000
                else -> bed
            }
            if (first <= 0) return emptyList()
            return s.values.mapIndexedNotNull { i, v -> if (v in valid) SeriesPoint(first + i.toLong() * s.interval, v) else null }
        }
        val hrPoints = seriesPoints(0, 25..230)
        val spo2Points = seriesPoints(1, 50..100)
        val hr = hrPoints.map { it.value }
        val spo2 = spo2Points.map { it.value }
        val avgHr = hr.takeIf { it.isNotEmpty() }?.average()?.toInt()
        val avgSpo2 = spo2.takeIf { it.isNotEmpty() }?.average()?.toInt()
        fun within(points: List<SeriesPoint>, start: Long, end: Long): List<SeriesPoint> =
            if (points.isEmpty()) emptyList() else points.filter { it.time in start..end }
        val all = d.packets

        // 0x11 stage packets: the band re-sends a growing sleep with the same start ts, so the last wins.
        val stagesByStart = LinkedHashMap<Long, List<SleepSegment>>()
        val summaries = LinkedHashMap<Long, Summary>()
        for ((type, rawTs, payload) in all) {
            val ts = epochSeconds(rawTs) ?: continue
            when (type) {
                0x11 -> {
                    val trimmed = stageSegments(ts, payload)
                        .dropWhile { it.stage == SleepStage.OUT_OF_BED }
                        .dropLastWhile { it.stage == SleepStage.OUT_OF_BED }
                    if (trimmed.isNotEmpty()) stagesByStart[ts] = trimmed
                }
                0x10 -> parseSummary(ts, payload)?.let { summaries[ts] = it }
            }
        }

        val unpaired = summaries.values.toMutableList()
        val sessions = ArrayList<SleepSession>()
        for ((start, merged) in stagesByStart) {
            val end = merged.last().end
            if (end <= start) continue
            val summary = summaries[start]?.takeIf { it in unpaired }
                ?: unpaired.filter { it.ts in (start - 300)..(end + 300) }.minByOrNull { kotlin.math.abs(it.ts - start) }
            if (summary != null) unpaired.remove(summary)
            fun pick(segmentMin: Int, reported: Int?): Int? = if (segmentMin > 0) segmentMin else reported
            val deep = pick(merged.minutesOf(SleepStage.DEEP), summary?.deepMin)
            val light = pick(merged.minutesOf(SleepStage.LIGHT), summary?.lightMin)
            val rem = pick(merged.minutesOf(SleepStage.REM), summary?.remMin)
            val awake = pick(merged.minutesOf(SleepStage.AWAKE), summary?.awakeMin)
            val segmentAsleep = merged.minutesOf(SleepStage.DEEP) + merged.minutesOf(SleepStage.LIGHT) +
                merged.minutesOf(SleepStage.REM) + merged.minutesOf(SleepStage.SLEEPING)
            sessions += SleepSession(
                start, end, file.id.zoneOffsetSeconds, SUB_ALL_DAY,
                nap = isNap(start, end, file.id.zoneOffsetSeconds),
                segments = merged,
                deepMin = deep, lightMin = light, remMin = rem, awakeMin = awake,
                avgHr = avgHr, avgSpo2 = avgSpo2,
                sleepMin = summary?.sleepMin?.takeIf { it > 0 } ?: segmentAsleep.takeIf { it > 0 },
                hrSeries = within(hrPoints, start, end),
                spo2Series = within(spo2Points, start, end),
            )
        }
        // A 0x10 summary without 0x11 stage packets still carries the band's real sleep totals.
        for (summary in unpaired) {
            val stages = summary.lightMin + summary.remMin + summary.deepMin
            val total = maxOf(summary.sleepMin, stages).coerceAtMost(MAX_DAY_MIN)
            if (total <= 0) continue
            val awake = summary.awakeMin.coerceIn(0, MAX_DAY_MIN)
            val start = summary.ts
            var end = start + (total + awake).coerceAtLeast(1) * 60L
            if (bed > 0 && wake > bed && start in (bed - 300)..(wake + 300)) end = wake
            if (end <= start) continue
            val split = stages > 0
            sessions += SleepSession(
                start = start,
                end = end,
                zoneOffsetSeconds = file.id.zoneOffsetSeconds,
                source = SUB_ALL_DAY,
                nap = isNap(start, end, file.id.zoneOffsetSeconds),
                segments = emptyList(),
                deepMin = if (split) summary.deepMin else null,
                lightMin = if (split) summary.lightMin else null,
                remMin = if (split) summary.remMin else null,
                awakeMin = if (split || awake > 0) awake else null,
                avgHr = avgHr,
                avgSpo2 = avgSpo2,
                sleepMin = total,
                hrSeries = within(hrPoints, start, end),
                spo2Series = within(spo2Points, start, end),
            )
            notes += "all-day sleep v$v: summary packet only, $total min asleep${if (split) " with stage totals" else " (no stage split)"}"
        }
        // No summary or stage packets: paired fell-asleep/woke-up events (0x02/0x03) still give real sleep spans.
        if (sessions.isEmpty()) {
            val spans = sleepSpans(all)
            if (spans.isNotEmpty()) {
                val start = spans.first().first
                val end = spans.last().second
                val asleep = (spans.sumOf { it.second - it.first } / 60).toInt()
                if (asleep > 0 && end > start) {
                    val awake = ((end - start) / 60 - asleep).coerceAtLeast(0).toInt()
                    sessions += SleepSession(
                        start, end, file.id.zoneOffsetSeconds, SUB_ALL_DAY,
                        nap = isNap(start, end, file.id.zoneOffsetSeconds), segments = emptyList(),
                        awakeMin = awake, avgHr = avgHr, avgSpo2 = avgSpo2, sleepMin = asleep,
                        hrSeries = within(hrPoints, start, end),
                        spo2Series = within(spo2Points, start, end),
                    )
                    notes += "all-day sleep v$v: built from fall-asleep/wake events, $asleep min asleep"
                }
            }
        }
        if (sessions.isEmpty() && bed > 0 && wake > bed) {
            notes += "all-day sleep v$v: only bed/wake (${(wake - bed) / 60} min), no usable sleep summary, stages or events"
        } else if (sessions.isEmpty() && all.isEmpty()) {
            notes += "all-day sleep v$v: no sleep packets parsed"
        }
        sessions.sortBy { it.start }
        return Parsed(sessions, notes, census(v, all))
    }

    private fun stageSegments(tsSec: Long, payload: ByteArray): List<SleepSegment> {
        val segs = ArrayList<SleepSegment>()
        var t = tsSec
        var i = 0
        while (i + 1 < payload.size) {
            val word = be16(payload, i)
            val minutes = word and 0x0FFF
            val stage = when (word ushr 12) {
                0 -> SleepStage.AWAKE
                1 -> SleepStage.LIGHT
                2 -> SleepStage.DEEP
                3 -> SleepStage.REM
                else -> SleepStage.OUT_OF_BED
            }
            if (minutes > 0) {
                segs += SleepSegment(t, t + minutes * 60L, stage)
                t += minutes * 60L
            }
            i += 2
        }
        return merge(segs)
    }

    private fun parseSummary(ts: Long, p: ByteArray): Summary? {
        if (p.size < 13) return null
        fun mins(at: Int): Int = be16(p, at).takeIf { it in 0..MAX_DAY_MIN } ?: 0
        return Summary(
            ts = ts,
            sleepIndex = (p[0].toInt() and 0xFF) ushr 4,
            wakeCount = p[0].toInt() and 0x0F,
            sleepMin = mins(1),
            awakeMin = mins(3),
            lightMin = mins(5),
            remMin = mins(7),
            deepMin = mins(9),
            flags = p[11].toInt() and 0xFF,
        )
    }

    private fun sleepSpans(packets: List<Packet>): List<Pair<Long, Long>> {
        val events = packets.filter { it.first == 0x02 || it.first == 0x03 }
            .mapNotNull { p -> epochSeconds(p.second)?.let { it to p.first } }
            .sortedWith(compareBy<Pair<Long, Int>> { it.first }.thenBy { it.second })
        val spans = ArrayList<Pair<Long, Long>>()
        var open: Long? = null
        for ((t, type) in events) {
            if (type == 0x02) {
                if (open == null) open = t
            } else {
                val start = open
                if (start != null) {
                    if (t > start) spans += start to t
                    open = null
                }
            }
        }
        return spans
    }

    private fun isNap(start: Long, end: Long, zoneOffsetSeconds: Int): Boolean {
        if (end - start >= 3 * 3600) return false
        val localHour = Math.floorMod(start + zoneOffsetSeconds, 86_400L) / 3600
        return localHour in 8..19
    }

    private fun be16(b: ByteArray, at: Int): Int = ((b[at].toInt() and 0xFF) shl 8) or (b[at + 1].toInt() and 0xFF)

    /**
     * Packet counts per type and, for RR packets (0x01: one u8 per beat, 10 ms units), the number of
     * beats and their summed length in minutes. No intervals or other values (spec-hrv-vo2-load.md §8.2).
     */
    private fun census(v: Int, packets: List<Packet>): String {
        val counts = packets.groupingBy { it.first }.eachCount().toSortedMap()
        val rr = packets.filter { it.first == 0x01 }.map { it.third }
        val beats = rr.sumOf { it.size }
        val minutes = rr.sumOf { b -> b.sumOf { it.toLong() and 0xFF } } * 10 / 60_000
        val types = if (counts.isEmpty()) "none" else counts.entries.joinToString(" ") { "0x%02x:%d".format(it.key, it.value) }
        return "all-day sleep v$v census: packets $types; rr ${if (rr.isEmpty()) "none" else "$beats beats, $minutes min"}"
    }

    /**
     * The RR intervals in an all-day sleep file (spec-hrv-vo2-load.md §2.1), or null for other files.
     * Each 0x01 packet holds one u8 per beat in 10 ms units; its header time (nanoseconds) marks about
     * where the group starts. Beat times come from a running clock that adds each interval, resynced
     * to the header when the two drift apart by more than [RR_RESYNC_MS], so short header jitter
     * doesn't break up a continuous run of beats. Beats before the first usable header time are dropped.
     */
    public fun rrIntervals(file: ActivityFile): RrIntervals? {
        if (file.id.subtype != SUB_ALL_DAY && file.id.subtype != 7) return null
        val packets = readAllDay(file)?.packets ?: return null
        val rr = packets.filter { it.first == 0x01 }
        val times = LongArray(rr.sumOf { it.third.size })
        val intervals = IntArray(times.size)
        var n = 0
        var clock: Long? = null
        for ((_, ts, payload) in rr) {
            val header = epochMillis(ts)
            if (header != null && (clock == null || kotlin.math.abs(header - clock!!) > RR_RESYNC_MS)) clock = header
            var t = clock ?: continue
            for (b in payload) {
                val ms = (b.toInt() and 0xFF) * 10
                t += ms
                times[n] = t
                intervals[n] = ms
                n++
            }
            clock = t
        }
        return RrIntervals(times.copyOf(n), intervals.copyOf(n))
    }

    /** Header drift beyond which the running beat clock jumps to the packet time. */
    public const val RR_RESYNC_MS: Long = 30_000

    /**
     * A packet time as Unix ms. The spec says nanoseconds for RR packets; the unit is picked by size
     * (ns, µs, ms or s since 1970) so another firmware's choice still lands on the right day.
     */
    internal fun epochMillis(ts: Long): Long? = when {
        ts <= 0 -> null
        ts >= 100_000_000_000_000_000L -> ts / 1_000_000
        ts >= 100_000_000_000_000L -> ts / 1_000
        ts >= 100_000_000_000L -> ts
        ts >= 100_000_000L -> ts * 1000
        else -> null
    }

    /** A packet time as Unix seconds, picking the unit by size (ns, µs, ms or s since 1970). */
    internal fun epochSeconds(ts: Long): Long? = when {
        ts <= 0 -> null
        ts >= 100_000_000_000_000_000L -> ts / 1_000_000_000
        ts >= 100_000_000_000_000L -> ts / 1_000_000
        ts >= 100_000_000_000L -> ts / 1_000
        ts >= 100_000_000L -> ts
        else -> null
    }

    private fun List<SleepSegment>.minutesOf(stage: SleepStage) = filter { it.stage == stage }.sumOf { (it.end - it.start).toInt() } / 60

    private class Series(val kind: Int, val interval: Int, val timestamp: Long, val values: List<Int>)

    /** Reads the HR, SpO2 and snore series for flags starting at [bit]; null if the bytes don't line up. */
    private fun readSeries(p: ByteArray, at: Int, validity: ByteArray, bit: Int, v: Int): Pair<List<Series>, Int>? {
        if (bit + 2 >= validity.size * 8) return null
        val kinds = listOf(0, 1) + if (v >= 3) listOf(2) else emptyList()
        val r = Reader(p, at)
        val out = ArrayList<Series>()
        try {
            for (k in kinds) {
                if (!bit(validity, bit + k)) continue
                val interval = r.u16()
                val count = r.u16()
                val timestamp = if (v >= 2) r.u32() else 0L
                if (interval !in 1..3600 || count > 20_000) return null
                val size = if (k == 2) 4 else 1
                if (count * size > r.remaining) return null
                val values = if (size == 1) List(count) { r.u8() } else List(count) { r.skip(4); 0 }
                out += Series(k, interval, timestamp, values)
            }
        } catch (_: IndexOutOfBoundsException) {
            return null
        }
        val ok = r.remaining == 0 || (r.remaining >= 4 && (0 until 4).all { p[r.pos + it] == MAGIC[it] })
        return if (ok) out to r.pos else null
    }

    /** Packet types that carry no payload: their length field holds flags, not a byte count. */
    private val MARKERS = setOf(0x02, 0x03, 0x09, 0x0C, 0x0D, 0x0E, 0x0F, 0x12, 0x18, 0x19)

    /** Reads packets from [from], skipping to the next magic when the bytes in between don't line up. */
    private fun packets(p: ByteArray, from: Int): List<Packet> {
        val out = ArrayList<Packet>()
        var at = indexOf(p, MAGIC, from)
        while (at >= 0 && at + 17 <= p.size) {
            val headerLength = Bytes.u8(p, at + 4).coerceAtLeast(17)
            val ts = Bytes.u32(p, at + 5) or (Bytes.u32(p, at + 9) shl 32)
            val type = Bytes.u8(p, at + 14)
            val length = if (type in MARKERS) 0 else (Bytes.u8(p, at + 15) shl 8) or Bytes.u8(p, at + 16)
            val start = at + headerLength
            if (start + length > p.size) break
            out += Triple(type, ts, p.copyOfRange(start, start + length))
            val next = start + length
            at = if (next + 4 <= p.size && (0 until 4).all { p[next + it] == MAGIC[it] }) next else indexOf(p, MAGIC, next)
        }
        return out
    }

    private fun indexOf(p: ByteArray, needle: ByteArray, from: Int): Int {
        for (i in maxOf(from, 0)..p.size - needle.size) if (needle.indices.all { p[i + it] == needle[it] }) return i
        return -1
    }

    internal fun bit(bitmap: ByteArray, i: Int): Boolean = i / 8 < bitmap.size && (bitmap[i / 8].toInt() shr (7 - i % 8)) and 1 == 1
}
