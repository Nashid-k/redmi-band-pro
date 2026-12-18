package com.redmibandpro.apple.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.composables.icons.lucide.Activity
import com.composables.icons.lucide.AlarmClock
import com.composables.icons.lucide.Bell
import com.composables.icons.lucide.Brain
import com.composables.icons.lucide.Droplets
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.Dumbbell
import com.composables.icons.lucide.HeartPulse
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MapPin
import com.composables.icons.lucide.Moon
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.PersonStanding
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Settings
import com.composables.icons.lucide.Smartphone
import com.composables.icons.lucide.Sparkles
import com.composables.icons.lucide.Sun
import com.composables.icons.lucide.Target
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.Vibrate
import club.touchtech.openmemeband.protocol.features.AlarmRepeat
import club.touchtech.openmemeband.protocol.features.BandAlarm
import club.touchtech.openmemeband.protocol.features.BandContact
import club.touchtech.openmemeband.protocol.features.BandTask
import club.touchtech.openmemeband.protocol.features.EmergencySetup
import club.touchtech.openmemeband.protocol.features.TaskDraft
import club.touchtech.openmemeband.protocol.features.UserProfile
import com.redmibandpro.apple.band.BandUiState
import com.redmibandpro.apple.data.SleepEntry
import com.redmibandpro.apple.data.SportNames
import com.redmibandpro.apple.data.WorkoutEntry
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
internal fun DetailHost(
    detail: Detail,
    state: BandUiState,
    workout: WorkoutEntry?,
    sleep: SleepEntry?,
    profile: com.redmibandpro.apple.data.HealthProfile,
    cycleStarts: List<LocalDate>,
    onBack: () -> Unit,
    onOpenDetail: (Detail) -> Unit,
    onSaveLocalProfile: (com.redmibandpro.apple.data.HealthProfile) -> Unit = {},
    onAddCycle: (LocalDate) -> Unit = {},
    onRemoveCycle: (LocalDate) -> Unit = {},
    onRequestHealthConnect: () -> Unit = {},
    onBackupJson: () -> Unit = {},
    onRestoreJson: (String) -> Unit = {},
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onBattery: () -> Unit,
    onSyncTime: () -> Unit,
    onSyncNow: () -> Unit,
    onMeasureHeartRate: () -> Unit = {},
    onRequestInfo: () -> Unit,
    onRequestAlarms: () -> Unit,
    onToggleAlarm: (BandAlarm, Boolean) -> Unit,
    onCreateAlarm: (BandAlarm) -> Unit,
    onEditAlarm: (BandAlarm) -> Unit,
    onDeleteAlarm: (BandAlarm) -> Unit,
    onSaveProfile: (UserProfile) -> Unit,
    onExportCsv: () -> Unit,
    onSetLanguage: (String) -> Unit,
    onRequestSettings: () -> Unit,
    onSetHeartRate: (Boolean, Int, Boolean, Boolean) -> Unit,
    onSetSleepTracking: (Boolean?, Boolean?, Boolean?) -> Unit,
    onSetSpo2: (Int, Boolean) -> Unit,
    onSetStress: (Boolean, Boolean) -> Unit,
    onSetStanding: (Boolean) -> Unit,
    onSetGoalAlert: (Boolean) -> Unit,
    onSetOffWristLock: (Boolean) -> Unit,
    onSetRaiseToWake: (Boolean) -> Unit,
    onSetNightMode: (Int) -> Unit,
    onSetAod: (Int) -> Unit,
    onSetSleepMode: (Boolean) -> Unit,
    onSetWorkoutShown: (Int, Boolean) -> Unit = { _, _ -> },
    onSetAppHidden: (Int, Boolean) -> Unit = { _, _ -> },
    onSaveCalibration: (Int, Int, Double) -> Unit = { _, _, _ -> },
    onSendSilent: (Boolean) -> Unit = {},
    onUpdateWorkouts: (Set<String>, WorkoutEntry?) -> Unit = { _, _ -> },
) {
    when (detail) {
        Detail.STEPS -> PeriodStepsDetail(state, onBack)
        Detail.STANDING -> StandingDetail(state, onBack)
        Detail.MEASUREMENTS -> MeasurementsDetail(state, onBack)
        Detail.HEART -> PeriodHeartDetail(state, onBack, onMeasureHeartRate)
        Detail.SLEEP -> PeriodSleepDetail(state, sleep, onBack)
        Detail.SPO2 -> PeriodSpo2Detail(state, onBack, onSyncNow)
        Detail.STRESS -> PeriodStressDetail(state, onBack, onSyncNow)
        Detail.CALORIES -> PeriodCaloriesDetail(state, onBack)
        Detail.WORKOUT -> WorkoutDetail(workout, onBack)
        Detail.CALENDAR -> CalendarDetail(state, onBack) { onOpenDetail(Detail.STEPS) }
        Detail.TRENDS -> PeriodTrendsDetail(state, onBack) { onOpenDetail(it) }
        Detail.REPORT -> ReportDetail(state, onBack)
        Detail.CYCLE -> CycleDetail(state, cycleStarts, onAddCycle, onRemoveCycle, onBack)
        Detail.BAND_SETTINGS -> BandSettingsDetail(
            state, onBack, onRequestSettings, onSetHeartRate, onSetSleepTracking, onSetSpo2, onSetStress,
            onSetStanding, onSetGoalAlert, onSetOffWristLock, onSetRaiseToWake, onSetNightMode, onSetAod, onSetSleepMode,
            onSetWorkoutShown, onSetAppHidden,
        )
        Detail.ALARMS -> AlarmsDetail(state, onBack, onRequestAlarms, onToggleAlarm, onCreateAlarm, onEditAlarm, onDeleteAlarm)
        Detail.NOTIFICATION_APPS -> NotificationAppsDetail(onBack)
        Detail.PROFILE -> ProfileDetail(state, onBack, onSaveLocalProfile, onSaveProfile)
        Detail.EXPORT -> ExportDetail(state, onBack, onExportCsv, onRequestHealthConnect, onBackupJson, onRestoreJson)
        Detail.LANGUAGE -> LanguageDetail(state, onBack, onSetLanguage)
        Detail.LOGS -> LogsDetail(state, onBack)
        Detail.CALIBRATION -> CalibrationDetail(state, onBack, onSaveCalibration)
        Detail.QUIET_HOURS -> QuietHoursDetail(state, onBack, onSendSilent)
        Detail.NIGHT_REPORT -> NightReportDetail(state, onBack)
        Detail.READINESS -> ReadinessDetail(state, onBack)
        Detail.WORKOUT_REVIEW -> WorkoutReviewDetail(state, onBack, onUpdateWorkouts)
    }
}

@Composable
private fun WorkoutDetail(w: WorkoutEntry?, onBack: () -> Unit) {
    if (w == null) {
        DetailScaffold("Workout", "No workout selected", MoveOrange, Lucide.Dumbbell, onBack) {
            item { EmptyState("Choose a workout from the Workouts tab.") }
        }
        return
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tcxMessage by remember { mutableStateOf<String?>(null) }
    var exportBusy by remember { mutableStateOf(false) }
    DetailScaffold(SportNames.name(w.sport), formatDateTime(w.start), MoveOrange, Lucide.Dumbbell, onBack) {
        item {
            HealthCard {
                Column(Modifier.padding(20.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(formatDuration(w.duration / 60), fontSize = 38.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = MoveOrange, letterSpacing = (-0.5).sp)
                            Text("${formatDateTime(w.start)} – ${formatTime(w.end)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconBadge(Lucide.Dumbbell, MoveOrange, 54.dp)
                    }
                    OutlinedPill(
                        if (exportBusy) "Saving…" else "Export TCX",
                        {
                            if (!exportBusy) {
                                exportBusy = true
                                scope.launch {
                                    val path = runCatching {
                                        withContext(Dispatchers.IO) { com.redmibandpro.apple.data.HealthExport.saveTcx(context, w) }
                                    }.getOrNull()
                                    exportBusy = false
                                    tcxMessage = if (path != null) "Saved to $path" else "Could not save the TCX file"
                                }
                            }
                        },
                        Modifier.fillMaxWidth(), enabled = !exportBusy, icon = Lucide.Download,
                    )
                    tcxMessage?.let { Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle("Performance", "Details")
                    StatGrid(listOf(
                        Triple("Distance", w.distanceM?.let { formatDistance(it) } ?: "–", StepsGreen),
                        Triple("Active kcal", w.activeKcal?.let { "$it" } ?: "–", MoveOrange),
                        Triple("Total kcal", w.totalKcal?.let { "$it" } ?: "–", HeartRed),
                        Triple("Avg HR", w.avgHr?.toString() ?: "–", HeartRed),
                        Triple("Max HR", w.maxHr?.toString() ?: "–", HeartRed),
                        Triple("Min HR", w.minHr?.toString() ?: "–", OxygenTeal),
                        Triple("Pace", w.avgPaceS?.let { formatPace(it) } ?: w.avgSpeedKmh?.let { "%.1f km/h".format(it) } ?: "–", SleepIndigo),
                        Triple("Max speed", w.maxSpeedKmh?.let { "%.1f km/h".format(it) } ?: "–", SleepIndigo),
                        Triple("Cadence", w.avgCadence?.toString() ?: "–", OxygenTeal),
                        Triple("Ascent", w.ascentM?.let { "${it.roundToInt()} m" } ?: "–", StepsGreen),
                        Triple("Steps", w.steps?.toString() ?: "–", StepsGreen),
                    ))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlarmsDetail(
    state: BandUiState,
    onBack: () -> Unit,
    onRequestAlarms: () -> Unit,
    onToggleAlarm: (BandAlarm, Boolean) -> Unit,
    onCreateAlarm: (BandAlarm) -> Unit,
    onEditAlarm: (BandAlarm) -> Unit,
    onDeleteAlarm: (BandAlarm) -> Unit,
) {
    val ready = state.phase == "Ready"
    var editing by remember { mutableStateOf<BandAlarm?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    DetailScaffold("Alarms", "Alarms on the band", MoveOrange, Lucide.AlarmClock, onBack) {
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text("${state.alarms.size} alarm(s)", fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            Text(if (ready) "Add, edit or switch an alarm." else "Connect to manage alarms.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedPill("Load", onRequestAlarms, enabled = ready, icon = Lucide.Bell)
                    }
                    PrimaryPill("Add alarm", { editing = null; showDialog = true }, Modifier.fillMaxWidth(), enabled = ready, icon = Lucide.Plus)
                }
            }
        }
        if (state.alarms.isEmpty()) {
            item { HealthCard { Column(Modifier.padding(18.dp)) { EmptyState("No alarms loaded yet. Tap Load after connecting.") } } }
        } else {
            items(state.alarms, key = { "${it.id}-${it.hour}-${it.minute}-${it.repeat}" }) { alarm ->
                HealthCard(Modifier.animateItem()) {
                    Row(Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("%02d:%02d".format(alarm.hour, alarm.minute), fontSize = 22.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Text(alarmRepeatLabel(alarm), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { editing = alarm; showDialog = true }, enabled = ready) {
                            Icon(Lucide.Pencil, contentDescription = "Edit", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDeleteAlarm(alarm) }, enabled = ready) {
                            Icon(Lucide.Trash2, contentDescription = "Delete", tint = HeartRed, modifier = Modifier.size(18.dp))
                        }
                        androidx.compose.material3.Switch(
                            checked = alarm.enabled,
                            enabled = ready,
                            onCheckedChange = { onToggleAlarm(alarm, it) },
                            colors = androidx.compose.material3.SwitchDefaults.colors(checkedTrackColor = MoveOrange),
                        )
                    }
                }
            }
        }
    }
    if (showDialog) {
        AlarmDialog(
            initial = editing,
            onDismiss = { showDialog = false },
            onSave = { alarm ->
                if (alarm.id == null) onCreateAlarm(alarm) else onEditAlarm(alarm)
                showDialog = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlarmDialog(initial: BandAlarm?, onDismiss: () -> Unit, onSave: (BandAlarm) -> Unit) {
    val timeState = rememberTimePickerState(
        initialHour = initial?.hour ?: 7,
        initialMinute = initial?.minute ?: 0,
        is24Hour = true,
    )
    var repeat by remember { mutableStateOf(initial?.repeat ?: AlarmRepeat.DAILY) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New alarm" else "Edit alarm") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TimeInput(state = timeState)
                ChoiceChips(
                    listOf(AlarmRepeat.ONCE to "Once", AlarmRepeat.DAILY to "Daily", AlarmRepeat.MON_TO_FRI to "Mon–Fri"),
                    repeat, MoveOrange,
                ) { repeat = it }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(BandAlarm(initial?.id, timeState.hour, timeState.minute, repeat, initial?.days ?: 0, true, initial?.smart ?: false))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun BandSettingsDetail(
    state: BandUiState,
    onBack: () -> Unit,
    onRequestSettings: () -> Unit,
    onSetHeartRate: (Boolean, Int, Boolean, Boolean) -> Unit,
    onSetSleepTracking: (Boolean?, Boolean?, Boolean?) -> Unit,
    onSetSpo2: (Int, Boolean) -> Unit,
    onSetStress: (Boolean, Boolean) -> Unit,
    onSetStanding: (Boolean) -> Unit,
    onSetGoalAlert: (Boolean) -> Unit,
    onSetOffWristLock: (Boolean) -> Unit,
    onSetRaiseToWake: (Boolean) -> Unit,
    onSetNightMode: (Int) -> Unit,
    onSetAod: (Int) -> Unit,
    onSetSleepMode: (Boolean) -> Unit,
    onSetWorkoutShown: (Int, Boolean) -> Unit,
    onSetAppHidden: (Int, Boolean) -> Unit,
) {
    val s = state.settings
    val ready = state.phase == "Ready"
    val anyLoaded = s.heartRate != null || s.spo2 != null || s.stress != null || s.standing != null ||
        s.sleepTracking != null || s.goalAlert != null || s.offWristLock != null || s.raiseToWake != null || s.nightMode != null ||
        s.aod != null || s.sleepMode != null || s.menu != null || s.workouts != null
    var workoutsExpanded by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(ready) { if (ready) onRequestSettings() }
    DetailScaffold("Band Settings", "All controls from Mi Fitness", MaterialTheme.colorScheme.primary, Lucide.Settings, onBack) {
        item {
            SettingsCard("Find devices", Lucide.MapPin, MoveOrange) {
                Text(
                    "Redmi Smart Band Pro cannot be located from the phone. To find your phone, open Find phone from the band’s app list or control panel while Bluetooth is connected.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (!ready) {
            item { HealthCard { Column(Modifier.padding(18.dp)) { EmptyState("Connect to the band to read and change these settings.") } } }
        } else if (!anyLoaded) {
            item {
                HealthCard {
                    Text("Reading settings from the band…", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
                }
            }
        }

        s.heartRate?.let { hr ->
            item {
                SettingsCard("Heart rate", Lucide.HeartPulse, HeartRed) {
                    SettingSwitch("Continuous monitoring", "Measure heart rate during the day", hr.enabled, ready, HeartRed) { onSetHeartRate(!hr.enabled, hr.intervalMinutes, hr.highAlert, hr.lowAlert) }
                    Text("Interval", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    ChoiceChips(
                        listOf(0 to "Smart", 1 to "1 min", 10 to "10 min", 30 to "30 min"),
                        hr.intervalMinutes, HeartRed,
                    ) { onSetHeartRate(true, it, hr.highAlert, hr.lowAlert) }
                    Text("Picking an interval turns continuous monitoring on. The band starts the new timing from the next reading.", fontSize = 11.sp, lineHeight = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    SettingSwitch("High heart-rate alert", "Vibrate when the rate is too high", hr.highAlert, ready, HeartRed) { onSetHeartRate(hr.enabled, hr.intervalMinutes, !hr.highAlert, hr.lowAlert) }
                    SettingSwitch("Low heart-rate alert", "Vibrate when the rate is too low", hr.lowAlert, ready, HeartRed) { onSetHeartRate(hr.enabled, hr.intervalMinutes, hr.highAlert, !hr.lowAlert) }
                }
            }
        }

        s.sleepTracking?.takeIf { it.anyOffered }?.let { st ->
            item {
                SettingsCard("Sleep tracking", Lucide.Moon, SleepIndigo) {
                    st.advanced?.let { on ->
                        SettingSwitch("Advanced sleep monitoring", "Track deep, light and REM stages", on, ready, SleepIndigo) { onSetSleepTracking(!on, st.breathingQuality, st.respiratoryRate) }
                    }
                    st.breathingQuality?.let { on ->
                        SettingSwitch("Breathing quality", "Measure breathing during sleep", on, ready, SleepIndigo) { onSetSleepTracking(st.advanced, !on, st.respiratoryRate) }
                    }
                    st.respiratoryRate?.let { on ->
                        SettingSwitch("Respiratory rate", "Measure breaths per minute during sleep", on, ready, SleepIndigo) { onSetSleepTracking(st.advanced, st.breathingQuality, !on) }
                    }
                }
            }
        }

        s.spo2?.let { sp ->
            item {
                SettingsCard("Blood oxygen", Lucide.Droplets, OxygenTeal) {
                    Text("Mode", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    ChoiceChips(listOf(0 to "Off", 1 to "Sleep", 2 to "All day"), sp.mode, OxygenTeal) { onSetSpo2(it, sp.lowAlert) }
                    SettingSwitch("Low oxygen alert", "Vibrate when SpO₂ is low", sp.lowAlert, ready, OxygenTeal) { onSetSpo2(sp.mode, !sp.lowAlert) }
                }
            }
        }

        s.stress?.let { st ->
            item {
                SettingsCard("Stress", Lucide.Brain, StressOrange) {
                    SettingSwitch("All-day stress", "Measure stress through the day", st.allDay, ready, StressOrange) { onSetStress(!st.allDay, st.relaxReminder) }
                    SettingSwitch("Relax reminders", "Remind me to breathe when stress is high", st.relaxReminder, ready, StressOrange) { onSetStress(st.allDay, !st.relaxReminder) }
                }
            }
        }

        s.standing?.let { st ->
            item {
                SettingsCard("Standing reminders", Lucide.PersonStanding, StepsGreen) {
                    SettingSwitch(
                        if (st.enabled) "On · ${st.start}–${st.end}" else "Off",
                        "Remind me to stand up and move", st.enabled, ready, StepsGreen,
                    ) { onSetStanding(!st.enabled) }
                }
            }
        }

        s.goalAlert?.let { g ->
            item {
                SettingsCard("Goal alerts", Lucide.Target, MoveOrange) {
                    SettingSwitch("Vibrate at daily goal", "When steps, calories or standing goal is reached", g.enabled, ready, MoveOrange) { onSetGoalAlert(!g.enabled) }
                }
            }
        }

        s.offWristLock?.let { l ->
            item {
                SettingsCard("Off-wrist lock", Lucide.Smartphone, HeartRed) {
                    SettingSwitch("Lock when taken off", "Ask for the band PIN when not worn", l.enabled, ready, HeartRed) { onSetOffWristLock(!l.enabled) }
                }
            }
        }

        s.raiseToWake?.let { r ->
            item {
                SettingsCard("Raise to wake", Lucide.Sparkles, MaterialTheme.colorScheme.primary) {
                    SettingSwitch(
                        if (r.mode == 2) "Off" else if (r.mode == 1) "Scheduled · ${r.start}–${r.end}" else "All day",
                        "Turn the screen on when you lift your wrist", r.mode != 2, ready, MaterialTheme.colorScheme.primary,
                    ) { onSetRaiseToWake(!(r.mode != 2)) }
                }
            }
        }

        s.nightMode?.let { n ->
            item {
                SettingsCard("Night mode", Lucide.Moon, DeepBlue) {
                    Text("Dim the screen", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    ChoiceChips(listOf(1 to "Off", 2 to "Sunset", 3 to "Schedule"), n.mode, DeepBlue) { onSetNightMode(it) }
                    Text(
                        if (n.mode == 1) "Night mode is off." else "Schedule ${n.start}–${n.end}",
                        fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        s.aod?.let { a ->
            item {
                SettingsCard("Always-on display", Lucide.Sun, AwakeOrange) {
                    Text("Keep the time visible", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    ChoiceChips(listOf(2 to "Off", 3 to "Smart", 1 to "Schedule"), a.mode, AwakeOrange) { onSetAod(it) }
                    if (a.mode == 1) {
                        Text("Schedule ${a.start}–${a.end}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        s.sleepMode?.let { sm ->
            item {
                SettingsCard("Sleep mode", Lucide.Moon, SleepIndigo) {
                    SettingSwitch(
                        if (sm.enabled) "On · ${sm.start}–${sm.end}" else "Off",
                        "Quiet the band: no wrist wake, no buzz", sm.enabled, ready, SleepIndigo,
                    ) { onSetSleepMode(!sm.enabled) }
                }
            }
        }

        s.workouts?.let { wl ->
            item {
                val shownCount = wl.items.take(30).count { it.shown }
                AnimatedExpandableCard(
                    icon = Lucide.Activity,
                    color = MoveOrange,
                    title = "Workout list",
                    subtitle = "$shownCount of ${wl.items.take(30).size} sports shown on band",
                    expanded = workoutsExpanded,
                    onToggle = { workoutsExpanded = !workoutsExpanded },
                ) {
                    Text("Choose the sports shown in the band Workout app.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    wl.items.take(30).forEach { item ->
                        val label = com.redmibandpro.apple.data.SportNames.name(item.code)
                        SettingSwitch(
                            label.ifBlank { "Workout ${item.code}" },
                            if (item.code == 0) "Keep at least one sport" else "Show in the band workout list",
                            item.shown, ready && wl.canHide(item), MoveOrange,
                        ) { onSetWorkoutShown(item.code, !item.shown) }
                    }
                }
            }
        }

        s.menu?.let { menu ->
            item {
                val shownCount = menu.items.take(30).count { !it.hidden }
                AnimatedExpandableCard(
                    icon = Lucide.Settings,
                    color = MaterialTheme.colorScheme.primary,
                    title = "App menu",
                    subtitle = "$shownCount of ${menu.items.take(30).size} items shown on band",
                    expanded = menuExpanded,
                    onToggle = { menuExpanded = !menuExpanded },
                ) {
                    Text("Show or hide items in the band main menu.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    menu.items.take(30).forEach { item ->
                        SettingSwitch(
                            item.name.ifBlank { item.code.ifBlank { "Item ${item.index + 1}" } },
                            if (item.locked) "Locked by the band" else "Show in the band menu",
                            !item.hidden, ready && (!item.locked || item.hidden),
                            MaterialTheme.colorScheme.primary,
                        ) { onSetAppHidden(item.index, !item.hidden) }
                    }
                }
            }
        }

        if (ready && !anyLoaded) {
            item { EmptyState("The band has not sent its settings yet. Reconnect and open this page again.") }
        }
    }
}

