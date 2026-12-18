package club.touchtech.openmemeband.protocol.activity

import club.touchtech.openmemeband.protocol.features.Incoming
import club.touchtech.openmemeband.protocol.wire.ProtoWriter
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SleepWorkoutParsersTest {
    private fun hex(s: String) = s.split(Regex("\\s+")).filter { it.isNotEmpty() }.map { it.toInt(16).toByte() }.toByteArray()

    private val night = hex(
        """
        38 C5 00 6B 04 02 0C 00 FF FF 52 50 55 01 02 B3
        01 38 C5 00 6B 58 2C 01 6B 4B 14 01 5F 00 0E 01
        46 00 05 00 52 38 C5 00 6B 03 40 CC 00 6B 02 F8
        D7 00 6B 03 B0 E3 00 6B 04 B8 EA 00 6B 03 20 FB
        00 6B 02 AC 05 01 6B 05 D8 06 01 6B 03 40 17 01
        6B 04 A0 20 01 6B 03 58 2C 01 6B 05 D2 37 BA D4
        """,
    )

    private val cycling = hex(
        """
        78 48 01 6B 04 06 DD 00 F7 FF FF 5F FB 90 80 06
        00 78 48 01 6B 05 57 01 6B 8D 0E 00 00 10 0E 00
        00 B6 4E 00 00 62 02 08 02 5F 00 00 00 A4 01 00
        00 33 33 A1 41 CD CC 18 42 8A AB 5C 00 80 38 43
        00 00 33 43 33 33 51 42 9A 99 C1 42 00 00 F8 41
        66 66 46 40 03 9A 99 99 3F 01 00 00 00 1C 00 00
        78 00 00 00 84 03 00 00 DC 05 00 00 20 03 00 00
        95 01 00 00 10 0E 00 00 F4 01 20 4E 00 00 00 00
        00 00 00 60 00 02 00 00 00 00 00 00 00 00 00 00
        00 00 00 00 06 00 00 00 00 00 E1 51 F0 EA
        """,
    )

    @Test
    fun `night sleep worked example`() {
        val file = ActivityFile.parse(night)
        assertTrue(file.crcOk)
        assertEquals(ActivityKind.SLEEP_STAGES, file.id.kind)
        val (sessions, notes) = SleepParsers.parse(file)!!
        assertEquals(emptyList(), notes)
        val s = sessions.single()
        assertEquals(1795212600L, s.start)
        assertEquals(1795239000L, s.end)
        assertEquals(82, s.score)
        assertEquals(95, s.deepMin)
        assertEquals(270, s.lightMin)
        assertEquals(70, s.remMin)
        assertEquals(5, s.awakeMin)
        assertEquals(10, s.segments.size)
        assertEquals(SleepSegment(1795212600L, 1795214400L, SleepStage.LIGHT), s.segments.first())
        assertEquals(SleepStage.AWAKE, s.segments[6].stage)
        assertEquals(95, s.minutes(SleepStage.DEEP))
        assertEquals(270, s.minutes(SleepStage.LIGHT))
        assertEquals(70, s.minutes(SleepStage.REM))
    }

    @Test
    fun `all-day sleep stage packets`() {
        // v4: validity (HR flag only), finished, bed, wake, quality, one HR series of 3, then a 0x11 stage packet.
        val body = java.io.ByteArrayOutputStream().apply {
            fun le(v: Long, n: Int) = repeat(n) { write((v shr (8 * it)).toInt() and 0xFF) }
            write(0b1111_0000) // bed, wake, quality, HR series
            write(1)
            le(1795212600, 4); le(1795239000, 4); write(80)
            le(60, 2); le(3, 2); le(1795212600, 4); write(60); write(58); write(0)
            // a "fell asleep" marker: its length field is flags, and no payload follows
            write(hex("FB FA FC FF 11")); le(1795212600, 8); write(0); write(0x02); write(0x01); write(0x05)
            // packet: magic, header 17, u64 ts, parity, type 0x11, BE length 4: light 30 min, deep 60 min
            write(hex("FB FA FC FF 11")); le(1795212600, 8); write(0); write(0x11); write(0); write(4)
            write(hex("10 1E 20 3C"))
        }.toByteArray()
        val raw = hex("38 C5 00 6B 04 04 20 00") + body
        val crc = java.util.zip.CRC32().apply { update(raw) }.value
        val file = ActivityFile.parse(raw + byteArrayOf(crc.toByte(), (crc shr 8).toByte(), (crc shr 16).toByte(), (crc shr 24).toByte()))
        assertEquals(8, file.id.subtype)
        val (sessions, _) = SleepParsers.parse(file)!!
        val s = sessions.single()
        assertEquals(1795212600L, s.start)
        assertEquals(1795212600L + 90 * 60, s.end)
        assertEquals(listOf(SleepStage.LIGHT, SleepStage.DEEP), s.segments.map { it.stage })
        assertEquals(59, s.avgHr)
    }

    private fun allDayFile(version: Int, body: ByteArray): ActivityFile {
        val raw = byteArrayOf(0x38, 0xC5.toByte(), 0x00, 0x6B, 0x04, version.toByte(), 0x20, 0x00) + body
        val crc = java.util.zip.CRC32().apply { update(raw) }.value
        return ActivityFile.parse(raw + byteArrayOf(crc.toByte(), (crc shr 8).toByte(), (crc shr 16).toByte(), (crc shr 24).toByte()))
    }

    private fun allDayBody(
        finished: Int,
        bed: Long,
        wake: Long,
        quality: Int = 0,
        validity: Int = 0,
        series: ByteArray = byteArrayOf(),
        packets: ByteArray = byteArrayOf(),
    ): ByteArray = java.io.ByteArrayOutputStream().apply {
        fun le(v: Long, n: Int) = repeat(n) { write((v shr (8 * it)).toInt() and 0xFF) }
        write(validity)
        write(finished)
        le(bed, 4)
        le(wake, 4)
        write(quality)
        write(series)
        write(packets)
    }.toByteArray()

    private fun packet(type: Int, tsSec: Long, payload: ByteArray = byteArrayOf()): ByteArray =
        java.io.ByteArrayOutputStream().apply {
            write(hex("FB FA FC FF 11"))
            repeat(8) { write(((tsSec shr (8 * it)) and 0xFF).toInt()) }
            write(0) // parity
            write(type)
            write((payload.size shr 8) and 0xFF)
            write(payload.size and 0xFF)
            write(payload)
        }.toByteArray()

    private fun summaryPayload(index: Int, wakeCount: Int, sleep: Int, awake: Int, light: Int, rem: Int, deep: Int, flags: Int = 0x16): ByteArray {
        fun be16(v: Int) = byteArrayOf(((v shr 8) and 0xFF).toByte(), (v and 0xFF).toByte())
        return byteArrayOf((((index and 0x0F) shl 4) or (wakeCount and 0x0F)).toByte()) +
            be16(sleep) + be16(awake) + be16(light) + be16(rem) + be16(deep) + byteArrayOf(flags.toByte(), 0)
    }

    private fun stagesPayload(vararg entries: Pair<Int, Int>): ByteArray = java.io.ByteArrayOutputStream().apply {
        entries.forEach { (stage, minutes) ->
            val word = ((stage and 0x0F) shl 12) or (minutes and 0x0FFF)
            write((word shr 8) and 0xFF)
            write(word and 0xFF)
        }
    }.toByteArray()

    @Test
    fun `all-day summary packet becomes a session without stages`() {
        val bed = 1795212600L
        val wake = bed + 450 * 60L
        val body = allDayBody(1, bed, wake, packets = packet(0x10, bed, summaryPayload(0, 1, 420, 25, 240, 80, 100)))
        val (sessions, notes) = SleepParsers.parse(allDayFile(4, body))!!
        val s = sessions.single()
        assertEquals(8, s.source)
        assertEquals(bed, s.start)
        assertEquals(wake, s.end)
        assertEquals(100, s.deepMin)
        assertEquals(240, s.lightMin)
        assertEquals(80, s.remMin)
        assertEquals(25, s.awakeMin)
        assertEquals(420, s.sleepMin)
        assertTrue(s.segments.isEmpty())
        assertTrue(notes.any { it.contains("summary packet only") })
    }

    @Test
    fun `all-day summary without stage split keeps total sleep`() {
        val bed = 1795212600L
        val body = allDayBody(0, bed, 0, packets = packet(0x10, bed, summaryPayload(1, 0, 90, 10, 0, 0, 0, flags = 0x01)))
        val s = SleepParsers.parse(allDayFile(4, body))!!.value.single()
        assertEquals(90, s.sleepMin)
        assertNull(s.deepMin)
        assertNull(s.lightMin)
        assertNull(s.remMin)
        assertEquals(10, s.awakeMin)
        assertEquals(bed + 100 * 60, s.end)
        assertTrue(s.segments.isEmpty())
    }

    @Test
    fun `all-day summary pairs with stage packets and the last resend wins`() {
        val bed = 1795212600L
        val first = packet(0x11, bed, stagesPayload(1 to 30))
        val last = packet(0x11, bed, stagesPayload(1 to 30, 2 to 60, 0 to 5))
        val summary = packet(0x10, bed, summaryPayload(0, 2, 95, 5, 30, 0, 60))
        val body = allDayBody(1, bed, bed + 95 * 60, packets = summary + first + last)
        val (sessions, notes) = SleepParsers.parse(allDayFile(4, body))!!
        val s = sessions.single()
        assertEquals(listOf(SleepStage.LIGHT, SleepStage.DEEP, SleepStage.AWAKE), s.segments.map { it.stage })
        assertEquals(listOf(bed, bed + 30 * 60, bed + 90 * 60), s.segments.map { it.start })
        assertEquals(60, s.deepMin)
        assertEquals(30, s.lightMin)
        assertEquals(0, s.remMin)
        assertEquals(5, s.awakeMin)
        assertEquals(95, s.sleepMin)
        assertTrue(notes.none { it.contains("summary packet only") })
    }

    @Test
    fun `all-day bed and wake alone do not create an empty sleep`() {
        val body = allDayBody(1, 1795212600L, 1795239000L)
        val parsed = SleepParsers.parse(allDayFile(4, body))!!
        assertTrue(parsed.value.isEmpty())
        assertTrue(parsed.notes.any { it.contains("only bed/wake") })
    }

    @Test
    fun `all-day sleep events give a total when no summary or stages exist`() {
        val t0 = 1795212600L
        val packets = packet(0x02, t0) + packet(0x03, t0 + 120 * 60) +
            packet(0x02, t0 + 150 * 60) + packet(0x03, t0 + 270 * 60)
        val body = allDayBody(0, 0, 0, packets = packets)
        val s = SleepParsers.parse(allDayFile(4, body))!!.value.single()
        assertEquals(t0, s.start)
        assertEquals(t0 + 270 * 60, s.end)
        assertEquals(240, s.sleepMin)
        assertEquals(30, s.awakeMin)
        assertTrue(s.segments.isEmpty())
    }

    @Test
    fun `zero report fields do not mask parsed stage segments`() {
        assertEquals(60, SleepParsers.stageMinutes(0, 60, hasSegments = true))
        assertEquals(60, SleepParsers.stageMinutes(60, 60, hasSegments = true))
        assertEquals(45, SleepParsers.stageMinutes(null, 45, hasSegments = true))
        assertEquals(0, SleepParsers.stageMinutes(null, 0, hasSegments = true))
        assertNull(SleepParsers.stageMinutes(null, 0, hasSegments = false))
    }

    @Test
    fun `night sleep keeps total duration when stage fields are zero`() {
        val bed = 1795212600L
        val wake = bed + 435 * 60
        val payload = java.io.ByteArrayOutputStream().apply {
            fun le(v: Long, n: Int) = repeat(n) { write((v shr (8 * it)).toInt() and 0xFF) }
            write(0xFF); write(0xFF)
            write(82); write(80); write(85); write(1); write(2)
            le(435, 2); le(bed, 4); le(wake, 4); write(75); write(20); write(1)
            le(0, 2); le(0, 2); le(0, 2); le(0, 2); write(82)
            // Records with state 6 (asleep, not staged): they merge into one generic segment.
            le(bed, 4); write(6)
            le(bed + 200 * 60, 4); write(6)
            le(wake, 4); write(6)
        }.toByteArray()
        val raw = hex("38 C5 00 6B 04 02 0C") + byteArrayOf(0x00) + payload
        val crc = java.util.zip.CRC32().apply { update(raw) }.value
        val file = ActivityFile.parse(raw + byteArrayOf(crc.toByte(), (crc shr 8).toByte(), (crc shr 16).toByte(), (crc shr 24).toByte()))
        val s = SleepParsers.parse(file)!!.value.single()
        assertEquals(435, s.sleepMin)
        assertEquals(0, s.deepMin)
        assertEquals(listOf(SleepStage.SLEEPING), s.segments.map { it.stage })
        assertEquals(435, s.minutes(SleepStage.SLEEPING))
    }

    @Test
    fun `all-day v5 header series flags at bits 8 to 10 and paired sleep`() {
        val bed = 1795212600L
        val wake = bed + 450 * 60L
        val body = java.io.ByteArrayOutputStream().apply {
            fun le(v: Long, n: Int) = repeat(n) { write((v shr (8 * it)).toInt() and 0xFF) }
            write(0xFF); write(0xE0) // validity: fixed fields at 0..7, HR/SpO2/snore series at bits 8..10
            write(1)
            le(bed, 4); le(wake, 4); write(80)
            repeat(17) { write(0) }
            le(60, 2); le(2, 2); le(bed, 4); write(58); write(60) // HR series
            le(60, 2); le(2, 2); le(bed, 4); write(97); write(98) // SpO2 series
            le(60, 2); le(2, 2); le(bed, 4); repeat(8) { write(0) } // snore series (ignored)
            write(packet(0x10, bed, summaryPayload(0, 1, 420, 25, 240, 80, 100)))
            write(packet(0x11, bed, stagesPayload(1 to 240, 2 to 100, 3 to 80, 0 to 25)))
        }.toByteArray()
        val (sessions, notes) = SleepParsers.parse(allDayFile(5, body))!!
        val s = sessions.single()
        assertEquals(59, s.avgHr)
        assertEquals(97, s.avgSpo2)
        assertEquals(listOf(SeriesPoint(bed, 58), SeriesPoint(bed + 60, 60)), s.hrSeries)
        assertEquals(listOf(SeriesPoint(bed, 97), SeriesPoint(bed + 60, 98)), s.spo2Series)
        assertEquals(420, s.sleepMin)
        assertEquals(100, s.deepMin)
        assertEquals(240, s.lightMin)
        assertEquals(80, s.remMin)
        assertEquals(25, s.awakeMin)
        assertEquals(listOf(SleepStage.LIGHT, SleepStage.DEEP, SleepStage.REM, SleepStage.AWAKE), s.segments.map { it.stage })
        assertEquals(emptyList(), notes)
    }

    @Test
    fun `all-day v5 series keeps timed valid samples and drops out-of-range values`() {
        val bed = 1795212600L
        val wake = bed + 180 * 60L
        val body = java.io.ByteArrayOutputStream().apply {
            fun le(v: Long, n: Int) = repeat(n) { write((v shr (8 * it)).toInt() and 0xFF) }
            write(0xFF); write(0xE0) // HR, SpO2 and snore series valid
            write(1)
            le(bed, 4); le(wake, 4); write(80)
            repeat(17) { write(0) }
            le(600, 2); le(3, 2); le(bed, 4); write(60); write(255); write(62)
            le(600, 2); le(3, 2); le(bed, 4); write(96); write(101); write(97)
            le(60, 2); le(1, 2); le(bed, 4); repeat(4) { write(0) }
            write(packet(0x10, bed, summaryPayload(0, 1, 170, 10, 100, 40, 30)))
        }.toByteArray()
        val (sessions, _) = SleepParsers.parse(allDayFile(5, body))!!
        val s = sessions.single()
        assertEquals(listOf(SeriesPoint(bed, 60), SeriesPoint(bed + 1200, 62)), s.hrSeries)
        assertEquals(listOf(SeriesPoint(bed, 96), SeriesPoint(bed + 1200, 97)), s.spo2Series)
        assertEquals(61, s.avgHr)
        assertEquals(96, s.avgSpo2)
    }

    @Test
    fun `all-day v1 series starts at bedtime`() {
        val bed = 1795212600L
        val wake = bed + 180 * 60L
        val body = java.io.ByteArrayOutputStream().apply {
            fun le(v: Long, n: Int) = repeat(n) { write((v shr (8 * it)).toInt() and 0xFF) }
            write(0x20) // v1 validity: series flags start at bit 2 (HR series only)
            write(1)
            le(bed, 4); le(wake, 4)
            le(300, 2); le(2, 2); write(61); write(63) // v1 has no per-series timestamp
            write(packet(0x10, bed, summaryPayload(0, 1, 170, 10, 100, 40, 30)))
        }.toByteArray()
        val s = SleepParsers.parse(allDayFile(1, body))!!.value.single()
        assertEquals(listOf(SeriesPoint(bed, 61), SeriesPoint(bed + 300, 63)), s.hrSeries)
        assertEquals(emptyList(), s.spo2Series)
        assertEquals(62, s.avgHr)
    }

    @Test
    fun `workout summary worked example`() {
        val file = ActivityFile.parse(cycling)
        assertTrue(file.crcOk)
        assertEquals(ActivityKind.WORKOUT_SUMMARY, file.id.kind)
        val (w, notes) = WorkoutParsers.summary(file)!!
        assertEquals(emptyList(), notes)
        assertEquals(6, w.sport)
        assertEquals(23, w.fileSubtype)
        assertEquals(1795246200L, w.start)
        assertEquals(1795249925L, w.end)
        assertEquals(3725, w.durationS)
        assertEquals(20150, w.distanceM)
        assertEquals(610, w.totalKcal)
        assertEquals(520, w.activeKcal)
        assertEquals(138, w.avgHr)
        assertEquals(171, w.maxHr)
        assertEquals(92, w.minHr)
        assertEquals(20.15f, w.avgSpeedKmh!!, 0.01f)
        assertEquals(184.5f, w.ascentM!!, 0.01f)
        assertEquals(3.1f, w.aerobicEffect!!, 0.01f)
        assertNull(w.vo2max)
        assertEquals(96, w.trainingLoad)
        assertEquals(28, w.recoveryHours)
        assertEquals(listOf(120, 900, 1500, 800, 405), w.hrZones)
        // v6 has no zone limits (they start at v7); the zone method byte is 0, % of max HR.
        assertNull(w.hrZoneLowerLimits)
        assertEquals(0, w.hrZoneMethod)
    }

    @Test
    fun `workout summary rejects a wrong version`() {
        val v5 = cycling.copyOfRange(0, cycling.size - 4).also { it[5] = 5 }
        val crc = java.util.zip.CRC32().apply { update(v5) }.value
        val file = ActivityFile.parse(v5 + byteArrayOf(crc.toByte(), (crc shr 8).toByte(), (crc shr 16).toByte(), (crc shr 24).toByte()))
        // v5 has a 6-byte validity: the file decodes to the wrong length and says so.
        val parsed = WorkoutParsers.summary(file)!!
        assertTrue(parsed.notes.isNotEmpty())
    }

    @Test
    fun `gps track and details`() {
        val body = java.io.ByteArrayOutputStream().apply {
            fun le(v: Long, n: Int) = repeat(n) { write((v shr (8 * it)).toInt() and 0xFF) }
            fun f(v: Float) = le(v.toRawBits().toLong(), 4)
            write(0xF8) // time, lon, lat, accuracy, speed valid
            le(1795246200, 4); f(13.405f); f(52.52f); f(4f); le((56 shl 4).toLong(), 2)
            le(1795246201, 4); f(0f); f(0f); f(4f); le(0, 2) // no fix: skipped
        }.toByteArray()
        val raw = hex("78 48 01 6B 04 02 DE 00") + body
        val crc = java.util.zip.CRC32().apply { update(raw) }.value
        val file = ActivityFile.parse(raw + byteArrayOf(crc.toByte(), (crc shr 8).toByte(), (crc shr 16).toByte(), (crc shr 24).toByte()))
        assertEquals(ActivityKind.WORKOUT_GPS, file.id.kind)
        val points = WorkoutParsers.gps(file)!!.value
        assertEquals(1, points.size)
        assertEquals(52.52, points[0].lat, 1e-4)
        assertEquals(13.405, points[0].lon, 1e-4)
        assertEquals(5.6f, points[0].speedMs!!, 0.01f)

        // Cycling details v3: groups cal, HR, altitude, distance, speed, cadence; one segment of 2 records.
        val details = java.io.ByteArrayOutputStream().apply {
            fun le(v: Long, n: Int) = repeat(n) { write((v shr (8 * it)).toInt() and 0xFF) }
            write(hex("CC CC CC"))
            le(100f.toRawBits().toLong(), 4); le(2, 4); le(1795246200, 4); write(0x7F); le(10, 4)
            write(1); write(120); write(0x45); write(5); le(180, 2); write(80)
            write(1); write(122); write(0x05); write(6); le(190, 2); write(82)
        }.toByteArray()
        val rawD = hex("78 48 01 6B 04 03 DC 00") + details
        val crcD = java.util.zip.CRC32().apply { update(rawD) }.value
        val d = WorkoutParsers.details(ActivityFile.parse(rawD + byteArrayOf(crcD.toByte(), (crcD shr 8).toByte(), (crcD shr 16).toByte(), (crcD shr 24).toByte())))!!
        assertEquals(emptyList(), d.notes)
        val samples = d.value.segments.single()
        assertEquals(listOf(120, 122), samples.map { it.heartRate })
        assertEquals(100.5, samples[0].altitudeM!!, 1e-6)
        assertEquals(100.0, samples[1].altitudeM!!, 1e-6)
        assertEquals(11.0, samples[1].distanceM!!, 1e-6)
        assertEquals(5.0, samples[0].speed!!, 1e-6)
        assertEquals(82, samples[1].cadence)
    }

    @Test
    fun `live workout messages match the spec hex`() {
        val open = hex("08 08 10 1E 52 09 CA 01 06 08 06 10 02 18 06")
        assertEquals(Incoming.Workout(WorkoutMessage.Open(6, listOf(2), 6)), Incoming.parse(8, 30, open))
        assertContentEquals(hex("08 08 10 1E 52 09 D2 01 06 08 00 10 02 18 02"), LiveWorkout.openReply(0, 2, 2))
        val started = hex("08 08 10 1A 52 11 A2 01 0E 08 F8 90 85 D8 06 12 02 08 08 18 06 20 00")
        val status = (Incoming.parse(8, 26, started) as Incoming.Workout).message as WorkoutMessage.Status
        assertTrue(status.started)
        assertEquals(1795246200L, status.time)
        assertEquals(6, status.sport)
        val loc = LiveWorkout.location(PhoneFix(1795246260, lat = 52.52, lon = 13.405, speedMs = 5.6f, accuracyM = 4f))
        assertContentEquals(
            hex("08 08 10 30 52 27 C2 02 24 08 02 10 B4 91 85 D8 06 19 8F C2 F5 28 5C CF 2A 40 21 C3 F5 28 5C 8F 42 4A 40 35 33 33 B3 40 45 00 00 80 40"),
            loc,
        )
        val stats = hex("08 08 10 32 52 0C D2 02 09 08 37 10 8B 05 18 00 20 00")
        assertEquals(Incoming.Workout(WorkoutMessage.Stats(55, 651, 0, 0)), Incoming.parse(8, 50, stats))
        // Finished, with file IDs.
        val ids = hex("78 48 01 6B 04 06 DD 78 48 01 6B 04 03 DC")
        val fin = ProtoWriter().uint(1, 8).uint(2, 26).message(10, ProtoWriter().message(20, ProtoWriter().uint(4, 3).bytes(5, ids))).toByteArray()
        val done = (Incoming.parse(8, 26, fin) as Incoming.Workout).message as WorkoutMessage.Status
        assertTrue(done.finished)
        assertEquals(2, done.fileIds.size)
        assertFailsWith<IllegalStateException> { check(false) }
    }
}
