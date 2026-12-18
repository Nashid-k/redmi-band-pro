package com.redmibandpro.apple

import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.widget.ScrollView
import android.widget.TextView
import android.graphics.Color as AColor
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import com.redmibandpro.apple.data.HealthConnectSync
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.redmibandpro.apple.band.BandBleClient
import com.redmibandpro.apple.data.BandConfig
import com.redmibandpro.apple.data.BandStore
import com.redmibandpro.apple.data.HealthExport
import com.redmibandpro.apple.data.HealthStore
import com.redmibandpro.apple.data.Notifications
import com.redmibandpro.apple.ui.AppleTheme
import com.redmibandpro.apple.ui.HealthApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var bluetoothPermissionRequestPending = false
    private var bluetoothPermissionRequestAttempted = false
    private var locationPermissionAttempted = false

    private fun requiredConnectionPermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(android.Manifest.permission.BLUETOOTH_SCAN, android.Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION)
        }

    private fun connectWhenBluetoothAllowed(retryPermissionPrompt: Boolean = false) {
        if (retryPermissionPrompt) {
            bluetoothPermissionRequestAttempted = false
            locationPermissionAttempted = false
        }
        val missing = requiredConnectionPermissions().filter {
            checkSelfPermission(it) != android.content.pm.PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            if (!bluetoothPermissionRequestPending && !bluetoothPermissionRequestAttempted) {
                bluetoothPermissionRequestPending = true
                bluetoothPermissionRequestAttempted = true
                // Ask for connected-GPS location in the same prompt; a denial never blocks the band.
                val ask = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    locationPermissionAttempted = true
                    (missing.toList() + listOf(
                        android.Manifest.permission.ACCESS_FINE_LOCATION,
                        android.Manifest.permission.ACCESS_COARSE_LOCATION,
                    )).distinct().toTypedArray()
                } else missing.toTypedArray()
                requestPermissions(ask, 902)
            }
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !locationPermissionAttempted &&
            checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            locationPermissionAttempted = true
            requestPermissions(
                arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION),
                903,
            )
        }
        bluetoothPermissionRequestAttempted = false
        val client = (application as BandApp).client
        runCatching {
            if (client.state.value.authKey.isNotBlank()) BandForegroundService.start(applicationContext)
            if (client.state.value.phase !in setOf("Ready", "Connecting", "Authenticating", "Discovering", "Subscribing", "Confirming")) {
                client.connect()
            }
        }
    }

    @Deprecated("Deprecated in Android")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 903) return
        if (requestCode != 902) return
        bluetoothPermissionRequestPending = false
        if (requiredConnectionPermissions().all { checkSelfPermission(it) == android.content.pm.PackageManager.PERMISSION_GRANTED }) {
            connectWhenBluetoothAllowed()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installCrashHandler()
        try {
            val previousCrash = consumePreviousCrash()
            runCatching { enableEdgeToEdge() }

            if (previousCrash != null) {
                showCrash(previousCrash)
                return
            }

            val app = application as BandApp
            val client = app.client
            val store = app.store
            runCatching { Notifications.ensureChannels(applicationContext); Notifications.scheduleDaily(applicationContext); Notifications.scheduleMorningBriefing(applicationContext) }
            if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                runCatching { requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 901) }
            }
            setContent {
                AppleTheme {
                    val state by client.state.collectAsState()
                    val nearbyBands by client.nearbyBands.collectAsState()
                    val configFlow = remember(store) { store.config.catch { emit(BandConfig()) } }
                    val config by configFlow.collectAsState(initial = BandConfig())
                    val scope = rememberCoroutineScope()
                    var uiError by remember { mutableStateOf<String?>(null) }
                    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
                    androidx.compose.runtime.DisposableEffect(lifecycleOwner, config.authKey) {
                        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                                if (config.authKey.isNotBlank()) {
                                    connectWhenBluetoothAllowed()
                                    if (client.state.value.phase == "Ready") {
                                        client.refreshStatus()
                                    }
                                }
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                    }
                    val hcLauncher = rememberLauncherForActivityResult(
                        PermissionController.createRequestPermissionResultContract(),
                    ) { granted ->
                        if (granted.isNotEmpty()) {
                            scope.launch {
                                runCatching { withContext(Dispatchers.IO) { HealthConnectSync.sync(applicationContext, client.state.value.health) } }
                                    .onSuccess { uiError = it }
                                    .onFailure { uiError = "Health Connect: ${it.message}" }
                            }
                        }
                    }
                    val saveConfig: (String, String) -> Unit = { newMac, newKey ->
                        client.updateConfig(newMac, newKey)
                        scope.launch {
                            runCatching {
                                store.save(newMac, newKey)
                                uiError = null
                            }.onFailure { uiError = "Save failed: ${it.message ?: it}" }
                        }
                    }
                    LaunchedEffect(config.mac, config.authKey) {
                        runCatching {
                            if (config.mac.isNotBlank()) {
                                client.updateConfig(config.mac, config.authKey)
                                // Connect by itself when the app opens and a key is saved.
                                if (config.authKey.isNotBlank()) {
                                    connectWhenBluetoothAllowed()
                                }
                            }
                        }.onFailure { uiError = it.message ?: it.toString() }
                    }

                    LaunchedEffect(state.health.lastSync) {
                        if (state.health.lastSync > 0) {
                            runCatching {
                                Notifications.noteGoalIfReached(applicationContext, state.health)
                                Notifications.showMorningBriefing(applicationContext, state.health)
                                Notifications.notifySmartAlerts(applicationContext, state.health)
                            }
                        }
                    }

                    HealthApp(
                        state = state,
                        savedMac = config.mac,
                        savedKey = config.authKey,
                        nearbyBands = nearbyBands,
                        uiError = uiError,
                        onSave = saveConfig,
                        onConnect = { runCatching { connectWhenBluetoothAllowed(retryPermissionPrompt = true) }.onFailure { uiError = "Connect failed: ${it.message ?: it}" } },
                        onDisconnect = { runCatching { client.disconnect() }.onFailure { uiError = "Disconnect failed: ${it.message ?: it}" } },
                        onBattery = { runCatching { client.requestBattery() }.onFailure { uiError = it.message ?: it.toString() } },
                        onSyncTime = { runCatching { client.syncTime() }.onFailure { uiError = it.message ?: it.toString() } },
                        onStartScan = { runCatching { client.startScan() }.onFailure { uiError = it.message ?: it.toString() } },
                        onStopScan = client::stopScan,
                        onSelectBand = { address, selectedKey -> saveConfig(address, selectedKey) },
                        onRequestAlarms = { runCatching { client.requestAlarms() }.onFailure { uiError = it.message ?: it.toString() } },
                        onToggleAlarm = { alarm, enabled -> runCatching { client.setAlarmEnabled(alarm, enabled) }.onFailure { uiError = it.message ?: it.toString() } },
                        onRequestRaiseToWake = { runCatching { client.requestRaiseToWake() }.onFailure { uiError = it.message ?: it.toString() } },
                        onSetRaiseToWake = { enabled -> runCatching { client.setRaiseToWake(enabled) }.onFailure { uiError = it.message ?: it.toString() } },
                        onSyncNow = { runCatching { client.syncNow() }.onFailure { uiError = it.message ?: it.toString() } },
                        onMeasureHeartRate = { runCatching { client.measureHeartRateNow() }.onFailure { uiError = it.message ?: it.toString() } },
                        onRequestInfo = { runCatching { client.requestInfo() }.onFailure { uiError = it.message ?: it.toString() } },
                        onCreateAlarm = { alarm -> runCatching { client.createAlarm(alarm) }.onFailure { uiError = it.message ?: it.toString() } },
                        onEditAlarm = { alarm -> runCatching { client.editAlarm(alarm) }.onFailure { uiError = it.message ?: it.toString() } },
                        onDeleteAlarm = { alarm -> runCatching { client.deleteAlarm(alarm) }.onFailure { uiError = it.message ?: it.toString() } },
                        onSaveProfile = { profile -> runCatching { client.setUserProfile(profile) }.onFailure { uiError = it.message ?: it.toString() } },
                        onExportCsv = {
                            scope.launch {
                                runCatching { withContext(Dispatchers.IO) { HealthExport.saveCsv(applicationContext, client.state.value.health) } }
                                    .onSuccess { path -> uiError = if (path != null) "Saved to $path" else "Could not save the CSV" }
                                    .onFailure { uiError = "Export failed: ${it.message}" }
                            }
                        },
                        onBackupJson = {
                            scope.launch {
                                runCatching {
                                    withContext(Dispatchers.IO) {
                                        val json = HealthStore(applicationContext).exportJson()
                                        HealthExport.saveJsonBackup(applicationContext, json)
                                    }
                                }
                                    .onSuccess { path -> uiError = if (path != null) "Backup saved to $path" else "Could not save the backup" }
                                    .onFailure { uiError = "Backup failed: ${it.message}" }
                            }
                        },
                        onRestoreJson = { text ->
                            scope.launch {
                                runCatching {
                                    withContext(Dispatchers.IO) {
                                        val ok = HealthStore(applicationContext).importJson(text)
                                        if (ok) client.reloadHealth()
                                        ok
                                    }
                                }
                                    .onSuccess { ok -> uiError = if (ok) "Health data restored" else "The backup file is not valid" }
                                    .onFailure { uiError = "Restore failed: ${it.message}" }
                            }
                        },
                        onRequestHealthConnect = {
                            scope.launch {
                                val ok = runCatching { withContext(Dispatchers.IO) { HealthConnectSync.hasPermissions(applicationContext) } }.getOrDefault(false)
                                if (ok) {
                                    runCatching { withContext(Dispatchers.IO) { HealthConnectSync.sync(applicationContext, client.state.value.health) } }
                                        .onSuccess { uiError = it }
                                        .onFailure { uiError = "Health Connect: ${it.message}" }
                                } else {
                                    val status = runCatching { HealthConnectClient.getSdkStatus(applicationContext) }.getOrDefault(-1)
                                    if (status == HealthConnectClient.SDK_UNAVAILABLE || status == HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED) {
                                        uiError = "Health Connect is not available on this phone. Install the Health Connect app first."
                                    } else {
                                        runCatching { hcLauncher.launch(HealthConnectSync.permissions()) }
                                            .onFailure { uiError = "Health Connect: ${it.message}" }
                                    }
                                }
                            }
                        },
                        onSetLanguage = { code -> runCatching { client.setLanguage(code) }.onFailure { uiError = it.message ?: it.toString() } },
                        onRequestSettings = { runCatching { client.requestAllSettings() }.onFailure { uiError = it.message ?: it.toString() } },
                        onSetHeartRate = { e, i, h, l -> runCatching { client.setHeartRate(e, i, h, l) }.onFailure { uiError = it.message ?: it.toString() } },
                        onSetSleepTracking = { a, b, r -> runCatching { client.setSleepTracking(a, b, r) }.onFailure { uiError = it.message ?: it.toString() } },
                        onSetSpo2 = { m, l -> runCatching { client.setSpo2(m, l) }.onFailure { uiError = it.message ?: it.toString() } },
                        onSetStress = { a, r -> runCatching { client.setStress(a, r) }.onFailure { uiError = it.message ?: it.toString() } },
                        onSetStanding = { e -> runCatching { client.setStanding(e) }.onFailure { uiError = it.message ?: it.toString() } },
                        onSetGoalAlert = { e -> runCatching { client.setGoalAlert(e) }.onFailure { uiError = it.message ?: it.toString() } },
                        onSetOffWristLock = { e -> runCatching { client.setOffWristLock(e) }.onFailure { uiError = it.message ?: it.toString() } },
                        onSetNightMode = { m -> runCatching { client.setNightMode(m) }.onFailure { uiError = it.message ?: it.toString() } },
                        onSetAod = { m -> runCatching { client.setAodMode(m) }.onFailure { uiError = it.message ?: it.toString() } },
                        onSetSleepMode = { e -> runCatching { client.setSleepMode(e) }.onFailure { uiError = it.message ?: it.toString() } },
                        onSetWorkoutShown = { code, shown -> runCatching { client.setWorkoutShown(code, shown) }.onFailure { uiError = it.message ?: it.toString() } },
                        onSetAppHidden = { index, hidden -> runCatching { client.setAppHidden(index, hidden) }.onFailure { uiError = it.message ?: it.toString() } },
                        onSaveCalibration = { hrOffset, spo2Offset, stepMultiplier ->
                            runCatching {
                                val store = HealthStore(applicationContext)
                                val data = store.load().copy(hrOffset = hrOffset, spo2Offset = spo2Offset, stepMultiplier = stepMultiplier)
                                store.save(data)
                            }.onFailure { uiError = it.message ?: it.toString() }
                        },
                        onSendSilent = { silent -> runCatching { client.sendPhoneSilent(silent) }.onFailure { uiError = it.message ?: it.toString() } },
                        onUpdateWorkouts = { removeKeys, merged -> runCatching { client.updateWorkouts(removeKeys, merged) }.onFailure { uiError = it.message ?: it.toString() } },
                    )
                }
            }
        } catch (t: Throwable) {
            val report = buildCrashReport(t)
            val where = saveCrashReport(report)
            showCrash(report + "\n\nSaved to:\n" + where.joinToString("\n"))
        }
    }

    private fun installCrashHandler() {
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, e ->
            runCatching { saveCrashReport(buildCrashReport(e)) }
            prev?.uncaughtException(thread, e) ?: run {
                runCatching { Thread.sleep(400) }
                android.os.Process.killProcess(android.os.Process.myPid())
            }
        }
    }

    private fun buildCrashReport(t: Throwable): String {
        val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(Date())
        return buildString {
            appendLine("Band Pro crash report")
            appendLine("time: $ts")
            appendLine("app: $packageName ${runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull()}")
            appendLine("device: ${Build.MANUFACTURER} ${Build.MODEL} (SDK ${Build.VERSION.SDK_INT})")
            appendLine()
            appendLine(t.stackTraceToString())
        }
    }

    private fun saveCrashReport(text: String): List<String> {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val name = "BandPro-crash-$stamp.txt"
        val saved = mutableListOf<String>()

        // 1) Internal app storage (always works).
        runCatching {
            val f = File(filesDir, name)
            f.parentFile?.mkdirs()
            f.writeText(text)
            saved += f.absolutePath
        }
        runCatching { File(cacheDir, "last_crash.txt").writeText(text) }

        // 2) App-specific external Downloads (visible under Android/data/<pkg>/files/Download/).
        runCatching {
            val dir = File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "BandPro")
            dir.mkdirs()
            val f = File(dir, name)
            f.writeText(text)
            saved += f.absolutePath
        }

        // 3) Public Downloads/BandPro via MediaStore (shows in Downloads).
        runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/BandPro")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }
                values.clear(); values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                saved += "Downloads/BandPro/$name"
            }
        }

        // 4) Legacy public Downloads fallback.
        runCatching {
            @Suppress("DEPRECATION")
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "BandPro")
            if (dir.mkdirs() || dir.exists()) {
                val f = File(dir, name)
                f.writeText(text)
                saved += f.absolutePath
            }
        }

        return saved.distinct()
    }

    private fun consumePreviousCrash(): String? {
        val f = File(cacheDir, "last_crash.txt")
        val text = runCatching { if (f.exists()) f.readText() else null }.getOrNull() ?: return null
        runCatching { f.delete() }
        val where = runCatching { saveCrashReport(text) }.getOrDefault(emptyList())
        return if (where.isEmpty()) text else text + "\n\nSaved to:\n" + where.joinToString("\n")
    }

    private fun showCrash(text: String) {
        val tv = TextView(this).apply {
            this.text = "Band Pro hit an error. Crash report saved to Downloads/BandPro (and app storage).\n\n$text"
            setTextColor(AColor.WHITE)
            setBackgroundColor(AColor.parseColor("#1C1C1E"))
            textSize = 12f
            setPadding(48, 120, 48, 48)
            setTextIsSelectable(true)
        }
        setContentView(ScrollView(this).apply { addView(tv) })
    }
}
