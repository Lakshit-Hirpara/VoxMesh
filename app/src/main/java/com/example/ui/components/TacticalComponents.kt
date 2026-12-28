package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.DiscoveredPeer
import com.example.ui.theme.CrimsonSos
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.RadarCyan
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalLime
import com.example.ui.theme.SlateSurfaceElevated
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LocalDrawableImage(
    @DrawableRes resId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier,
    )
}

@Composable
fun TelemetryPill(
    label: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
    pulsing: Boolean = false,
) {
    val infinite = rememberInfiniteTransition(label = "pill_pulse")
    val alpha by infinite.animateFloat(
        initialValue = if (pulsing) 0.4f else 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "pill_alpha",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor.copy(alpha = alpha)),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun AvatarBadge(
    emoji: String,
    accentColor: Color,
    size: Dp = 44.dp,
    isOnline: Boolean? = null,
) {
    Box(modifier = Modifier.size(size)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(accentColor.copy(alpha = 0.28f), SlateSurfaceElevated),
                    )
                )
                .border(1.5.dp, accentColor.copy(alpha = 0.65f), CircleShape),
        ) {
            Text(
                text = emoji,
                fontSize = (size.value * 0.46f).sp,
            )
        }
        if (isOnline != null) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(ObsidianCanvas)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(if (isOnline) SignalLime else MaterialTheme.colorScheme.outlineVariant),
            )
        }
    }
}

@Composable
fun LiveWaveformBar(
    amplitude: Float,
    activeColor: Color,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    barCount: Int = 28,
) {
    val infinite = rememberInfiniteTransition(label = "wave")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
        label = "wave_phase",
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val step = w / barCount
        val barWidth = (step * 0.52f).coerceAtLeast(2f)
        val midY = h / 2f

        for (i in 0 until barCount) {
            val norm = i.toFloat() / barCount.toFloat()
            val envelope = sin(norm * PI).toFloat()
            val idle = 0.08f + 0.05f * sin(phase + i * 0.45f)
            val reactive = if (isActive) {
                (0.14f + amplitude * 0.92f) * envelope * (0.65f + 0.35f * sin(phase * 1.7f + i * 0.72f))
            } else {
                idle * envelope
            }
            val barHeight = (reactive.coerceIn(0.06f, 1f) * h).coerceAtLeast(4f)
            val x = i * step + (step - barWidth) / 2f
            val color = if (isActive) activeColor.copy(alpha = 0.45f + 0.55f * envelope) else HairlineBorder
            drawRoundRect(
                color = color,
                topLeft = Offset(x, midY - barHeight / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

@Composable
fun TacticalRadarCanvas(
    peers: List<DiscoveredPeer>,
    selfCallsign: String,
    isLanReady: Boolean,
    onPeerTap: (DiscoveredPeer) -> Unit,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "radar_sweep")
    val sweepAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing)),
        label = "sweep",
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxR = (minOf(size.width, size.height) / 2f) - 12.dp.toPx()
            val accent = if (isLanReady) RadarCyan else SignalAmber

            // Subtle dark radial vignette
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = maxR,
                ),
                radius = maxR,
                center = Offset(cx, cy),
            )

            // Concentric range rings
            listOf(0.28f, 0.55f, 0.78f, 1.0f).forEach { factor ->
                drawCircle(
                    color = accent.copy(alpha = if (factor == 1.0f) 0.45f else 0.18f),
                    radius = maxR * factor,
                    center = Offset(cx, cy),
                    style = Stroke(width = if (factor == 1.0f) 1.5.dp.toPx() else 1.dp.toPx()),
                )
            }

            // Crosshairs
            drawLine(
                color = accent.copy(alpha = 0.18f),
                start = Offset(cx - maxR, cy),
                end = Offset(cx + maxR, cy),
                strokeWidth = 1.dp.toPx(),
            )
            drawLine(
                color = accent.copy(alpha = 0.18f),
                start = Offset(cx, cy - maxR),
                end = Offset(cx, cy + maxR),
                strokeWidth = 1.dp.toPx(),
            )

            // Rotating phosphor sweep arc
            if (isLanReady) {
                rotate(degrees = sweepAngle, pivot = Offset(cx, cy)) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.85f to Color.Transparent,
                                0.99f to accent.copy(alpha = 0.38f),
                                1.0f to accent.copy(alpha = 0.72f),
                            ),
                            center = Offset(cx, cy),
                        ),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = true,
                        topLeft = Offset(cx - maxR, cy - maxR),
                        size = Size(maxR * 2, maxR * 2),
                    )
                    drawLine(
                        color = accent,
                        start = Offset(cx, cy),
                        end = Offset(cx + maxR, cy),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            // Self node center dot
            drawCircle(
                color = SignalAmber.copy(alpha = 0.28f),
                radius = 16.dp.toPx(),
                center = Offset(cx, cy),
            )
            drawCircle(
                color = SignalAmber,
                radius = 7.dp.toPx(),
                center = Offset(cx, cy),
            )
        }

        // Plot real discovered peer markers interactively over the radar
        androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val radiusPx = (minOf(constraints.maxWidth, constraints.maxHeight) / 2f) * 0.82f
            val density = androidx.compose.ui.platform.LocalDensity.current
            peers.forEachIndexed { idx, peer ->
                val angle = ((peer.nodeId.hashCode() and 0x7FFFFFFF) % 360).toDouble() * PI / 180.0
                val distFactor = (1.15f - peer.signalQuality).coerceIn(0.32f, 0.92f)
                val ox = with(density) { (cos(angle) * radiusPx * distFactor).toFloat().toDp() }
                val oy = with(density) { (sin(angle) * radiusPx * distFactor).toFloat().toDp() }
                val dotColor = if (peer.isOnline) RadarCyan else SignalAmber

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(
                            start = if (ox > 0.dp) ox * 2 else 0.dp,
                            end = if (ox < 0.dp) (-ox) * 2 else 0.dp,
                            top = if (oy > 0.dp) oy * 2 else 0.dp,
                            bottom = if (oy < 0.dp) (-oy) * 2 else 0.dp,
                        )
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onPeerTap(peer) }
                        .padding(4.dp)
                        .testTag("radar_peer_$idx"),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(ObsidianCanvas.copy(alpha = 0.92f))
                            .border(1.5.dp, dotColor, CircleShape),
                    ) {
                        Text(peer.avatarEmoji, fontSize = 16.sp)
                    }
                    Text(
                        text = peer.callsign,
                        style = MaterialTheme.typography.labelSmall,
                        color = dotColor,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }

            Text(
                text = selfCallsign,
                style = MaterialTheme.typography.labelSmall,
                color = SignalAmber,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = 42.dp),
            )
        }
    }
}

@Composable
fun PinLockOverlay(
    onVerify: (String) -> Boolean,
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.PaperCanvas),
    ) {
        Surface(
            color = com.example.ui.theme.PureWhite,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth()
                .border(2.dp, com.example.ui.theme.InkBlack, MaterialTheme.shapes.large),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(24.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(com.example.ui.theme.SunbeamYellow)
                        .border(1.5.dp, com.example.ui.theme.InkBlack, CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Locked",
                        tint = com.example.ui.theme.InkBlack,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Text(
                    text = "Operator Console Locked",
                    style = MaterialTheme.typography.titleLarge,
                    color = com.example.ui.theme.InkBlack,
                )
                Text(
                    text = "Enter your 4-digit local PIN to unlock VoxMesh.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = com.example.ui.theme.InkMuted,
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        if (it.length <= 4 && it.all(Char::isDigit)) {
                            pin = it
                            error = false
                        }
                    },
                    label = { Text("4-Digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    isError = error,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_unlock_input"),
                )
                if (error) {
                    Text(
                        text = "Incorrect PIN. Try again.",
                        style = MaterialTheme.typography.labelMedium,
                        color = CrimsonSos,
                    )
                }
                Button(
                    onClick = {
                        if (!onVerify(pin)) {
                            error = true
                            pin = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.InkBlack),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("pin_unlock_button"),
                ) {
                    Text("UNLOCK RADIO", style = MaterialTheme.typography.labelLarge, color = com.example.ui.theme.VoltLime)
                }
            }
        }
    }
}
