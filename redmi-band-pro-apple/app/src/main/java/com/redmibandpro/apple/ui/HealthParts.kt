package com.redmibandpro.apple.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Bluetooth
import com.composables.icons.lucide.BluetoothConnected
import com.composables.icons.lucide.BluetoothOff
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RefreshCw
import club.touchtech.openmemeband.protocol.features.AlarmRepeat
import club.touchtech.openmemeband.protocol.features.BandAlarm
import com.redmibandpro.apple.band.BandUiState
import com.redmibandpro.apple.data.ManualEntry

@Composable
internal fun DetailTopBar(
    title: String,
    subtitle: String,
    color: Color,
    icon: ImageVector,
    onBack: () -> Unit,
) {
    val backInteraction = remember { MutableInteractionSource() }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier.size(38.dp).pressScale(backInteraction, 0.90f)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .clickable(interactionSource = backInteraction, indication = LocalIndication.current, onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Lucide.ArrowLeft, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(title, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground, maxLines = 1)
            Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        IconBadge(icon, color, 36.dp)
    }
}

@Composable
internal fun DetailScaffold(
    title: String,
    subtitle: String,
    color: Color,
    icon: ImageVector,
    onBack: () -> Unit,
    content: LazyListScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        DetailTopBar(title, subtitle, color, icon, onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content,
        )
    }
}

@Composable
internal fun HeroCard(
    color: Color,
    icon: ImageVector,
    caption: String,
    value: String,
    unit: String,
    progress: Float? = null,
    ringLabel: String? = null,
) {
    HealthCard {
        Row(Modifier.padding(20.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(caption, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    AnimatedValueText(value, 40.sp, MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.width(6.dp))
                    Text(unit, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 7.dp))
                }
            }
            if (progress != null) AnimatedRing(progress, color, 88.dp, ringLabel)
        }
    }
}

@Composable
internal fun StatGrid(items: List<Triple<String, String, Color>>, columns: Int = 2) {
    if (items.isEmpty()) return
    // Avoid awkward empty half-slots when a 2-column grid has 3 items: use 3 columns for 3 items.
    val effectiveCols = when {
        items.size == 3 && columns == 2 -> 3
        items.size == 1 -> 1
        else -> columns
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(effectiveCols).forEach { rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEach { (label, value, color) ->
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(label, fontSize = 10.sp, maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        AnimatedValueText(value, if (effectiveCols >= 3) 15.sp else 17.sp, color, fontWeight = FontWeight.Bold)
                    }
                }
                repeat(effectiveCols - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
internal fun RangeSelector(selected: Range, options: List<Range>, color: Color, onSelect: (Range) -> Unit) {
    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
    BoxWithConstraints(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
            .padding(3.dp),
    ) {
        val segmentWidth = maxWidth / options.size.coerceAtLeast(1)
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMedium),
            label = "rangeIndicator",
        )
        // Smooth sliding pill thumb behind the active label
        Box(
            Modifier.offset(x = indicatorOffset).width(segmentWidth).height(34.dp)
                .clip(RoundedCornerShape(11.dp)).background(color),
        )
        Row(Modifier.fillMaxWidth()) {
            options.forEach { r ->
                val sel = r == selected
                val fg by animateColorAsState(
                    targetValue = if (sel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(200), label = "rangeFg",
                )
                val interaction = remember { MutableInteractionSource() }
                Box(
                    Modifier.weight(1f).height(34.dp)
                        .pressScale(interaction, 0.94f)
                        .clip(RoundedCornerShape(11.dp))
                        .clickable(interactionSource = interaction, indication = null) { onSelect(r) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        r.label,
                        fontSize = 12.sp,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                        color = fg,
                    )
                }
            }
        }
    }
}

/** Short, friendly text for each connection phase. No raw log lines. */
internal fun phaseHint(phase: String): String = when (phase) {
    "Connecting", "Discovering", "Subscribing" -> "Looking for your band…"
    "Authenticating", "Confirming" -> "Securing the link with your band…"
    "Reconnecting" -> "Trying to reconnect…"
    "Disconnected" -> "Tap to connect your band."
    "Bluetooth off" -> "Turn on Bluetooth, then try again."
    "Bluetooth unavailable" -> "This phone has no Bluetooth."
    "Permission required" -> "Allow nearby devices permission, then try again."
    "Key required", "Wrong key", "Auth failed" -> "Pair the band in Mi Fitness and import logs."
    "Invalid MAC" -> "Set the correct band address in Device."
    "Rejected" -> "The band did not accept the sign-in."
    "Service missing", "No notify" -> "This device does not look like a supported band."
    "Ready" -> "Connected"
    else -> "Getting your band ready…"
}

/** Three-step progress for connection. Replaces raw log text on the Summary tab. */
@Composable
internal fun ConnectionProgress(state: BandUiState) {
    val step = when (state.phase) {
        "Ready" -> 3
        "Authenticating", "Confirming", "Rejected", "Auth failed", "Wrong key", "Key required" -> 2
        "Connecting", "Discovering", "Subscribing", "Reconnecting", "Bluetooth off", "Permission required" -> 1
        else -> 1
    }
    val labels = listOf("Link", "Sign in", "Sync")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            labels.forEachIndexed { i, label ->
                val done = i < step
                val active = i == step - 1
                val color by androidx.compose.animation.animateColorAsState(
                    targetValue = if (done || active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    animationSpec = tween(300), label = "stepColor",
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50)).background(color))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (done) {
                            Icon(Lucide.BluetoothConnected, contentDescription = null, tint = color, modifier = Modifier.size(11.dp))
                        } else if (active) {
                            CircularProgressIndicator(Modifier.size(11.dp), strokeWidth = 1.5.dp, color = color)
                        }
                        Text(
                            label,
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (done || active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        Text(phaseHint(state.phase), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun <T> ChoiceChips(options: List<Pair<T, String>>, selected: T, color: Color, onSelect: (T) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, label) ->
            val sel = value == selected
            val bg by androidx.compose.animation.animateColorAsState(
                targetValue = if (sel) color else MaterialTheme.colorScheme.surfaceVariant,
                animationSpec = tween(220), label = "chipBg",
            )
            val fg by androidx.compose.animation.animateColorAsState(
                targetValue = if (sel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = tween(220), label = "chipFg",
            )
            val scale by animateFloatAsState(targetValue = if (sel) 1f else 0.97f, animationSpec = tween(200), label = "chipScale")
            val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            Box(
                Modifier.weight(1f).graphicsLayer { scaleX = scale; scaleY = scale }
                    .pressScale(interaction)
                    .clip(RoundedCornerShape(10.dp)).background(bg)
                    .clickable(interactionSource = interaction, indication = androidx.compose.foundation.LocalIndication.current) { onSelect(value) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, fontSize = 12.sp, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium, color = fg)
            }
        }
    }
}

@Composable
internal fun SettingSwitch(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    color: Color,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
            if (subtitle != null) Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(checkedTrackColor = color),
        )
    }
}

@Composable
internal fun SettingsCard(
    title: String,
    icon: ImageVector,
    color: Color,
    content: @Composable ColumnScope.() -> Unit,
) {
    HealthCard {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(icon, color, 28.dp)
                Spacer(Modifier.width(10.dp))
                Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
            content()
        }
    }
}

@Composable
internal fun ConnectionPill(state: BandUiState, ready: Boolean, onConnect: () -> Unit) {
    val color by animateColorAsState(
        targetValue = when {
            ready -> StepsGreen
            state.phase in setOf("Disconnected", "Auth failed", "Wrong key", "Rejected", "Bluetooth off", "Key required") -> HeartRed
            else -> MoveOrange
        },
        animationSpec = tween(300), label = "connColor",
    )
    val interaction = remember { MutableInteractionSource() }
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.13f),
        modifier = Modifier.pressScale(interaction, 0.93f)
            .clickable(interactionSource = interaction, indication = LocalIndication.current) { if (!ready) onConnect() },
    ) {
        Row(
            Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            PulsingDot(color, active = ready || state.busy, size = 6.dp)
            Text(if (ready) "Live" else state.phase, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = color)
        }
    }
}

@Composable
internal fun SyncLabel(state: BandUiState, onSyncNow: () -> Unit) {
    if (state.syncing) {
        val transition = rememberInfiniteTransition(label = "sync")
        val angle by transition.animateFloat(
            initialValue = 0f, targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
            label = "syncAngle",
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Lucide.RefreshCw, contentDescription = null, tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp).graphicsLayer { rotationZ = angle },
            )
            Spacer(Modifier.width(6.dp))
            Text(state.syncProgress.ifBlank { "Syncing…" }, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
        }
    } else {
        TextButton(onClick = onSyncNow, enabled = state.phase == "Ready") {
            Text(
                if (state.health.lastSync > 0) "Sync · ${lastSyncLabel(state.health.lastSync)}" else "Sync now",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
internal fun KeyValue(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
        Text(value, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun PrimaryPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    Button(
        onClick = onClick, enabled = enabled,
        interactionSource = interaction,
        modifier = modifier.height(46.dp).pressScale(interaction, if (enabled) 0.96f else 1f),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
internal fun OutlinedPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    OutlinedButton(
        onClick = onClick, enabled = enabled,
        interactionSource = interaction,
        modifier = modifier.height(46.dp).pressScale(interaction, if (enabled) 0.96f else 1f),
        shape = RoundedCornerShape(14.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(6.dp))
        }
        Text(text, fontWeight = FontWeight.Medium, fontSize = 13.sp, maxLines = 1, color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun AppleField(value: String, onValueChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = value, onValueChange = onValueChange, label = { Text(label) }, singleLine = true,
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        ),
    )
}

internal fun manualTitle(m: ManualEntry): String = when (m.kind) {
    "HEART_RATE" -> "Heart rate"
    "SPO2" -> "Blood oxygen"
    "STRESS" -> "Stress"
    "TEMPERATURE" -> "Skin temperature"
    "BLOOD_PRESSURE" -> "Blood pressure"
    else -> m.kind.lowercase().replace('_', ' ')
}

internal fun manualValue(m: ManualEntry): String = when (m.kind) {
    "HEART_RATE" -> "${m.value} bpm"
    "SPO2" -> "${m.value}%"
    "STRESS" -> "${m.value}"
    "TEMPERATURE" -> "%.1f °C".format(m.value / 100.0)
    "BLOOD_PRESSURE" -> "${m.value}/${m.value2 ?: "–"} mmHg"
    else -> m.value.toString()
}

internal fun alarmRepeatLabel(alarm: BandAlarm): String = when {
    !alarm.enabled -> "Off"
    alarm.repeat == AlarmRepeat.DAILY -> "Daily"
    alarm.repeat == AlarmRepeat.MON_TO_FRI -> "Mon to Fri"
    alarm.repeat == AlarmRepeat.ONCE -> "Once"
    else -> alarm.repeat.name.lowercase().replace('_', ' ')
}

internal fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
