package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HeadsetMic
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ChannelEntity
import com.example.data.model.ActiveTransmission
import com.example.data.model.AudioSettings
import com.example.data.model.DiscoveredPeer
import com.example.data.model.NetworkTelemetry
import com.example.data.model.OperatorProfile
import com.example.ui.components.BrutalBadge
import com.example.ui.components.BrutalCard
import com.example.ui.components.BrutalDigitTile
import com.example.ui.components.BrutalPillButton
import com.example.ui.components.DotGridBackground
import com.example.ui.components.LiveWaveformBar
import com.example.ui.theme.ElectricSky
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
import kotlinx.coroutines.delay

/**
 * Tactile Studio PTT Console (Teenage Engineering × Apple × Neo-Brutalism on warm paper).
 */
@Composable
fun RadioConsoleScreen(
    profile: OperatorProfile,
    channels: List<ChannelEntity>,
    activeChannelId: Int,
    peers: List<DiscoveredPeer>,
    directTargetPeer: DiscoveredPeer?,
    telemetry: NetworkTelemetry,
    transmission: ActiveTransmission,
    audioSettings: AudioSettings,
    micGranted: Boolean,
    onSelectChannel: (Int) -> Unit,
    onLockDirectPeer: (DiscoveredPeer) -> Unit,
    onClearDirectPeer: () -> Unit,
    onStartPtt: () -> Unit,
    onStopPtt: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleLatchMode: () -> Unit,
    onToggleVox: () -> Unit,
    onToggleLoopback: () -> Unit,
    onTriggerSos: () -> Unit,
    onOpenRadar: () -> Unit,
    onRequestMicPermission: () -> Unit,
) {
    var showSosConfirm by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }

    val activeChannel = channels.firstOrNull { it.id == activeChannelId } ?: channels.firstOrNull()
    val onlinePeers = peers.filter { it.isOnline }

    // Live TX/RX/Test chronometer (powers the boxed digital counters like Screenshot 2!)
    LaunchedEffect(transmission.isTransmitting, transmission.isReceiving, transmission.isLoopbackTesting) {
        if (transmission.isTransmitting || transmission.isReceiving || transmission.isLoopbackTesting) {
            elapsedSeconds = 0L
            while (true) {
                delay(1000L)
                elapsedSeconds++
            }
        } else {
            elapsedSeconds = 0L
        }
    }

    val pttFill = when {
        transmission.isSosActive -> SignalCoral
        transmission.isTransmitting -> VoltLime
        transmission.isReceiving -> ElectricSky
        transmission.isLoopbackTesting -> SunbeamYellow
        directTargetPeer != null -> ElectricSky
        else -> SunbeamYellow
    }

    val infinite = rememberInfiniteTransition(label = "ptt_studio")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse",
    )

    val pttDepress by animateDpAsState(
        targetValue = if (transmission.isTransmitting) 6.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 550f),
        label = "ptt_depress",
    )

    Box(modifier = Modifier.fillMaxSize()) {
        DotGridBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Studio Radio",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkBlack,
                        )
                        Text(
                            text = "${profile.avatarEmoji} ${profile.callsign} · ${telemetry.localIp}",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        BrutalBadge(
                            label = if (telemetry.isLanReady) "LAN ON" else "NO WIFI",
                            backgroundColor = if (telemetry.isLanReady) VoltLime else SignalCoralSoft,
                            dotColor = if (telemetry.isLanReady) InkBlack else SignalCoral,
                        )
                        BrutalCard(
                            backgroundColor = PureWhite,
                            cornerRadius = 50.dp,
                            shadowOffset = 2.dp,
                            onClick = onOpenRadar,
                            modifier = Modifier.testTag("radio_peers_chip"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            ) {
                                Icon(Icons.Rounded.Radar, contentDescription = "Radar", tint = InkBlack, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("${onlinePeers.size}", style = MaterialTheme.typography.labelLarge, color = InkBlack)
                            }
                        }
                    }
                }

                // Mic permission prompt banner
                AnimatedVisibility(visible = !micGranted) {
                    BrutalCard(
                        backgroundColor = SignalCoralSoft,
                        cornerRadius = 18.dp,
                        shadowOffset = 2.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp),
                        ) {
                            Icon(Icons.Rounded.MicOff, contentDescription = null, tint = InkBlack)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Allow microphone for PTT audio",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkBlack,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = onRequestMicPermission) {
                                Text("ALLOW", color = InkBlack, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Boxed Frequency & Live Telemetry Card (Screenshot 2 inspired!)
                BrutalCard(
                    backgroundColor = PureWhite,
                    cornerRadius = 26.dp,
                    shadowOffset = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                BrutalBadge(
                                    label = activeChannel?.code ?: "CH-01",
                                    backgroundColor = VoltLime,
                                )
                                BrutalBadge(
                                    label = activeChannel?.name ?: "PLANT OPS",
                                    backgroundColor = SoftCream,
                                )
                                if (!activeChannel?.passkey.isNullOrBlank()) {
                                    Icon(Icons.Rounded.Lock, contentDescription = "Encrypted", tint = InkBlack, modifier = Modifier.size(16.dp))
                                }
                            }
                            val statusText = when {
                                transmission.isSosActive -> "SOS HOT"
                                transmission.isTransmitting -> "TX ON AIR"
                                transmission.isReceiving -> "RX LIVE"
                                transmission.isLoopbackTesting -> "TEST"
                                else -> "READY"
                            }
                            BrutalBadge(
                                label = statusText,
                                backgroundColor = if (transmission.isTransmitting || transmission.isReceiving || transmission.isLoopbackTesting) pttFill else VoltLimeSoft,
                                dotColor = InkBlack,
                            )
                        }

                        // Boxed Digital Counters (Minutes : Seconds : dBFS)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val freqParts = (activeChannel?.frequencyMhz ?: "446.025").split(".")
                            BrutalDigitTile(
                                value = freqParts.getOrElse(0) { "446" },
                                label = "MHz",
                                accentColor = SoftCream,
                            )
                            Text(":", style = MaterialTheme.typography.headlineMedium, color = InkBlack)
                            BrutalDigitTile(
                                value = if (transmission.isTransmitting || transmission.isReceiving || transmission.isLoopbackTesting) {
                                    elapsedSeconds.toString().padStart(2, '0')
                                } else freqParts.getOrElse(1) { "025" },
                                label = if (transmission.isTransmitting || transmission.isReceiving || transmission.isLoopbackTesting) "Seconds" else "kHz",
                                accentColor = if (transmission.isTransmitting) VoltLime else SunbeamYellow,
                            )
                            Text(":", style = MaterialTheme.typography.headlineMedium, color = InkBlack)
                            BrutalDigitTile(
                                value = "${transmission.rmsDb.toInt()}",
                                label = "dBFS",
                                accentColor = ElectricSkySoft,
                            )
                        }

                        // Live Reactive Waveform Strip
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(SoftCream)
                                .border(1.2.dp, InkBlack, RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            LiveWaveformBar(
                                amplitude = transmission.amplitudeLevel,
                                activeColor = if (transmission.isTransmitting || transmission.isReceiving) InkBlack else Color(0xFF949CA8),
                                isActive = transmission.isTransmitting || transmission.isReceiving || transmission.isLoopbackTesting,
                                modifier = Modifier.fillMaxWidth().height(28.dp),
                                barCount = 30,
                            )
                        }
                    }
                }

                // Direct 1-to-1 Peer Lock Banner
                AnimatedVisibility(visible = directTargetPeer != null) {
                    directTargetPeer?.let { peer ->
                        BrutalCard(
                            backgroundColor = ElectricSkySoft,
                            cornerRadius = 18.dp,
                            shadowOffset = 2.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(peer.avatarEmoji, fontSize = 20.sp)
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("DIRECT 1-TO-1: ${peer.callsign}", style = MaterialTheme.typography.labelLarge, color = InkBlack)
                                    Text(peer.ipAddress, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                }
                                IconButton(onClick = onClearDirectPeer) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Exit direct", tint = InkBlack)
                                }
                            }
                        }
                    }
                }

                // Horizontal Neo-Brutalist Channel Deck
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp, horizontal = 2.dp),
                ) {
                    items(channels, key = { it.id }) { ch ->
                        val selected = ch.id == activeChannelId && directTargetPeer == null
                        val chipBg = when {
                            selected -> VoltLime
                            ch.id % 3 == 0 -> ElectricSkySoft
                            ch.id % 2 == 0 -> SunbeamYellow.copy(alpha = 0.55f)
                            else -> PureWhite
                        }
                        BrutalCard(
                            backgroundColor = chipBg,
                            cornerRadius = 16.dp,
                            shadowOffset = if (selected) 3.dp else 1.5.dp,
                            onClick = { onSelectChannel(ch.id) },
                            modifier = Modifier.testTag("channel_chip_${ch.id}"),
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(ch.code, style = MaterialTheme.typography.labelLarge, color = InkBlack, fontWeight = FontWeight.Bold)
                                    if (ch.passkey.isNotBlank()) {
                                        Icon(Icons.Rounded.Lock, contentDescription = "Encrypted", tint = InkBlack, modifier = Modifier.size(12.dp))
                                    }
                                }
                                Text(ch.name, style = MaterialTheme.typography.labelSmall, color = InkBlack.copy(alpha = 0.75f), maxLines = 1)
                            }
                        }
                    }
                }

                // CENTERPIECE TACTILE HARDWARE PTT ACTUATOR
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(238.dp),
                ) {
                    // Animated radar rings behind button when active
                    Canvas(modifier = Modifier.size(230.dp)) {
                        val c = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
                        if (transmission.isTransmitting || transmission.isReceiving || transmission.isLoopbackTesting) {
                            drawCircle(
                                color = InkBlack.copy(alpha = (1f - pulse) * 0.4f),
                                radius = 84.dp.toPx() + pulse * 30.dp.toPx(),
                                center = c,
                                style = Stroke(width = 3.dp.toPx()),
                            )
                            drawCircle(
                                color = pttFill.copy(alpha = (1f - pulse) * 0.7f),
                                radius = 78.dp.toPx() + pulse * 24.dp.toPx(),
                                center = c,
                                style = Stroke(width = 4.dp.toPx()),
                            )
                        }
                    }

                    // Solid Neo-Brutalist offset shadow disc
                    val pttSize = 186.dp
                    Box(
                        modifier = Modifier
                            .size(pttSize)
                            .offset(x = 6.dp, y = 6.dp)
                            .clip(CircleShape)
                            .background(InkBlack),
                    )
                    // Main tactile circular actuator that physically presses down!
                    val isHot = transmission.isTransmitting
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(pttSize)
                            .offset(x = pttDepress, y = pttDepress)
                            .clip(CircleShape)
                            .background(pttFill)
                            .border(2.5.dp, InkBlack, CircleShape)
                            .pointerInput(audioSettings.latchModeEnabled, isHot) {
                                detectTapGestures(
                                    onTap = {
                                        if (audioSettings.latchModeEnabled) {
                                            if (isHot) onStopPtt() else onStartPtt()
                                        }
                                    },
                                    onPress = {
                                        if (!audioSettings.latchModeEnabled) {
                                            onStartPtt()
                                            tryAwaitRelease()
                                            onStopPtt()
                                        }
                                    },
                                )
                            }
                            .testTag("ptt_button"),
                    ) {
                        // Subtle concentric hardware speaker grille ring
                        Box(
                            modifier = Modifier
                                .size(152.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, InkBlack.copy(alpha = 0.22f), CircleShape),
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = if (isHot) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                                contentDescription = "Push to Talk",
                                tint = InkBlack,
                                modifier = Modifier.size(54.dp),
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = when {
                                    isHot -> "ON AIR"
                                    audioSettings.latchModeEnabled -> "TAP TO TALK"
                                    else -> "HOLD TO TALK"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkBlack,
                            )
                            Text(
                                text = directTargetPeer?.callsign ?: (activeChannel?.code ?: "CH-01"),
                                style = MaterialTheme.typography.labelSmall,
                                color = InkBlack.copy(alpha = 0.72f),
                            )
                        }
                    }
                }

                // Quick Tactile Control Tiles (Audio, VOX, Latch, Self-Test)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudioToggleTile(
                        icon = if (transmission.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                        label = if (transmission.isMuted) "MUTED" else "AUDIO",
                        bgColor = if (transmission.isMuted) SignalCoralSoft else PureWhite,
                        onClick = onToggleMute,
                        modifier = Modifier.weight(1f).testTag("toggle_mute_btn"),
                    )
                    StudioToggleTile(
                        icon = Icons.Rounded.RecordVoiceOver,
                        label = "VOX",
                        bgColor = if (audioSettings.voxEnabled) VoltLime else PureWhite,
                        onClick = onToggleVox,
                        modifier = Modifier.weight(1f).testTag("toggle_vox_btn"),
                    )
                    StudioToggleTile(
                        icon = Icons.Rounded.Mic,
                        label = if (audioSettings.latchModeEnabled) "LATCH" else "HOLD",
                        bgColor = if (audioSettings.latchModeEnabled) ElectricSkySoft else PureWhite,
                        onClick = onToggleLatchMode,
                        modifier = Modifier.weight(1f).testTag("toggle_latch_btn"),
                    )
                    StudioToggleTile(
                        icon = Icons.Rounded.HeadsetMic,
                        label = if (transmission.isLoopbackTesting) "STOP" else "TEST",
                        bgColor = if (transmission.isLoopbackTesting) SunbeamYellow else PureWhite,
                        onClick = onToggleLoopback,
                        modifier = Modifier.weight(1f).testTag("mic_test_btn"),
                    )
                }

                // Live Nearby Peers Quick-Lock Strip
                if (onlinePeers.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(onlinePeers, key = { it.nodeId }) { peer ->
                            BrutalBadge(
                                label = "${peer.avatarEmoji} ${peer.callsign}",
                                backgroundColor = LavenderPop.copy(alpha = 0.45f),
                                modifier = Modifier.clickable { onLockDirectPeer(peer) },
                            )
                        }
                    }
                }

                // Bold Coral SOS All-Call Trigger
                BrutalPillButton(
                    backgroundColor = SignalCoral,
                    shadowOffset = 3.dp,
                    shape = RoundedCornerShape(18.dp),
                    onClick = { showSosConfirm = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("sos_button"),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Warning, contentDescription = "SOS", tint = PureWhite, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "SOS EMERGENCY ALL-CALL",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                    }
                }

                Text(
                    text = "Tip: Hold Volume Up/Down to talk instantly · ${if (audioSettings.volumeKeyPttEnabled) "ON" else "OFF"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 12.dp),
                )
            }
        }
    }

    if (showSosConfirm) {
        AlertDialog(
            onDismissRequest = { showSosConfirm = false },
            containerColor = PureWhite,
            icon = { Icon(Icons.Rounded.Warning, contentDescription = null, tint = SignalCoral) },
            title = { Text("Broadcast Emergency SOS?") },
            text = { Text("Overrides channel filters and alerts every VoxMesh device on your local Wi-Fi or hotspot.") },
            confirmButton = {
                Button(
                    onClick = { showSosConfirm = false; onTriggerSos() },
                    colors = ButtonDefaults.buttonColors(containerColor = SignalCoral),
                ) { Text("BROADCAST SOS", style = MaterialTheme.typography.labelLarge) }
            },
            dismissButton = {
                TextButton(onClick = { showSosConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun StudioToggleTile(
    icon: ImageVector,
    label: String,
    bgColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BrutalCard(
        backgroundColor = bgColor,
        cornerRadius = 16.dp,
        shadowOffset = 2.dp,
        onClick = onClick,
        modifier = modifier.height(64.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize().padding(4.dp),
        ) {
            Icon(icon, contentDescription = label, tint = InkBlack, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(3.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = InkBlack, maxLines = 1)
        }
    }
}
