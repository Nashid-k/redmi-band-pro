package com.redmibandpro.apple.data

import club.touchtech.openmemeband.protocol.activity.SleepStage
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.nio.ByteBuffer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import android.util.Base64 as ABase64

/**
 * Unofficial Mi Fitness (Xiaomi health) cloud client.
 *
 * Signing and encryption follow the Mi Fitness app: a passToken login at account.xiaomi.com
 * gives ssecurity + a serviceToken cookie for the health gateway (region.hlth.io.mi.com).
 * Requests carry one signed, RC4-drop1024 encrypted `data` query parameter and responses are
 * encrypted the same way. This is not an official API and Xiaomi can change it.
 */
data class MiCloudSession(
    val userId: String,
    val passToken: String,
    val cUserId: String,
    val serviceToken: String,
    val ssecurity: String,
    val region: String,
    val deviceId: String,
)

class MiCloudException(message: String, val code: Int? = null) : Exception(message)

object MiCloudCrypto {
    private val random = SecureRandom()

    fun sha1(data: ByteArray): ByteArray = MessageDigest.getInstance("SHA-1").digest(data)
    fun sha256(data: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(data)
    fun b64(data: ByteArray): String = ABase64.encodeToString(data, ABase64.NO_WRAP)

    private class Rc4(key: ByteArray) {
        private val s = IntArray(256)
        private var i = 0
        private var j = 0

        init {
            require(key.isNotEmpty())
            for (n in 0..255) s[n] = n
            var jj = 0
            for (n in 0..255) {
                jj = (jj + s[n] + (key[n % key.size].toInt() and 0xFF)) and 0xFF
                val tmp = s[n]; s[n] = s[jj]; s[jj] = tmp
            }
            apply(ByteArray(1024))
        }

        fun apply(data: ByteArray): ByteArray {
            val out = ByteArray(data.size)
            for (idx in data.indices) {
                i = (i + 1) and 0xFF
                j = (j + s[i]) and 0xFF
                val tmp = s[i]; s[i] = s[j]; s[j] = tmp
                out[idx] = (data[idx].toInt() xor s[(s[i] + s[j]) and 0xFF]).toByte()
            }
            return out
        }
    }

    fun rc4Drop1024(key: ByteArray, data: ByteArray): ByteArray = Rc4(key).apply(data)

    fun nonce(): String {
        val minutes = System.currentTimeMillis() / 60_000L
        val bytes = ByteBuffer.allocate(12).put(random8()).putInt(minutes.toInt()).array()
        return b64(bytes)
    }

    private fun random8(): ByteArray = ByteArray(8).also { random.nextBytes(it) }

    fun newDeviceId(): String {
        val bytes = random8()
        return bytes.joinToString("") { "%02X".format(it) }
    }

    fun signedNonce(ssecurity: String, nonce: String): String {
        val key = ABase64.decode(ssecurity, ABase64.DEFAULT) + ABase64.decode(nonce, ABase64.DEFAULT)
        return b64(sha256(key))
    }

    fun buildSignature(method: String, path: String, params: Map<String, String>, signedNonce: String): String {
        val text = StringBuilder()
        text.append(method.uppercase()).append('&').append(path)
        params.keys.sorted().forEach { k -> text.append('&').append(k).append('=').append(params[k]) }
        text.append('&').append(signedNonce)
        return b64(sha1(text.toString().toByteArray(Charsets.UTF_8)))
    }

    fun encryptParams(method: String, signPath: String, params: Map<String, String>, nonce: String, ssecurity: String): Map<String, String> {
        val sn = signedNonce(ssecurity, nonce)
        val plain = LinkedHashMap<String, String>()
        params.forEach { (k, v) -> if (k.isNotEmpty() && v.isNotEmpty()) plain[k] = v }
        plain["rc4_hash__"] = buildSignature(method, signPath, plain, sn)
        val cipher = Rc4(ABase64.decode(sn, ABase64.DEFAULT))
        val encrypted = LinkedHashMap<String, String>()
        plain.keys.sorted().forEach { k -> encrypted[k] = b64(cipher.apply(plain[k]!!.toByteArray(Charsets.UTF_8))) }
        encrypted["signature"] = buildSignature(method, signPath, encrypted, sn)
        encrypted["_nonce"] = nonce
        return encrypted
    }

    fun decryptResponse(body: String, nonce: String, ssecurity: String): JSONObject {
        val key = ABase64.decode(signedNonce(ssecurity, nonce), ABase64.DEFAULT)
        val raw = rc4Drop1024(key, ABase64.decode(body.trim(), ABase64.DEFAULT))
        return JSONObject(String(raw, Charsets.UTF_8))
    }

    fun encodeComponent(value: String): String = URLEncoder.encode(value, "UTF-8")
}

private data class HttpResult(val code: Int, val body: String, val headers: Map<String, List<String>>) {
    fun header(name: String): String? =
        headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value?.firstOrNull()

    fun setCookies(): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        headers.entries.filter { it.key.equals("Set-Cookie", ignoreCase = true) }.forEach { entry ->
            entry.value.forEach { raw ->
                val pair = raw.substringBefore(';').trim()
                val idx = pair.indexOf('=')
                if (idx > 0) out.putIfAbsent(pair.substring(0, idx).trim(), pair.substring(idx + 1).trim())
            }
        }
        return out
    }
}

private fun httpGet(url: String, headers: Map<String, String>, followRedirects: Boolean, readTimeoutMs: Int = 25_000): HttpResult {
    val conn = URL(url).openConnection() as HttpURLConnection
    conn.requestMethod = "GET"
    conn.connectTimeout = 15_000
    conn.readTimeout = readTimeoutMs
    conn.instanceFollowRedirects = followRedirects
    conn.useCaches = false
    headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
    val code = conn.responseCode
    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
    val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
    val fields = conn.headerFields ?: emptyMap()
    conn.disconnect()
    return HttpResult(code, body, fields)
}

object MiCloudAuth {
    private const val ACCOUNT = "https://account.xiaomi.com"
    private const val SID = "miothealth"
    private const val START_PREFIX = "&&&START&&&"

    private fun parseJson(body: String): JSONObject {
        val clean = body.trim().removePrefix(START_PREFIX).trim()
        return JSONObject(clean)
    }

    private fun numberOrNull(value: Any?): Long? = when (value) {
        is Number -> value.toLong()
        is String -> value.trim().toLongOrNull()
        else -> null
    }

    private fun text(value: Any?): String = when (value) {
        null, JSONObject.NULL -> ""
        is String -> value.trim()
        is Number -> value.toString()
        else -> ""
    }

    /** Re-reads userId/passToken cookies into a fresh service token using only the stored passToken. */
    fun renew(session: MiCloudSession): MiCloudSession {
        val device = session.deviceId.ifBlank { MiCloudCrypto.newDeviceId() }
        val cookie = buildString {
            append("userId=").append(session.userId)
            append("; passToken=").append(session.passToken)
            if (session.cUserId.isNotBlank()) append("; cUserId=").append(session.cUserId)
            if (device.isNotBlank()) append("; deviceId=").append(device)
        }
        val res = httpGet(
            "$ACCOUNT/pass/serviceLogin?sid=$SID&_json=true",
            mapOf("Cookie" to cookie, "User-Agent" to "Android"),
            followRedirects = false,
        )
        if (res.code !in 200..299) throw MiCloudException("Xiaomi account answered HTTP ${res.code}")
        val payload = parseJson(res.body)
        val code = numberOrNull(payload.opt("code"))
        if (code != null && code != 0L) {
            val reason = if (code == 70016L) "The login token is expired or not valid." else "The login was refused."
            throw MiCloudException("Xiaomi refused the saved login (code $code). $reason Sign in again.", code.toInt())
        }
        val security = numberOrNull(payload.opt("securityStatus")) ?: 0L
        if (security != 0L) throw MiCloudException("Xiaomi asked for a security confirmation. Open your Xiaomi account, confirm it, then sign in again.")

        val cookies = res.setCookies()
        var ssecurity = text(payload.opt("ssecurity"))
        var nonce = text(payload.opt("nonce"))
        if (ssecurity.isBlank() || nonce.isBlank()) {
            val pragma = runCatching { JSONObject(res.header("Extension-Pragma").orEmpty()) }.getOrNull()
            if (pragma != null) {
                if (ssecurity.isBlank()) ssecurity = text(pragma.opt("ssecurity"))
                if (nonce.isBlank()) nonce = text(pragma.opt("nonce"))
            }
        }
        val userId = text(payload.opt("userId")).ifBlank { text(cookies["userId"]).ifBlank { session.userId } }
        val passToken = text(payload.opt("passToken")).ifBlank { text(cookies["passToken"]).ifBlank { session.passToken } }
        val cUserId = text(payload.opt("cUserId")).ifBlank { text(cookies["cUserId"]).ifBlank { session.cUserId } }
        val location = text(payload.opt("location"))
        if (ssecurity.isBlank() || nonce.isBlank() || location.isBlank()) {
            throw MiCloudException("Xiaomi login answer was incomplete. Sign in again.")
        }
        val serviceToken = exchangeSts(location, nonce, ssecurity)
        return session.copy(
            userId = userId, passToken = passToken, cUserId = cUserId,
            serviceToken = serviceToken, ssecurity = ssecurity, deviceId = device,
        )
    }

    /** First sign-in from a userId + passToken pair. */
    fun login(userId: String, passToken: String, deviceId: String, cUserId: String = ""): MiCloudSession {
        return renew(MiCloudSession(userId, passToken, cUserId, "", "", "", deviceId))
    }

    private fun exchangeSts(location: String, nonce: String, ssecurity: String): String {
        if (!location.startsWith("https://")) throw MiCloudException("Xiaomi login returned an unsafe link.")
        val sign = MiCloudCrypto.b64(MiCloudCrypto.sha1("nonce=$nonce&$ssecurity".toByteArray(Charsets.UTF_8)))
        val sep = if (location.contains('?')) "&" else "?"
        val url = location + sep + "clientSign=" + MiCloudCrypto.encodeComponent(sign) + "&_userIdNeedEncrypt=true"
        val res = httpGet(url, mapOf("User-Agent" to "Android"), followRedirects = false)
        if (res.code != 200 && res.code != 302) throw MiCloudException("Xiaomi token exchange failed (HTTP ${res.code})")
        val cookies = res.setCookies()
        val token = cookies["miothealth_serviceToken"] ?: cookies["serviceToken"]
        if (token.isNullOrBlank()) throw MiCloudException("Xiaomi token exchange returned no service token.")
        return token
    }

    /** Finds the regional Mi Fitness backend that holds this account's data. */
    fun discoverRegion(base: MiCloudSession): String {
        val regions = listOf("i2", "sg", "us", "de", "ru", "cn")
        val registered = ArrayList<String>()
        for (r in regions) {
            try {
                val t = MiCloudTransport(base.copy(region = r))
                val p = t.getJson("region/user_region", null, signPath = "/region/user_region", basePath = "healthapp/")
                val result = p.optJSONObject("result")
                if (result != null && result.optString("region") == r) registered += r
            } catch (e: MiCloudException) {
                if (e.code == 401) throw e
            } catch (_: Exception) {
            }
        }
        if (registered.size == 1) return registered.first()
        val candidates = if (registered.isNotEmpty()) registered else regions
        var best: String? = null
        var bestTime = Long.MIN_VALUE
        val now = System.currentTimeMillis() / 1000
        for (r in candidates) {
            try {
                val t = MiCloudTransport(base.copy(region = r))
                val data = JSONObject()
                    .put("tag", "daily_report").put("key", "steps").put("reverse", true).put("limit", 1)
                    .put("start_time", now - 92 * 86400L).put("end_time", now + 86400L)
                val rows = t.getPaged("data/get_aggregated_fitness_data_by_time", data, "data_list", maxPages = 2)
                val newest = rows.mapNotNull { rowTimeSeconds(it) }.maxOrNull() ?: continue
                if (newest > bestTime) {
                    bestTime = newest
                    best = r
                }
            } catch (_: Exception) {
            }
        }
        if (best != null) return best
        if (registered.isNotEmpty()) return registered.first()
        throw MiCloudException("No Mi Fitness data found for this account in any region. Check that this is the Xiaomi account you use in Mi Fitness.")
    }
}

internal fun rowTimeSeconds(row: JSONObject): Long? {
    val value = row.opt("time") ?: return null
    val seconds = when (value) {
        is Number -> value.toLong()
        is String -> value.trim().toLongOrNull()
        else -> null
    } ?: return null
    return if (seconds > 100_000_000_000L) seconds / 1000 else seconds
}

class MiCloudTransport(private var session: MiCloudSession, private val onSessionChanged: ((MiCloudSession) -> Unit)? = null) {
    private fun host(region: String): String = if (region == "cn") "https://hlth.io.mi.com" else "https://$region.hlth.io.mi.com"

    fun getJson(endpoint: String, data: JSONObject? = null, signPath: String? = null, basePath: String = "app/v1/"): JSONObject {
        var retries = 0
        var renewTried = false
        while (true) {
            val url = host(session.region) + "/" + basePath + endpoint
            val fullPath = "/" + basePath + endpoint
            val nonce = MiCloudCrypto.nonce()
            val plain = LinkedHashMap<String, String>()
            if (data != null) plain["data"] = data.toString()
            val params = MiCloudCrypto.encryptParams("GET", signPath ?: fullPath, plain, nonce, session.ssecurity)
            val query = params.entries.joinToString("&") {
                MiCloudCrypto.encodeComponent(it.key) + "=" + MiCloudCrypto.encodeComponent(it.value)
            }
            val cookie = buildString {
                append("serviceToken=").append(session.serviceToken)
                append("; cUserId=").append(session.cUserId)
                if (session.userId.isNotBlank()) append("; userId=").append(session.userId)
                append("; locale=en_US")
            }
            val res = runCatching {
                httpGet(
                    "$url?$query",
                    mapOf("Cookie" to cookie, "region_tag" to session.region, "User-Agent" to "Android"),
                    followRedirects = true,
                )
            }.getOrElse { throw MiCloudException("Could not reach Xiaomi servers: ${it.message ?: "network error"}") }

            if (res.code == 401 && !renewTried) {
                val renew = onSessionChanged
                if (renew != null) {
                    renewTried = true
                    try {
                        val renewed = MiCloudAuth.renew(session).copy(region = session.region)
                        session = renewed
                        onSessionChanged.invoke(renewed)
                        continue
                    } catch (e: MiCloudException) {
                        throw e
                    }
                }
                throw MiCloudException("Mi account session expired. Sign in again.", 401)
            }
            if ((res.code == 429 || res.code >= 500) && retries < 3) {
                retries++
                Thread.sleep(2500L * retries)
                continue
            }
            if (res.code == 401) throw MiCloudException("Mi account session was refused. Sign in again.", 401)
            if (res.code !in 200..299) throw MiCloudException("Xiaomi server error (HTTP ${res.code}). Try again later.")

            val payload = try {
                MiCloudCrypto.decryptResponse(res.body, nonce, session.ssecurity)
            } catch (_: Exception) {
                throw MiCloudException("Could not read the Xiaomi reply. The session may have expired; sign in again.")
            }
            val code = (payload.opt("code") as? Number)?.toInt() ?: 0
            if (code != 0) {
                val msg = payload.optString("message").ifBlank { "code $code" }
                if (retries < 3 && (msg.contains("busy", true) || msg.contains("limit", true) || code == 429)) {
                    retries++
                    Thread.sleep(3000L * retries)
                    continue
                }
                throw MiCloudException("Xiaomi returned an error: $msg", code)
            }
            return payload
        }
    }

    fun getPaged(
        endpoint: String,
        baseData: JSONObject,
        listKey: String,
        signPath: String? = null,
        basePath: String = "app/v1/",
        maxPages: Int = 60,
    ): List<JSONObject> {
        val out = ArrayList<JSONObject>()
        var cursor: Any? = null
        var pages = 0
        while (pages < maxPages) {
            val data = JSONObject(baseData.toString())
            if (cursor != null) data.put("next_key", cursor)
            val payload = getJson(endpoint, data, signPath, basePath)
            val result = payload.optJSONObject("result") ?: payload
            val arr = result.optJSONArray(listKey) ?: JSONArray()
            for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { out += it }
            pages++
            if (!result.optBoolean("has_more", false)) break
            val next = result.opt("next_key")
            val usable = when (next) {
                null, JSONObject.NULL -> false
                is String -> next.isNotBlank()
                is Number -> true
                else -> false
            }
            if (!usable) break
            if (next.toString() == cursor?.toString()) break
            cursor = next
        }
        return out
    }
}

const val MI_CLOUD_SLEEP_SOURCE = 100

data class MiChunk(
    val days: List<DayMetrics>,
    val sleep: List<SleepEntry>,
    val workouts: List<WorkoutEntry>,
    val minutes: Map<String, List<MinutePoint>>,
    val rowCount: Int,
)

object MiCloudMapper {
    private fun decodeValue(row: JSONObject): JSONObject? {
        val raw = row.opt("value") ?: return null
        return when (raw) {
            is JSONObject -> raw
            is String -> runCatching { JSONObject(raw) }.getOrNull()
            else -> null
        }
    }

    private fun nullableInt(o: JSONObject, key: String): Int? {
        if (!o.has(key) || o.isNull(key)) return null
        val v = o.opt(key)
        return when (v) {
            is Number -> v.toInt()
            is String -> v.trim().toIntOrNull()
            else -> null
        }
    }

    private fun positive(o: JSONObject, key: String): Int? = nullableInt(o, key)?.takeIf { it > 0 }
    private fun nonNegative(o: JSONObject, key: String): Int? = nullableInt(o, key)?.takeIf { it >= 0 }
    private fun longValue(o: JSONObject, key: String): Long? {
        if (!o.has(key) || o.isNull(key)) return null
        val v = o.opt(key)
        return when (v) {
            is Number -> v.toLong()
            is String -> v.trim().toLongOrNull()
            else -> null
        }
    }

    private fun rowDate(row: JSONObject): String? {
        val t = rowTimeSeconds(row) ?: return null
        return runCatching { Instant.ofEpochSecond(t).atOffset(ZoneOffset.UTC).toLocalDate().toString() }.getOrNull()
    }

    private fun dailyReport(t: MiCloudTransport, key: String, startSec: Long, endSec: Long, zone: ZoneId): List<JSONObject> {
        val first = Instant.ofEpochSecond(startSec).atZone(zone).toLocalDate()
        val last = Instant.ofEpochSecond(endSec).atZone(zone).toLocalDate()
        val startTime = first.minusDays(1).atStartOfDay().toEpochSecond(ZoneOffset.UTC)
        val endTime = last.atStartOfDay().toEpochSecond(ZoneOffset.UTC)
        val data = JSONObject()
            .put("tag", "daily_report").put("key", key).put("reverse", true).put("limit", 50)
            .put("start_time", startTime).put("end_time", endTime)
        return t.getPaged("data/get_aggregated_fitness_data_by_time", data, "data_list", maxPages = 60)
    }

    private fun rawWindow(t: MiCloudTransport, key: String, startSec: Long, endSec: Long, maxPages: Int): List<JSONObject> {
        val data = JSONObject()
            .put("key", key).put("start_time", startSec - 86_400L).put("end_time", endSec).put("reverse", true)
        val rows = t.getPaged("data/get_fitness_data_by_time", data, "data_list", maxPages = maxPages)
        return rows.filter { row ->
            val time = rowTimeSeconds(row)
            time != null && time in startSec..endSec
        }
    }

    private class DayBuilder(val date: String) {
        var steps: Int? = null
        var activeKcal: Int? = null
        var distanceM: Int? = null
        var standingHours: Int? = null
        var restingHr: Int? = null
        var avgHr: Int? = null
        var maxHr: Int? = null
        var minHr: Int? = null
        var avgSpo2: Int? = null
        var minSpo2: Int? = null
        var maxSpo2: Int? = null
        var avgStress: Int? = null
        var maxStress: Int? = null
        var minStress: Int? = null

        fun build() = DayMetrics(
            date = date, steps = steps, activeKcal = activeKcal, distanceM = distanceM,
            standingHours = standingHours, restingHr = restingHr, avgHr = avgHr, maxHr = maxHr, minHr = minHr,
            avgSpo2 = avgSpo2, minSpo2 = minSpo2, maxSpo2 = maxSpo2,
            avgStress = avgStress, maxStress = maxStress, minStress = minStress,
        )

        fun meaningful(): Boolean = listOfNotNull(
            steps, activeKcal, distanceM, standingHours, restingHr, avgHr, maxHr, minHr,
            avgSpo2, minSpo2, maxSpo2, avgStress, maxStress, minStress,
        ).any { it != 0 || it == steps }
    }

    fun fetchChunk(
        t: MiCloudTransport,
        startSec: Long,
        endSec: Long,
        includeRaw: Boolean,
        nowSec: Long = System.currentTimeMillis() / 1000,
        zone: ZoneId = ZoneId.systemDefault(),
    ): MiChunk {
        var rowCount = 0
        val builders = LinkedHashMap<String, DayBuilder>()
        fun builder(date: String): DayBuilder = builders.getOrPut(date) { DayBuilder(date) }

        // Daily summaries (one row per local day).
        dailyReport(t, "steps", startSec, endSec, zone).forEach { row ->
            rowCount++
            val date = rowDate(row) ?: return@forEach
            val v = decodeValue(row) ?: return@forEach
            val b = builder(date)
            b.steps = nullableInt(v, "steps")?.coerceAtLeast(0) ?: b.steps
            b.distanceM = nonNegative(v, "distance") ?: b.distanceM
        }
        dailyReport(t, "calories", startSec, endSec, zone).forEach { row ->
            rowCount++
            val date = rowDate(row) ?: return@forEach
            val v = decodeValue(row) ?: return@forEach
            nonNegative(v, "calories")?.let { builder(date).activeKcal = it }
        }
        dailyReport(t, "valid_stand", startSec, endSec, zone).forEach { row ->
            rowCount++
            val date = rowDate(row) ?: return@forEach
            val v = decodeValue(row) ?: return@forEach
            nonNegative(v, "count")?.let { builder(date).standingHours = it }
        }
        dailyReport(t, "heart_rate", startSec, endSec, zone).forEach { row ->
            rowCount++
            val date = rowDate(row) ?: return@forEach
            val v = decodeValue(row) ?: return@forEach
            val b = builder(date)
            positive(v, "avg_hr")?.let { b.avgHr = it }
            positive(v, "max_hr")?.let { b.maxHr = it }
            positive(v, "min_hr")?.let { b.minHr = it }
            positive(v, "avg_rhr")?.let { b.restingHr = it }
        }
        dailyReport(t, "spo2", startSec, endSec, zone).forEach { row ->
            rowCount++
            val date = rowDate(row) ?: return@forEach
            val v = decodeValue(row) ?: return@forEach
            val b = builder(date)
            positive(v, "avg_spo2")?.let { b.avgSpo2 = it }
            positive(v, "min_spo2")?.let { b.minSpo2 = it }
            positive(v, "max_spo2")?.let { b.maxSpo2 = it }
        }
        dailyReport(t, "stress", startSec, endSec, zone).forEach { row ->
            rowCount++
            val date = rowDate(row) ?: return@forEach
            val v = decodeValue(row) ?: return@forEach
            val b = builder(date)
            positive(v, "avg_stress")?.let { b.avgStress = it }
            positive(v, "max_stress")?.let { b.maxStress = it }
            positive(v, "min_stress")?.let { b.minStress = it }
        }

        // Sleep: daily report sessions plus raw stage timelines matched by bed/wake time.
        val sleep = ArrayList<SleepEntry>()
        val sleepRows = dailyReport(t, "sleep", startSec, endSec, zone)
        rowCount += sleepRows.size
        val stageMap = HashMap<Pair<Long, Long>, List<StageSegment>>()
        if (sleepRows.isNotEmpty()) {
            val rawSleep = runCatching { rawWindow(t, "sleep", startSec - 86_400L, endSec + 86_400L, 40) }.getOrDefault(emptyList())
            rawSleep.forEach { row ->
                if (row.optBoolean("deleted", false)) return@forEach
                val v = decodeValue(row) ?: return@forEach
                val bed = longValue(v, "bedtime") ?: return@forEach
                val wake = longValue(v, "wake_up_time") ?: return@forEach
                if (bed <= 0 || wake <= bed) return@forEach
                val items = v.optJSONArray("items") ?: return@forEach
                val segs = ArrayList<StageSegment>()
                for (i in 0 until items.length()) {
                    val item = items.optJSONObject(i) ?: continue
                    val st = longValue(item, "start_time") ?: longValue(item, "start") ?: continue
                    val en = longValue(item, "end_time") ?: longValue(item, "end") ?: continue
                    if (en <= st) continue
                    val state = nullableInt(item, "state") ?: continue
                    val ordinal = when (state) {
                        2 -> SleepStage.DEEP.ordinal
                        3 -> SleepStage.LIGHT.ordinal
                        4 -> SleepStage.REM.ordinal
                        5 -> SleepStage.AWAKE.ordinal
                        else -> continue
                    }
                    segs += StageSegment(st, en, ordinal)
                }
                if (segs.isNotEmpty()) stageMap[bed to wake] = segs
            }
        }
        sleepRows.forEach { row ->
            val v = decodeValue(row) ?: return@forEach
            val avgHr = positive(v, "avg_hr")
            val avgSpo2 = positive(v, "avg_spo2")
            val segments = v.optJSONArray("segment_details") ?: return@forEach
            for (i in 0 until segments.length()) {
                val seg = segments.optJSONObject(i) ?: continue
                val start = longValue(seg, "bedtime") ?: continue
                val end = longValue(seg, "wake_up_time") ?: continue
                if (start <= 0 || end <= start) continue
                val dur = nonNegative(seg, "duration") ?: 0
                val stages = listOf(
                    nonNegative(seg, "sleep_deep_duration"),
                    nonNegative(seg, "sleep_light_duration"),
                    nonNegative(seg, "sleep_rem_duration"),
                    nonNegative(seg, "sleep_awake_duration"),
                )
                val hasStages = stages.any { it != null && it > 0 }
                sleep += SleepEntry(
                    start = start, end = end, nap = false, source = MI_CLOUD_SLEEP_SOURCE,
                    deepMin = if (hasStages) stages[0] ?: 0 else null,
                    lightMin = if (hasStages) stages[1] ?: 0 else null,
                    remMin = if (hasStages) stages[2] ?: 0 else null,
                    awakeMin = if (hasStages) stages[3] ?: 0 else null,
                    score = null, avgHr = avgHr, avgSpo2 = avgSpo2,
                    segments = stageMap[start to end].orEmpty(),
                    sleepMin = dur.takeIf { it > 0 },
                )
            }
        }

        // Workouts.
        val workouts = ArrayList<WorkoutEntry>()
        val workoutRows = runCatching {
            val data = JSONObject()
                .put("start_time", startSec - 1).put("end_time", endSec).put("reverse", true).put("limit", 50)
            t.getPaged("data/get_sport_records_by_time", data, "sport_records", maxPages = 40)
        }.getOrDefault(emptyList())
        workoutRows.forEach { row ->
            val outer = rowTimeSeconds(row) ?: return@forEach
            if (outer !in startSec..endSec || row.optBoolean("deleted", false)) return@forEach
            val v = decodeValue(row) ?: return@forEach
            val start = longValue(v, "start_time")?.takeIf { it > 0 } ?: return@forEach
            rowCount++
            val end = longValue(v, "end_time")?.takeIf { it > start } ?: start
            val sourceSport = nullableInt(v, "sport_type") ?: 0
            val sport = when (sourceSport) {
                1 -> 1      // running
                6 -> 6      // biking
                308 -> 8    // strength training
                else -> 0   // generic workout (label not verified)
            }
            workouts += WorkoutEntry(
                key = "mi:$start", start = start, end = end, sport = sport,
                durationS = positive(v, "duration"),
                distanceM = positive(v, "distance"),
                activeKcal = positive(v, "calories"),
                totalKcal = positive(v, "total_cal"),
                avgHr = positive(v, "avg_hrm"),
                maxHr = positive(v, "max_hrm"),
                steps = positive(v, "steps"),
            )
        }

        // Raw overnight/all-day samples for the last 7 days only (older minute data is not kept).
        val minutesByDate = LinkedHashMap<String, MutableMap<Long, MinutePoint>>()
        if (includeRaw) {
            val rawStart = maxOf(startSec, nowSec - 7 * 86_400L)
            val rawEnd = minOf(endSec, nowSec)
            if (rawStart < rawEnd) {
                fun point(time: Long): MutableMap<Long, MinutePoint> {
                    val date = Instant.ofEpochSecond(time).atZone(zone).toLocalDate().toString()
                    return minutesByDate.getOrPut(date) { LinkedHashMap() }
                }
                runCatching { rawWindow(t, "heart_rate", rawStart, rawEnd, 80) }.getOrDefault(emptyList()).forEach { row ->
                    val v = decodeValue(row) ?: return@forEach
                    val time = longValue(v, "time") ?: rowTimeSeconds(row) ?: return@forEach
                    val bpm = positive(v, "bpm") ?: return@forEach
                    if (time !in rawStart..rawEnd) return@forEach
                    val map = point(time)
                    val old = map[time]
                    if (old == null) map[time] = MinutePoint(time = time, hr = bpm) else if (old.hr == null) map[time] = old.copy(hr = bpm)
                    rowCount++
                }
                runCatching { rawWindow(t, "spo2", rawStart, rawEnd, 40) }.getOrDefault(emptyList()).forEach { row ->
                    val time = rowTimeSeconds(row) ?: return@forEach
                    val v = decodeValue(row) ?: return@forEach
                    val value = positive(v, "spo2") ?: return@forEach
                    if (time !in rawStart..rawEnd) return@forEach
                    val map = point(time)
                    val old = map[time]
                    if (old == null) map[time] = MinutePoint(time = time, spo2 = value) else if (old.spo2 == null) map[time] = old.copy(spo2 = value)
                    rowCount++
                }
            }
        }

        return MiChunk(
            days = builders.values.filter { it.meaningful() }.map { it.build() },
            sleep = sleep,
            workouts = workouts,
            minutes = minutesByDate.mapValues { it.value.values.toList() },
            rowCount = rowCount,
        )
    }
}
