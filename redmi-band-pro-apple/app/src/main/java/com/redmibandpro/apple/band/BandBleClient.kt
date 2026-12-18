package com.redmibandpro.apple.band

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import com.redmibandpro.apple.data.HealthData
import com.redmibandpro.apple.data.HealthStore
import com.redmibandpro.apple.data.LiveStats
import com.redmibandpro.apple.data.ManualEntry
import com.redmibandpro.apple.data.ProfileStore
import com.redmibandpro.apple.data.QuietSchedule
import com.redmibandpro.apple.data.WorkoutEntry
import com.redmibandpro.apple.data.applyActivityFile
import com.redmibandpro.apple.BandForegroundService
import com.redmibandpro.apple.FindPhoneAlert
import club.touchtech.openmemeband.protocol.activity.ActivityFile
import club.touchtech.openmemeband.protocol.activity.ActivityFileAssembler
import club.touchtech.openmemeband.protocol.activity.ActivityFileId
import club.touchtech.openmemeband.protocol.activity.ActivityKind
import club.touchtech.openmemeband.protocol.activity.ActivitySync
import club.touchtech.openmemeband.protocol.activity.LiveWorkout
import club.touchtech.openmemeband.protocol.activity.PhoneFix
import club.touchtech.openmemeband.protocol.activity.SleepParsers
import club.touchtech.openmemeband.protocol.activity.SleepStage
import club.touchtech.openmemeband.protocol.activity.Training
import club.touchtech.openmemeband.protocol.activity.WorkoutMessage
import java.time.LocalDate
import java.time.ZoneId
import club.touchtech.openmemeband.protocol.auth.AuthKey
import club.touchtech.openmemeband.protocol.auth.SessionKeys
import club.touchtech.openmemeband.protocol.crypto.AesCcm
import club.touchtech.openmemeband.protocol.crypto.Hkdf
import club.touchtech.openmemeband.protocol.features.Alarms
import club.touchtech.openmemeband.protocol.features.Alerts
import club.touchtech.openmemeband.protocol.features.AodSettings
import club.touchtech.openmemeband.protocol.features.BandAlarm
import club.touchtech.openmemeband.protocol.features.BandCapabilities
import club.touchtech.openmemeband.protocol.features.BandContact
import club.touchtech.openmemeband.protocol.features.BandTask
import club.touchtech.openmemeband.protocol.features.DeviceSettings
import club.touchtech.openmemeband.protocol.features.EmergencySetup
import club.touchtech.openmemeband.protocol.features.EmergencySos
import club.touchtech.openmemeband.protocol.features.GoalAlertSettings
import club.touchtech.openmemeband.protocol.features.HeartRateSettings
import club.touchtech.openmemeband.protocol.features.Incoming
import club.touchtech.openmemeband.protocol.features.NightModeSettings
import club.touchtech.openmemeband.protocol.features.OffWristLock
import club.touchtech.openmemeband.protocol.features.RaiseToWakeSettings
import club.touchtech.openmemeband.protocol.features.SettingKind
import club.touchtech.openmemeband.protocol.features.SleepModeSettings
import club.touchtech.openmemeband.protocol.features.SleepTrackingSettings
import club.touchtech.openmemeband.protocol.features.SpO2Settings
import club.touchtech.openmemeband.protocol.features.StandingSettings
import club.touchtech.openmemeband.protocol.features.StressSettings
import club.touchtech.openmemeband.protocol.features.TaskDraft
import club.touchtech.openmemeband.protocol.features.Tasks
import club.touchtech.openmemeband.protocol.features.UserProfile
import club.touchtech.openmemeband.protocol.features.VibrationSettings
import club.touchtech.openmemeband.protocol.features.WorldClocks
import club.touchtech.openmemeband.protocol.features.CalendarEntry
import club.touchtech.openmemeband.protocol.features.CalendarSync
import club.touchtech.openmemeband.protocol.features.CameraRemote
import club.touchtech.openmemeband.protocol.features.Vibration
import club.touchtech.openmemeband.protocol.messages.Cmd
import club.touchtech.openmemeband.protocol.messages.Command
import club.touchtech.openmemeband.protocol.messages.Messages
import club.touchtech.openmemeband.protocol.messages.PhoneInfo
import club.touchtech.openmemeband.protocol.messages.Wire
import club.touchtech.openmemeband.protocol.transport.V1BleFrame
import club.touchtech.openmemeband.protocol.transport.V1ChunkReceiver
import club.touchtech.openmemeband.protocol.transport.parseV1BleFrame
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.SecureRandom
import java.time.ZonedDateTime
import java.time.OffsetDateTime
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class BandSettings(
    val heartRate: HeartRateSettings? = null,
    val spo2: SpO2Settings? = null,
    val stress: StressSettings? = null,
    val standing: StandingSettings? = null,
    val sleepTracking: SleepTrackingSettings? = null,
    val goalAlert: GoalAlertSettings? = null,
    val offWristLock: OffWristLock? = null,
    val raiseToWake: RaiseToWakeSettings? = null,
    val nightMode: NightModeSettings? = null,
    val aod: AodSettings? = null,
    val sleepMode: SleepModeSettings? = null,
    val menu: club.touchtech.openmemeband.protocol.features.BandMenu? = null,
    val workouts: club.touchtech.openmemeband.protocol.features.WorkoutList? = null,
)

data class BandUiState(
    val phase: String = "Disconnected",
    val mac: String = "44:27:F3:4C:A9:D2",
    val authKey: String = "",
    val deviceName: String = "-",
    val battery: String = "-",
    val batteryPercent: Int? = null,
    val batteryCharging: Boolean? = null,
    val firmware: String = "-",
    val lastEvent: String = "Ready",
    val log: List<String> = emptyList(),
    val busy: Boolean = false,
    val alarms: List<BandAlarm> = emptyList(),
    val watchFaces: List<club.touchtech.openmemeband.protocol.features.WatchFace> = emptyList(),
    val scanning: Boolean = false,
    val raiseToWakeEnabled: Boolean? = null,
    val settings: BandSettings = BandSettings(),
    val health: HealthData = HealthData(),
    val live: LiveStats? = null,
    val measuringHr: Boolean = false,
    val syncing: Boolean = false,
    val syncProgress: String = "",
    val lastAction: String = "",
    val workout: LiveWorkoutState = LiveWorkoutState(),
    val cameraRemote: Boolean? = null,
    val capabilities: Long? = null,
    val tasks: List<BandTask> = emptyList(),
    val taskMax: Int = Tasks.DEFAULT_MAX,
    val tasksLoaded: Boolean = false,
    val emergency: EmergencySetup? = null,
    val cannedReplies: List<String> = emptyList(),
    val cannedMin: Int = 0,
    val cannedMax: Int = 0,
    val repliesLoaded: Boolean = false,
    val worldClocks: List<String> = emptyList(),
    val worldClocksLoaded: Boolean = false,
    val vibration: VibrationSettings? = null,
    val vibrationStatus: Int? = null,
    val vibrationLoaded: Boolean = false,
) {
    /** Null when the band did not report capabilities; true means the task list has a done state. */
    val supportsTasks: Boolean? get() = capabilities?.let { BandCapabilities(it).tasks }
}

data class NearbyBand(val name: String, val address: String, val rssi: Int)

class BandBleClient(private val context: Context, private val healthStore: HealthStore) {
    private val devicePrefs = context.getSharedPreferences("band_device", Context.MODE_PRIVATE)
    private fun savedSleepTracking(): SleepTrackingSettings? {
        if (!devicePrefs.getBoolean("sleep_tracking_saved", false)) return null
        fun value(name: String): Boolean? = if (devicePrefs.getBoolean("${name}_offered", false)) devicePrefs.getBoolean(name, false) else null
        return SleepTrackingSettings(value("sleep_advanced"), value("sleep_breathing"), value("sleep_respiratory"))
    }
    private fun saveSleepTracking(value: SleepTrackingSettings) {
        devicePrefs.edit()
            .putBoolean("sleep_tracking_saved", true)
            .putBoolean("sleep_advanced_offered", value.advanced != null)
            .putBoolean("sleep_advanced", value.advanced ?: false)
            .putBoolean("sleep_breathing_offered", value.breathingQuality != null)
            .putBoolean("sleep_breathing", value.breathingQuality ?: false)
            .putBoolean("sleep_respiratory_offered", value.respiratoryRate != null)
            .putBoolean("sleep_respiratory", value.respiratoryRate ?: false)
            .apply()
    }
    private fun savedDeviceName() = devicePrefs.getString("name", null) ?: "-"
    private fun savedFirmware() = devicePrefs.getString("firmware", null) ?: "-"
    private fun savedBattery() = devicePrefs.getString("battery", null) ?: "-"
    private val _state = MutableStateFlow(
        BandUiState(
            health = healthStore.load(),
            settings = BandSettings(sleepTracking = savedSleepTracking()),
            deviceName = savedDeviceName(),
            firmware = savedFirmware(),
            battery = savedBattery(),
            batteryPercent = Regex("(\\d{1,3})").find(savedBattery())?.groupValues?.getOrNull(1)?.toIntOrNull(),
            batteryCharging = savedBattery().contains("charging", ignoreCase = true),
        )
    )
    val state: StateFlow<BandUiState> = _state.asStateFlow()
    init { healthStore.lastError?.let(::log) }
    private val _nearbyBands = MutableStateFlow<List<NearbyBand>>(emptyList())
    val nearbyBands: StateFlow<List<NearbyBand>> = _nearbyBands.asStateFlow()
    private val profileStore = ProfileStore(context)
    private var workoutTracker: LiveWorkoutLocationTracker? = null
    private var lastGpsSentAt = 0L
    private var lastCoachAlertAt = 0L
    private var lastCoachZone: Int? = null
    private val connectHandler = Handler(Looper.getMainLooper())
    private val connectTimeout = Runnable {
        if (gatt != null && _state.value.phase == "Connecting") {
            log("Connection timed out; closing the link and retrying")
            val old = gatt
            gatt = null
            runCatching { old?.disconnect() }
            runCatching { old?.close() }
            clearWriteQueue()
            resetHealthSync()
            _state.update { it.copy(busy = false) }
            scheduleReconnect()
        }
    }
    private val scanHandler = Handler(Looper.getMainLooper())
    private val reconnectHandler = Handler(Looper.getMainLooper())
    private var scanner: android.bluetooth.le.BluetoothLeScanner? = null
    private var scanning = false
    private var keepConnecting = false
    private var reconnectAttempt = 0
    private var reconnectScheduled = false
    private val reconnectRunnable = Runnable {
        reconnectScheduled = false
        if (keepConnecting) connectAttempt()
    }

    private var gatt: BluetoothGatt? = null
    private var cmdChar: BluetoothGattCharacteristic? = null
    private var writeChar: BluetoothGattCharacteristic? = null
    private val notifyQueue = ArrayDeque<UUID>()
    private var authKey: AuthKey? = null
    private var phoneNonce: ByteArray = ByteArray(0)
    private var session: SessionKeys? = null
    private var crypto: BleV1Crypto? = null
    private var confirmed: Boolean = false
    private var encCounter: Int = 1
    private val rawSettings = mutableMapOf<SettingKind, ByteArray>()
    private var pendingHeartRate: HeartRateSettings? = null
    private var pendingSleepTracking: SleepTrackingSettings? = null
    private data class PendingWrite(
        val payload: ByteArray,
        val label: String,
        val characteristic: UUID? = null,
        val expectAck: Boolean = true,
    )
    // BLE callbacks run on a binder thread while the UI calls sendEncrypted on the main thread.
    // Protect the queue and its in-flight flags so both threads never change them at the same time.
    private val writeLock = Any()
    // Notification-listener and weather callbacks may send from binder/worker threads too; keep
    // encryption counters and packet enqueue order aligned across every caller.
    private val encryptedSendLock = Any()
    private val writeQueue = ArrayDeque<PendingWrite>()
    private var writeInFlight = false
    private var inFlightPending: PendingWrite? = null
    private val writeTimeout = Runnable {
        val pending = synchronized(writeLock) { inFlightPending }
        if (pending != null) log("BLE write callback timed out: ${pending.label}; releasing queue")
        finishWrite(gatt)
    }

    // Health (activity file) sync over characteristic 0053.
    private val syncHandler = Handler(Looper.getMainLooper())
    private val activityAssembler = ActivityFileAssembler()
    private val chunkReceivers = mutableMapOf<UUID, V1ChunkReceiver>()
    private val fileQueue = ArrayDeque<ActivityFileId>()
    private var currentFile: ActivityFileId? = null
    private var currentFileRetried = false
    private var syncStage = 0
    private var todayIds: List<ActivityFileId> = emptyList()
    private var pastIds: List<ActivityFileId> = emptyList()
    private var fetchedFiles = 0
    private val fileTimeout = Runnable { onFileTimeout() }
    private val listTimeout = Runnable {
        if (syncStage == 1 || syncStage == 2) {
            log("The band did not send its file list")
            finishHealthSync()
        }
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device
            val name = runCatching { device.name }.getOrNull() ?: result.scanRecord?.deviceName ?: "Bluetooth device"
            val isBand = name.contains("band", ignoreCase = true) || name.contains("xiaomi", ignoreCase = true) ||
                result.scanRecord?.serviceUuids?.any { it.uuid == FE95 } == true
            if (!isBand) return
            val item = NearbyBand(name.trim(), device.address, result.rssi)
            _nearbyBands.update { list -> (list.filterNot { it.address == item.address } + item).sortedByDescending { it.rssi } }
        }

        override fun onScanFailed(errorCode: Int) {
            stopScan()
            log("Bluetooth scan failed ($errorCode)")
        }
    }

    @SuppressLint("MissingPermission")
    fun startScan() {
        stopScan()
        val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
        if (adapter == null || !adapter.isEnabled) { log("Turn on Bluetooth to scan"); return }
        val activeScanner = adapter.bluetoothLeScanner ?: run { log("Bluetooth scanner unavailable"); return }
        _nearbyBands.value = emptyList()
        scanner = activeScanner
        try {
            activeScanner.startScan(null, ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(), scanCallback)
            scanning = true
            _state.update { it.copy(scanning = true) }
            log("Searching for nearby Redmi and Xiaomi bands...")
            scanHandler.postDelayed({ stopScan(); log("Scan complete") }, 12_000)
        } catch (e: SecurityException) {
            log("Bluetooth scan permission is missing")
        } catch (e: IllegalStateException) {
            log("Bluetooth scan could not start: ${e.message}")
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        scanHandler.removeCallbacksAndMessages(null)
        if (scanning) runCatching { scanner?.stopScan(scanCallback) }
        scanning = false
        _state.update { it.copy(scanning = false) }
        scanner = null
    }

    fun updateConfig(mac: String, key: String) {
        _state.update { it.copy(mac = mac.trim().uppercase(), authKey = key.trim().lowercase()) }
    }

    /** Reload stored health data after a restore. */
    fun reloadHealth() {
        _state.update { it.copy(health = healthStore.load()) }
    }

    /** Re-read device status and sync data when the app returns to the foreground. */
    @SuppressLint("MissingPermission")
    fun refreshStatus() {
        if (_state.value.phase != "Ready") return
        requestInfo()
        requestBattery()
        if (_state.value.settings.heartRate == null) requestAllSettings()
        val lastSync = _state.value.health.lastSync
        if (lastSync == 0L || System.currentTimeMillis() - lastSync > 120_000L) syncNow()
    }

    @SuppressLint("MissingPermission")
    fun connect() {
        keepConnecting = true
        if (_state.value.phase in setOf("Connecting", "Discovering", "Subscribing", "Authenticating", "Confirming")) return
        reconnectAttempt = 0
        connectAttempt()
    }

    @SuppressLint("MissingPermission")
    private fun connectAttempt() {
        stopScan()
        reconnectHandler.removeCallbacks(reconnectRunnable)
        reconnectScheduled = false
        val mac = _state.value.mac
        val parsed = AuthKey.parse(_state.value.authKey)
        if (parsed !is AuthKey.ParseResult.Valid) {
            keepConnecting = false
            log("Invalid auth key. Import Mi Fitness logs or enter a 32-hex encryptKey."); phase("Key required"); return
        }
        val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
        if (adapter == null) { keepConnecting = false; log("Bluetooth adapter unavailable"); phase("Bluetooth unavailable"); return }
        if (!adapter.isEnabled) { log("Bluetooth is off; waiting to retry"); phase("Bluetooth off"); _state.update { it.copy(busy = false) }; scheduleReconnect(); return }
        val device = runCatching { adapter.getRemoteDevice(mac) }.getOrElse {
            keepConnecting = false
            log("Bad MAC: ${it.message}"); phase("Invalid MAC"); return
        }
        disconnectInternal(resetPhase = false)
        resetHealthSync()
        authKey = parsed.key
        session = null; crypto = null; confirmed = false; encCounter = 1
        _state.update {
            it.copy(
                busy = true,
                deviceName = it.deviceName.takeIf { n -> n.isNotBlank() && n != "-" } ?: runCatching { device.name }.getOrNull() ?: "-",
            )
        }
        phase("Connecting"); log("Connecting to $mac ...")
        connectHandler.removeCallbacks(connectTimeout)
        try {
            gatt = device.connectGatt(context, false, callback, BluetoothDevice.TRANSPORT_LE)
            if (gatt == null) {
                _state.update { it.copy(busy = false) }
                log("Bluetooth could not open the band connection")
                scheduleReconnect()
            } else {
                connectHandler.postDelayed(connectTimeout, 15_000)
            }
        } catch (e: SecurityException) {
            keepConnecting = false
            _state.update { it.copy(busy = false) }
            log("Bluetooth permission is missing")
            phase("Permission required")
        } catch (e: Exception) {
            _state.update { it.copy(busy = false) }
            log("Connection start failed: ${e.message}")
            scheduleReconnect()
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        keepConnecting = false
        reconnectHandler.removeCallbacks(reconnectRunnable)
        reconnectScheduled = false
        FindPhoneAlert.stop(context)
        disconnectInternal(resetPhase = true)
    }

    @SuppressLint("MissingPermission")
    private fun disconnectInternal(resetPhase: Boolean) {
        connectHandler.removeCallbacks(connectTimeout)
        val oldGatt = gatt
        gatt = null
        clearWriteQueue()
        resetHealthSync()
        workoutTracker?.stop()
        if (_state.value.workout.active) {
            _state.update { it.copy(workout = it.workout.copy(active = false, gpsActive = false, status = "Band disconnected during workout")) }
        }
        runCatching { oldGatt?.disconnect() }; runCatching { oldGatt?.close() }
        cmdChar = null; writeChar = null; notifyQueue.clear(); session = null; crypto = null; confirmed = false
        _state.update { it.copy(busy = false, batteryCharging = null) }
        if (resetPhase) { phase("Disconnected"); log("Disconnected") }
    }

    private fun scheduleReconnect() {
        if (!keepConnecting || reconnectScheduled) return
        val waits = longArrayOf(3_000, 10_000, 30_000, 60_000, 120_000, 300_000)
        val wait = waits[reconnectAttempt.coerceAtMost(waits.lastIndex)]
        reconnectAttempt = (reconnectAttempt + 1).coerceAtMost(waits.lastIndex)
        reconnectScheduled = true
        _state.update { it.copy(phase = "Reconnecting", busy = false, lastEvent = "Retrying connection in ${wait / 1000} s") }
        log("Retrying in ${wait / 1000} s")
        reconnectHandler.postDelayed(reconnectRunnable, wait)
    }

    private fun stopAutoReconnect() {
        keepConnecting = false
        reconnectHandler.removeCallbacks(reconnectRunnable)
        reconnectScheduled = false
    }

    @SuppressLint("MissingPermission") fun requestBattery() = sendEncrypted(Messages.request(Cmd.TYPE_SYSTEM, Cmd.SYSTEM_BATTERY), "battery", priority = true)
    @SuppressLint("MissingPermission") fun requestInfo() = sendEncrypted(Messages.request(Cmd.TYPE_SYSTEM, Cmd.SYSTEM_DEVICE_INFO), "device info", priority = true)
    @SuppressLint("MissingPermission") fun syncTime() = sendEncrypted(Messages.setClock(ZonedDateTime.now(), is24Hour = false), "set time", priority = true)
    @SuppressLint("MissingPermission") fun requestAlarms() = sendEncrypted(Alarms.listRequest(), "alarms", priority = true)
    @SuppressLint("MissingPermission") fun requestWatchFaces() = sendEncrypted(club.touchtech.openmemeband.protocol.features.Watchfaces.listRequest(), "watch faces", priority = true)
    @SuppressLint("MissingPermission") fun setWatchFace(id: String) = sendEncrypted(club.touchtech.openmemeband.protocol.features.Watchfaces.setCurrent(id), "set watch face", priority = true)
    @SuppressLint("MissingPermission") fun deleteWatchFace(id: String) = sendEncrypted(club.touchtech.openmemeband.protocol.features.Watchfaces.delete(id), "delete watch face", priority = true)
    @SuppressLint("MissingPermission") fun forwardPhoneNotification(notification: club.touchtech.openmemeband.protocol.features.BandNotification) {
        if (confirmed) sendEncrypted(club.touchtech.openmemeband.protocol.features.Alerts.notify(notification), "phone notification")
    }
    @SuppressLint("MissingPermission") fun dismissPhoneNotification(ref: club.touchtech.openmemeband.protocol.features.NotificationRef) {
        if (confirmed) sendEncrypted(club.touchtech.openmemeband.protocol.features.Alerts.dismiss(listOf(ref)), "dismiss phone notification")
    }
    @SuppressLint("MissingPermission") fun forwardIncomingCall(name: String?, number: String?) {
        if (confirmed) sendEncrypted(
            club.touchtech.openmemeband.protocol.features.Alerts.incomingCall(name, number, java.time.LocalDateTime.now(), repliesAllowed = canSendSms() && savedReplies().isNotEmpty()),
            "incoming call",
        )
    }
    @SuppressLint("MissingPermission") fun endForwardedCall() {
        if (confirmed) sendEncrypted(club.touchtech.openmemeband.protocol.features.Alerts.callEnded(), "call ended")
    }
    @SuppressLint("MissingPermission") fun sendNowPlaying(nowPlaying: club.touchtech.openmemeband.protocol.features.NowPlaying) {
        if (confirmed) sendEncrypted(club.touchtech.openmemeband.protocol.features.Music.nowPlaying(nowPlaying), "now playing")
    }
    private fun replyWeather(location: club.touchtech.openmemeband.protocol.features.WeatherLocation) {
        Thread({
            try {
                val weatherPrefs = context.getSharedPreferences("band_weather", Context.MODE_PRIVATE)
                val latitude = weatherPrefs.getString("latitude", "28.6139")?.toDoubleOrNull()?.takeIf { it in -90.0..90.0 } ?: 28.6139
                val longitude = weatherPrefs.getString("longitude", "77.2090")?.toDoubleOrNull()?.takeIf { it in -180.0..180.0 } ?: 77.2090
                val endpoint = java.net.URL("https://api.open-meteo.com/v1/forecast?latitude=$latitude&longitude=$longitude&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m,wind_direction_10m,uv_index&hourly=temperature_2m,weather_code&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset&forecast_days=7&timezone=auto")
                val connection = endpoint.openConnection() as java.net.HttpURLConnection
                connection.connectTimeout = 8000
                connection.readTimeout = 8000
                val root = connection.inputStream.bufferedReader().use { org.json.JSONObject(it.readText()) }
                connection.disconnect()
                val current = root.getJSONObject("current")
                val weather = club.touchtech.openmemeband.protocol.features.Weather
                val meta = club.touchtech.openmemeband.protocol.features.WeatherMeta(OffsetDateTime.now(), location, true)
                val windSpeed = current.optDouble("wind_speed_10m", Double.NaN)
                val currentMessage = weather.current(
                    meta,
                    club.touchtech.openmemeband.protocol.features.CurrentWeather(
                        condition = weather.conditionFromWmo(current.optInt("weather_code", -1)),
                        temperatureC = current.optDouble("temperature_2m", 0.0).toInt(),
                        humidityPercent = current.optInt("relative_humidity_2m", 0),
                        windBeaufort = if (windSpeed.isNaN()) 0 else weather.beaufort(windSpeed / 3.6),
                        windDirectionDegrees = current.optInt("wind_direction_10m", 0),
                        uvIndex = current.optDouble("uv_index", 0.0).toInt(),
                        aqi = null,
                        aqiLabel = "Unknown",
                        pressurePa = null,
                    ),
                )
                if (confirmed) sendEncrypted(currentMessage, "weather current")
                val dailyJson = root.optJSONObject("daily")
                if (dailyJson != null) {
                    val codes = dailyJson.optJSONArray("weather_code")
                    val highs = dailyJson.optJSONArray("temperature_2m_max")
                    val lows = dailyJson.optJSONArray("temperature_2m_min")
                    val sunrises = dailyJson.optJSONArray("sunrise")
                    val sunsets = dailyJson.optJSONArray("sunset")
                    val count = minOf(codes?.length() ?: 0, highs?.length() ?: 0, lows?.length() ?: 0)
                    val days = (0 until count).map { i ->
                        fun stamp(array: org.json.JSONArray?) = runCatching { OffsetDateTime.parse(array?.optString(i)) }.getOrNull()
                        val code = weather.conditionFromWmo(codes?.optInt(i, -1) ?: -1)
                        club.touchtech.openmemeband.protocol.features.DailyWeather(code, code, highs!!.optDouble(i).toInt(), lows!!.optDouble(i).toInt(), stamp(sunrises), stamp(sunsets), null, "Unknown")
                    }
                    if (confirmed && days.isNotEmpty()) sendEncrypted(weather.daily(meta, days), "weather forecast")
                }
                val hourlyJson = root.optJSONObject("hourly")
                if (hourlyJson != null) {
                    val times = hourlyJson.optJSONArray("time")
                    val temps = hourlyJson.optJSONArray("temperature_2m")
                    val codes = hourlyJson.optJSONArray("weather_code")
                    val hourly = mutableListOf<club.touchtech.openmemeband.protocol.features.HourlyWeather>()
                    if (times != null && temps != null && codes != null) {
                        val nowKey = OffsetDateTime.now().withMinute(0).withSecond(0).withNano(0).toLocalDateTime().toString().take(16)
                        for (i in 0 until minOf(times.length(), temps.length(), codes.length())) {
                            if (times.optString(i) >= nowKey && hourly.size < 23) {
                                hourly += club.touchtech.openmemeband.protocol.features.HourlyWeather(weather.conditionFromWmo(codes.optInt(i, -1)), temps.optDouble(i).toInt())
                            }
                        }
                    }
                    if (confirmed && hourly.isNotEmpty()) sendEncrypted(weather.hourly(meta, hourly), "hourly weather")
                }
                log("Weather sent to band")
            } catch (e: Exception) {
                log("Weather sync failed (${e.javaClass.simpleName})")
            }
        }, "band-weather-sync").start()
    }
    /** This Redmi model has no phone-to-band locate command. */
    fun findBand(start: Boolean) {
        if (start && RedmiBandCapabilities.status(BandFeature.FIND_BAND) == CapabilityStatus.UNSUPPORTED) {
            log("Find band is unsupported on Redmi Smart Band Pro; use Find phone on the band")
        }
    }

    @SuppressLint("MissingPermission")
    fun stopFindPhone() {
        if (!confirmed) { log("Cannot stop Find phone: band is disconnected"); return }
        sendEncrypted(club.touchtech.openmemeband.protocol.features.Alerts.findPhoneStopped(), "stop find phone", priority = true)
    }

    @SuppressLint("MissingPermission")
    fun requestCameraRemote() = sendEncrypted(CameraRemote.request(), "camera shutter state", priority = true)

    @SuppressLint("MissingPermission")
    fun setCameraRemote(enabled: Boolean) = sendEncrypted(CameraRemote.set(enabled), "camera shutter ${if (enabled) "on" else "off"}", priority = true)

    @SuppressLint("MissingPermission")
    fun vibrate(pattern: List<Int>, label: String = "vibrate") {
        if (!confirmed) return
        val command = runCatching { Vibration.play(pattern) }.getOrElse {
            log("Vibration pattern not sent: ${it.message ?: it.javaClass.simpleName}")
            return
        }
        sendEncrypted(command, label, priority = true)
    }

    // ---- Tasks / reminders (17/14..17/20) ----

    @SuppressLint("MissingPermission")
    fun requestTasks() = sendEncrypted(Tasks.listRequest(), "tasks", priority = true)

    @SuppressLint("MissingPermission")
    fun createTask(draft: TaskDraft, asTask: Boolean = _state.value.supportsTasks == true) {
        if (!confirmed) return
        val stamp = System.currentTimeMillis() / 1000
        sendEncrypted(Tasks.create(draft, ZoneId.systemDefault(), asTask, stamp), "create task", priority = true)
    }

    @SuppressLint("MissingPermission")
    fun deleteTasks(ids: List<Int>) {
        if (!confirmed) return
        sendEncrypted(Tasks.delete(ids), "delete task", priority = true)
    }

    @SuppressLint("MissingPermission")
    fun markTask(task: BandTask, done: Boolean) {
        if (!confirmed) return
        sendEncrypted(Tasks.mark(task, done, System.currentTimeMillis() / 1000), "update task", priority = true)
    }

    @SuppressLint("MissingPermission")
    fun editTaskDone(task: BandTask, done: Boolean) {
        if (!confirmed) return
        sendEncrypted(Tasks.editDone(task, done, System.currentTimeMillis() / 1000), "update task", priority = true)
    }

    // ---- Emergency SOS (phonebook 21/0, 21/1) ----

    @SuppressLint("MissingPermission")
    fun requestEmergency() = sendEncrypted(EmergencySos.request(), "SOS setup", priority = true)

    @SuppressLint("MissingPermission")
    fun writeEmergency(current: EmergencySetup, sosOn: Boolean, contacts: List<BandContact>) {
        if (!confirmed) return
        val clean = contacts.map { BandContact(it.name.trim().take(30), EmergencySos.cleanNumber(it.number)) }
            .filter { it.number.isNotEmpty() }
            .take(EmergencySos.MAX_CONTACTS)
        sendEncrypted(EmergencySos.write(current, sosOn, clean), "save SOS setup", priority = true)
    }

    // ---- Call / SMS quick replies (7/9, 7/12, 7/13, 7/14) ----

    private val replyPrefs by lazy { context.getSharedPreferences("band_replies", Context.MODE_PRIVATE) }

    private fun savedReplies(): List<String> =
        replyPrefs.getString("replies", "").orEmpty().split('\n').map { it.trim() }.filter { it.isNotEmpty() }

    private fun saveReplies(replies: List<String>) {
        context.getSharedPreferences("band_replies", Context.MODE_PRIVATE).edit()
            .putString("replies", replies.joinToString("\n") { it.replace('\n', ' ').trim() })
            .apply()
    }

    private fun canSendSms(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun requestCannedReplies() = sendEncrypted(Alerts.cannedRepliesRequest(), "quick replies", priority = true)

    @SuppressLint("MissingPermission")
    fun setCannedReplies(replies: List<String>, min: Int, max: Int) {
        if (!confirmed) return
        val clean = replies.map { it.replace('\n', ' ').trim() }.filter { it.isNotEmpty() }
        if (min > 0 && clean.size < min) { log("Add at least $min quick replies"); return }
        if (max > 0 && clean.size > max) { log("The band accepts at most $max quick replies"); return }
        sendEncrypted(Alerts.setCannedReplies(clean, min, max), "save quick replies", priority = true)
        saveReplies(clean)
    }

    private fun sendQuickReply(reply: Incoming.SmsReply) {
        val number = EmergencySos.cleanNumber(reply.number.orEmpty())
        val message = reply.message?.trim().orEmpty()
        if (number.isEmpty() || message.isEmpty()) {
            log("Quick reply ignored: missing number or text")
            if (confirmed) sendEncrypted(Alerts.smsReplyResult(false), "quick reply result", priority = true)
            return
        }
        Thread({
            val sent = runCatching {
                if (!canSendSms()) {
                    log("Quick reply needs SMS permission")
                    false
                } else {
                    val sms = android.telephony.SmsManager.getDefault()
                    val parts = sms.divideMessage(message)
                    if (parts.size <= 1) sms.sendTextMessage(number, null, message, null, null)
                    else sms.sendMultipartTextMessage(number, null, parts, null, null)
                    true
                }
            }.getOrElse {
                log("Quick reply failed: ${it.message ?: it.javaClass.simpleName}")
                false
            }
            log(if (sent) "Quick reply sent" else "Quick reply not sent")
            reconnectHandler.post {
                if (confirmed) sendEncrypted(Alerts.smsReplyResult(sent), "quick reply result", priority = true)
            }
        }, "band-quick-reply").start()
    }

    // ---- World clocks (schedule 17/10, 17/11, 17/13) ----

    @SuppressLint("MissingPermission")
    fun requestWorldClocks() = sendEncrypted(WorldClocks.listRequest(), "world clocks", priority = true)

    @SuppressLint("MissingPermission")
    fun addWorldClock(code: String) {
        if (!confirmed) return
        val clean = code.trim().uppercase()
        if (!Regex("[A-Z][0-9]{1,4}").matches(clean)) { log("City code should look like C173"); return }
        sendEncrypted(WorldClocks.add(listOf(clean)), "add world clock $clean", priority = true)
    }

    @SuppressLint("MissingPermission")
    fun removeWorldClock(code: String) {
        if (!confirmed) return
        sendEncrypted(WorldClocks.remove(listOf(code)), "remove world clock $code", priority = true)
    }

    // ---- Vibration patterns (2/46, 2/59) ----

    @SuppressLint("MissingPermission")
    fun requestVibration() = sendEncrypted(Vibration.request(), "vibration settings", priority = true)

    /** Removes or merges workouts in the local store after a manual review. */
    fun updateWorkouts(removeKeys: Set<String>, merged: WorkoutEntry?) {
        val current = _state.value.health
        val updated = current.copy(
            workouts = (current.workouts.filterNot { it.key in removeKeys } + listOfNotNull(merged)).sortedByDescending { it.start },
        )
        _state.update { it.copy(health = updated) }
        healthStore.save(updated) { error ->
            if (error != null) {
                log("Could not save workout changes: ${error.message}")
                _state.update { it.copy(health = healthStore.load()) }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun syncCalendar(events: List<CalendarEntry>) =
        sendEncrypted(CalendarSync.set(events), "calendar sync (${events.size} events)", priority = true)

    @SuppressLint("MissingPermission")
    fun disableCalendarSync() = sendEncrypted(CalendarSync.disable(), "calendar sync off", priority = true)

    private fun autoSyncCalendarIfEnabled() {
        if (!confirmed) return
        runCatching {
            if (!com.redmibandpro.apple.data.PhoneCalendar.isAutoSync(context)) return
            if (!com.redmibandpro.apple.data.PhoneCalendar.hasPermission(context)) return
            val events = com.redmibandpro.apple.data.PhoneCalendar.upcoming(context)
            if (events.isEmpty()) disableCalendarSync() else syncCalendar(events)
        }.onFailure { log("Calendar auto-sync failed: ${it.message ?: it.javaClass.simpleName}") }
    }

    @SuppressLint("MissingPermission")
    fun sendPhoneSilent(silent: Boolean) {
        if (confirmed) sendEncrypted(Alerts.phoneSilentMode(silent), "phone silent state", priority = true)
    }

    private fun phoneSilentNow(): Boolean {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        return audio?.ringerMode == AudioManager.RINGER_MODE_SILENT || QuietSchedule.isQuietNow(context)
    }

    fun setCoachEnabled(enabled: Boolean) {
        _state.update { it.copy(workout = it.workout.copy(coachEnabled = enabled)) }
    }

    fun clearWorkoutSummary() {
        if (!_state.value.workout.active) _state.update { it.copy(workout = LiveWorkoutState()) }
    }

    private fun handleWorkoutMessage(message: WorkoutMessage) {
        when (message) {
            is WorkoutMessage.Open -> {
                val tracker = workoutTracker ?: LiveWorkoutLocationTracker(
                    context,
                    onFix = { fix -> onWorkoutFix(fix) },
                    onStatus = { active, error ->
                        _state.update { state -> state.copy(workout = state.workout.copy(gpsActive = active, gpsError = error)) }
                    },
                ).also { workoutTracker = it }
                val started = tracker.start()
                val version = LiveWorkout.pickVersion(message.versions)
                val accuracy = if (started) LiveWorkout.ACCURACY_HIGH else LiveWorkout.ACCURACY_UNKNOWN
                val code = if (started) LiveWorkout.CODE_OK else LiveWorkout.CODE_NO_PERMISSION
                val now = System.currentTimeMillis()
                _state.update { state ->
                    state.copy(workout = state.workout.copy(
                        active = true,
                        paused = false,
                        sport = message.sport,
                        mainSport = message.mainSport,
                        startedAtMs = now,
                        endedAtMs = null,
                        heartRate = null,
                        calories = null,
                        steps = null,
                        bandDistanceM = null,
                        route = emptyList(),
                        routeDistanceM = 0.0,
                        currentSpeedMs = null,
                        gpsActive = started,
                        gpsError = if (started) null else state.workout.gpsError,
                        coachMessage = null,
                        status = if (started) "Workout running on band" else "Workout running · phone GPS off",
                    ))
                }
                lastCoachAlertAt = 0L
                lastCoachZone = null
                lastGpsSentAt = 0L
                if (started) BandForegroundService.start(context)
                sendEncrypted(LiveWorkout.openReply(code, version, accuracy), "workout GPS reply", priority = true)
                log("Band workout started (sport=${message.sport}); connected GPS ${if (started) "on" else "unavailable: ${_state.value.workout.gpsError ?: "permission needed"}"}")
            }
            is WorkoutMessage.Status -> {
                val now = System.currentTimeMillis()
                when (message.status) {
                    0 -> {
                        _state.update { it.copy(workout = it.workout.copy(active = true, paused = false, status = "Workout running on band")) }
                        log("Band workout running")
                    }
                    1 -> {
                        _state.update { it.copy(workout = it.workout.copy(paused = true, status = "Workout paused on band")) }
                        log("Band workout paused")
                    }
                    2 -> {
                        _state.update { it.copy(workout = it.workout.copy(paused = false, status = "Workout running on band")) }
                        log("Band workout resumed")
                    }
                    3 -> {
                        val current = _state.value.workout
                        if (current.active || current.startedAtMs != null) {
                            workoutTracker?.stop()
                            _state.update { state ->
                                state.copy(workout = state.workout.copy(
                                    active = false,
                                    paused = false,
                                    endedAtMs = now,
                                    gpsActive = false,
                                    currentSpeedMs = null,
                                    status = "Workout finished on band",
                                ))
                            }
                            log("Band workout finished (${current.durationS}s, ${current.distanceM}m); syncing files")
                            reconnectHandler.postDelayed({ if (confirmed) syncNow() }, 1_500)
                        }
                    }
                }
            }
            is WorkoutMessage.Stats -> {
                _state.update { state ->
                    val w = state.workout
                    state.copy(workout = w.copy(
                        heartRate = message.heartRate ?: w.heartRate,
                        calories = message.calories ?: w.calories,
                        steps = message.steps ?: w.steps,
                        bandDistanceM = message.distanceM?.takeIf { it > 0 } ?: w.bandDistanceM,
                    ))
                }
                maybeCoach(message.heartRate)
            }
        }
    }

    private fun onWorkoutFix(fix: GpsPoint) {
        val current = _state.value.workout
        if (!current.active || current.paused) return
        if (fix.accuracyM != null && fix.accuracyM > 75f) return
        val last = current.route.lastOrNull()
        var stepDistance = 0.0
        if (last != null) {
            val d = haversineMeters(last.lat, last.lon, fix.lat, fix.lon)
            val dt = (fix.timeMs - last.timeMs).coerceAtLeast(1) / 1000.0
            if (d < 1.5 || d / dt > 45.0) return
            stepDistance = d
        }
        val derivedSpeed = if (last != null) {
            (stepDistance / ((fix.timeMs - last.timeMs).coerceAtLeast(1) / 1000.0)).toFloat()
        } else null
        val speed = fix.speedMs?.takeIf { it > 0.3f } ?: derivedSpeed
        _state.update { state ->
            val w = state.workout
            state.copy(workout = w.copy(
                route = (w.route + fix).takeLast(10_000),
                routeDistanceM = w.routeDistanceM + stepDistance,
                currentSpeedMs = speed,
                gpsAccuracyM = fix.accuracyM,
                gpsActive = true,
                gpsError = null,
            ))
        }
        if (!confirmed) return
        val now = System.currentTimeMillis()
        if (now - lastGpsSentAt < 1_200) return
        lastGpsSentAt = now
        val phoneFix = PhoneFix(
            time = fix.timeMs / 1000,
            lat = fix.lat,
            lon = fix.lon,
            altitudeM = fix.altitudeM,
            speedMs = fix.speedMs,
            bearing = fix.bearingDeg,
            accuracyM = fix.accuracyM,
        )
        sendEncrypted(LiveWorkout.location(phoneFix), "workout location")
    }

    private fun maybeCoach(hr: Int?) {
        val w = _state.value.workout
        if (!w.coachEnabled || !w.active || w.paused || hr == null) return
        val age = profileStore.profile().ageYears
        val maxHr = (220 - age).coerceIn(120, 220)
        val zone = Training.hrZone(hr, maxHr)
        val now = System.currentTimeMillis()
        if (zone != null && zone >= 5 && now - lastCoachAlertAt >= 30_000) {
            sendEncrypted(Vibration.play(listOf(180, 90, 180, 90, 180)), "coach heart rate high", priority = true)
            lastCoachAlertAt = now
            _state.update { it.copy(workout = it.workout.copy(coachMessage = "Heart rate high — ease off")) }
        } else if (zone != null && zone <= 1 && (lastCoachZone ?: 0) >= 3 && now - lastCoachAlertAt >= 60_000 &&
            now - (w.startedAtMs ?: now) >= 180_000
        ) {
            sendEncrypted(Vibration.play(listOf(150, 120, 150)), "coach heart rate low", priority = true)
            lastCoachAlertAt = now
            _state.update { it.copy(workout = it.workout.copy(coachMessage = "Heart rate low — pick up the pace")) }
        }
        lastCoachZone = zone
    }

    @SuppressLint("MissingPermission")
    fun createAlarm(alarm: BandAlarm) {
        sendEncrypted(Alarms.create(alarm), "create alarm", priority = true)
        reconnectHandler.postDelayed({ requestAlarms() }, 900)
    }

    @SuppressLint("MissingPermission")
    fun editAlarm(alarm: BandAlarm) {
        sendEncrypted(Alarms.edit(alarm), "edit alarm", priority = true)
        reconnectHandler.postDelayed({ requestAlarms() }, 900)
    }

    @SuppressLint("MissingPermission")
    fun deleteAlarm(alarm: BandAlarm) {
        val id = alarm.id ?: return
        sendEncrypted(Alarms.delete(listOf(id)), "delete alarm", priority = true)
        reconnectHandler.postDelayed({ requestAlarms() }, 900)
    }

    @SuppressLint("MissingPermission")
    fun setUserProfile(profile: UserProfile) {
        devicePrefs.edit()
            .putBoolean("user_profile_saved", true)
            .putInt("user_height", profile.heightCm)
            .putFloat("user_weight", profile.weightKg)
            .putLong("user_birthday", profile.birthday.toEpochDay())
            .putInt("user_sex", profile.sex)
            .putInt("user_goal_steps", profile.goalSteps)
            .putInt("user_goal_calories", profile.goalCalories)
            .putInt("user_goal_standing", profile.goalStandingHours)
            .putInt("user_goal_moving", profile.goalMovingMinutes)
            .putInt("user_max_hr", profile.maxHeartRateOverride ?: 0)
            .apply()
        sendEncrypted(DeviceSettings.userInfo(profile), "profile and goals", priority = true)
    }

    /** Saved profile and goals are sent again on each connect, as Gadgetbridge does. */
    private fun savedUserProfile(): UserProfile? {
        if (!devicePrefs.getBoolean("user_profile_saved", false)) return null
        val maxHr = devicePrefs.getInt("user_max_hr", 0)
        return runCatching {
            UserProfile(
                heightCm = devicePrefs.getInt("user_height", 170),
                weightKg = devicePrefs.getFloat("user_weight", 65f),
                birthday = LocalDate.ofEpochDay(devicePrefs.getLong("user_birthday", 0L)),
                sex = devicePrefs.getInt("user_sex", 1),
                goalSteps = devicePrefs.getInt("user_goal_steps", 8000),
                goalCalories = devicePrefs.getInt("user_goal_calories", 350),
                goalStandingHours = devicePrefs.getInt("user_goal_standing", 12),
                goalMovingMinutes = devicePrefs.getInt("user_goal_moving", 30),
                maxHeartRateOverride = maxHr.takeIf { it > 0 },
            )
        }.getOrNull()
    }

    @SuppressLint("MissingPermission")
    fun setLanguage(code: String) =
        sendEncrypted(DeviceSettings.language(code), "language $code", priority = true)
    @SuppressLint("MissingPermission") fun setAlarmEnabled(alarm: BandAlarm, enabled: Boolean) =
        sendEncrypted(Alarms.setEnabled(alarm, enabled), "alarm")
    @SuppressLint("MissingPermission") fun requestRaiseToWake() = sendEncrypted(
        DeviceSettings.request(SettingKind.RAISE_TO_WAKE), "raise-to-wake setting",
    )

    @SuppressLint("MissingPermission")
    fun requestSetting(kind: SettingKind) = sendEncrypted(DeviceSettings.request(kind), "read ${kind.name.lowercase()}", priority = true)

    @SuppressLint("MissingPermission")
    fun requestAllSettings() {
        listOf(
            SettingKind.HEART_RATE, SettingKind.SPO2, SettingKind.STRESS, SettingKind.STANDING,
            SettingKind.RAISE_TO_WAKE, SettingKind.SLEEP_MODE, SettingKind.GOAL_ALERT,
            SettingKind.OFF_WRIST_LOCK, SettingKind.ALWAYS_ON_DISPLAY, SettingKind.NIGHT_MODE,
            SettingKind.APP_MENU, SettingKind.WORKOUT_LIST,
        ).forEach { requestSetting(it) }
    }

    private fun writeSetting(kind: SettingKind, raw: ByteArray, label: String) {
        // Keep the base packet current so rapid consecutive switches don't rebuild from stale bytes.
        rawSettings[kind] = raw
        sendEncrypted(DeviceSettings.write(kind, raw), label)
        log("Sent $label (${raw.size} bytes)")
        // Read the setting back shortly after the write so the screen shows what the band stored.
        syncHandler.postDelayed({ if (confirmed) requestSetting(kind) }, SETTING_READBACK_DELAY_MS)
    }

    fun setHeartRate(enabled: Boolean, intervalMinutes: Int, highAlert: Boolean, lowAlert: Boolean) {
        val current = rawSettings[SettingKind.HEART_RATE]?.let { HeartRateSettings.read(it) }
            ?: _state.value.settings.heartRate
            ?: HeartRateSettings.read(byteArrayOf())
        val requested = current.copy(
            enabled = enabled, intervalMinutes = intervalMinutes, highAlert = highAlert, lowAlert = lowAlert,
        )
        val raw = rawSettings[SettingKind.HEART_RATE] ?: run {
            pendingHeartRate = requested
            requestSetting(SettingKind.HEART_RATE)
            return
        }
        val updated = requested.applyTo(raw)
        writeSetting(SettingKind.HEART_RATE, updated, "heart-rate setting")
        _state.update { it.copy(settings = it.settings.copy(heartRate = HeartRateSettings.read(updated))) }
        log("Heart rate: ${if (enabled) "on" else "off"}, every ${if (intervalMinutes == 0) "smart" else "$intervalMinutes min"}")
    }

    private var manualHrResult: Int? = null
    private val manualHrFinish = Runnable {
        if (!_state.value.measuringHr) return@Runnable
        val hr = manualHrResult
        sendEncrypted(ActivitySync.realtime(false), "stop heart-rate measurement")
        manualHrResult = null
        _state.update { it.copy(measuringHr = false) }
        if (hr != null) {
            val entry = ManualEntry(System.currentTimeMillis() / 1000, "HEART_RATE", hr)
            val updated = _state.value.health.let { h ->
                h.copy(manual = (h.manual + entry).sortedByDescending { it.time }.take(300))
            }
            _state.update { it.copy(health = updated) }
            healthStore.save(updated)
            log("Heart-rate reading saved: $hr bpm")
        } else {
            log("No heart-rate reading. Keep the band on your wrist and still during the check.")
        }
    }
    private val manualHrStart = Runnable {
        if (!_state.value.measuringHr) return@Runnable
        sendEncrypted(ActivitySync.realtime(true), "measure heart rate")
    }

    /** Starts one heart-rate reading on the band through the live-stats stream (8/45). */
    fun measureHeartRateNow() {
        if (!confirmed) { log("Connect the band before measuring"); return }
        if (_state.value.measuringHr) return
        manualHrResult = null
        _state.update { it.copy(measuringHr = true) }
        // Stop the live stream first so the band starts a fresh one-shot pulse check.
        sendEncrypted(ActivitySync.realtime(false), "reset live stats")
        syncHandler.removeCallbacks(manualHrStart)
        syncHandler.postDelayed(manualHrStart, 350)
        syncHandler.removeCallbacks(manualHrFinish)
        syncHandler.postDelayed(manualHrFinish, 45_000)
        log("Sent heart-rate measuring request to the band. Keep the band snug on your wrist.")
    }

    fun setSleepTracking(advanced: Boolean?, breathingQuality: Boolean?, respiratoryRate: Boolean?) {
        val current = _state.value.settings.sleepTracking ?: savedSleepTracking() ?: SleepTrackingSettings(null, null, null)
        val desired = SleepTrackingSettings(
            advanced ?: current.advanced,
            breathingQuality ?: current.breathingQuality,
            respiratoryRate ?: current.respiratoryRate,
        )
        saveSleepTracking(desired)
        val raw = rawSettings[SettingKind.HEART_RATE] ?: run {
            pendingSleepTracking = desired
            _state.update { it.copy(settings = it.settings.copy(sleepTracking = desired)) }
            requestSetting(SettingKind.HEART_RATE)
            return
        }
        val updated = desired.applyTo(raw)
        writeSetting(SettingKind.HEART_RATE, updated, "sleep tracking")
        val parsed = SleepTrackingSettings.read(updated)
        saveSleepTracking(parsed)
        _state.update { it.copy(settings = it.settings.copy(sleepTracking = parsed)) }
    }

    fun setSpo2(mode: Int, lowAlert: Boolean) {
        val raw = rawSettings[SettingKind.SPO2] ?: run { requestSetting(SettingKind.SPO2); return }
        val updated = SpO2Settings.read(raw).copy(mode = mode, lowAlert = lowAlert).applyTo(raw)
        writeSetting(SettingKind.SPO2, updated, "blood-oxygen setting")
        _state.update { it.copy(settings = it.settings.copy(spo2 = SpO2Settings.read(updated))) }
    }

    fun setStress(allDay: Boolean, relaxReminder: Boolean) {
        val raw = rawSettings[SettingKind.STRESS] ?: run { requestSetting(SettingKind.STRESS); return }
        val updated = StressSettings.read(raw).copy(allDay = allDay, relaxReminder = relaxReminder).applyTo(raw)
        writeSetting(SettingKind.STRESS, updated, "stress setting")
        _state.update { it.copy(settings = it.settings.copy(stress = StressSettings.read(updated))) }
    }

    fun setStanding(enabled: Boolean) {
        val raw = rawSettings[SettingKind.STANDING] ?: run { requestSetting(SettingKind.STANDING); return }
        val updated = StandingSettings.read(raw).copy(enabled = enabled).applyTo(raw)
        writeSetting(SettingKind.STANDING, updated, "standing reminder")
        _state.update { it.copy(settings = it.settings.copy(standing = StandingSettings.read(updated))) }
    }

    fun setGoalAlert(enabled: Boolean) {
        val raw = rawSettings[SettingKind.GOAL_ALERT] ?: run { requestSetting(SettingKind.GOAL_ALERT); return }
        val updated = GoalAlertSettings(enabled).applyTo(raw)
        writeSetting(SettingKind.GOAL_ALERT, updated, "goal alert")
        _state.update { it.copy(settings = it.settings.copy(goalAlert = GoalAlertSettings.read(updated))) }
    }

    fun setOffWristLock(enabled: Boolean) {
        val raw = rawSettings[SettingKind.OFF_WRIST_LOCK] ?: run { requestSetting(SettingKind.OFF_WRIST_LOCK); return }
        val updated = OffWristLock.read(raw).withEnabled(enabled)
        writeSetting(SettingKind.OFF_WRIST_LOCK, updated, "off-wrist lock")
        _state.update { it.copy(settings = it.settings.copy(offWristLock = OffWristLock.read(updated))) }
    }

    fun setNightMode(mode: Int) {
        val raw = rawSettings[SettingKind.NIGHT_MODE] ?: run { requestSetting(SettingKind.NIGHT_MODE); return }
        val updated = NightModeSettings.read(raw).copy(mode = mode).applyTo(raw)
        writeSetting(SettingKind.NIGHT_MODE, updated, "night mode")
        _state.update { it.copy(settings = it.settings.copy(nightMode = NightModeSettings.read(updated))) }
    }

    fun setAodMode(mode: Int) {
        val raw = rawSettings[SettingKind.ALWAYS_ON_DISPLAY] ?: run { requestSetting(SettingKind.ALWAYS_ON_DISPLAY); return }
        val updated = AodSettings.read(raw).copy(mode = mode).applyTo(raw)
        writeSetting(SettingKind.ALWAYS_ON_DISPLAY, updated, "always-on display")
        _state.update { it.copy(settings = it.settings.copy(aod = AodSettings.read(updated))) }
    }

    fun setWorkoutShown(code: Int, shown: Boolean) {
        val raw = rawSettings[SettingKind.WORKOUT_LIST] ?: run { requestSetting(SettingKind.WORKOUT_LIST); return }
        val list = club.touchtech.openmemeband.protocol.features.WorkoutList.read(raw)
        val item = list.items.firstOrNull { it.code == code } ?: return
        if (!shown && !list.canHide(item)) return
        val current = list.items.filter { it.shown }.map { it.index }
        val next = if (shown) current + item.index else current - item.index
        if (next.isEmpty()) return
        val ordered = list.items.map { it.index }.filter { it in next }
        val updated = list.applyTo(raw, ordered)
        rawSettings[SettingKind.WORKOUT_LIST] = updated
        writeSetting(SettingKind.WORKOUT_LIST, updated, "workout list")
        _state.update { it.copy(settings = it.settings.copy(workouts = club.touchtech.openmemeband.protocol.features.WorkoutList.read(updated))) }
    }

    fun setAppHidden(index: Int, hidden: Boolean) {
        val raw = rawSettings[SettingKind.APP_MENU] ?: run { requestSetting(SettingKind.APP_MENU); return }
        val menu = club.touchtech.openmemeband.protocol.features.BandMenu.read(raw)
        val item = menu.items.getOrNull(index) ?: return
        val place = if (hidden) club.touchtech.openmemeband.protocol.features.BandMenu.Place.HIDDEN
        else if (menu.placeOf(item) == club.touchtech.openmemeband.protocol.features.BandMenu.Place.HIDDEN) club.touchtech.openmemeband.protocol.features.BandMenu.Place.MAIN
        else menu.placeOf(item)
        if (!menu.allows(item, place)) return
        val arrangement = menu.items.map { it.index to (if (it.index == index) place else menu.placeOf(it)) }
        val updated = menu.applyTo(raw, arrangement)
        rawSettings[SettingKind.APP_MENU] = updated
        writeSetting(SettingKind.APP_MENU, updated, "app menu")
        _state.update { it.copy(settings = it.settings.copy(menu = club.touchtech.openmemeband.protocol.features.BandMenu.read(updated))) }
    }

    fun setSleepMode(enabled: Boolean) {
        val raw = rawSettings[SettingKind.SLEEP_MODE] ?: run { requestSetting(SettingKind.SLEEP_MODE); return }
        val updated = SleepModeSettings.read(raw).copy(enabled = enabled).applyTo(raw)
        writeSetting(SettingKind.SLEEP_MODE, updated, "sleep mode")
        _state.update { it.copy(settings = it.settings.copy(sleepMode = SleepModeSettings.read(updated))) }
    }
    @SuppressLint("MissingPermission") fun syncNow() {
        if (!confirmed) { log("Connect first to sync health data"); return }
        startHealthSync()
    }
    @SuppressLint("MissingPermission") fun setRaiseToWake(enabled: Boolean) {
        val raw = rawSettings[SettingKind.RAISE_TO_WAKE]
        if (raw == null) { requestRaiseToWake(); return }
        val current = RaiseToWakeSettings.read(raw)
        val updated = current.copy(mode = if (enabled) current.mode.takeUnless { it == 2 } ?: 0 else 2).applyTo(raw)
        sendEncrypted(DeviceSettings.write(SettingKind.RAISE_TO_WAKE, updated), "raise-to-wake setting")
        _state.update {
            it.copy(
                raiseToWakeEnabled = enabled,
                settings = it.settings.copy(raiseToWake = RaiseToWakeSettings.read(updated)),
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun sendEncrypted(command: ByteArray, label: String, priority: Boolean = false) {
        synchronized(encryptedSendLock) {
            if (gatt == null) { log("Not connected"); return }
            if (writeChar == null && cmdChar == null) { log("No command characteristic"); return }
            val cr = crypto ?: run { log("Not authenticated yet"); return }
            val counter = encCounter++
            val encryptedPayload = cr.encrypt(command, counter)
            val pkt = v1Single(encryptedPayload, encrypted = true, counter = counter)
            val pending = PendingWrite(pkt, label, expectAck = true)
            synchronized(writeLock) {
            // Commands already carry the encryption counter; do not overtake an earlier packet.
            writeQueue.addLast(pending)
            pumpWriteQueue()
            }
        }
    }

    private val callback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            if (gatt !== g) return
            connectHandler.removeCallbacks(connectTimeout)
            if (status != BluetoothGatt.GATT_SUCCESS) {
                log("Bluetooth link failed (status=$status)")
                gatt = null
                session = null; crypto = null; confirmed = false
                clearWriteQueue()
                resetHealthSync()
                runCatching { g.close() }
                _state.update { it.copy(busy = false, batteryCharging = null) }
                scheduleReconnect()
                return
            }
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                log("GATT connected, discovering services...")
                phase("Discovering")
                if (!g.discoverServices()) {
                    log("Service discovery could not start")
                    gatt = null
                    runCatching { g.close() }
                    _state.update { it.copy(busy = false) }
                    scheduleReconnect()
                }
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                log("GATT disconnected")
                FindPhoneAlert.stop(context)
                phase("Disconnected")
                _state.update { it.copy(busy = false, batteryCharging = null) }
                session = null
                crypto = null
                confirmed = false
                clearWriteQueue()
                resetHealthSync()
                gatt = null
                runCatching { g.close() }
                scheduleReconnect()
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            if (gatt !== g) return
            if (status != BluetoothGatt.GATT_SUCCESS) {
                log("Service discovery failed (status=$status)")
                gatt = null
                runCatching { g.close() }
                _state.update { it.copy(busy = false) }
                scheduleReconnect()
                return
            }
            val service = g.getService(FE95) ?: run {
                keepConnecting = false
                log("FE95 service not found on this device")
                phase("Service missing")
                _state.update { it.copy(busy = false) }
                return
            }
            val chars = service.characteristics.associateBy { it.uuid }
            cmdChar = chars[CMD_READ] ?: chars[CMD_WRITE]
            writeChar = chars[CMD_WRITE] ?: chars[CMD_READ]
            notifyQueue.clear()
            ALL_NOTIFY.mapNotNull { uuid -> chars[uuid] }
                .filter { characteristic ->
                    val notifyProperties = BluetoothGattCharacteristic.PROPERTY_NOTIFY or BluetoothGattCharacteristic.PROPERTY_INDICATE
                    (characteristic.properties and notifyProperties) != 0 && characteristic.getDescriptor(CCCD) != null
                }
                .forEach { notifyQueue.addLast(it.uuid) }
            log("Notification channels: ${notifyQueue.size}")
            if (notifyQueue.isEmpty()) { keepConnecting = false; log("No notify characteristics found"); phase("No notify"); _state.update { it.copy(busy = false) }; return }
            phase("Subscribing"); enableNextNotify(g)
        }

        @SuppressLint("MissingPermission")
        override fun onDescriptorWrite(g: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            if (gatt !== g) return
            if (status != BluetoothGatt.GATT_SUCCESS) { failGattAttempt(g, "Notification setup failed ($status)"); return }
            enableNextNotify(g)
        }
        override fun onCharacteristicChanged(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            if (gatt !== g) return
            handleNotification(characteristic.uuid, characteristic.value ?: return)
        }
        @Deprecated("Deprecated in Java")
        override fun onCharacteristicChanged(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray) {
            if (gatt !== g) return
            handleNotification(characteristic.uuid, value)
        }

        @SuppressLint("MissingPermission")
        override fun onCharacteristicWrite(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic, status: Int) {
            if (gatt !== g) return
            if (status != BluetoothGatt.GATT_SUCCESS) log("BLE write failed ($status)")
            // Release the queue on the local write callback, but give the band a short moment to
            // send its 00 00 03 00 ack first. Waiting only for the ack stalled on commands the band
            // does not acknowledge (sign-in, settings, chunk replies).
            if (characteristic.uuid == ACTIVITY_CHAR) {
                finishWrite(g)
            } else {
                val written = inFlightPending
                reconnectHandler.postDelayed({
                    if (written == null || inFlightPending === written) finishWrite(g)
                }, WRITE_ACK_GRACE_MS)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun enableNextNotify(g: BluetoothGatt) {
        if (gatt !== g) return
        val next = notifyQueue.removeFirstOrNull() ?: run { startAuth(); return }
        val c = g.getService(FE95)?.getCharacteristic(next)
            ?: run { failGattAttempt(g, "Notification channel disappeared"); return }
        if (!g.setCharacteristicNotification(c, true)) {
            failGattAttempt(g, "Couldn't enable notifications on ${next.toString().substring(4, 8)}")
            return
        }
        val cccd = c.getDescriptor(CCCD)
            ?: run { failGattAttempt(g, "Notification descriptor missing"); return }
        val queued = if (Build.VERSION.SDK_INT >= 33) {
            g.writeDescriptor(cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE) == android.bluetooth.BluetoothStatusCodes.SUCCESS
        } else {
            @Suppress("DEPRECATION")
            run { cccd.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE; g.writeDescriptor(cccd) }
        }
        if (!queued) failGattAttempt(g, "Couldn't queue notification setup")
    }

    @SuppressLint("MissingPermission")
    private fun failGattAttempt(g: BluetoothGatt, reason: String) {
        if (gatt !== g) return
        log(reason)
        gatt = null
        cmdChar = null
        writeChar = null
        notifyQueue.clear()
        session = null
        crypto = null
        confirmed = false
        clearWriteQueue()
        resetHealthSync()
        _state.update { it.copy(busy = false) }
        runCatching { g.disconnect() }
        runCatching { g.close() }
        scheduleReconnect()
    }

    @SuppressLint("MissingPermission")
    private fun startAuth() {
        val g = gatt ?: return
        if (gatt !== g) return
        val c = writeChar ?: cmdChar ?: run { log("No write char"); return }
        authKey ?: run { log("No auth key"); return }
        phoneNonce = ByteArray(SessionKeys.NONCE_SIZE).also(SecureRandom()::nextBytes)
        val pkt = v1Single(Messages.appVerify(phoneNonce), encrypted = false, counter = 0)
        c.writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
        c.value = pkt
        phase("Authenticating"); log("-> appVerify (${pkt.size}b)")
        if (!g.writeCharacteristic(c)) { log("appVerify write failed"); phase("Write failed") }
    }

    @SuppressLint("MissingPermission")
    private fun pumpWriteQueue() {
        synchronized(writeLock) {
            val g = gatt ?: return
            if (writeInFlight) return
            val pending = writeQueue.removeFirstOrNull() ?: return
            val c = pending.characteristic?.let { g.getService(FE95)?.getCharacteristic(it) }
                ?: writeChar ?: cmdChar ?: run { log("No command characteristic"); return }
            c.writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
            c.value = pending.payload
            if (!g.writeCharacteristic(c)) {
                log("-> ${pending.label} (${pending.payload.size}b) FAILED")
                writeQueue.addFirst(pending)
                Handler(Looper.getMainLooper()).postDelayed({ pumpWriteQueue() }, WRITE_RETRY_DELAY_MS)
                return
            }
            _state.update { it.copy(lastAction = pending.label) }
            if (pending.expectAck) log("-> ${pending.label} (${pending.payload.size}b) sent")
            if (!pending.expectAck) {
                // Protocol acks and chunk replies do not get an ack from the band.
                reconnectHandler.post { pumpWriteQueue() }
                return
            }
            writeInFlight = true
            inFlightPending = pending
            reconnectHandler.removeCallbacks(writeTimeout)
            reconnectHandler.postDelayed(writeTimeout, WRITE_CALLBACK_TIMEOUT_MS)
        }
    }

    private fun finishWrite(g: BluetoothGatt?) {
        synchronized(writeLock) {
            reconnectHandler.removeCallbacks(writeTimeout)
            if (g != null && gatt !== g) return
            if (!writeInFlight) return
            writeInFlight = false
            inFlightPending = null
            pumpWriteQueue()
        }
    }

    private fun clearWriteQueue() {
        synchronized(writeLock) {
            reconnectHandler.removeCallbacks(writeTimeout)
            writeQueue.clear()
            writeInFlight = false
            inFlightPending = null
        }
    }

    private fun enqueueAck(uuid: UUID) {
        synchronized(writeLock) {
            writeQueue.addFirst(PendingWrite(V1_ACK, "ack", uuid, expectAck = false))
            pumpWriteQueue()
        }
    }

    private fun handleNotification(uuid: UUID, value: ByteArray) {
        val tag = uuid.toString().substring(4, 8)
        when (val frame = parseV1BleFrame(value)) {
            null -> { log("<- $tag malformed frame (${value.size} bytes)"); return }
            is V1BleFrame.Slice -> {
                val receiver = chunkReceivers[uuid]
                if (receiver == null) {
                    log("<- $tag chunk slice ${frame.index} without a start frame")
                    return
                }
                val done = receiver.slice(frame.index, frame.data)
                if (done == null) return
                log("Chunked message complete on $tag (${done.size} bytes)")
                enqueueControl(uuid, V1_CHUNK_DONE)
                handleIncomingPayload(uuid, done, receiver.encrypted)
                return
            }
            is V1BleFrame.Control -> when (frame.type) {
                0 -> {
                    // Chunked start: [00 00 00 enc n u16]. Reply that we are ready.
                    if (frame.body.size < 3) return
                    val enc = frame.body[0].toInt() == 1
                    val total = (frame.body[1].toInt() and 0xFF) or ((frame.body[2].toInt() and 0xFF) shl 8)
                    chunkReceivers.getOrPut(uuid) { V1ChunkReceiver() }.start(enc, total)
                    log("Chunked message start on $tag: $total slices (${if (enc) "encrypted" else "plain"})")
                    enqueueControl(uuid, V1_CHUNK_READY)
                }
                1 -> Unit // chunked-message acknowledgement from the band
                2 -> {
                    // Single-write message: [00 00 02 enc payload]. Incoming frames carry no counter.
                    log("<- $tag (${value.size} bytes)")
                    if (frame.body.isEmpty()) return
                    val enc = frame.body[0].toInt() and 0xFF
                    if (enc == 1 || enc == 2) enqueueAck(uuid)
                    handleIncomingPayload(uuid, frame.body.copyOfRange(1, frame.body.size), enc == 1)
                }
                3 -> {
                    // The band accepted our last write. Release the queue now instead of waiting for the timeout.
                    val label = synchronized(writeLock) { inFlightPending?.label }
                    if (label != null) log("Band acknowledged: $label")
                    finishWrite(gatt)
                }
                else -> log("<- $tag unknown control type ${frame.type}")
            }
        }
    }

    private fun handleIncomingPayload(uuid: UUID, payloadBytes: ByteArray, encrypted: Boolean) {
        val payload = if (encrypted) {
            val cr = crypto ?: return
            runCatching { cr.decrypt(payloadBytes) }.getOrElse {
                // Before the login completes the band can still send encrypted frames under the
                // previous session's keys; they cannot be decrypted and are acknowledged and dropped.
                if (confirmed) logDecryptFailure(uuid, payloadBytes, it)
                return
            }
        } else payloadBytes
        if (uuid == ACTIVITY_CHAR) {
            handleActivityChunk(payload)
            return
        }
        val cmd = runCatching { Command.parse(payload) }.getOrElse { log("Parse failed: ${it.message}"); return }
        handleCommand(cmd, payload)
    }

    private var lastDecryptFailKey: String? = null
    private var lastDecryptFailAt = 0L
    private var decryptFailRepeats = 0

    private fun logDecryptFailure(uuid: UUID, payloadBytes: ByteArray, error: Throwable) {
        val tag = uuid.toString().substring(4, 8)
        val key = tag + ":" + payloadBytes.size + ":" + hex(payloadBytes).take(48)
        val now = System.currentTimeMillis()
        if (key == lastDecryptFailKey) {
            decryptFailRepeats++
            if (now - lastDecryptFailAt >= 30_000L) {
                lastDecryptFailAt = now
                log("Decrypt failed on $tag (${payloadBytes.size}b, repeated ${decryptFailRepeats}x): ${error.message}")
                decryptFailRepeats = 0
            }
        } else {
            lastDecryptFailKey = key
            lastDecryptFailAt = now
            decryptFailRepeats = 1
            log("Decrypt failed on $tag (${payloadBytes.size}b, frame=${hex(payloadBytes).take(384)}): ${error.message}")
        }
    }

    private fun enqueueControl(uuid: UUID, frame: ByteArray) {
        synchronized(writeLock) {
            writeQueue.addFirst(PendingWrite(frame, "control", uuid, expectAck = false))
            pumpWriteQueue()
        }
    }

    private fun handleActivityChunk(body: ByteArray) {
        when (val result = activityAssembler.feed(body)) {
            is ActivityFileAssembler.Result.Progress -> armFileTimeout()
            is ActivityFileAssembler.Result.Error -> {
                log("Activity file error (${currentFile?.kind?.label ?: "unknown"}): ${result.reason}")
                syncHandler.removeCallbacks(fileTimeout)
                currentFile = null
                startNextFile()
            }
            is ActivityFileAssembler.Result.Complete -> onActivityFile(result.file)
        }
    }

    private fun onActivityFile(file: ActivityFile) {
        syncHandler.removeCallbacks(fileTimeout)
        currentFile = null
        val updated = runCatching { applyActivityFile(_state.value.health, file) }.getOrElse {
            log("Could not read ${file.id.kind.label}: ${it.message}")
            _state.value.health
        }
        _state.update { it.copy(health = updated) }
        healthStore.save(updated) { error ->
            if (error != null) log("Health history save failed: ${error.message ?: error.javaClass.simpleName}")
        }
        fetchedFiles++
        log("Synced ${file.id.kind.label} (${file.raw.size} bytes)")
        if (file.id.kind == ActivityKind.MANUAL_SAMPLES) {
            log("Manual readings stored: ${updated.manual.size} (SpO2: ${updated.manual.count { it.kind == "SPO2" }})")
        }
        if (file.id.kind == ActivityKind.DAILY_SUMMARY) {
            val latest = updated.days.values.maxByOrNull { it.date }
            log("Daily summary SpO2: ${latest?.avgSpo2 ?: "none"}")
        }
        if (file.id.kind == ActivityKind.SLEEP_DETAILS || file.id.kind == ActivityKind.SLEEP_STAGES) {
            val parsed = runCatching { SleepParsers.parse(file) }.getOrNull()
            log("Sleep file subtype ${file.id.subtype} v${file.id.version}, CRC ${if (file.crcOk) "ok" else "bad"}: ${parsed?.value?.size ?: 0} session(s)")
            if (parsed == null) {
                log("Sleep parser: unsupported subtype/version or layout")
            } else {
                parsed.census?.let { log(it.take(400)) }
                if (parsed.notes.isNotEmpty()) log("Sleep parser notes: " + parsed.notes.joinToString(" | ").take(420))
                parsed.value.forEach { s ->
                    log(
                        "Sleep session ${s.start}..${s.end} src=${s.source}${if (s.nap) " nap" else ""}: " +
                            "asleep=${s.sleepMin ?: "–"} deep=${s.deepMin ?: "–"} light=${s.lightMin ?: "–"} " +
                            "rem=${s.remMin ?: "–"} awake=${s.awakeMin ?: "–"} segments=${s.segments.size} score=${s.score ?: "–"}"
                    )
                }
            }
            val latest = updated.sleep.maxByOrNull { it.end }
            log("Sleep SpO2: ${latest?.avgSpo2 ?: "none"}")
            if (latest == null) {
                log("Sleep totals: no stored sleep session")
            } else {
                log(
                    "Sleep totals: asleep=${latest.asleepMin} min, deep=${latest.minutes(SleepStage.DEEP)}, " +
                        "light=${latest.minutes(SleepStage.LIGHT)}, rem=${latest.minutes(SleepStage.REM)}, " +
                        "awake=${latest.minutes(SleepStage.AWAKE)}, stages=${if (latest.hasSleepStages) "yes" else "no"}"
                )
            }
        }
        startNextFile()
    }

    private fun startHealthSync() {
        if (!confirmed) return
        syncHandler.removeCallbacks(fileTimeout)
        fileQueue.clear()
        currentFile = null
        currentFileRetried = false
        todayIds = emptyList()
        pastIds = emptyList()
        fetchedFiles = 0
        activityAssembler.reset()
        syncStage = 1
        _state.update { it.copy(syncing = true, syncProgress = "Listing files…") }
        log("Health sync: asking the band for its files")
        syncHandler.postDelayed(listTimeout, LIST_TIMEOUT_MS)
        sendEncrypted(ActivitySync.todayIds(false), "today file list")
    }

    private fun handleActivityFileIds(incoming: Incoming.ActivityFileIds) {
        if (incoming.today) {
            todayIds = incoming.ids.orEmpty()
            log("Today files: ${todayIds.size}")
            if (syncStage == 1) {
                syncStage = 2
                syncHandler.removeCallbacks(listTimeout)
                syncHandler.postDelayed(listTimeout, LIST_TIMEOUT_MS)
                sendEncrypted(ActivitySync.pastIds(), "past file list")
            }
        } else {
            pastIds = incoming.ids.orEmpty()
            log("Past files: ${pastIds.size}")
            if (syncStage == 2) {
                syncHandler.removeCallbacks(listTimeout)
                planHealthSync()
            }
        }
    }

    private fun planHealthSync() {
        syncStage = 3
        val allowed = setOf(
            ActivityKind.DAILY_DETAILS, ActivityKind.DAILY_SUMMARY, ActivityKind.MANUAL_SAMPLES,
            ActivityKind.SLEEP_DETAILS, ActivityKind.SLEEP_STAGES, ActivityKind.WORKOUT_SUMMARY,
        )
        val today = LocalDate.now()
        val yesterday = today.minusDays(1)
        val stored = _state.value.health.storedFiles
        val all = (todayIds + pastIds)
            .filter { it.kind in allowed }
            .distinctBy { it.key() }
        // The band updates files in place: today's minute data and manual SpO2 checks, and last
        // night's sleep file (dated the sleep day, usually yesterday) gets night SpO2/HR later.
        // Their file timestamp can be earlier than the phone's local midnight when the band stores
        // it in another timezone, so compare file dates. The latest manual file is always re-read.
        val latestManualKey = all.filter { it.kind == ActivityKind.MANUAL_SAMPLES }
            .maxByOrNull { it.timestamp }?.key()
        val latestSleepKey = all.filter { it.kind == ActivityKind.SLEEP_DETAILS || it.kind == ActivityKind.SLEEP_STAGES }
            .maxByOrNull { it.timestamp }?.key()
        val toFetch = all
            .filter { id ->
                if (id.key() !in stored) return@filter true
                if (id.key() == latestManualKey || id.key() == latestSleepKey) return@filter true
                val fileDate = java.time.Instant.ofEpochSecond(id.timestamp)
                    .atOffset(java.time.ZoneOffset.ofTotalSeconds(id.zoneOffsetSeconds))
                    .toLocalDate()
                fileDate == today || fileDate == yesterday
            }
            .sortedWith(compareByDescending<ActivityFileId> { it.timestamp }.thenBy { if (it.detailType == 1) 0 else 1 })
            .take(400)
        fileQueue.addAll(toFetch)
        log("Health sync: ${toFetch.size} of ${all.size} files to fetch (listed ${todayIds.size + pastIds.size})")
        if (fileQueue.isEmpty()) finishHealthSync() else startNextFile()
    }

    private fun startNextFile() {
        syncHandler.removeCallbacks(fileTimeout)
        val next = fileQueue.removeFirstOrNull()
        if (next == null) { finishHealthSync(); return }
        currentFile = next
        currentFileRetried = false
        _state.update { it.copy(syncing = true, syncProgress = "Syncing ${fetchedFiles + 1}/${fetchedFiles + fileQueue.size + 1}") }
        sendEncrypted(ActivitySync.request(listOf(next)), "file ${next.kind.label}")
        armFileTimeout()
    }

    private fun armFileTimeout() {
        syncHandler.removeCallbacks(fileTimeout)
        syncHandler.postDelayed(fileTimeout, FILE_TIMEOUT_MS)
    }

    private fun onFileTimeout() {
        val file = currentFile ?: return
        if (!currentFileRetried) {
            currentFileRetried = true
            log("No reply for ${file.kind.label}; asking again")
            sendEncrypted(ActivitySync.request(listOf(file)), "file ${file.kind.label}")
            armFileTimeout()
        } else {
            log("Skipping ${file.kind.label}: the band did not answer")
            currentFile = null
            startNextFile()
        }
    }

    private fun finishHealthSync() {
        syncStage = 0
        currentFile = null
        syncHandler.removeCallbacks(fileTimeout)
        syncHandler.removeCallbacks(listTimeout)
        val updated = _state.value.health.copy(lastSync = System.currentTimeMillis())
        _state.update { it.copy(health = updated, syncing = false, syncProgress = "") }
        healthStore.save(updated) { error ->
            if (error != null) log("Health history save failed: ${error.message ?: error.javaClass.simpleName}")
        }
        log("Health sync complete ($fetchedFiles files)")
        runCatching {
            com.redmibandpro.apple.data.Notifications.showMorningBriefing(context, updated)
            com.redmibandpro.apple.data.Notifications.notifySmartAlerts(context, updated)
        }
        sendEncrypted(ActivitySync.realtime(true), "live stats")
    }

    private fun resetHealthSync() {
        syncHandler.removeCallbacks(fileTimeout)
        syncHandler.removeCallbacks(listTimeout)
        fileQueue.clear()
        currentFile = null
        currentFileRetried = false
        syncStage = 0
        todayIds = emptyList()
        pastIds = emptyList()
        fetchedFiles = 0
        activityAssembler.reset()
        chunkReceivers.clear()
        _state.update { it.copy(syncing = false, syncProgress = "", live = null) }
    }

    @SuppressLint("MissingPermission")
    private fun handleCommand(cmd: Command, payload: ByteArray) {
        when (val incoming = Incoming.parse(cmd.type, cmd.subtype, payload)) {
            is Incoming.Setting -> {
                var raw = incoming.raw
                rawSettings[incoming.kind] = raw
                val s = _state.value.settings
                val updated = when (incoming.kind) {
                    SettingKind.HEART_RATE -> {
                        pendingHeartRate?.let { requested ->
                            raw = requested.applyTo(raw)
                            pendingHeartRate = null
                            writeSetting(SettingKind.HEART_RATE, raw, "heart-rate setting")
                        }
                        pendingSleepTracking?.let { requested ->
                            raw = requested.applyTo(raw)
                            pendingSleepTracking = null
                            writeSetting(SettingKind.HEART_RATE, raw, "sleep tracking")
                            saveSleepTracking(SleepTrackingSettings.read(raw))
                        }
                        val newHr = HeartRateSettings.read(raw)
                        val newSleep = SleepTrackingSettings.read(raw)
                        if (newSleep.anyOffered) saveSleepTracking(newSleep)
                        s.copy(
                            heartRate = newHr,
                            sleepTracking = if (newSleep.anyOffered) newSleep else (s.sleepTracking ?: savedSleepTracking() ?: newSleep),
                        )
                    }
                    SettingKind.SPO2 -> s.copy(spo2 = SpO2Settings.read(raw))
                    SettingKind.STRESS -> s.copy(stress = StressSettings.read(raw))
                    SettingKind.STANDING -> s.copy(standing = StandingSettings.read(raw))
                    SettingKind.RAISE_TO_WAKE -> s.copy(raiseToWake = RaiseToWakeSettings.read(raw))
                    SettingKind.SLEEP_MODE -> s.copy(sleepMode = SleepModeSettings.read(raw))
                    SettingKind.GOAL_ALERT -> s.copy(goalAlert = GoalAlertSettings.read(raw))
                    SettingKind.OFF_WRIST_LOCK -> s.copy(offWristLock = OffWristLock.read(raw))
                    SettingKind.ALWAYS_ON_DISPLAY -> s.copy(aod = AodSettings.read(raw))
                    SettingKind.NIGHT_MODE -> s.copy(nightMode = NightModeSettings.read(raw))
                    SettingKind.APP_MENU -> s.copy(menu = runCatching { club.touchtech.openmemeband.protocol.features.BandMenu.read(raw) }.getOrNull())
                    SettingKind.WORKOUT_LIST -> s.copy(workouts = runCatching { club.touchtech.openmemeband.protocol.features.WorkoutList.read(raw) }.getOrNull())
                    else -> s
                }
                _state.update {
                    it.copy(
                        settings = updated,
                        raiseToWakeEnabled = updated.raiseToWake?.let { r -> r.mode != 2 },
                    )
                }
                log("Loaded ${incoming.kind.name.lowercase().replace('_', ' ')} setting")
                if (incoming.kind == SettingKind.HEART_RATE) {
                    val hr = HeartRateSettings.read(raw)
                    log("Band heart rate: ${if (hr.enabled) "on" else "off"}, every ${if (hr.intervalMinutes == 0) "smart" else "${hr.intervalMinutes} min"}")
                }
                return
            }
            is Incoming.Ack -> {
                val kind = SettingKind.forSet(incoming.type, incoming.subtype)
                if (kind != null && incoming.status != null) {
                    if (incoming.status != 0) {
                        log("Band rejected ${kind.name.lowercase().replace('_', ' ')} write (status ${incoming.status})")
                        if (confirmed) requestSetting(kind)
                    } else {
                        log("Band accepted ${kind.name.lowercase().replace('_', ' ')} write")
                    }
                }
                if (incoming.type == ActivitySync.TYPE &&
                    (incoming.subtype == ActivitySync.SUB_REALTIME_START || incoming.subtype == ActivitySync.SUB_REALTIME_STOP)
                ) {
                    log(if (incoming.status == 0) "Band accepted live-stats request" else "Band refused live-stats request (status ${incoming.status})")
                }
                return
            }
            is Incoming.AlarmList -> {
                _state.update { it.copy(alarms = incoming.alarms) }
                log("Loaded ${incoming.alarms.size} alarms from band")
                return
            }
            is Incoming.FaceList -> {
                _state.update { it.copy(watchFaces = incoming.faces) }
                log("Loaded ${incoming.faces.size} watch faces")
                return
            }
            is Incoming.FaceAnswer -> {
                log("Watch-face ${if (incoming.ok) "command accepted" else "command rejected"}")
                reconnectHandler.postDelayed({ if (confirmed) requestWatchFaces() }, 700)
                return
            }
            is Incoming.DismissedOnBand -> {
                BandNotificationListener.dismissOnPhone(incoming.refs)
                return
            }
            is Incoming.MusicRequest -> {
                BandNotificationListener.sendMusicInfo()
                return
            }
            is Incoming.WeatherRequest -> {
                replyWeather(incoming.location)
                return
            }
            is Incoming.MediaButton -> {
                BandNotificationListener.sendMediaButton(incoming.key, incoming.volume)
                return
            }
            is Incoming.OpenOnPhone -> {
                runCatching {
                    val intent = context.packageManager.getLaunchIntentForPackage(incoming.ref.packageName)
                    intent?.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)?.let(context::startActivity)
                }
                return
            }
            is Incoming.BandFound -> { log("Band confirmed find request"); return }
            is Incoming.FindPhone -> {
                if (incoming.start) {
                    log("Band requested Find phone")
                    FindPhoneAlert.start(context, ::stopFindPhone)
                } else {
                    log("Band stopped Find phone")
                    FindPhoneAlert.stop(context)
                }
                return
            }
            is Incoming.WearingMode -> {
                log("Wear style: ${when (incoming.mode) { 0 -> "wrist band"; 1 -> "clip / pebble"; 2 -> "necklace"; else -> "mode ${incoming.mode}" }}")
                return
            }
            is Incoming.ActivityFileIds -> { handleActivityFileIds(incoming); return }
            is Incoming.Realtime -> {
                _state.update { it.copy(live = LiveStats(incoming.stats.steps, incoming.stats.calories, incoming.stats.heartRate, incoming.stats.standingHours)) }
                val hr = incoming.stats.heartRate
                if (_state.value.measuringHr && hr != null && hr in 30..220) {
                    if (manualHrResult == null) log("Band sent heart rate: $hr bpm")
                    manualHrResult = hr
                    // Stop soon after the first good reading instead of waiting for the full timeout.
                    syncHandler.removeCallbacks(manualHrFinish)
                    syncHandler.postDelayed(manualHrFinish, 1_500)
                }
                return
            }
            is Incoming.Workout -> { handleWorkoutMessage(incoming.message); return }
            is Incoming.CameraRemoteState -> {
                _state.update { it.copy(cameraRemote = incoming.enabled) }
                log("Camera shutter ${if (incoming.enabled) "on" else "off"}")
                return
            }
            is Incoming.SilentModeQuery -> {
                sendEncrypted(Alerts.phoneSilentMode(phoneSilentNow()), "phone silent state", priority = true)
                return
            }
            is Incoming.SilentModeSet -> {
                log("Band silent mode ${if (incoming.silent) "on" else "off"}")
                return
            }
            is Incoming.TaskList -> {
                _state.update { it.copy(tasks = incoming.tasks, taskMax = incoming.max, tasksLoaded = true) }
                log("Loaded ${incoming.tasks.size} tasks/reminders")
                return
            }
            is Incoming.TaskMarked -> {
                log("Task ticked on the band")
                reconnectHandler.postDelayed({ if (confirmed && _state.value.tasksLoaded) requestTasks() }, 350)
                return
            }
            is Incoming.TasksChanged -> {
                val error = incoming.error
                if (error != null && error != 0) log("Task change rejected (error $error)")
                else log("Task list updated")
                reconnectHandler.postDelayed({ if (confirmed && _state.value.tasksLoaded) requestTasks() }, 500)
                return
            }
            is Incoming.EmergencyInfo -> {
                val setup = incoming.setup
                _state.update { it.copy(emergency = setup) }
                log(if (setup == null) "SOS setup is not available on this band" else "Loaded SOS setup (${setup.contacts.size} contacts)")
                return
            }
            is Incoming.EmergencyChanged -> {
                log("SOS setup change status: ${incoming.status ?: "unknown"}")
                reconnectHandler.postDelayed({ if (confirmed) requestEmergency() }, 500)
                return
            }
            is Incoming.SosHelp -> {
                log("SOS triggered on the band (button=${incoming.sosButton}, ${incoming.contacts} contacts). No location SMS is sent by this app.")
                return
            }
            is Incoming.SosHelpEnded -> {
                log("Band SOS alert ended")
                return
            }
            is Incoming.CannedReplies -> {
                _state.update { it.copy(cannedReplies = incoming.replies, cannedMin = incoming.min, cannedMax = incoming.max, repliesLoaded = true) }
                saveReplies(incoming.replies)
                log("Loaded ${incoming.replies.size} quick replies")
                return
            }
            is Incoming.SmsReply -> { sendQuickReply(incoming); return }
            is Incoming.WorldClockList -> {
                _state.update { it.copy(worldClocks = incoming.codes, worldClocksLoaded = true) }
                log("Loaded ${incoming.codes.size} world clocks")
                return
            }
            is Incoming.WorldClocksChanged -> {
                if (incoming.status != null && incoming.status != WorldClocks.STATUS_OK) {
                    log(if (incoming.status == WorldClocks.STATUS_FULL) "World clock list is full" else "World clock change failed (status ${incoming.status})")
                } else log("World clocks updated")
                reconnectHandler.postDelayed({ if (confirmed && _state.value.worldClocksLoaded) requestWorldClocks() }, 400)
                return
            }
            is Incoming.VibrationList -> {
                _state.update { it.copy(vibration = incoming.settings, vibrationStatus = incoming.status, vibrationLoaded = true) }
                val s = incoming.settings
                log(if (s == null) "No vibration settings from the band (status ${incoming.status ?: "unknown"})" else "Loaded ${s.patterns.size} vibration patterns")
                return
            }
            is Incoming.VibrationPlayed -> {
                log("Vibration played (status ${incoming.status ?: "?"}, ack ${incoming.ack ?: "?"})")
                return
            }
            else -> Unit
        }
        when {
            cmd.type == Cmd.TYPE_AUTH && cmd.subtype == Cmd.AUTH_NONCE -> handleDeviceVerify(cmd)
            cmd.type == Cmd.TYPE_AUTH && cmd.subtype == Cmd.AUTH_CONFIRM -> handleConfirm(cmd)
            cmd.type == Cmd.TYPE_SYSTEM && cmd.subtype == Cmd.SYSTEM_BATTERY -> {
                val b = cmd.battery() ?: run { log("Battery parse missed"); return }
                val pct = b.levelPercent
                val charging = if (b.charging == true) " (charging)" else ""
                val label = "$pct%$charging"
                devicePrefs.edit().putString("battery", label).apply()
                _state.update { it.copy(battery = label, batteryPercent = pct, batteryCharging = b.charging) }
                log("Battery: $pct%$charging"); phase("Ready"); _state.update { it.copy(busy = false) }
            }
            cmd.type == Cmd.TYPE_SYSTEM && cmd.subtype == Cmd.SYSTEM_DEVICE_INFO -> {
                val info = cmd.deviceInfo() ?: run { log("DeviceInfo parse missed"); return }
                val fw = info.firmware
                val model = info.model.trim()
                val name = when (model.lowercase()) {
                    "m2101b1", "bracelet.k67", "k67", "redmi smart band pro" -> "Redmi Smart Band Pro"
                    else -> model.ifBlank { "Redmi Smart Band Pro" }
                }
                devicePrefs.edit().putString("firmware", fw).putString("name", name).apply()
                _state.update { it.copy(firmware = fw, deviceName = name) }; log("Device: $name fw=$fw")
            }
            cmd.type == Cmd.TYPE_SYSTEM && cmd.subtype == Cmd.SYSTEM_CLOCK -> log("Time sync ack")
            else -> log("Unhandled cmd ${cmd.type}/${cmd.subtype}")
        }
    }

    @SuppressLint("MissingPermission")
    private fun handleDeviceVerify(cmd: Command) {
        val verify = cmd.account?.message(Wire.DEVICE_VERIFY)
        val bandNonce = verify?.bytes(1)
        val bandHmac = verify?.bytes(2)
        if (bandNonce == null || bandHmac == null) {
            val status = cmd.account?.int(Wire.ACCOUNT_STATUS) ?: cmd.status
            log("Auth failed: no deviceVerify (status=$status). ${if (status == 4) "Band not bound - pair in Mi Fitness first." else ""}")
            stopAutoReconnect()
            phase("Auth failed"); _state.update { it.copy(busy = false) }; return
        }
        val key = authKey ?: return
        val derived = SessionKeys.derive(key, phoneNonce, bandNonce)
        if (!derived.verifyBand(bandHmac)) { stopAutoReconnect(); log("Auth failed: wrong key for this band"); phase("Wrong key"); _state.update { it.copy(busy = false) }; return }
        session = derived
        crypto = BleV1Crypto.from(key, phoneNonce, bandNonce)
        val phoneInfo = Messages.phoneInfo(PhoneInfo(model = "Android", region = "en_IN", apiLevel = 34))
        val encryptedPhone = derived.encrypt(phoneInfo, counter = 0)
        val confirm = Messages.appConfirm(derived.appConfirmation(), encryptedPhone)
        val pkt = v1Single(confirm, encrypted = false, counter = 0)
        if (gatt == null || (writeChar == null && cmdChar == null)) return
        // Send through the write queue: the ack for the device-verify frame may still be in
        // flight, and a second direct write would be dropped by Android.
        phase("Confirming")
        synchronized(writeLock) {
            writeQueue.addLast(PendingWrite(pkt, "appConfirm", expectAck = true))
            pumpWriteQueue()
        }
    }

    @SuppressLint("MissingPermission")
    private fun handleConfirm(cmd: Command) {
        val account = cmd.account
        val confirm = account?.message(Wire.DEVICE_CONFIRM)
        val ok = confirm?.bool(1) != false
        if (!ok) { val status = account?.int(Wire.ACCOUNT_STATUS) ?: cmd.status; stopAutoReconnect(); log("Confirm rejected (status=$status)"); phase("Rejected"); _state.update { it.copy(busy = false) }; return }
        val capabilities = confirm?.uint(2)
        reconnectAttempt = 0
        confirmed = true
        log("Authenticated. Session ready."); phase("Ready")
        _state.update { it.copy(busy = false, lastEvent = "Connected & authenticated", capabilities = capabilities) }
        if (capabilities != null) {
            val caps = BandCapabilities(capabilities)
            log("Band capabilities: $caps (tasks=${caps.tasks}, vibration patterns=${caps.vibrationPatterns}, AOD=${caps.alwaysOnDisplay})")
        }
        encCounter = 1
        synchronized(writeLock) { writeQueue.clear() }
        sendEncrypted(Messages.request(Cmd.TYPE_SYSTEM, Cmd.SYSTEM_DEVICE_INFO), "device info")
        sendEncrypted(Messages.request(Cmd.TYPE_SYSTEM, Cmd.SYSTEM_BATTERY), "battery")
        sendEncrypted(Messages.setClock(ZonedDateTime.now(), is24Hour = false), "set time")
        sendEncrypted(Alarms.listRequest(), "alarms")
        savedUserProfile()?.let { profile ->
            sendEncrypted(DeviceSettings.userInfo(profile), "profile and goals")
            log("Profile and goals sent to band")
        }
        requestAllSettings()
        startHealthSync()
        autoSyncCalendarIfEnabled()
        reconnectHandler.postDelayed({
            if (confirmed && _state.value.battery == "-") requestBattery()
            if (confirmed && (_state.value.firmware == "-" || _state.value.firmware.isBlank())) requestInfo()
        }, 4000)
    }

    private fun v1Single(payload: ByteArray, encrypted: Boolean, counter: Int): ByteArray {
        val enc = if (encrypted) 1 else 2
        val headerSize = if (encrypted) 6 else 4
        val out = ByteArray(headerSize + payload.size)
        out[0] = 0; out[1] = 0; out[2] = 2; out[3] = enc.toByte()
        if (encrypted) {
            out[4] = (counter and 0xFF).toByte()
            out[5] = ((counter ushr 8) and 0xFF).toByte()
        }
        payload.copyInto(out, headerSize)
        return out
    }

    private fun phase(p: String) { _state.update { it.copy(phase = p) } }
    private fun log(msg: String) { val line = msg.take(500); _state.update { it.copy(lastEvent = line, log = (it.log + line).takeLast(120)) } }
    private fun hex(b: ByteArray): String = b.joinToString(" ") { "%02x".format(it) }

    /** AES-CCM per-packet crypto for BLE V1. Incoming frames always use counter 0. */
    private class BleV1Crypto(
        private val dec: AesCcm, private val enc: AesCcm,
        private val decNoncePrefix: ByteArray, private val encNoncePrefix: ByteArray,
    ) {
        fun decrypt(ciphertextAndTag: ByteArray): ByteArray = dec.decrypt(nonce(decNoncePrefix, 0), ciphertextAndTag)
        fun encrypt(plaintext: ByteArray, counter: Int): ByteArray = enc.encrypt(nonce(encNoncePrefix, counter), plaintext)
        companion object {
            fun from(authKey: AuthKey, phoneNonce: ByteArray, bandNonce: ByteArray): BleV1Crypto {
                val okm = Hkdf.sha256(authKey.toByteArray(), phoneNonce + bandNonce, "miwear-auth".toByteArray(Charsets.US_ASCII), 64)
                return BleV1Crypto(
                    AesCcm(okm.copyOfRange(0, 16), 4), AesCcm(okm.copyOfRange(16, 32), 4),
                    okm.copyOfRange(32, 36), okm.copyOfRange(36, 40),
                )
            }
            private fun nonce(prefix: ByteArray, counter: Int): ByteArray =
                ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN).put(prefix).putInt(0).putInt(counter).array()
        }
    }

    companion object {
        private const val WRITE_CALLBACK_TIMEOUT_MS = 600L
        private const val WRITE_ACK_GRACE_MS = 50L
        private const val WRITE_RETRY_DELAY_MS = 150L
        private const val SETTING_READBACK_DELAY_MS = 700L
        private const val FILE_TIMEOUT_MS = 6_000L
        private const val LIST_TIMEOUT_MS = 10_000L
        val FE95: UUID = UUID.fromString("0000fe95-0000-1000-8000-00805f9b34fb")
        val CMD_READ: UUID = UUID.fromString("00000051-0000-1000-8000-00805f9b34fb")
        val CMD_WRITE: UUID = UUID.fromString("00000052-0000-1000-8000-00805f9b34fb")
        val ACTIVITY_CHAR: UUID = UUID.fromString("00000053-0000-1000-8000-00805f9b34fb")
        val CCCD: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
        val ALL_NOTIFY: List<UUID> = (0x51..0x59).map { UUID.fromString("000000%02x-0000-1000-8000-00805f9b34fb".format(it)) }
        private val V1_ACK = byteArrayOf(0, 0, 3, 0)
        private val V1_CHUNK_READY = byteArrayOf(0, 0, 1, 1)
        private val V1_CHUNK_DONE = byteArrayOf(0, 0, 1, 0)
    }
}

