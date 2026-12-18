package com.redmibandpro.apple.ui

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.CloudDownload
import com.composables.icons.lucide.KeyRound
import com.composables.icons.lucide.LogIn
import com.composables.icons.lucide.LogOut
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RefreshCw
import com.redmibandpro.apple.BandApp
import com.redmibandpro.apple.XiaomiLoginActivity
import com.redmibandpro.apple.band.BandUiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun regionLabel(region: String): String = when (region) {
    "i2" -> "India (i2)"
    "sg" -> "Singapore (sg)"
    "us" -> "United States (us)"
    "de" -> "Europe (de)"
    "ru" -> "Russia (ru)"
    "cn" -> "China (cn)"
    else -> region.ifBlank { "Unknown" }
}

private fun formatStamp(ms: Long): String {
    if (ms <= 0L) return "Never"
    return Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.getDefault()))
}

@Composable
internal fun MiAccountDetail(state: BandUiState, onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as BandApp
    val manager = app.miCloud
    val status by manager.status.collectAsState()
    var manual by remember { mutableStateOf(false) }
    var userId by remember { mutableStateOf("") }
    var passToken by remember { mutableStateOf("") }

    val loginLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uid = result.data?.getStringExtra(XiaomiLoginActivity.EXTRA_USER_ID).orEmpty()
            val token = result.data?.getStringExtra(XiaomiLoginActivity.EXTRA_PASS_TOKEN).orEmpty()
            val cUser = result.data?.getStringExtra(XiaomiLoginActivity.EXTRA_C_USER_ID).orEmpty()
            if (uid.isNotBlank() && token.isNotBlank()) manager.signIn(uid, token, cUser)
        }
    }

    DetailScaffold("Mi account", "Sync your Mi Fitness cloud data", DeepBlue, Lucide.CloudDownload, onBack) {
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardHeader(Lucide.CloudDownload, DeepBlue, "Mi Fitness cloud", "Unofficial · your own account") {}
                    if (!status.signedIn) {
                        Text(
                            "Sign in with the Xiaomi account you use in Mi Fitness. The sign-in page is Xiaomi's own page. Band Pro stores a login token on this phone, never your password.",
                            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 19.sp,
                        )
                        PrimaryPill(
                            "Sign in with Xiaomi",
                            { loginLauncher.launch(Intent(context, XiaomiLoginActivity::class.java)) },
                            Modifier.fillMaxWidth(),
                            enabled = !status.busy,
                            icon = Lucide.LogIn,
                        )
                        TextButton(onClick = { manual = !manual }) {
                            Text(if (manual) "Hide passToken sign-in" else "Use passToken instead")
                        }
                        AnimatedVisibility(
                            visible = manual,
                            enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                            exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                AppleField(userId, { userId = it }, "userId (from account.xiaomi.com cookies)")
                                AppleField(passToken, { passToken = it }, "passToken (from account.xiaomi.com cookies)")
                                PrimaryPill("Sign in with passToken", { manager.signIn(userId, passToken) }, Modifier.fillMaxWidth(), enabled = !status.busy && userId.isNotBlank() && passToken.isNotBlank(), icon = Lucide.KeyRound)
                                Text(
                                    "Tip: sign in at account.xiaomi.com in a desktop browser, open DevTools, then copy the userId and passToken cookie values. Keep passToken private.",
                                    fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 16.sp,
                                )
                            }
                        }
                    } else {
                        StatTiles(
                            listOf(
                                Triple("Account", status.account, DeepBlue),
                                Triple("Region", regionLabel(status.region), DeepBlue),
                            ),
                        )
                        if (status.busy) {
                            LinearProgressIndicator(Modifier.fillMaxWidth().clip(RoundedCornerShape(50)), color = DeepBlue, trackColor = MaterialTheme.colorScheme.surfaceVariant)
                        }
                        if (status.progress.isNotBlank()) {
                            Text(status.progress, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface, lineHeight = 18.sp)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PrimaryPill("Sync 30 days", { manager.syncRecent(30) }, Modifier.weight(1f), enabled = !status.busy, icon = Lucide.RefreshCw)
                            OutlinedPill("Sync history", { manager.syncHistory() }, Modifier.weight(1f), enabled = !status.busy, icon = Lucide.CloudDownload)
                        }
                        if (status.busy) {
                            OutlinedPill("Stop", { manager.cancel() }, Modifier.fillMaxWidth())
                        }
                        val cursorLabel = if (status.backfillCursor > 0L) {
                            runCatching {
                                Instant.ofEpochSecond(status.backfillCursor).atZone(ZoneId.systemDefault())
                                    .format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()))
                            }.getOrNull()
                        } else null
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Last sync: ${formatStamp(status.lastSync)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                when {
                                    status.backfillDone -> "Full history synced. Use Sync 30 days for new days."
                                    cursorLabel != null -> "History synced back to $cursorLabel. Tap Sync history to go further back."
                                    else -> "Sync history walks back in 30-day steps and resumes where it stopped."
                                },
                                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 17.sp,
                            )
                        }
                        OutlinedPill("Sign out", { manager.signOut() }, Modifier.fillMaxWidth(), icon = Lucide.LogOut)
                    }
                    status.error?.takeIf { it.isNotBlank() }?.let { message ->
                        Text(message, fontSize = 13.sp, color = MaterialTheme.colorScheme.error, lineHeight = 18.sp)
                    }
                }
            }
        }
        item {
            HealthCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconBadge(Lucide.CloudDownload, DeepBlue, 26.dp)
                        Text("What syncs", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Text(
                        "Steps, real distance, calories, standing hours, heart rate (average, resting, min, max), SpO₂, stress, sleep with stages, and workouts come from your Mi Fitness cloud. They are merged with band sync; real Mi Fitness distance replaces the step estimate.",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 18.sp,
                    )
                    Text(
                        "Daily summaries cover all of history. Minute heart-rate and SpO₂ samples cover the last 7 days. Multi-year history is fetched in 30-day steps, newest first, and can be stopped and resumed.",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 18.sp,
                    )
                    Text(
                        "This uses Xiaomi's private app API, not an official public API. Xiaomi can change it at any time. Your passToken gives access to your Xiaomi account, so keep it private.",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 18.sp,
                    )
                }
            }
        }
    }
}
