package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NetworkPing
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import com.example.data.model.DiscoveredPeer
import com.example.data.model.NetworkTelemetry
import com.example.data.model.OperatorProfile
import com.example.ui.components.BrutalBadge
import com.example.ui.components.BrutalCard
import com.example.ui.components.BrutalPillButton
import com.example.ui.components.DotGridBackground
import com.example.ui.theme.ElectricSkySoft
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SignalCoralSoft
import com.example.ui.theme.SoftCream
import com.example.ui.theme.SunbeamYellow
import com.example.ui.theme.VoltLime
import com.example.ui.theme.VoltLimeDeep
import com.example.ui.theme.VoltLimeSoft

@Composable
fun RadarScreen(
    profile: OperatorProfile,
    peers: List<DiscoveredPeer>,
    telemetry: NetworkTelemetry,
    onManualScan: () -> Unit,
    onDirectPtt: (DiscoveredPeer) -> Unit,
    onOpenChat: (DiscoveredPeer) -> Unit,
    onPingPeer: (DiscoveredPeer) -> Unit,
) {
    val infinite = rememberInfiniteTransition(label = "light_radar")
    val sweep by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing)),
        label = "sweep",
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        DotGridBackground()

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Mesh Radar",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkBlack,
                        )
                        Text(
                            text = telemetry.networkLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted,
                        )
                    }
                    BrutalPillButton(
                        backgroundColor = SunbeamYellow,
                        shadowOffset = 2.dp,
                        shape = RoundedCornerShape(14.dp),
                        onClick = onManualScan,
                        modifier = Modifier.height(48.dp).width(108.dp).testTag("radar_scan_button"),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Scan", tint = InkBlack, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("SCAN", style = MaterialTheme.typography.labelLarge, color = InkBlack)
                        }
                    }
                }
            }

            // Telemetry Strip
            item {
                BrutalCard(
                    backgroundColor = PureWhite,
                    cornerRadius = 22.dp,
                    shadowOffset = 3.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            LightStat("LOCAL IP", telemetry.localIp)
                            LightStat("BROADCAST", telemetry.subnetBroadcast)
                            LightStat("ONLINE", "${peers.count { it.isOnline }} PEERS")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BrutalBadge(
                                label = "UDP 45454",
                                backgroundColor = if (telemetry.udpDiscoveryActive) VoltLimeSoft else SignalCoralSoft,
                                dotColor = if (telemetry.udpDiscoveryActive) VoltLimeDeep else InkBlack,
                            )
                            BrutalBadge(
                                label = "mDNS",
                                backgroundColor = if (telemetry.mdnsDiscoveryActive) ElectricSkySoft else SoftCream,
                                dotColor = InkBlack,
                            )
                            if (telemetry.isHotspotActive) {
                                BrutalBadge(label = "HOTSPOT", backgroundColor = SunbeamYellow)
                            }
                        }
                    }
                }
            }

            // Light Studio Radar Scope
            item {
                BrutalCard(
                    backgroundColor = PureWhite,
                    cornerRadius = 28.dp,
                    shadowOffset = 4.dp,
                    modifier = Modifier.fillMaxWidth().height(250.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val maxR = minOf(size.width, size.height) / 2f

                            listOf(0.32f, 0.62f, 0.96f).forEach { f ->
                                drawCircle(
                                    color = InkBlack.copy(alpha = if (f > 0.9f) 0.45f else 0.16f),
                                    radius = maxR * f,
                                    center = Offset(cx, cy),
                                    style = Stroke(width = if (f > 0.9f) 1.5.dp.toPx() else 1.dp.toPx()),
                                )
                            }
                            drawLine(InkBlack.copy(alpha = 0.14f), Offset(cx - maxR, cy), Offset(cx + maxR, cy), 1.dp.toPx())
                            drawLine(InkBlack.copy(alpha = 0.14f), Offset(cx, cy - maxR), Offset(cx, cy + maxR), 1.dp.toPx())

                            if (telemetry.isLanReady) {
                                rotate(degrees = sweep, pivot = Offset(cx, cy)) {
                                    drawArc(
                                        brush = Brush.sweepGradient(
                                            colorStops = arrayOf(
                                                0.0f to Color.Transparent,
                                                0.82f to Color.Transparent,
                                                0.99f to VoltLime.copy(alpha = 0.55f),
                                                1.0f to VoltLime,
                                            ),
                                            center = Offset(cx, cy),
                                        ),
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = true,
                                        topLeft = Offset(cx - maxR, cy - maxR),
                                        size = Size(maxR * 2, maxR * 2),
                                    )
                                    drawLine(InkBlack, Offset(cx, cy), Offset(cx + maxR, cy), 2.dp.toPx(), StrokeCap.Round)
                                }
                            }

                            // Center self marker
                            drawCircle(SunbeamYellow, radius = 14.dp.toPx(), center = Offset(cx, cy))
                            drawCircle(InkBlack, radius = 14.dp.toPx(), center = Offset(cx, cy), style = Stroke(2.dp.toPx()))
                        }

                        Text(
                            text = profile.avatarEmoji,
                            fontSize = 15.sp,
                        )
                    }
                }
            }

            if (peers.isEmpty()) {
                item {
                    BrutalCard(
                        backgroundColor = SoftCream,
                        cornerRadius = 22.dp,
                        shadowOffset = 3.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("Listening for nearby radios", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InkBlack)
                            Text("Zero mock nodes — only real devices on your local Wi-Fi or hotspot appear here.", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                HintChip(Icons.Rounded.Router, "Same Wi-Fi", "Connect phones to one router.", Modifier.weight(1f))
                                HintChip(Icons.Rounded.WifiTethering, "Hotspot", "Turn on Phone A hotspot.", Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                items(peers, key = { it.nodeId }) { peer ->
                    BrutalCard(
                        backgroundColor = PureWhite,
                        cornerRadius = 20.dp,
                        shadowOffset = 3.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(VoltLimeSoft)
                                        .border(1.5.dp, InkBlack, CircleShape),
                                ) { Text(peer.avatarEmoji, fontSize = 22.sp) }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${peer.callsign} · ${peer.operatorNumber}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InkBlack)
                                    Text("${peer.role} · ${peer.zone}", style = MaterialTheme.typography.bodySmall, color = InkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${peer.ipAddress} · CH-0${peer.channelId}", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    BrutalBadge(
                                        label = if (peer.rttMs > 0) "${peer.rttMs} ms" else "LAN",
                                        backgroundColor = VoltLime,
                                    )
                                    if (peer.batteryPct >= 0) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                                            Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, modifier = Modifier.size(13.dp), tint = InkMuted)
                                            Text("${peer.batteryPct}%", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                        }
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BrutalPillButton(
                                    backgroundColor = SunbeamYellow,
                                    shadowOffset = 2.dp,
                                    onClick = { onDirectPtt(peer) },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Mic, contentDescription = null, tint = InkBlack, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("PTT DIRECT", style = MaterialTheme.typography.labelMedium, color = InkBlack)
                                    }
                                }
                                BrutalPillButton(
                                    backgroundColor = PureWhite,
                                    shadowOffset = 2.dp,
                                    onClick = { onOpenChat(peer) },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, tint = InkBlack, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("CHAT", style = MaterialTheme.typography.labelMedium, color = InkBlack)
                                    }
                                }
                                IconButton(onClick = { onPingPeer(peer) }) {
                                    Icon(Icons.Rounded.NetworkPing, contentDescription = "Ping", tint = InkBlack)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(100.dp)) }
        }
    }
}

@Composable
private fun LightStat(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = InkMuted)
        Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = InkBlack)
    }
}

@Composable
private fun HintChip(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, body: String, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(PureWhite)
            .border(1.2.dp, InkBlack, RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(icon, contentDescription = null, tint = InkBlack, modifier = Modifier.size(18.dp))
        Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = InkBlack)
        Text(body, style = MaterialTheme.typography.bodySmall, color = InkMuted)
    }
}
