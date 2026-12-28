package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HeadsetMic
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ChannelEntity
import com.example.data.local.TransmissionLogEntity
import com.example.data.model.AudioSettings
import com.example.data.model.AvatarCatalog
import com.example.data.model.DiscoveredPeer
import com.example.data.model.MeshConstants
import com.example.data.model.NetworkTelemetry
import com.example.data.model.OperatorProfile
import com.example.ui.components.BrutalBadge
import com.example.ui.components.BrutalCard
import com.example.ui.components.BrutalPillButton
import com.example.ui.components.DotGridBackground
import com.example.ui.theme.ElectricSkySoft
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.LavenderPop
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.SignalCoralSoft
import com.example.ui.theme.SoftCream
import com.example.ui.theme.SunbeamYellow
import com.example.ui.theme.VoltLime
import com.example.ui.theme.VoltLimeSoft
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Unified Operator Hub combining Identity, Encrypted Channels, Audio DSP/PIN, and TX/RX Logs
 * behind a clean Apple-style segmented switcher so the floating bottom capsule stays ultra sleek (5 tabs).
 */
@Composable
fun OperatorHubScreen(
    profile: OperatorProfile,
    channels: List<ChannelEntity>,
    activeChannelId: Int,
    peers: List<DiscoveredPeer>,
    logs: List<TransmissionLogEntity>,
    audioSettings: AudioSettings,
    telemetry: NetworkTelemetry,
    pinEnabled: Boolean,
    onSelectChannel: (Int) -> Unit,
    onCreateChannel: (name: String, freq: String, desc: String, colorHex: Long, passkey: String) -> Unit,
    onUpdatePasskey: (ChannelEntity, String) -> Unit,
    onDeleteChannel: (ChannelEntity) -> Unit,
    onUpdateProfile: (callsign: String, emoji: String, role: String, zone: String, status: String) -> Unit,
    onUpdateAudio: ((AudioSettings) -> AudioSettings) -> Unit,
    onSetPin: (String) -> Unit,
    onLockNow: () -> Unit,
    onRunMicTest: () -> Unit,
    onClearHistory: () -> Unit,
) {
    var section by remember { mutableIntStateOf(0) } // 0 = Channels, 1 = Identity & DSP, 2 = Logs
    var showCreateChannel by remember { mutableStateOf(false) }
    var editingPasskey by remember { mutableStateOf<ChannelEntity?>(null) }
    var showEditProfile by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        DotGridBackground()

        LazyColumn(
            modifier = Modifier.widthIn(max = 620.dp).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Neo-Brutalist Operator Banner
            item {
                BrutalCard(
                    backgroundColor = SunbeamYellow,
                    cornerRadius = 24.dp,
                    shadowOffset = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(PureWhite)
                                .border(2.dp, InkBlack, CircleShape),
                        ) { Text(profile.avatarEmoji, fontSize = 30.sp) }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.callsign, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = InkBlack)
                            Text("${profile.operatorNumber} · ${profile.role}", style = MaterialTheme.typography.labelMedium, color = InkBlack.copy(alpha = 0.78f))
                            Text("📍 ${profile.zone}", style = MaterialTheme.typography.labelSmall, color = InkBlack)
                        }
                        IconButton(onClick = { showEditProfile = true }) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(PureWhite)
                                    .border(1.5.dp, InkBlack, CircleShape),
                            ) { Icon(Icons.Rounded.Edit, contentDescription = "Edit profile", tint = InkBlack, modifier = Modifier.size(18.dp)) }
                        }
                    }
                }
            }

            // Segmented Switcher Pill
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(PureWhite)
                        .border(1.5.dp, InkBlack, RoundedCornerShape(18.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf("Channels", "Audio & PIN", "Logs").forEachIndexed { idx, label ->
                        val active = idx == section
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) InkBlack else Color.Transparent)
                                .clickable { section = idx },
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (active) VoltLime else InkBlack,
                            )
                        }
                    }
                }
            }

            when (section) {
                0 -> {
                    item {
                        BrutalPillButton(
                            backgroundColor = VoltLime,
                            shadowOffset = 2.dp,
                            onClick = { showCreateChannel = true },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = InkBlack)
                                Spacer(Modifier.width(6.dp))
                                Text("NEW ENCRYPTED CHANNEL", style = MaterialTheme.typography.labelLarge, color = InkBlack, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    items(channels, key = { it.id }) { ch ->
                        val selected = ch.id == activeChannelId
                        val peerCount = peers.count { it.isOnline && it.channelId == ch.id }
                        BrutalCard(
                            backgroundColor = if (selected) VoltLimeSoft else PureWhite,
                            cornerRadius = 20.dp,
                            shadowOffset = if (selected) 3.dp else 2.dp,
                            onClick = { onSelectChannel(ch.id) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) VoltLime else SunbeamYellow.copy(alpha = 0.6f))
                                        .border(1.5.dp, InkBlack, RoundedCornerShape(12.dp)),
                                ) {
                                    Text(ch.id.toString().padStart(2, '0'), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InkBlack)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text(ch.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InkBlack)
                                        if (ch.passkey.isNotBlank()) Icon(Icons.Rounded.Lock, contentDescription = "Encrypted", tint = InkBlack, modifier = Modifier.size(13.dp))
                                        if (selected) Icon(Icons.Rounded.CheckCircle, contentDescription = "Active", tint = InkBlack, modifier = Modifier.size(14.dp))
                                    }
                                    Text("${ch.frequencyMhz} MHz · $peerCount online", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                }
                                IconButton(onClick = { editingPasskey = ch }) {
                                    Icon(Icons.Rounded.Key, contentDescription = "Passkey", tint = InkBlack)
                                }
                                if (!ch.isDefault) {
                                    IconButton(onClick = { onDeleteChannel(ch) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = SignalCoral)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        BrutalCard(backgroundColor = PureWhite, cornerRadius = 22.dp, shadowOffset = 3.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("AUDIO DSP & CONTROLS", style = MaterialTheme.typography.labelLarge, color = InkBlack, fontWeight = FontWeight.Bold)
                                LightSwitch("Roger Beep & PTT Chirp", "Tactical start/end confirmation tones", audioSettings.rogerBeepEnabled) { v -> onUpdateAudio { it.copy(rogerBeepEnabled = v) } }
                                HorizontalDivider(color = Color(0xFFE6E8EC))
                                LightSwitch("Latch (Tap-to-Talk)", "Glove-friendly toggle talk mode", audioSettings.latchModeEnabled) { v -> onUpdateAudio { it.copy(latchModeEnabled = v) } }
                                HorizontalDivider(color = Color(0xFFE6E8EC))
                                LightSwitch("Hardware Volume-Key PTT", "Hold Volume Up/Down to talk", audioSettings.volumeKeyPttEnabled) { v -> onUpdateAudio { it.copy(volumeKeyPttEnabled = v) } }
                                HorizontalDivider(color = Color(0xFFE6E8EC))
                                LightSwitch("Noise Gate", "Skip silence frames on LAN", audioSettings.noiseGateEnabled) { v -> onUpdateAudio { it.copy(noiseGateEnabled = v) } }
                                HorizontalDivider(color = Color(0xFFE6E8EC))
                                LightSwitch("Loudspeaker Routing", "Output audio via speaker", audioSettings.speakerphoneEnabled) { v -> onUpdateAudio { it.copy(speakerphoneEnabled = v) } }
                                HorizontalDivider(color = Color(0xFFE6E8EC))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Mic Gain Boost", style = MaterialTheme.typography.titleSmall, color = InkBlack)
                                    Text("${"%.2f".format(audioSettings.micGain)}x", style = MaterialTheme.typography.labelLarge, color = InkBlack)
                                }
                                Slider(
                                    value = audioSettings.micGain,
                                    onValueChange = { v -> onUpdateAudio { it.copy(micGain = v) } },
                                    valueRange = 0.8f..2.2f,
                                    colors = SliderDefaults.colors(thumbColor = InkBlack, activeTrackColor = VoltLime),
                                )
                                BrutalPillButton(backgroundColor = ElectricSkySoft, shadowOffset = 2.dp, onClick = onRunMicTest, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.HeadsetMic, contentDescription = null, tint = InkBlack, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("RUN 3s MIC LOOPBACK TEST", style = MaterialTheme.typography.labelLarge, color = InkBlack)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        BrutalCard(backgroundColor = PureWhite, cornerRadius = 22.dp, shadowOffset = 3.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Rounded.Security, contentDescription = null, tint = InkBlack)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("4-Digit Local PIN Lock", style = MaterialTheme.typography.titleSmall, color = InkBlack)
                                        Text(if (pinEnabled) "Active (SHA-256 hash)" else "Disabled", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                                    }
                                    TextButton(onClick = { showPinDialog = true }) {
                                        Text(if (pinEnabled) "CHANGE" else "SET PIN", color = InkBlack, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (pinEnabled) {
                                    OutlinedButton(onClick = onLockNow, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("LOCK CONSOLE NOW")
                                    }
                                }
                                OutlinedButton(
                                    onClick = onClearHistory,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SignalCoral),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("CLEAR LOCAL CHATS & LOGS")
                                }
                            }
                        }
                    }

                    item {
                        BrutalCard(backgroundColor = LavenderPop.copy(alpha = 0.25f), cornerRadius = 22.dp, shadowOffset = 3.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("ZERO-INTERNET DIAGNOSTICS", style = MaterialTheme.typography.labelLarge, color = InkBlack, fontWeight = FontWeight.Bold)
                                InfoLine("Cloud Traffic", "0 Bytes (100% Offline)")
                                InfoLine("UDP Discovery", "Port ${MeshConstants.DISCOVERY_PORT}")
                                InfoLine("mDNS Service", MeshConstants.MDNS_SERVICE_TYPE)
                                InfoLine("Audio Stream", "PCM 16kHz · UDP ${MeshConstants.AUDIO_PORT}")
                                InfoLine("Chat & SOS", "ACK UDP ${MeshConstants.CHAT_PORT}")
                                InfoLine("Packets TX / RX", "${telemetry.packetsTx} / ${telemetry.packetsRx}")
                            }
                        }
                    }
                }

                else -> {
                    if (logs.isEmpty()) {
                        item {
                            BrutalCard(backgroundColor = PureWhite, cornerRadius = 22.dp, shadowOffset = 2.dp, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "No transmissions recorded yet. Use Hold-to-Talk or Mic Self-Test on the Radio tab.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkMuted,
                                    modifier = Modifier.padding(18.dp),
                                )
                            }
                        }
                    } else {
                        items(logs.take(30), key = { it.id }) { log ->
                            val time = remember(log.timestampMs) {
                                SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(log.timestampMs))
                            }
                            val (icon, bg) = when (log.direction) {
                                "TX" -> Icons.Rounded.ArrowUpward to VoltLime
                                "RX" -> Icons.Rounded.ArrowDownward to ElectricSkySoft
                                "SOS" -> Icons.Rounded.Warning to SignalCoralSoft
                                else -> Icons.Rounded.HeadsetMic to SunbeamYellow
                            }
                            BrutalCard(backgroundColor = PureWhite, cornerRadius = 18.dp, shadowOffset = 2.dp, modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.size(36.dp).clip(CircleShape).background(bg).border(1.2.dp, InkBlack, CircleShape),
                                    ) { Icon(icon, contentDescription = log.direction, tint = InkBlack, modifier = Modifier.size(18.dp)) }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${log.direction} · ${log.peerEmoji} ${log.peerCallsign}", style = MaterialTheme.typography.labelLarge, color = InkBlack)
                                        Text("CH-0${log.channelId} · ${"%.1f".format(log.durationMs / 1000f)}s · ${log.peakDb.toInt()} dBFS", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                    }
                                    Text(time, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(100.dp)) }
        }
    }

    if (showCreateChannel) {
        CreateChannelLightDialog(
            onDismiss = { showCreateChannel = false },
            onCreate = { n, f, d, c, p -> onCreateChannel(n, f, d, c, p); showCreateChannel = false },
        )
    }
    editingPasskey?.let { ch ->
        PasskeyLightDialog(ch, { editingPasskey = null }) { key -> onUpdatePasskey(ch, key); editingPasskey = null }
    }
    if (showEditProfile) {
        EditOperatorDialog(profile, { showEditProfile = false }) { cs, e, r, z ->
            onUpdateProfile(cs, e, r, z, profile.status); showEditProfile = false
        }
    }
    if (showPinDialog) {
        SetPinLightDialog(pinEnabled, { showPinDialog = false }) { pin -> onSetPin(pin); showPinDialog = false }
    }
}

@Composable
private fun LightSwitch(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = InkBlack)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkMuted)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = InkMuted)
        Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = InkBlack)
    }
}

@Composable
private fun CreateChannelLightDialog(onDismiss: () -> Unit, onCreate: (String, String, String, Long, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var freq by remember { mutableStateOf("446.200") }
    var desc by remember { mutableStateOf("") }
    var passkey by remember { mutableStateOf("") }
    var colorHex by remember { mutableLongStateOf(0xFFB8F229) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text("Create Team Channel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { if (it.length <= 16) name = it.uppercase() }, label = { Text("Channel Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = freq, onValueChange = { freq = it }, label = { Text("Frequency (MHz)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description / Zone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = passkey, onValueChange = { passkey = it }, label = { Text("Optional AES-256 Passkey") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = { if (name.isNotBlank()) onCreate(name, freq, desc, colorHex, passkey) }, colors = ButtonDefaults.buttonColors(containerColor = InkBlack)) {
                Text("CREATE", color = VoltLime)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun PasskeyLightDialog(channel: ChannelEntity, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var key by remember { mutableStateOf(channel.passkey) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text("${channel.code} AES-256 Passkey") },
        text = { OutlinedTextField(value = key, onValueChange = { key = it }, label = { Text("Passkey (blank = open)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth()) },
        confirmButton = { Button(onClick = { onSave(key) }, colors = ButtonDefaults.buttonColors(containerColor = InkBlack)) { Text("SAVE", color = VoltLime) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditOperatorDialog(profile: OperatorProfile, onDismiss: () -> Unit, onSave: (String, String, String, String) -> Unit) {
    var callsign by remember { mutableStateOf(profile.callsign) }
    var emoji by remember { mutableStateOf(profile.avatarEmoji) }
    var role by remember { mutableStateOf(profile.role) }
    var zone by remember { mutableStateOf(profile.zone) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text("Edit Operator") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AvatarCatalog.emojis.take(12).forEach { e ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp))
                                .background(if (e == emoji) VoltLime else SoftCream)
                                .border(1.2.dp, InkBlack, RoundedCornerShape(10.dp))
                                .clickable { emoji = e },
                        ) { Text(e, fontSize = 18.sp) }
                    }
                }
                OutlinedTextField(value = callsign, onValueChange = { if (it.length <= 14) callsign = it.uppercase() }, label = { Text("Callsign") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("Role") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = zone, onValueChange = { zone = it }, label = { Text("SCET Zone / Building") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = { onSave(callsign, emoji, role, zone) }, colors = ButtonDefaults.buttonColors(containerColor = InkBlack)) { Text("SAVE", color = VoltLime) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun SetPinLightDialog(enabled: Boolean, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var pin by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text(if (enabled) "Update PIN" else "Set 4-Digit PIN") },
        text = { OutlinedTextField(value = pin, onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pin = it }, label = { Text("4-Digit PIN (blank = remove)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth()) },
        confirmButton = { Button(onClick = { if (pin.isEmpty() || pin.length == 4) onSave(pin) }, colors = ButtonDefaults.buttonColors(containerColor = InkBlack)) { Text(if (pin.isEmpty()) "REMOVE" else "SAVE", color = VoltLime) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
