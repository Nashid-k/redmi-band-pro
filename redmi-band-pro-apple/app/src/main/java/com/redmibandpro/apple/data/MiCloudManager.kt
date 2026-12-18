package com.redmibandpro.apple.data

import android.content.Context
import com.redmibandpro.apple.band.BandBleClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URLDecoder
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

data class MiCloudStatus(
    val signedIn: Boolean = false,
    val account: String = "",
    val region: String = "",
    val busy: Boolean = false,
    val progress: String = "",
    val lastSync: Long = 0L,
    val backfillDone: Boolean = false,
    val backfillCursor: Long = 0L,
    val error: String? = null,
)

/** Runs Xiaomi cloud sync on a background thread, merges into health history and reloads the app state. */
class MiCloudManager(context: Context, private val client: BandBleClient) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("mi_cloud", Context.MODE_PRIVATE)
    private val healthStore = HealthStore(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val zone: ZoneId get() = ZoneId.systemDefault()

    private val _status = MutableStateFlow(loadStatus())
    val status: StateFlow<MiCloudStatus> = _status.asStateFlow()

    @Volatile private var cancelRequested = false

    private fun loadStatus(): MiCloudStatus {
        val userId = prefs.getString("user_id", "").orEmpty()
        val signedIn = userId.isNotBlank() && prefs.getString("pass_token", "").orEmpty().isNotBlank() && prefs.getString("service_token", "").orEmpty().isNotBlank()
        return MiCloudStatus(
            signedIn = signedIn,
            account = if (signedIn) mask(userId) else "",
            region = prefs.getString("region", "").orEmpty(),
            lastSync = prefs.getLong("last_sync", 0L),
            backfillDone = prefs.getBoolean("backfill_done", false),
            backfillCursor = prefs.getLong("backfill_cursor", 0L),
        )
    }

    private fun mask(userId: String): String =
        if (userId.length <= 5) "••••" else userId.take(3) + "…" + userId.takeLast(2)

    private fun sessionFromPrefs(): MiCloudSession? {
        val userId = prefs.getString("user_id", "").orEmpty()
        val passToken = prefs.getString("pass_token", "").orEmpty()
        val serviceToken = prefs.getString("service_token", "").orEmpty()
        val ssecurity = prefs.getString("ssecurity", "").orEmpty()
        if (userId.isBlank() || passToken.isBlank() || serviceToken.isBlank() || ssecurity.isBlank()) return null
        return MiCloudSession(
            userId = userId, passToken = passToken,
            cUserId = prefs.getString("c_user_id", "").orEmpty(),
            serviceToken = serviceToken, ssecurity = ssecurity,
            region = prefs.getString("region", "").orEmpty(),
            deviceId = prefs.getString("device_id", "").orEmpty(),
        )
    }

    private fun saveSession(s: MiCloudSession) {
        prefs.edit()
            .putString("user_id", s.userId)
            .putString("pass_token", s.passToken)
            .putString("c_user_id", s.cUserId)
            .putString("service_token", s.serviceToken)
            .putString("ssecurity", s.ssecurity)
            .putString("region", s.region)
            .putString("device_id", s.deviceId)
            .apply()
    }

    private fun transport(session: MiCloudSession): MiCloudTransport =
        MiCloudTransport(session) { renewed -> saveSession(renewed) }

    private fun decodeCookieValue(raw: String): String = runCatching { URLDecoder.decode(raw.trim(), "UTF-8") }.getOrDefault(raw.trim())

    fun signIn(rawUserId: String, rawPassToken: String, rawCUserId: String = "") {
        if (_status.value.busy) return
        cancelRequested = false
        scope.launch {
            _status.value = _status.value.copy(busy = true, progress = "Signing in to Xiaomi…", error = null)
            try {
                val userId = decodeCookieValue(rawUserId)
                val passToken = decodeCookieValue(rawPassToken)
                val cUserId = decodeCookieValue(rawCUserId)
                if (userId.isBlank() || passToken.isBlank()) throw MiCloudException("Both userId and passToken are needed.")
                val deviceId = prefs.getString("device_id", "")?.takeIf { it.isNotBlank() } ?: MiCloudCrypto.newDeviceId()
                var session = MiCloudAuth.login(userId, passToken, deviceId, cUserId)
                // Keep the passToken rotation before region discovery so nothing is lost on failure.
                prefs.edit()
                    .putString("user_id", session.userId)
                    .putString("pass_token", session.passToken)
                    .putString("c_user_id", session.cUserId)
                    .putString("service_token", session.serviceToken)
                    .putString("ssecurity", session.ssecurity)
                    .putString("device_id", session.deviceId)
                    .apply()
                _status.value = _status.value.copy(progress = "Finding your Mi Fitness region…")
                val region = MiCloudAuth.discoverRegion(session)
                session = session.copy(region = region)
                saveSession(session)
                _status.value = _status.value.copy(
                    signedIn = true, account = mask(session.userId), region = region,
                    progress = "Connected. Syncing health data…",
                )
                try {
                    syncRecentInternal(session, 30, markBusy = false)
                    if (!cancelRequested && !prefs.getBoolean("backfill_done", false)) {
                        runBackfill(transport(session))
                    }
                    _status.value = _status.value.copy(busy = false, progress = "Health data synced", error = null)
                } catch (e: Exception) {
                    _status.value = _status.value.copy(busy = false, progress = "", error = e.message ?: "Health data sync failed.")
                }
            } catch (e: Exception) {
                _status.value = _status.value.copy(
                    busy = false, progress = "",
                    error = e.message ?: "Sign-in failed.",
                    signedIn = sessionFromPrefs() != null && prefs.getString("region", "").orEmpty().isNotBlank(),
                )
            }
        }
    }

    fun signOut() {
        cancelRequested = true
        prefs.edit().clear().apply()
        _status.value = MiCloudStatus()
    }

    fun cancel() {
        cancelRequested = true
        if (_status.value.busy) _status.value = _status.value.copy(progress = "Stopping…")
    }

    fun syncRecent(days: Int = 30) {
        if (_status.value.busy) return
        cancelRequested = false
        scope.launch {
            _status.value = _status.value.copy(busy = true, progress = "Syncing last $days days…", error = null)
            try {
                val session = sessionFromPrefs() ?: throw MiCloudException("Sign in to your Mi account first.")
                syncRecentInternal(session, days, markBusy = false)
                _status.value = _status.value.copy(busy = false, progress = "")
            } catch (e: Exception) {
                _status.value = _status.value.copy(busy = false, progress = "", error = e.message ?: "Sync failed.")
            }
        }
    }

    private suspend fun syncRecentInternal(session: MiCloudSession, days: Int, markBusy: Boolean) {
        val t = transport(session)
        val now = System.currentTimeMillis() / 1000
        val today = LocalDate.now(zone)
        val startDay = today.minusDays((days - 1).coerceAtLeast(0).toLong())
        val startSec = startDay.atStartOfDay(zone).toEpochSecond()
        val chunk = MiCloudMapper.fetchChunk(t, startSec, now, includeRaw = true, nowSec = now, zone = zone)
        val updated = client.state.value.health.applyCloudSnapshot(chunk.days, chunk.sleep, chunk.workouts, chunk.minutes)
        save(updated)
        val prevCursor = prefs.getLong("backfill_cursor", 0L)
        val editor = prefs.edit().putLong("last_sync", System.currentTimeMillis())
        if (prevCursor == 0L && !prefs.getBoolean("backfill_done", false)) {
            editor.putLong("backfill_cursor", startSec - 1).putInt("backfill_empty", 0)
        }
        editor.apply()
        _status.value = _status.value.copy(
            lastSync = System.currentTimeMillis(),
            backfillCursor = prefs.getLong("backfill_cursor", 0L),
            backfillDone = prefs.getBoolean("backfill_done", false),
        )
    }

    fun syncHistory() {
        if (_status.value.busy) return
        cancelRequested = false
        scope.launch {
            _status.value = _status.value.copy(busy = true, progress = "Starting history sync…", error = null)
            try {
                val session = sessionFromPrefs() ?: throw MiCloudException("Sign in to your Mi account first.")
                runBackfill(transport(session))
                val done = prefs.getBoolean("backfill_done", false)
                val message = if (done) "Health data synced" else "Stopped. Tap Sync history to continue."
                _status.value = _status.value.copy(busy = false, progress = message, backfillDone = done, backfillCursor = prefs.getLong("backfill_cursor", 0L))
            } catch (e: Exception) {
                _status.value = _status.value.copy(busy = false, progress = "", error = e.message ?: "History sync failed.")
            }
        }
    }

    /** Walks history backwards in 30-day steps, saving progress after each step. */
    private suspend fun runBackfill(t: MiCloudTransport) {
        var cursor = prefs.getLong("backfill_cursor", 0L)
        if (cursor <= 0L) {
            cursor = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).toEpochSecond() - 1
        }
        var empties = prefs.getInt("backfill_empty", 0)
        var done = prefs.getBoolean("backfill_done", false)
        val cutoff = LocalDate.of(2015, 1, 1).atStartOfDay(zone).toEpochSecond()
        val fmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
        while (!done && !cancelRequested) {
            val endDay = Instant.ofEpochSecond(cursor).atZone(zone).toLocalDate()
            val startDay = endDay.minusDays(29)
            val startSec = startDay.atStartOfDay(zone).toEpochSecond()
            val endSec = endDay.plusDays(1).atStartOfDay(zone).toEpochSecond() - 1
            _status.value = _status.value.copy(progress = "Syncing health data · ${startDay.format(fmt)} – ${endDay.format(fmt)}")
            val chunk = MiCloudMapper.fetchChunk(t, startSec, endSec, includeRaw = false, nowSec = System.currentTimeMillis() / 1000, zone = zone)
            if (chunk.rowCount > 0) {
                val updated = client.state.value.health.applyCloudSnapshot(chunk.days, chunk.sleep, chunk.workouts)
                save(updated)
                empties = 0
                prefs.edit().putLong("last_sync", System.currentTimeMillis()).apply()
            } else {
                empties++
            }
            cursor = startSec - 1
            if (empties >= 6 || cursor < cutoff) done = true
            prefs.edit()
                .putLong("backfill_cursor", cursor)
                .putInt("backfill_empty", empties)
                .putBoolean("backfill_done", done)
                .apply()
            _status.value = _status.value.copy(
                lastSync = prefs.getLong("last_sync", 0L),
                backfillCursor = cursor,
                backfillDone = done,
            )
            delay(120)
        }
    }

    private suspend fun save(data: HealthData) {
        val latch = CountDownLatch(1)
        var failure: Throwable? = null
        healthStore.save(data) { error ->
            failure = error
            latch.countDown()
        }
        withContext(Dispatchers.IO) { latch.await(45, TimeUnit.SECONDS) }
        failure?.let { throw MiCloudException("Could not save synced data: ${it.message ?: "storage error"}") }
        withContext(Dispatchers.Main) { client.reloadHealth() }
    }
}
