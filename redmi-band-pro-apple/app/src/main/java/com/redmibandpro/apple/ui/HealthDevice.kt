package com.redmibandpro.apple.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Activity
import com.composables.icons.lucide.AlarmClock
import com.composables.icons.lucide.Watch
import com.composables.icons.lucide.Battery
import com.composables.icons.lucide.Bell
import com.composables.icons.lucide.Bluetooth
import com.composables.icons.lucide.CalendarDays
import com.composables.icons.lucide.Camera
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Clock
import com.composables.icons.lucide.CloudDownload
import com.composables.icons.lucide.Timer
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.FileText
import com.composables.icons.lucide.GitMerge
import com.composables.icons.lucide.Globe
import com.composables.icons.lucide.Languages
import com.composables.icons.lucide.Link
import com.composables.icons.lucide.ListTodo
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MapPin
import com.composables.icons.lucide.MessageSquareText
import com.composables.icons.lucide.Moon
import com.composables.icons.lucide.ShieldAlert
import com.composables.icons.lucide.Power
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.ScanLine
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.Settings
import com.composables.icons.lucide.Sun
import com.composables.icons.lucide.Upload
import com.composables.icons.lucide.User
import com.composables.icons.lucide.Vibrate
import com.composables.icons.lucide.X
import com.composables.icons.lucide.Zap
import club.touchtech.openmemeband.protocol.features.BandAlarm
import club.touchtech.openmemeband.protocol.keyimport.FoundKey
import com.redmibandpro.apple.band.BandUiState
import com.redmibandpro.apple.band.NearbyBand
import com.redmibandpro.apple.data.HealthInsights
import com.redmibandpro.apple.data.LogImport
import kotlinx.coroutines.launch

@Composable
internal fun DeviceScreen(
    state: BandUiState,
    savedMac: String,
    savedKey: String,
    nearbyBands: List<NearbyBand>,
    onSave: (String, String) -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onBattery: () -> Unit,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onSelectBand: (String, String) -> Unit,
    onRequestAlarms: () -> Unit,
    onToggleAlarm: (BandAlarm, Boolean) -> Unit,
    onSetRaiseToWake: (Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onRequestInfo: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenAlarms: () -> Unit,
    onOpenNotificationApps: () -> Unit = {},
    onOpenProfile: () -> Unit,
    onOpenExport: () -> Unit,
    onOpenLanguage: () -> Unit,
    onOpenCycle: () -> Unit = {},
    onOpenTrends: () -> Unit = {},
    onOpenReport: () -> Unit = {},
    onOpenCalendar: () -> Unit = {},
    onOpenQuietHours: () -> Unit = {},
    onOpenWorkoutReview: () -> Unit = {},
    onOpenLogs: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mac by rememberSaveable { mutableStateOf(state.mac) }
    var key by rememberSaveable { mutableStateOf(state.authKey) }
    var showConfig by rememberSaveable { mutableStateOf(false) }
    var setupExpanded by rememberSaveable { mutableStateOf(savedMac.isBlank() || savedKey.isBlank()) }
    var importedKeys by remember { mutableStateOf<List<FoundKey>>(emptyList()) }
    var importMessage by remember { mutableStateOf<String?>(null) }
    var permissionAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var permissionRequestPending by remember { mutableStateOf(false) }
    val ready = state.phase == "Ready"

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        permissionRequestPending = false
        if (granted.values.all { it }) permissionAction?.invoke()
        permissionAction = null
    }

    fun withBluetoothPermissions(action: () -> Unit) {
        val needed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            listOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        val missing = needed.filter {
            androidx.core.content.ContextCompat.checkSelfPermission(context, it) != android.content.pm.PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) action() else if (permissionRequestPending) {
            permissionAction = action
        } else {
            permissionAction = action
            permissionRequestPending = true
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    var autoFind by remember { mutableStateOf(false) }
    val logFolderPrefs = remember(context) { context.getSharedPreferences("band_device", android.content.Context.MODE_PRIVATE) }
    var logTreeUri by remember {
        mutableStateOf(logFolderPrefs.getString("mi_fitness_log_tree", null)?.let(Uri::parse))
    }
    val logTreePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri == null) {
            importMessage = "No folder selected."
        } else {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                logFolderPrefs.edit().putString("mi_fitness_log_tree", uri.toString()).apply()
                logTreeUri = uri
                autoFind = true
            }.onFailure { importMessage = "Couldn't keep access to that folder: ${it.message}" }
        }
    }

    fun startAutoFind() {
        if (logTreeUri != null) autoFind = true
        else logTreePicker.launch(null)
    }

    LaunchedEffect(autoFind) {
        if (!autoFind) return@LaunchedEffect
        autoFind = false
        importMessage = "Looking for Mi Fitness logs…"
        val tree = logTreeUri ?: return@LaunchedEffect
        runCatching { LogImport.findKeysInTree(context, tree) }
            .onSuccess { found ->
                importedKeys = found
                val preferred = found.lastOrNull {
                    it.name.contains("Redmi Smart Band Pro", ignoreCase = true) || it.model.contains("bracelet.k67", ignoreCase = true)
                }
                if (preferred != null) {
                    key = preferred.key.toHex()
                    preferred.maskedMac.takeIf { it.matches(Regex("(?i)[0-9a-f]{2}(:[0-9a-f]{2}){5}")) }?.let { mac = it.uppercase() }
                    onSave(mac, key)
                    withBluetoothPermissions(onConnect)
                    importMessage = "Found the key in Mi Fitness logs and saved it."
                } else {
                    importMessage = if (found.isEmpty()) "No band keys found in that folder. Export logs in Mi Fitness and select its log folder, or import the exported ZIP file."
                    else "Found ${found.size} device key(s). Choose your Redmi Smart Band Pro below."
                }
            }
            .onFailure { importMessage = "Couldn't read Mi Fitness logs: ${it.message ?: it}" }
    }

    val logLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch {
            runCatching { LogImport.findKeys(context, uri) }
                .onSuccess { found ->
                    importedKeys = found
                    val preferred = found.lastOrNull {
                        it.name.contains("Redmi Smart Band Pro", ignoreCase = true) || it.model.contains("bracelet.k67", ignoreCase = true)
                    }
                    if (preferred != null) {
                        key = preferred.key.toHex()
                        preferred.maskedMac.takeIf { it.matches(Regex("(?i)[0-9a-f]{2}(:[0-9a-f]{2}){5}")) }?.let { mac = it.uppercase() }
                        onSave(mac, key)
                        withBluetoothPermissions(onConnect)
                        val matching = found.count { it.name.contains("Redmi Smart Band Pro", true) || it.model.contains("bracelet.k67", true) }
                        importMessage = if (matching > 1) "Found $matching Redmi Smart Band Pro keys. The latest one was saved." else "Found the Redmi Smart Band Pro key and saved it."
                    } else {
                        importMessage = if (found.isEmpty()) "No band keys found. Select the Mi Fitness Share logs ZIP or a .log file."
                        else "Found ${found.size} device key(s). Choose your Redmi Smart Band Pro below."
                    }
                }
                .onFailure { importMessage = "Couldn't read Mi Fitness logs: ${it.message ?: it}" }
        }
    }

    LaunchedEffect(state.mac) { if (mac.isBlank() && state.mac.isNotBlank()) mac = state.mac }
    LaunchedEffect(state.authKey) { if (key.isBlank() && state.authKey.isNotBlank()) key = state.authKey }
    LaunchedEffect(ready) {
        if (ready) {
            onBattery()
            onRequestInfo()
            if (state.battery == "-") onBattery()
            if (state.firmware == "-" || state.firmware.isBlank()) onRequestInfo()
        }
    }
    LaunchedEffect(ready, state.battery, state.firmware) {
        if (ready && (state.battery == "-" || state.firmware == "-" || state.firmware.isBlank())) {
            kotlinx.coroutines.delay(2500)
            if (state.battery == "-" || state.battery.isBlank()) onBattery()
            if (state.firmware == "-" || state.firmware.isBlank()) onRequestInfo()
        }
    }

    val reviewCount = remember(state.health) { HealthInsights.workoutReview(state.health).size }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Device", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                Text("Connection, band controls and tools", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        item {
            StaggeredEntrance(0, "dev-hero") {
                DeviceHeroCard(state, onConnect = { withBluetoothPermissions(onConnect) }, onBattery = onBattery, onDisconnect = onDisconnect, onRequestInfo = onRequestInfo)
            }
        }

        if (state.syncing && state.syncProgress.isNotBlank()) {
            item {
                HealthCard {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(state.syncProgress, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary)
                        LinearProgressIndicator(Modifier.fillMaxWidth().clip(RoundedCornerShape(50)), color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.surfaceVariant)
                    }
                }
            }
        }

        item {
            StaggeredEntrance(1, "dev-setup") {
                AnimatedExpandableCard(
                    icon = Lucide.ScanLine,
                    color = MaterialTheme.colorScheme.primary,
                    title = "Set up & pair band",
                    subtitle = if (savedMac.isNotBlank()) "MAC $savedMac · tap to scan or import key" else "Scan nearby or import Mi Fitness logs",
                    expanded = setupExpanded || state.scanning || importedKeys.isNotEmpty() || showConfig,
                    onToggle = { setupExpanded = !setupExpanded },
                ) {
                    Text(
                        "Scan nearby bands or import Mi Fitness logs to load this band's key. Close Mi Fitness before connecting.",
                        fontSize = 12.sp, lineHeight = 17.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PrimaryPill(if (state.scanning) "Scanning…" else "Scan", { if (state.scanning) onStopScan() else withBluetoothPermissions(onStartScan) }, Modifier.weight(1f), enabled = !state.busy, icon = Lucide.ScanLine)
                        OutlinedPill(if (logTreeUri == null) "Log folder" else "Auto-find", { startAutoFind() }, Modifier.weight(1f), icon = Lucide.Search)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedPill("Import ZIP/log", { logLauncher.launch(arrayOf("application/zip", "application/octet-stream", "text/plain", "*/*")) }, Modifier.weight(1f), icon = Lucide.Upload)
                        OutlinedPill(if (showConfig) "Hide manual" else "Manual key", { showConfig = !showConfig }, Modifier.weight(1f), icon = Lucide.Settings)
                    }
                    Text("Tip: Mi Fitness > Profile > About > tap logo 10× > Share logs.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    nearbyBands.take(8).forEach { band ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(band.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                Text("${band.address}  ·  ${band.rssi} dBm", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { mac = band.address; onSelectBand(band.address, key) }) { Text("Use", color = MaterialTheme.colorScheme.primary) }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    }
                    importMessage?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary) }
                    importedKeys.forEach { found ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(found.name.ifBlank { "Unknown band" }, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                                Text("${found.model.ifBlank { "Mi Fitness device" }}  ·  ••••${found.key.toHex().takeLast(4)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = {
                                key = found.key.toHex()
                                found.maskedMac.takeIf { it.matches(Regex("(?i)[0-9a-f]{2}(:[0-9a-f]{2}){5}")) }?.let { mac = it.uppercase() }
                                onSave(mac, key)
                                withBluetoothPermissions(onConnect)
                                importMessage = "Band key saved on this phone."
                            }) { Text("Use", color = MaterialTheme.colorScheme.primary) }
                        }
                    }
                    AnimatedVisibility(
                        visible = showConfig,
                        enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppleField(value = mac, onValueChange = { mac = it }, label = "Band MAC")
                            AppleField(value = key, onValueChange = { key = it }, label = "Auth key (32-hex encryptKey)")
                            PrimaryPill("Save", { onSave(mac, key); showConfig = false }, Modifier.fillMaxWidth(), icon = Lucide.Check)
                        }
                    }
                }
            }
        }

        item {
            ToolGroup("Band") {
                ToolRow(Lucide.Settings, MaterialTheme.colorScheme.primary, "Band settings", "Heart rate, SpO₂, stress, sleep", onOpenSettings)
                ToolRow(Lucide.AlarmClock, MoveOrange, "Alarms", "${state.alarms.size} on the band", onOpenAlarms)
                ToolRow(Lucide.User, SleepIndigo, "Profile & goals", "Height, weight and daily goals", onOpenProfile, showDivider = false)
            }
        }
        item {
            val listenerOn = com.redmibandpro.apple.band.BandNotificationListener.listenerEnabled(context)
            ToolGroup("Calls, alerts & replies") {
                ToolRow(
                    Lucide.Bell, if (listenerOn) StepsGreen else MoveOrange, "Phone alerts & music",
                    if (listenerOn) "Notification access enabled" else "Tap to enable notification access",
                    { runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } },
                )
                ToolRow(Lucide.Settings, MaterialTheme.colorScheme.primary, "App alert rules", "Choose which noticed apps can send alerts", onOpenNotificationApps)
            }
        }
        item {
            ToolGroup("On-band tools") {
                ToolRow(Lucide.Moon, SleepIndigo, "Quiet hours", "Bedtime do-not-disturb", onOpenQuietHours)
            }
        }
        item {
            ToolGroup("Insights") {
                ToolRow(Lucide.Activity, StepsGreen, "Trends", "7-day charts for all metrics", onOpenTrends)
                ToolRow(Lucide.FileText, MoveOrange, "Weekly report", "Highlights vs last week", onOpenReport)
                ToolRow(Lucide.GitMerge, MoveOrange, "Workout review", if (reviewCount > 0) "$reviewCount to review" else "Check duplicates", onOpenWorkoutReview)
                ToolRow(Lucide.Moon, HeartRed, "Cycle", "Private period log", onOpenCycle)
                ToolRow(Lucide.RefreshCw, SleepIndigo, "Calendar", "30-day day-by-day view", onOpenCalendar, showDivider = false)
            }
        }
        item {
            ToolGroup("Data & app") {
                ToolRow(Lucide.Download, StepsGreen, "Export data", "CSV, JSON backup & Health Connect", onOpenExport)
                ToolRow(Lucide.Languages, OxygenTeal, "Language", "Change the band language", onOpenLanguage)
                ToolRow(Lucide.FileText, MaterialTheme.colorScheme.primary, "Diagnostics", "Command log & band replies", onOpenLogs, showDivider = false)
            }
        }
    }
}

@Composable
private fun ToolGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            title.uppercase(java.util.Locale.getDefault()),
            fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp),
        )
        HealthCard {
            Column(Modifier.padding(vertical = 2.dp)) { content() }
        }
    }
}

@Composable
private fun ToolRow(
    icon: ImageVector,
    color: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    showDivider: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val bg by animateColorAsState(
        targetValue = if (pressed) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent,
        animationSpec = tween(150), label = "toolRowBg",
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
        label = "toolRowScale",
    )
    Column {
        Row(
            Modifier.fillMaxWidth()
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .background(bg)
                .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconBadge(icon, color, 34.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            Icon(
                Lucide.ChevronRight, contentDescription = null,
                tint = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(16.dp),
            )
        }
        if (showDivider) {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                modifier = Modifier.padding(start = 60.dp),
            )
        }
    }
}

@Composable
private fun DeviceHeroCard(
    state: BandUiState,
    onConnect: () -> Unit,
    onBattery: () -> Unit,
    onDisconnect: () -> Unit,
    onRequestInfo: () -> Unit = {},
) {
    val ready = state.phase == "Ready"
    val percent = state.batteryPercent?.coerceIn(0, 100) ?: Regex("(\\d{1,3})").find(state.battery)?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 100)
    val charging = state.batteryCharging == true || state.battery.contains("charging", ignoreCase = true)
    val accent = when {
        charging -> MoveOrange
        percent == null -> MaterialTheme.colorScheme.onSurfaceVariant
        percent <= 15 -> HeartRed
        percent <= 30 -> MoveOrange
        else -> StepsGreen
    }
    val deviceName = state.deviceName.takeIf { it.isNotBlank() && it != "-" } ?: "Redmi Smart Band Pro"
    val badgeColor = when {
        !ready -> HeartRed
        charging -> MoveOrange
        else -> StepsGreen
    }
    HealthCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconBadge(Lucide.Watch, MaterialTheme.colorScheme.primary, 42.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(deviceName, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                    Text(
                        "FW ${state.firmware.takeIf { it.isNotBlank() && it != "-" } ?: "–"}  ·  Synced ${lastSyncLabel(state.health.lastSync)}",
                        fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                    )
                }
                Row(
                    Modifier.clip(RoundedCornerShape(50)).background(badgeColor.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PulsingDot(badgeColor, active = ready || state.busy, size = 5.dp)
                    Text(
                        when {
                            !ready -> state.phase
                            charging -> "Charging"
                            else -> "Connected"
                        },
                        fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = badgeColor,
                    )
                }
            }
            if (percent != null) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Battery", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        AnimatedValueText("$percent%" + if (charging) " · charging" else "", 13.sp, accent)
                    }
                    SharedProgressBar(percent / 100f, accent, height = 7.dp)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedPill("Battery", onBattery, Modifier.weight(1f), enabled = ready, icon = Lucide.RefreshCw)
                if (ready) {
                    OutlinedPill("Disconnect", onDisconnect, Modifier.weight(1f), enabled = true, icon = Lucide.Power)
                } else {
                    PrimaryPill(if (state.busy) "Connecting…" else "Connect", onConnect, Modifier.weight(1f), enabled = !state.busy, icon = Lucide.Bluetooth)
                }
            }
        }
    }
}
