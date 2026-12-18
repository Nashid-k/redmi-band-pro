package com.redmibandpro.apple.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Battery
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.FileText
import com.composables.icons.lucide.Languages
import com.composables.icons.lucide.Upload
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.User
import club.touchtech.openmemeband.protocol.features.UserProfile
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.redmibandpro.apple.band.BandUiState
import com.redmibandpro.apple.data.HealthProfile
import java.time.LocalDate

@Composable
internal fun ProfileDetail(
    state: BandUiState,
    onBack: () -> Unit,
    onSaveLocalProfile: (HealthProfile) -> Unit,
    onSaveProfile: (UserProfile) -> Unit,
) {
    val context = LocalContext.current
    val savedProfile = remember { com.redmibandpro.apple.data.ProfileStore(context).profile() }
    var height by rememberSaveable { mutableStateOf(savedProfile.heightCm.toString()) }
    var weight by rememberSaveable { mutableStateOf("65") }
    var birthYear by rememberSaveable { mutableStateOf(savedProfile.birthYear.toString()) }
    var sex by rememberSaveable { mutableStateOf(savedProfile.sex) }
    var goalSteps by rememberSaveable { mutableStateOf("8000") }
    var goalCalories by rememberSaveable { mutableStateOf("350") }
    var goalStanding by rememberSaveable { mutableStateOf("12") }
    var goalMoving by rememberSaveable { mutableStateOf("30") }
    var saveMessage by rememberSaveable { mutableStateOf<String?>(null) }
    val ready = state.phase == "Ready"

    DetailScaffold("Profile & Goals", "Used by the band for calories and goals", MaterialTheme.colorScheme.primary, Lucide.User, onBack) {
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("The band has no read for this profile. It is write-only, so check the values before you save.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (!ready) Text("Connect to the band to save.", fontSize = 12.sp, color = HeartRed)
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("Body", "Used for distance & calorie estimates")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.weight(1f)) { AppleField(height, { height = it }, "Height (cm)") }
                        Box(Modifier.weight(1f)) { AppleField(weight, { weight = it }, "Weight (kg)") }
                    }
                    AppleField(birthYear, { birthYear = it }, "Birth year")
                    Text("Sex", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    ChoiceChips(listOf(1 to "Male", 2 to "Female"), sex, MaterialTheme.colorScheme.primary) { sex = it }
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("Daily goals", "Sent to your band when connected")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.weight(1f)) { AppleField(goalSteps, { goalSteps = it }, "Steps") }
                        Box(Modifier.weight(1f)) { AppleField(goalCalories, { goalCalories = it }, "Calories") }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.weight(1f)) { AppleField(goalStanding, { goalStanding = it }, "Standing (h)") }
                        Box(Modifier.weight(1f)) { AppleField(goalMoving, { goalMoving = it }, "Moving (min)") }
                    }
                }
            }
        }
        item {
            PrimaryPill(
                if (ready) "Save & send to band" else "Save on phone",
                {
                    val year = birthYear.toIntOrNull()?.coerceIn(1900, LocalDate.now().year) ?: 1990
                    onSaveLocalProfile(HealthProfile(year, sex, height.toIntOrNull()?.coerceIn(100, 230) ?: savedProfile.heightCm))
                    if (ready) {
                        onSaveProfile(
                            UserProfile(
                                heightCm = height.toIntOrNull()?.coerceIn(80, 250) ?: 170,
                                weightKg = weight.toFloatOrNull()?.coerceIn(20f, 300f) ?: 65f,
                                birthday = LocalDate.of(year, 1, 1),
                                sex = sex,
                                goalSteps = goalSteps.toIntOrNull()?.coerceIn(1000, 100_000) ?: 8000,
                                goalCalories = goalCalories.toIntOrNull()?.coerceIn(50, 5000) ?: 350,
                                goalStandingHours = goalStanding.toIntOrNull()?.coerceIn(1, 24) ?: 12,
                                goalMovingMinutes = goalMoving.toIntOrNull()?.coerceIn(1, 600) ?: 30,
                            ),
                        )
                    }
                    saveMessage = if (ready) "Saved on this phone and sent to the band." else "Saved on this phone. Connect to send goals to the band."
                },
                Modifier.fillMaxWidth(),
                enabled = true,
                icon = Lucide.Check,
            )
        }
        saveMessage?.let { msg ->
            item {
                HealthCard {
                    Row(Modifier.padding(14.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Lucide.Check, StepsGreen, 26.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(msg, fontSize = 12.sp, color = StepsGreen, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ExportDetail(
    state: BandUiState,
    onBack: () -> Unit,
    onExportCsv: () -> Unit,
    onRequestHealthConnect: () -> Unit,
    onBackupJson: () -> Unit,
    onRestoreJson: (String) -> Unit,
) {
    val health = state.health
    val context = LocalContext.current
    var restoreMessage by rememberSaveable { mutableStateOf<String?>(null) }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (text.isNullOrBlank()) restoreMessage = "Could not read the backup file."
            else {
                onRestoreJson(text)
                restoreMessage = "Backup restored. Sync again to refresh the band copy."
            }
        }
    }
    DetailScaffold("Export Data", "Save your health data as CSV", StepsGreen, Lucide.Download, onBack) {
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("Your data", "On this phone")
                    StatGrid(listOf(
                        Triple("Days", "${health.days.size}", StepsGreen),
                        Triple("Sleep", "${health.sleep.size}", SleepIndigo),
                        Triple("Workouts", "${health.workouts.size}", MoveOrange),
                        Triple("Readings", "${health.manual.size}", OxygenTeal),
                    ))
                    Text("Last sync: ${lastSyncLabel(health.lastSync)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    PrimaryPill("Export CSV", onExportCsv, Modifier.fillMaxWidth(), icon = Lucide.Download)
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Where the file goes", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    Text("The file is saved to Downloads/BandPro. Open it with a spreadsheet app. It has daily totals, minute samples, sleep, workouts and manual readings.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("Backup", "Full health data as JSON")
                    PrimaryPill("Backup to Downloads/BandPro", onBackupJson, Modifier.fillMaxWidth(), icon = Lucide.Download)
                    OutlinedPill("Restore from backup", { runCatching { restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) } }, Modifier.fillMaxWidth(), icon = Lucide.Upload)
                    restoreMessage?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary) }
                    Text("Backup keeps days, minute samples, sleep, workouts, readings and sync keys. A restore replaces all health data on this phone.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("Health Connect", "Share with other health apps")
                    Text("Writes steps, active calories, heart rate, SpO₂, sleep stages and workouts to Health Connect. Requires the Health Connect app on the phone.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    PrimaryPill("Sync to Health Connect", onRequestHealthConnect, Modifier.fillMaxWidth(), icon = Lucide.RefreshCw)
                }
            }
        }
    }
}

@Composable
internal fun LanguageDetail(
    state: BandUiState,
    onBack: () -> Unit,
    onSetLanguage: (String) -> Unit,
) {
    val ready = state.phase == "Ready"
    val languages = listOf(
        "en_us" to "English (US)",
        "en_gb" to "English (UK)",
        "es_es" to "Spanish",
        "fr_fr" to "French",
        "de_de" to "German",
        "it_it" to "Italian",
        "pt_br" to "Portuguese (Brazil)",
        "ru_ru" to "Russian",
        "tr_tr" to "Turkish",
        "ar_sa" to "Arabic",
        "hi_in" to "Hindi",
        "zh_cn" to "Chinese (Simplified)",
        "ja_jp" to "Japanese",
        "ko_kr" to "Korean",
    )
    DetailScaffold("Language", "Change the band's display language", SleepIndigo, Lucide.Languages, onBack) {
        item {
            HealthCard {
                Column(Modifier.padding(18.dp)) {
                    Text(
                        if (ready) "The band does not report its current language. Pick one and check the band screen."
                        else "Connect to the band to change the language.",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        items(languages, key = { it.first }) { (code, name) ->
            HealthCard(onClick = if (ready) ({ onSetLanguage(code) }) else null) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(name, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                        Text(code, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Lucide.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
internal fun LogsDetail(state: BandUiState, onBack: () -> Unit) {
    DetailScaffold("Diagnostics", "Commands sent and received", MaterialTheme.colorScheme.primary, Lucide.FileText, onBack) {
        item {
            HealthCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTiles(listOf(
                        Triple("Phase", state.phase, if (state.phase == "Ready") StepsGreen else MoveOrange),
                        Triple("Battery", state.battery.ifBlank { "–" }, MaterialTheme.colorScheme.primary),
                        Triple("Firmware", state.firmware.ifBlank { "–" }, SleepIndigo),
                    ))
                    KeyValue("Last event", state.lastEvent.ifBlank { "–" })
                    KeyValue("Last sent", state.lastAction.ifBlank { "–" })
                }
            }
        }
        item { SectionTitle("Log", "Latest ${minOf(100, state.log.size)} of ${state.log.size} lines") }
        item {
            HealthCard {
                Column(
                    Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (state.log.isEmpty()) {
                        EmptyState("No log lines recorded yet.")
                    } else {
                        state.log.takeLast(100).asReversed().forEach { line ->
                            Text(
                                line,
                                fontSize = 10.sp,
                                lineHeight = 14.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
