package com.redmibandpro.apple.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Activity
import com.composables.icons.lucide.Brain
import com.composables.icons.lucide.CalendarDays
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Droplets
import com.composables.icons.lucide.Dumbbell
import com.composables.icons.lucide.Flame
import com.composables.icons.lucide.Footprints
import com.composables.icons.lucide.GitMerge
import com.composables.icons.lucide.HeartPulse
import com.composables.icons.lucide.House
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Moon
import com.composables.icons.lucide.PersonStanding
import com.composables.icons.lucide.Watch
import com.composables.icons.lucide.Waves
import com.composables.icons.lucide.X
import club.touchtech.openmemeband.protocol.activity.SleepStage
import club.touchtech.openmemeband.protocol.features.AlarmRepeat
import club.touchtech.openmemeband.protocol.features.BandAlarm
import club.touchtech.openmemeband.protocol.features.UserProfile
import club.touchtech.openmemeband.protocol.keyimport.FoundKey
import com.redmibandpro.apple.band.BandUiState
import com.redmibandpro.apple.band.NearbyBand
import com.redmibandpro.apple.data.DayMetrics
import com.redmibandpro.apple.data.HealthInsights
import com.redmibandpro.apple.data.SleepEntry
import com.redmibandpro.apple.data.SportNames
import com.redmibandpro.apple.data.WorkoutEntry
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

private enum class Tab(val label: String, val icon: ImageVector) {
    TODAY("Today", Lucide.House),
    ACTIVITY("Activity", Lucide.Activity),
    SLEEP("Sleep", Lucide.Moon),
    WORKOUTS("Train", Lucide.Dumbbell),
    DEVICE("Device", Lucide.Watch),
}

@Composable
fun HealthApp(
    state: BandUiState,
    savedMac: String,
    savedKey: String,
    nearbyBands: List<NearbyBand>,
    uiError: String?,
    onSave: (String, String) -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onBattery: () -> Unit,
    onSyncTime: () -> Unit,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onSelectBand: (String, String) -> Unit,
    onRequestAlarms: () -> Unit,
    onToggleAlarm: (BandAlarm, Boolean) -> Unit,
    onRequestRaiseToWake: () -> Unit,
    onSetRaiseToWake: (Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onMeasureHeartRate: () -> Unit = {},
    onRequestInfo: () -> Unit = {},
    onCreateAlarm: (BandAlarm) -> Unit = {},
    onEditAlarm: (BandAlarm) -> Unit = {},
    onDeleteAlarm: (BandAlarm) -> Unit = {},
    onSaveProfile: (UserProfile) -> Unit = {},
    onExportCsv: () -> Unit = {},
    onBackupJson: () -> Unit = {},
    onRestoreJson: (String) -> Unit = {},
    onRequestHealthConnect: () -> Unit = {},
    onSetLanguage: (String) -> Unit = {},
    onRequestSettings: () -> Unit = {},
    onSetHeartRate: (Boolean, Int, Boolean, Boolean) -> Unit = { _, _, _, _ -> },
    onSetSleepTracking: (Boolean?, Boolean?, Boolean?) -> Unit = { _, _, _ -> },
    onSetSpo2: (Int, Boolean) -> Unit = { _, _ -> },
    onSetStress: (Boolean, Boolean) -> Unit = { _, _ -> },
    onSetStanding: (Boolean) -> Unit = {},
    onSetGoalAlert: (Boolean) -> Unit = {},
    onSetOffWristLock: (Boolean) -> Unit = {},
    onSetNightMode: (Int) -> Unit = {},
    onSetAod: (Int) -> Unit = {},
    onSetSleepMode: (Boolean) -> Unit = {},
    onSetWorkoutShown: (Int, Boolean) -> Unit = { _, _ -> },
    onSetAppHidden: (Int, Boolean) -> Unit = { _, _ -> },
    onSaveCalibration: (Int, Int, Double) -> Unit = { _, _, _ -> },
    onSendSilent: (Boolean) -> Unit = {},
    onUpdateWorkouts: (Set<String>, WorkoutEntry?) -> Unit = { _, _ -> },
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val profileStore = remember { com.redmibandpro.apple.data.ProfileStore(context) }
    var profile by remember { mutableStateOf(profileStore.profile()) }
    var cycleStarts by remember { mutableStateOf(profileStore.cycleStarts()) }
    var tab by rememberSaveable { mutableStateOf(Tab.TODAY) }
    // Detail pages form a back stack stored as comma-separated names, so back returns to the
    // inner page (for example Steps -> Trends) and only leaves to the tab when the stack is empty.
    var detailPath by rememberSaveable { mutableStateOf("") }
    val detail: Detail? = detailPath.split(',').lastOrNull()?.takeIf { it.isNotBlank() }
        ?.let { name -> Detail.entries.firstOrNull { it.name == name } }
    var selectedWorkout by remember { mutableStateOf<WorkoutEntry?>(null) }
    var selectedSleep by remember { mutableStateOf<SleepEntry?>(null) }
    val ready = state.phase == "Ready"
    var dismissedNotice by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(uiError) { if (uiError != dismissedNotice) dismissedNotice = null }

    fun openDetail(target: Detail) {
        detailPath = if (detailPath.isBlank()) target.name else detailPath + "," + target.name
    }

    fun closeDetail() {
        val parts = detailPath.split(',').filter { it.isNotBlank() }
        detailPath = parts.dropLast(1).joinToString(",")
        if (detailPath.isBlank()) {
            selectedWorkout = null
            selectedSleep = null
        }
    }

    BackHandler(enabled = detail != null) { closeDetail() }
    val dark = isSystemInDarkTheme()
    val visibleNotice = uiError?.takeIf { it.isNotBlank() && it != dismissedNotice }
    val isSuccessNotice = visibleNotice != null && (
        visibleNotice.startsWith("Saved", ignoreCase = true) ||
            visibleNotice.startsWith("Backup saved", ignoreCase = true) ||
            visibleNotice.startsWith("Health data restored", ignoreCase = true) ||
            visibleNotice.startsWith("Synced", ignoreCase = true)
        )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            AnimatedVisibility(
                visible = detail == null,
                enter = slideInVertically(spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(tween(220)),
                exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(140)),
            ) {
                Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(30.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = if (dark) 0.96f else 0.98f),
                        border = BorderStroke(
                            width = if (dark) 0.75.dp else 0.6.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (dark) 0.75f else 0.7f),
                        ),
                        tonalElevation = 0.dp,
                        shadowElevation = if (dark) 6.dp else 10.dp,
                        modifier = Modifier.fillMaxWidth().height(64.dp),
                    ) {
                        BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 6.dp)) {
                            val entries = Tab.entries
                            val tabWidth = maxWidth / entries.size
                            val activeIndex = entries.indexOf(tab).coerceAtLeast(0)
                            val pillOffset by animateDpAsState(
                                targetValue = tabWidth * activeIndex,
                                animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMedium),
                                label = "navPillOffset",
                            )
                            // Sliding active pill indicator
                            Box(
                                Modifier.offset(x = pillOffset).width(tabWidth).height(52.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = if (dark) 0.18f else 0.11f)),
                            )
                            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                                entries.forEach { item ->
                                    val selected = tab == item
                                    val interaction = remember { MutableInteractionSource() }
                                    val pressed by interaction.collectIsPressedAsState()
                                    val iconScale by animateFloatAsState(
                                        targetValue = when {
                                            pressed -> 0.86f
                                            selected -> 1.08f
                                            else -> 1f
                                        },
                                        animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium),
                                        label = "navScale",
                                    )
                                    val tint by animateColorAsState(
                                        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        animationSpec = tween(200), label = "navTint",
                                    )
                                    Column(
                                        Modifier.weight(1f).height(52.dp)
                                            .graphicsLayer { scaleX = iconScale; scaleY = iconScale }
                                            .clip(RoundedCornerShape(24.dp))
                                            .clickable(interactionSource = interaction, indication = null) { tab = item },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(item.icon, contentDescription = item.label, tint = tint, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            item.label,
                                            fontSize = 10.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = tint,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
    ) { inner ->
        Box(Modifier.fillMaxSize().padding(inner)) {
            AnimatedContent(
                targetState = tab to detailPath,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    val fromDepth = if (initialState.second.isBlank()) 0 else initialState.second.split(',').size
                    val toDepth = if (targetState.second.isBlank()) 0 else targetState.second.split(',').size
                    val glide = spring<Float>(dampingRatio = 0.86f, stiffness = Spring.StiffnessMedium)
                    val settle = spring<Float>(dampingRatio = 0.92f, stiffness = Spring.StiffnessMedium)
                    when {
                        toDepth > fromDepth -> {
                            // Push a detail page in from the right; the current page drifts left and recedes.
                            (slideInHorizontally(spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMedium)) { it / 6 } + fadeIn(tween(150)) +
                                scaleIn(initialScale = 0.97f, animationSpec = glide)) togetherWith
                                (slideOutHorizontally(spring(dampingRatio = 0.92f, stiffness = Spring.StiffnessMedium)) { -it / 10 } + fadeOut(tween(120)) +
                                    scaleOut(targetScale = 0.985f, animationSpec = settle))
                        }
                        toDepth < fromDepth -> {
                            // Pop back: exact reverse, so forward and back feel like one motion.
                            (slideInHorizontally(spring(dampingRatio = 0.92f, stiffness = Spring.StiffnessMedium)) { -it / 10 } + fadeIn(tween(150)) +
                                scaleIn(initialScale = 0.985f, animationSpec = settle)) togetherWith
                                (slideOutHorizontally(spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMedium)) { it / 6 } + fadeOut(tween(120)) +
                                    scaleOut(targetScale = 0.97f, animationSpec = glide))
                        }
                        else -> {
                            // Tab change: gentle directional glide instead of a static crossfade.
                            val dir = if (targetState.first.ordinal >= initialState.first.ordinal) 1 else -1
                            (slideInHorizontally(spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMedium)) { dir * it / 14 } + fadeIn(tween(160))) togetherWith
                                (slideOutHorizontally(spring(dampingRatio = 0.92f, stiffness = Spring.StiffnessMedium)) { -dir * it / 14 } + fadeOut(tween(130)))
                        }
                    }
                },
                label = "nav",
            ) { key ->
                val d = key.second.split(',').lastOrNull()?.takeIf { it.isNotBlank() }
                    ?.let { name -> Detail.entries.firstOrNull { it.name == name } }
                if (d == null) {
                    when (key.first) {
                            Tab.TODAY -> TodayScreen(state, ready, profile.heightCm, onConnect, onSyncNow) { openDetail(it) }
                            Tab.ACTIVITY -> ActivityScreen(state) { openDetail(it) }
                            Tab.SLEEP -> SleepScreen(state, onOpenNightReport = { openDetail(Detail.NIGHT_REPORT) }) { entry -> selectedSleep = entry; openDetail(Detail.SLEEP) }
                            Tab.WORKOUTS -> WorkoutsScreen(
                                state = state,
                                onOpenWorkoutReview = { openDetail(Detail.WORKOUT_REVIEW) },
                            ) { w -> selectedWorkout = w; openDetail(Detail.WORKOUT) }
                            Tab.DEVICE -> DeviceScreen(
                                state = state, savedMac = savedMac, savedKey = savedKey, nearbyBands = nearbyBands,
                                onSave = onSave, onConnect = onConnect, onDisconnect = onDisconnect, onBattery = onBattery,
                                onStartScan = onStartScan, onStopScan = onStopScan,
                                onSelectBand = onSelectBand, onRequestAlarms = onRequestAlarms,
                                onOpenNotificationApps = { openDetail(Detail.NOTIFICATION_APPS) },
                                onToggleAlarm = onToggleAlarm,
                                onSetRaiseToWake = onSetRaiseToWake, onSyncNow = onSyncNow,
                                onRequestInfo = onRequestInfo,
                                onOpenSettings = { openDetail(Detail.BAND_SETTINGS) },
                                onOpenAlarms = { openDetail(Detail.ALARMS) },
                                onOpenProfile = { openDetail(Detail.PROFILE) },
                                onOpenExport = { openDetail(Detail.EXPORT) },
                                onOpenLanguage = { openDetail(Detail.LANGUAGE) },
                                onOpenCycle = { openDetail(Detail.CYCLE) },
                                onOpenTrends = { openDetail(Detail.TRENDS) },
                                onOpenReport = { openDetail(Detail.REPORT) },
                                onOpenCalendar = { openDetail(Detail.CALENDAR) },
                                onOpenQuietHours = { openDetail(Detail.QUIET_HOURS) },
                                onOpenWorkoutReview = { openDetail(Detail.WORKOUT_REVIEW) },
                                onOpenLogs = { openDetail(Detail.LOGS) },
                            )
                    }
                } else {
                    DetailHost(
                        detail = d, state = state, workout = selectedWorkout, sleep = selectedSleep,
                        profile = profile, cycleStarts = cycleStarts,
                        onBack = { closeDetail() },
                        onOpenDetail = { openDetail(it) },
                        onSaveLocalProfile = { profileStore.saveProfile(it); profile = it },
                        onAddCycle = { profileStore.addCycleStart(it); cycleStarts = profileStore.cycleStarts() },
                        onRemoveCycle = { profileStore.removeCycleStart(it); cycleStarts = profileStore.cycleStarts() },
                        onRequestHealthConnect = onRequestHealthConnect,
                        onBackupJson = onBackupJson,
                        onRestoreJson = onRestoreJson,
                        onConnect = onConnect, onDisconnect = onDisconnect, onBattery = onBattery,
                        onSyncTime = onSyncTime, onSyncNow = onSyncNow, onMeasureHeartRate = onMeasureHeartRate,
                        onRequestInfo = onRequestInfo,
                        onRequestAlarms = onRequestAlarms, onToggleAlarm = onToggleAlarm,
                        onCreateAlarm = onCreateAlarm, onEditAlarm = onEditAlarm, onDeleteAlarm = onDeleteAlarm,
                        onSaveProfile = onSaveProfile,
                        onExportCsv = onExportCsv,
                        onSetLanguage = onSetLanguage,
                        onRequestSettings = onRequestSettings,
                        onSetHeartRate = onSetHeartRate, onSetSleepTracking = onSetSleepTracking,
                        onSetSpo2 = onSetSpo2, onSetStress = onSetStress, onSetStanding = onSetStanding,
                        onSetGoalAlert = onSetGoalAlert, onSetOffWristLock = onSetOffWristLock,
                        onSetRaiseToWake = onSetRaiseToWake, onSetNightMode = onSetNightMode,
                        onSetAod = onSetAod, onSetSleepMode = onSetSleepMode,
                        onSetWorkoutShown = onSetWorkoutShown, onSetAppHidden = onSetAppHidden,
                        onSaveCalibration = onSaveCalibration,
                        onSendSilent = onSendSilent,
                        onUpdateWorkouts = onUpdateWorkouts,
                    )
                }
            }
            // Floating color-coded status / error pill banner visible on both tabs & detail pages
            AnimatedVisibility(
                visible = visibleNotice != null,
                modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp, vertical = 12.dp),
                enter = slideInVertically { it } + fadeIn(tween(220)) + scaleIn(initialScale = 0.94f),
                exit = slideOutVertically { it } + fadeOut(tween(160)) + scaleOut(targetScale = 0.94f),
            ) {
                val accent = if (isSuccessNotice) StepsGreen else MaterialTheme.colorScheme.error
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        IconBadge(if (isSuccessNotice) Lucide.Check else Lucide.Info, accent, 26.dp)
                        Text(
                            visibleNotice.orEmpty(),
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            Modifier.size(26.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                .clickable { dismissedNotice = uiError },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Lucide.X, contentDescription = "Dismiss", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Today

@Composable
private fun TodayScreen(
    state: BandUiState,
    ready: Boolean,
    heightCm: Int,
    onConnect: () -> Unit,
    onSyncNow: () -> Unit,
    onOpen: (Detail) -> Unit,
) {
    val health = state.health
    val day = health.today()
    val live = state.live
    val steps = max(day?.totalSteps ?: 0, live?.steps ?: 0)
    val kcal = max(day?.totalActiveKcal ?: 0, live?.calories ?: 0)
    val standing = max(day?.standingHours ?: 0, live?.standingHours ?: 0)
    val distance = day?.distanceMeters(heightCm) ?: 0
    val distanceEstimated = day?.distanceIsEstimated == true
    val hr = live?.heartRate ?: day?.avgHr
    val sleep = health.sleep.filterNot { it.nap }.maxByOrNull { it.end } ?: health.latestSleep()
    fun manualToday(kind: String) = health.manual.filter {
        it.kind == kind && it.time in dayStartSec(LocalDate.now()) until nextDayStartSec(LocalDate.now())
    }.maxByOrNull { it.time }?.value
    val spo2 = bestSpo2ForDay(health, LocalDate.now())
    val stress = day?.avgStress ?: manualToday("STRESS")
    val insights = HealthInsights.insights(health)
    val readiness = remember(health) { HealthInsights.readiness(health) }
    val briefing = remember(health) { HealthInsights.morningBriefing(health) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Summary", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                    Text(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                ConnectionPill(state, ready, onConnect)
            }
        }
        if (!ready) {
            item {
                StaggeredEntrance(0, "conn-card") {
                    HealthCard {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                if (state.phase == "Disconnected") "Connect your band" else "Connecting your band",
                                fontSize = 17.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface,
                            )
                            ConnectionProgress(state)
                            if (state.phase == "Disconnected") {
                                Text(
                                    "Showing data from your last sync below.",
                                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                PrimaryPill(if (state.busy) "Connecting…" else "Connect", onConnect, Modifier.weight(1f), enabled = !state.busy)
                                OutlinedPill("Sync", onSyncNow, Modifier.weight(1f), enabled = ready && !state.syncing)
                            }
                        }
                    }
                }
            }
        }
        item { StaggeredEntrance(1, "today-activity") {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    CardHeader(Lucide.Activity, MoveOrange, "Activity", "Daily goals") {
                        SyncLabel(state, onSyncNow)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        val ringsInteraction = remember { MutableInteractionSource() }
                        Box(
                            Modifier.size(132.dp).pressScale(ringsInteraction).clickable(
                                interactionSource = ringsInteraction,
                                indication = LocalIndication.current,
                                onClick = { onOpen(Detail.STEPS) },
                            ),
                            contentAlignment = Alignment.Center,
                        ) {
                            ActivityRings(steps = steps, kcal = kcal, standing = standing, modifier = Modifier.size(132.dp))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            RingLegend("Steps", steps.toString(), "/ $GOAL_STEPS", StepsGreen) { onOpen(Detail.STEPS) }
                            RingLegend("Calories", "$kcal", "/ $GOAL_KCAL kcal", MoveOrange) { onOpen(Detail.CALORIES) }
                            RingLegend("Standing", "$standing", "/ $GOAL_STANDING h", OxygenTeal) { onOpen(Detail.STANDING) }
                        }
                    }
                    val stepFraction = (steps.toFloat() / GOAL_STEPS).coerceIn(0f, 1f)
                    val stepPct = (stepFraction * 100f).roundToInt()
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("$stepPct% of step goal", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = StepsGreen)
                            Text("$steps / $GOAL_STEPS", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        SharedProgressBar(stepFraction, StepsGreen, height = 7.dp)
                    }
                    StatTiles(listOf(
                        Triple(if (distanceEstimated) "Distance (est.)" else "Distance", formatDistance(distance), StepsGreen),
                        Triple("Active", formatMinutes(day?.minutes?.count { (it.steps ?: 0) > 0 } ?: 0), MoveOrange),
                        Triple("Total kcal", day?.totalKcal?.toString() ?: "–", HeartRed),
                    ))
                }
            }
        } }
        item { StaggeredEntrance(2, "today-readiness") { ReadinessCard(readiness, onClick = { onOpen(Detail.READINESS) }) } }
        if (briefing.lines.isNotEmpty() || briefing.alerts.isNotEmpty()) {
            item { StaggeredEntrance(3, "today-briefing") { MorningBriefingCard(briefing, onClick = { onOpen(Detail.READINESS) }) } }
        }
        if (insights.isNotEmpty()) {
            item { InsightCards(insights) }
        }
        item { StaggeredEntrance(4, "today-vitals") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                MetricTile("Blood Oxygen", spo2?.let { "$it" } ?: "–", "%", OxygenTeal, Lucide.Droplets, { onOpen(Detail.SPO2) }, Modifier.weight(1f))
                MetricTile("Stress", stress?.toString() ?: "–", stressLevel(stress), StressOrange, Lucide.Brain, { onOpen(Detail.STRESS) }, Modifier.weight(1f))
            }
        } }
        item { StaggeredEntrance(5, "today-hr") {
            HealthCard(onClick = { onOpen(Detail.HEART) }) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.HeartPulse, HeartRed, "Heart Rate", "Today") {
                        Icon(Lucide.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    }
                    val points = heartRatePointsForDay(health, LocalDate.now(), state.live?.heartRate)
                    if (points.isNotEmpty()) {
                        LineChart(points, HeartRed, Modifier.fillMaxWidth().height(145.dp), minY = 40f, maxY = 180f, xLabels = listOf("0", "6", "12", "18", "24"), axisLabels = true, monitorStyle = true)
                    } else {
                        EmptyState(if (day?.avgHr != null) "Avg ${day.avgHr} bpm · timed samples not synced yet." else "Heart rate appears after you sync.")
                    }
                    StatTiles(listOf(
                        Triple("Resting", day?.restingHr?.toString() ?: "–", HeartRed),
                        Triple("Average", day?.avgHr?.toString() ?: "–", HeartRed),
                        Triple("Range", if (day?.minHr != null && day.maxHr != null) "${day.minHr}–${day.maxHr}" else "–", HeartRed),
                    ))
                    Text("Optical (PPG) pulse sensing · wellness estimate, not a medical ECG.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 14.sp)
                }
            }
        } }
        if (sleep != null) {
            item { StaggeredEntrance(6, "today-sleep") {
                HealthCard(onClick = { onOpen(Detail.SLEEP) }) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CardHeader(Lucide.Moon, SleepIndigo, "Sleep", "Last night") {
                            Icon(Lucide.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            BigValue(formatDuration(sleep.asleepMin), SleepIndigo)
                            Column {
                                Text("${formatTime(sleep.start)} – ${formatTime(sleep.end)}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(sleep.score?.let { "Sleep score $it" } ?: if (sleep.nap) "Nap" else "Recorded", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = SleepIndigo)
                            }
                        }
                        SleepStageBar(sleep)
                        SleepLegend(sleep)
                    }
                }
            } }
        }
        item { StaggeredEntrance(7, "today-standing") {
            HealthCard(onClick = { onOpen(Detail.STANDING) }) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.PersonStanding, OxygenTeal, "Standing", "By hour today") {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(30.dp).clip(RoundedCornerShape(9.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                                    .clickable { onOpen(Detail.CALENDAR) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Lucide.CalendarDays, contentDescription = "Calendar", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                            }
                            Icon(Lucide.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        }
                    }
                    StandingTimeline(day)
                }
            }
        } }
    }
}

@Composable
private fun RingLegend(label: String, value: String, sub: String, color: Color, onClick: () -> Unit = {}) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.pressScale(interaction).clickable(
            interactionSource = interaction,
            indication = LocalIndication.current,
            onClick = onClick,
        ).padding(vertical = 4.dp),
    ) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.width(4.dp))
                Text(sub, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 2.dp))
            }
        }
        Icon(Lucide.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun MetricTile(
    title: String,
    value: String,
    unit: String,
    color: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HealthCard(modifier, onClick = onClick) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(icon, color, 26.dp)
                Spacer(Modifier.width(8.dp))
                Text(title, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, modifier = Modifier.weight(1f))
                Icon(Lucide.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, letterSpacing = (-0.4).sp)
                Spacer(Modifier.width(4.dp))
                Text(unit, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
            }
        }
    }
}

// ---------------------------------------------------------------- Activity

@Composable
private fun ActivityScreen(state: BandUiState, onOpen: (Detail) -> Unit) {
    val health = state.health
    var range by remember { mutableStateOf(Range.DAY) }
    var anchor by remember { mutableStateOf(LocalDate.now()) }
    var openManual by remember { mutableStateOf<String?>(null) }
    var selectedBar by remember { mutableStateOf<Int?>(null) }
    var selectedPoint by remember { mutableStateOf<Pair<Long, Float>?>(null) }
    LaunchedEffect(range, anchor) { selectedBar = null; selectedPoint = null }
    val periodDays = periodDays(health, range, anchor)
    val today = health.day(anchor) ?: health.today()
    val days = if (range == Range.DAY) listOfNotNull(today) else periodDays
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Activity", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                Text("Movement and vitals", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            PeriodSelector(
                range, anchor, MoveOrange,
                hasData = { d -> (health.day(d)?.totalSteps ?: 0) > 0 || health.day(d)?.avgHr != null || health.day(d)?.avgSpo2 != null || health.day(d)?.avgStress != null },
                onRange = { range = it }, onAnchor = { anchor = it },
            )
        }
        item { StaggeredEntrance(0, "act-mins") {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val activeWeek = HealthInsights.activeMinutesWeek(health)
                    CardHeader(
                        Lucide.Activity, MoveOrange, "Active minutes",
                        "${today?.activeMinutes ?: 0} min today  ·  $activeWeek / $GOAL_ACTIVE_MIN this week",
                    )
                    SharedProgressBar(activeWeek.toFloat() / GOAL_ACTIVE_MIN, MoveOrange, height = 7.dp)
                    StatTiles(
                        listOf(
                            Triple("Today", "${today?.activeMinutes ?: 0} min", MoveOrange),
                            Triple("Week", "$activeWeek min", StepsGreen),
                            Triple("Vigorous", "${today?.vigorousMinutes ?: 0} min", HeartRed),
                        ),
                    )
                    if ((today?.activeMinutes ?: 0) == 0) {
                        Text("Active minutes appear once minute-detail files sync.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } }
        item {
            HealthCard(onClick = { onOpen(Detail.STEPS) }) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.Footprints, StepsGreen, "Steps", periodLabel(range, anchor))
                    if (range != Range.DAY) {
                        BarChart(
                            days.map { it?.totalSteps?.toFloat() },
                            days.map { it?.date?.let { d -> LocalDate.parse(d).format(DateTimeFormatter.ofPattern("EE", Locale.getDefault())) } ?: "" },
                            StepsGreen, Modifier.fillMaxWidth().height(150.dp), goal = GOAL_STEPS.toFloat(),
                            onSelect = { selectedBar = it },
                        )
                    }
                    val avg = days.mapNotNull { it?.totalSteps }.takeIf { it.isNotEmpty() }?.average()?.roundToInt()
                    StatTiles(listOf(
                        Triple("Average", avg?.toString() ?: "–", StepsGreen),
                        Triple("Best", days.mapNotNull { it?.totalSteps }.maxOrNull()?.toString() ?: "–", StepsGreen),
                        Triple("Distance", formatDistance(today?.totalDistanceM ?: 0), StepsGreen),
                    ))
                }
            }
        }
        item {
            HealthCard(onClick = { onOpen(Detail.CALORIES) }) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.Flame, MoveOrange, "Calories", periodLabel(range, anchor))
                    if (range != Range.DAY) {
                        BarChart(
                            days.map { it?.totalActiveKcal?.toFloat() },
                            days.map { it?.date?.let { d -> LocalDate.parse(d).format(DateTimeFormatter.ofPattern("EE", Locale.getDefault())) } ?: "" },
                            MoveOrange, Modifier.fillMaxWidth().height(130.dp), goal = GOAL_KCAL.toFloat(),
                            onSelect = { selectedBar = it },
                        )
                    }
                    StatTiles(listOf(
                        Triple("Active", "${today?.totalActiveKcal ?: 0} kcal", MoveOrange),
                        Triple("Total", today?.totalKcal?.let { "$it kcal" } ?: "–", MoveOrange),
                        Triple("Standing", "${today?.standingHours ?: 0} h", OxygenTeal),
                    ))
                }
            }
        }
        item {
            HealthCard(onClick = { onOpen(Detail.HEART) }) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.HeartPulse, HeartRed, "Heart Rate", periodLabel(range, anchor))
                    if (range == Range.DAY) {
                        val points = heartRatePointsForDay(health, anchor, state.live?.heartRate)
                        if (points.isNotEmpty()) LineChart(points, HeartRed, Modifier.fillMaxWidth().height(160.dp), minY = 40f, maxY = 180f, startSec = dayStartSec(anchor), endSec = nextDayStartSec(anchor), xLabels = dayHourLabels(), monitorStyle = true, onSelectPoint = { selectedPoint = it })
                        else EmptyState(if (today?.avgHr != null) "Daily average is ${today.avgHr} bpm; this sync did not include timed samples." else "No heart-rate samples yet.")
                    } else {
                        val vals = days.map { it?.avgHr?.toFloat() }
                        if (vals.any { it != null }) BarChart(vals, days.map { it?.date?.let { d -> LocalDate.parse(d).format(DateTimeFormatter.ofPattern("EE", Locale.getDefault())) } ?: "" }, HeartRed, Modifier.fillMaxWidth().height(160.dp), valueLabel = { it.roundToInt().toString() }, onSelect = { selectedBar = it })
                        else EmptyState("No heart-rate averages for this period.")
                    }
                    StatGrid(listOf(
                        Triple("Resting", today?.restingHr?.toString() ?: "–", HeartRed),
                        Triple("Average", today?.avgHr?.toString() ?: "–", HeartRed),
                        Triple("Max", today?.maxHr?.toString() ?: "–", HeartRed),
                        Triple("Min", today?.minHr?.toString() ?: "–", HeartRed),
                    ))
                }
            }
        }
        item {
            HealthCard(onClick = { onOpen(Detail.SPO2) }) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.Droplets, OxygenTeal, "Blood Oxygen", periodLabel(range, anchor))
                    val spo2Dates = periodDates(range, anchor)
                    val spo2Values = spo2Dates.map { bestSpo2ForDay(health, it) }
                    if (range == Range.DAY) {
                        val spo2Points = spo2PointsForDay(health, anchor)
                        val dayBest = bestSpo2ForDay(health, anchor)
                        if (spo2Points.isNotEmpty()) LineChart(spo2Points, OxygenTeal, Modifier.fillMaxWidth().height(130.dp), minY = 85f, maxY = 100f, startSec = dayStartSec(anchor), endSec = nextDayStartSec(anchor), xLabels = dayHourLabels(), labelSuffix = "%", onSelectPoint = { selectedPoint = it })
                        else EmptyState(if (dayBest != null) "Average is $dayBest%; this sync did not include timed samples." else "No blood-oxygen samples yet.")
                    } else {
                        if (spo2Values.any { it != null }) BarChart(spo2Values.map { it?.toFloat() }, periodLabels(spo2Dates, range), OxygenTeal, Modifier.fillMaxWidth().height(130.dp), valueLabel = { "${it.roundToInt()}" }, onSelect = { selectedBar = it })
                        else EmptyState("No blood-oxygen averages for this period.")
                    }
                    val dayManual = health.manual.filter { it.kind == "SPO2" && it.time in dayStartSec(anchor) until nextDayStartSec(anchor) }.map { it.value }
                    val daySamples = spo2PointsForDay(health, anchor).map { it.second.roundToInt() } + dayManual
                    val avgSpo2 = if (range == Range.DAY) bestSpo2ForDay(health, anchor) else spo2Values.filterNotNull().takeIf { it.isNotEmpty() }?.average()?.roundToInt()
                    val minSpo2 = today?.minSpo2 ?: daySamples.minOrNull() ?: spo2Values.filterNotNull().minOrNull()
                    val maxSpo2 = today?.maxSpo2 ?: daySamples.maxOrNull() ?: spo2Values.filterNotNull().maxOrNull()
                    StatTiles(listOf(
                        Triple("Average", avgSpo2?.let { "$it%" } ?: "–", OxygenTeal),
                        Triple("Min", minSpo2?.let { "$it%" } ?: "–", OxygenTeal),
                        Triple("Max", maxSpo2?.let { "$it%" } ?: "–", OxygenTeal),
                    ))
                }
            }
        }
        item {
            HealthCard(onClick = { onOpen(Detail.STRESS) }) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.Brain, StressOrange, "Stress", periodLabel(range, anchor))
                    if (range == Range.DAY) {
                        val points = stressPointsForDay(health, anchor)
                        if (points.isNotEmpty()) LineChart(points, StressOrange, Modifier.fillMaxWidth().height(130.dp), minY = 0f, maxY = 100f, startSec = dayStartSec(anchor), endSec = nextDayStartSec(anchor), xLabels = dayHourLabels(), onSelectPoint = { selectedPoint = it })
                        else EmptyState(if (today?.avgStress != null) "Daily average is ${today.avgStress}; this sync did not include timed samples." else "No stress samples yet.")
                    } else {
                        val vals = days.map { it?.avgStress?.toFloat() }
                        if (vals.any { it != null }) BarChart(vals, days.map { it?.date?.let { d -> LocalDate.parse(d).format(DateTimeFormatter.ofPattern("EE", Locale.getDefault())) } ?: "" }, StressOrange, Modifier.fillMaxWidth().height(130.dp), valueLabel = { it.roundToInt().toString() }, onSelect = { selectedBar = it })
                        else EmptyState("No stress averages for this period.")
                    }
                    StatTiles(listOf(
                        Triple("Average", today?.avgStress?.toString() ?: "–", StressOrange),
                        Triple("Min", today?.minStress?.toString() ?: "–", StressOrange),
                        Triple("Max", today?.maxStress?.toString() ?: "–", StressOrange),
                    ))
                }
            }
        }
        val manual = health.manual.filter { it.kind != "BLOOD_PRESSURE" }.sortedByDescending { it.time }
        if (manual.isNotEmpty()) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(top = 4.dp, start = 4.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SectionTitle("Measurements", "Latest ${minOf(5, manual.size)} of ${manual.size} readings")
                    val allInteraction = remember { MutableInteractionSource() }
                    Text(
                        "View all", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.pressScale(allInteraction, 0.92f).clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                            .clickable(interactionSource = allInteraction, indication = LocalIndication.current) { onOpen(Detail.MEASUREMENTS) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
            items(manual.take(5), key = { manualKey(it) }) { m ->
                val key = manualKey(m)
                Box(Modifier.animateItem()) {
                    MeasurementRow(m, expanded = openManual == key, onToggle = {
                        openManual = if (openManual == key) null else key
                    })
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Sleep

@Composable
private fun SleepScreen(state: BandUiState, onOpenNightReport: () -> Unit, onOpenSleep: (SleepEntry?) -> Unit) {
    val health = state.health
    var range by remember { mutableStateOf(Range.DAY) }
    var anchor by remember { mutableStateOf(LocalDate.now()) }
    val latest = health.latestSleep()
    val nights = periodSleepNights(health, range, anchor)
    val found = nights.mapNotNull { it.second }
    val anchorNight = nights.firstOrNull { it.first == anchor }?.second
    val featuredSleep = if (range == Range.DAY) anchorNight else latest
    val sleepTrend = remember(health, range, anchor) {
        HealthInsights.sleepTrend(health, if (range == Range.MONTH) 30 else 7, anchor.coerceAtMost(LocalDate.now()))
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Sleep", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                Text("Rest, stages and overnight trends", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            PeriodSelector(
                range, anchor, SleepIndigo,
                hasData = { d -> health.sleep.any { !it.nap && it.sleepDate == d } },
                onRange = { range = it }, onAnchor = { anchor = it },
            )
        }
        item { StaggeredEntrance(0, "sleep-report") {
            HealthCard(onClick = onOpenNightReport) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    CardHeader(Lucide.Waves, OxygenTeal, "Night report", "Overnight SpO₂, pulse & breathing notes") {
                        Icon(Lucide.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    }
                }
            }
        } }
        if (featuredSleep == null) {
            item { HealthCard { Column(Modifier.padding(18.dp)) { EmptyState("No sleep data yet. Wear the band to sleep, then sync.") } } }
        } else {
            item { StaggeredEntrance(1, "sleep-hero") {
                HealthCard(onClick = { onOpenSleep(featuredSleep) }) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(if (featuredSleep.nap) "Nap" else featuredSleep.sleepDate.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                AnimatedValueText(formatDuration(featuredSleep.asleepMin), 34.sp, SleepIndigo)
                                Text("${formatTime(featuredSleep.start)} – ${formatTime(featuredSleep.end)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            featuredSleep.score?.let { ScoreRing(it, SleepIndigo) }
                        }
                        SleepStageBar(featuredSleep, 16.dp)
                        SleepLegend(featuredSleep)
                        if (featuredSleep.hasTimelineData) {
                            Text(
                                if (featuredSleep.hasStageSegments) "24-hour timeline" else "Sleep · 24 hours",
                                fontSize = 12.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Sleep24HourTimeline(featuredSleep, featuredSleep.sleepDate, Modifier.fillMaxWidth())
                        }
                        val awakeMin = featuredSleep.minutes(SleepStage.AWAKE)
                        val sleepTiles = buildList {
                            featuredSleep.avgHr?.let { add(Triple("Avg HR", "$it bpm", HeartRed)) }
                            featuredSleep.avgSpo2?.let { add(Triple("Avg SpO₂", "$it%", OxygenTeal)) }
                            if (featuredSleep.awakeMin != null || awakeMin > 0) add(Triple("Awake", formatMinutes(awakeMin), AwakeOrange))
                        }
                        if (sleepTiles.isNotEmpty()) StatTiles(sleepTiles)
                        val debt = remember(health) { HealthInsights.sleepDebt(health) }
                        val reg = remember(health) { HealthInsights.bedtimeRegularity(health) }
                        if (debt > 0 || reg != null) {
                            val extraTiles = buildList {
                                if (debt > 0) add(Triple("Sleep debt", formatDuration(debt), if (debt >= 120) MoveOrange else SleepIndigo))
                                reg?.let { add(Triple("Bedtime spread", "${it.roundToInt()} min", SleepIndigo)) }
                                add(Triple("Goal", formatDuration(GOAL_SLEEP_MIN), SleepIndigo))
                            }
                            StatTiles(extraTiles)
                        }
                    }
                }
            } }
        }
        if (sleepTrend != null) {
            item { StaggeredEntrance(2, "sleep-patterns") {
                SleepPatternsCard(sleepTrend, onClick = { onOpenSleep(featuredSleep) })
            } }
        }
        // Only show the multi-day comparison chart card on Week/Month to avoid duplicating Day's 24h timeline.
        if (range != Range.DAY && found.isNotEmpty()) {
            item { StaggeredEntrance(3, "sleep-period") {
                HealthCard(onClick = { onOpenSleep(featuredSleep) }) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CardHeader(Lucide.Moon, SleepIndigo, "Duration", periodLabel(range, anchor))
                        BarChart(
                            nights.map { it.second?.asleepMin?.toFloat() },
                            nights.map { it.first.format(DateTimeFormatter.ofPattern("EE", Locale.getDefault())) },
                            SleepIndigo, Modifier.fillMaxWidth().height(150.dp), goal = 480f,
                            valueLabel = if (range == Range.WEEK) ({ formatDuration(it.roundToInt()) }) else null,
                        )
                        val avg = found.map { it.asleepMin }.average().roundToInt()
                        val summaryTiles = buildList {
                            add(Triple("Average", formatDuration(avg), SleepIndigo))
                            add(Triple("Best", formatDuration(found.maxOf { it.asleepMin }), SleepIndigo))
                            found.mapNotNull { it.score }.takeIf { it.isNotEmpty() }?.average()?.roundToInt()?.let {
                                add(Triple("Score", it.toString(), SleepIndigo))
                            }
                            add(Triple("Nights", "${found.size}/${nights.size}", SleepIndigo))
                        }
                        StatGrid(summaryTiles)
                    }
                }
            } }
        }
        val history = health.sleep.sortedByDescending { it.end }.take(20)
        if (history.isNotEmpty()) {
            item { SectionTitle("History", "Recent nights") }
            items(history, key = { "${it.start}-${it.end}" }) { entry ->
                Box(Modifier.animateItem()) {
                    SleepHistoryCard(entry) { onOpenSleep(entry) }
                }
            }
        }
    }
}

@Composable
internal fun SleepHistoryCard(entry: SleepEntry, onClick: (() -> Unit)? = null) {
    HealthCard(onClick = onClick) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(entry.sleepDate.format(DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.getDefault())), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    Text("${formatTime(entry.start)} – ${formatTime(entry.end)}${if (entry.nap) " · Nap" else ""}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(formatDuration(entry.asleepMin), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = SleepIndigo)
                    entry.score?.let { Text("Score $it", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
            SleepStageBar(entry, 10.dp)
        }
    }
}

// ---------------------------------------------------------------- Workouts

@Composable
private fun WorkoutsScreen(state: BandUiState, onOpenWorkoutReview: () -> Unit, onOpenWorkout: (WorkoutEntry) -> Unit) {
    val workouts = state.health.workouts
    val weekStart = LocalDate.now().minusDays(6).atStartOfDay(ZoneId.systemDefault()).toEpochSecond()
    val week = workouts.filter { it.start >= weekStart }
    val reviewCount = remember(state.health) { HealthInsights.workoutReview(state.health).size }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Workouts", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                Text("Sessions recorded on your band", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item { StaggeredEntrance(0, "wk-live") {
            val w = state.workout
            HealthCard(onClick = {}) {
                Row(Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(StepsGreen.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                        if (w.active) PulsingDot(StepsGreen, active = !w.paused, size = 10.dp)
                        else Icon(Lucide.Activity, contentDescription = null, tint = StepsGreen, modifier = Modifier.size(20.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            if (w.active) "Live workout" else "Live phone-assisted session",
                            fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            if (w.active) buildString {
                                append(w.status)
                                append(" · ")
                                append(formatDistance(w.distanceM))
                                w.heartRate?.let { append(" · $it bpm") }
                            } else "Shows live pace & heart rate when an outdoor workout runs on your band.",
                            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2,
                        )
                    }
                    Icon(Lucide.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                }
            }
        } }
        if (reviewCount > 0) {
            item {
                HealthCard(onClick = onOpenWorkoutReview) {
                    Row(Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IconBadge(Lucide.GitMerge, MoveOrange, 38.dp)
                        Column(Modifier.weight(1f)) {
                            Text("Workout review", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            Text("$reviewCount session${if (reviewCount == 1) "" else "s"} may be duplicate or overlapping", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Lucide.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.Dumbbell, MoveOrange, "This week", "Your last 7 days of training")
                    StatGrid(listOf(
                        Triple("Sessions", week.size.toString(), MoveOrange),
                        Triple("Distance", formatDistance(week.sumOf { it.distanceM ?: 0 }), StepsGreen),
                        Triple("Calories", "${week.sumOf { it.activeKcal ?: 0 }}", HeartRed),
                        Triple("Time", formatDuration(week.sumOf { it.duration } / 60), SleepIndigo),
                    ))
                }
            }
        }
        if (workouts.isNotEmpty()) {
            item {
                HealthCard {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CardHeader(Lucide.Dumbbell, MoveOrange, "Records", "Personal bests")
                        StatGrid(listOf(
                            Triple("Longest", workouts.maxByOrNull { it.distanceM ?: 0 }?.distanceM?.let { formatDistance(it) } ?: "–", StepsGreen),
                            Triple("Fastest pace", workouts.mapNotNull { it.avgPaceS }.filter { it > 0 }.minOrNull()?.let { formatPace(it) } ?: "–", SleepIndigo),
                            Triple("Max kcal", workouts.mapNotNull { it.activeKcal }.maxOrNull()?.toString() ?: "–", MoveOrange),
                        ))
                    }
                }
            }
        }
        if (workouts.isEmpty()) {
            item {
                HealthCard {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("No workouts yet", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        Text("Start a workout on the band. When it ends, connect and tap Sync now to bring it here.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            items(workouts, key = { it.key }) { workout ->
                Box(Modifier.animateItem()) {
                    WorkoutCard(workout) { onOpenWorkout(workout) }
                }
            }
        }
    }
}

@Composable
private fun WorkoutCard(w: WorkoutEntry, onClick: () -> Unit) {
    HealthCard(onClick = onClick) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(MoveOrange.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                    Text(SportNames.emoji(w.sport), fontSize = 20.sp)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(SportNames.name(w.sport), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(formatDateTime(w.start), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(formatDuration(w.duration / 60), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = MoveOrange)
            }
            StatTiles(listOf(
                Triple("Distance", w.distanceM?.let { formatDistance(it) } ?: "–", StepsGreen),
                Triple("Calories", w.activeKcal?.let { "$it kcal" } ?: "–", MoveOrange),
                Triple("Avg HR", w.avgHr?.let { "$it bpm" } ?: "–", HeartRed),
            ))
            val secondary = buildList {
                w.avgPaceS?.let { add("Pace ${formatPace(it)}") } ?: w.avgSpeedKmh?.let { add("%.1f km/h".format(it)) }
                w.maxHr?.let { add("Max $it bpm") }
                w.avgCadence?.let { add("Cadence $it") }
                w.steps?.let { add("$it steps") }
            }
            if (secondary.isNotEmpty()) {
                Text(secondary.joinToString("  ·  "), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
