package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AvatarCatalog
import com.example.data.model.OperatorProfile
import com.example.ui.components.BrutalBadge
import com.example.ui.components.BrutalCard
import com.example.ui.components.BrutalPillButton
import com.example.ui.components.DotGridBackground
import com.example.ui.theme.ElectricSkySoft
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.LavenderPop
import com.example.ui.theme.PaperCanvas
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SignalCoralSoft
import com.example.ui.theme.SoftCream
import com.example.ui.theme.SunbeamYellow
import com.example.ui.theme.VoltLime
import com.example.ui.theme.VoltLimeSoft

/**
 * Editorial Neo-Brutalist + Apple Clay Welcome Screen (inspired by Screenshot 2).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialProfile: OperatorProfile,
    onComplete: (callsign: String, avatarEmoji: String, role: String, zone: String, optionalPin: String) -> Unit,
) {
    var callsign by remember { mutableStateOf(initialProfile.callsign) }
    var selectedEmoji by remember { mutableStateOf(initialProfile.avatarEmoji) }
    var selectedRole by remember { mutableStateOf(initialProfile.role) }
    var selectedZone by remember { mutableStateOf("TIFAC CORE Hall") }
    var optionalPin by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PaperCanvas),
        contentAlignment = Alignment.TopCenter,
    ) {
        DotGridBackground()

        Column(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Neo-Brutalist playful geometric poster header (Screenshot 2 center card vibe!)
            BrutalCard(
                backgroundColor = PureWhite,
                cornerRadius = 28.dp,
                shadowOffset = 4.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                    // Playful geometric corner accents
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .rotate(12f)
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(VoltLime)
                            .border(1.5.dp, InkBlack, RoundedCornerShape(12.dp)),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 36.dp, bottom = 6.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(ElectricSkySoft)
                            .border(1.5.dp, InkBlack, CircleShape),
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BrutalBadge(label = "SCET SURAT", backgroundColor = SunbeamYellow, dotColor = InkBlack)
                            BrutalBadge(label = "0 INTERNET", backgroundColor = VoltLimeSoft, dotColor = VoltLime)
                        }
                        Text(
                            text = "VoxMesh",
                            style = MaterialTheme.typography.displayLarge,
                            color = InkBlack,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "3D campus navigation meets instant offline walkie-talkie audio.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = InkMuted,
                        )
                    }
                }
            }

            // Live Operator Badge Preview
            BrutalCard(
                backgroundColor = SunbeamYellow,
                cornerRadius = 22.dp,
                shadowOffset = 3.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(14.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(PureWhite)
                            .border(2.dp, InkBlack, CircleShape),
                    ) {
                        Text(selectedEmoji, fontSize = 28.sp)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = callsign.uppercase().ifBlank { "UNIT-01" },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = InkBlack,
                        )
                        Text(
                            text = "${initialProfile.operatorNumber} · $selectedRole",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkBlack.copy(alpha = 0.78f),
                        )
                        Text(
                            text = "📍 $selectedZone",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkBlack,
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(InkBlack),
                    ) {
                        Icon(Icons.Rounded.Radio, contentDescription = null, tint = VoltLime, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Avatar Emoji Picker Card
            BrutalCard(
                backgroundColor = PureWhite,
                cornerRadius = 22.dp,
                shadowOffset = 3.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "PICK YOUR AVATAR",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkBlack,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AvatarCatalog.emojis.forEach { emoji ->
                            val selected = emoji == selectedEmoji
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) VoltLime else SoftCream)
                                    .border(
                                        width = if (selected) 2.dp else 1.2.dp,
                                        color = InkBlack,
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                    .clickable { selectedEmoji = emoji }
                                    .testTag("emoji_$emoji"),
                            ) {
                                Text(emoji, fontSize = 22.sp)
                            }
                        }
                    }
                }
            }

            // Identity Inputs Card
            BrutalCard(
                backgroundColor = PureWhite,
                cornerRadius = 22.dp,
                shadowOffset = 3.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = callsign,
                        onValueChange = { if (it.length <= 14) callsign = it.uppercase() },
                        label = { Text("Operator Callsign") },
                        leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("onboarding_callsign_input"),
                    )

                    Text("STARTING SCET BUILDING", style = MaterialTheme.typography.labelLarge, color = InkBlack)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AvatarCatalog.zones.take(8).forEach { z ->
                            val sel = z == selectedZone
                            BrutalBadge(
                                label = z,
                                backgroundColor = if (sel) VoltLime else SoftCream,
                                modifier = Modifier.clickable { selectedZone = z },
                            )
                        }
                    }

                    Text("ROLE", style = MaterialTheme.typography.labelLarge, color = InkBlack)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AvatarCatalog.roles.take(6).forEach { role ->
                            val sel = role == selectedRole
                            val color = when {
                                sel -> LavenderPop
                                else -> SoftCream
                            }
                            BrutalBadge(
                                label = role,
                                backgroundColor = color,
                                modifier = Modifier.clickable { selectedRole = role },
                            )
                        }
                    }

                    OutlinedTextField(
                        value = optionalPin,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) optionalPin = it },
                        label = { Text("Optional 4-Digit PIN Lock") },
                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        supportingText = { Text("Stored locally via SHA-256. Blank = instant unlock.") },
                        modifier = Modifier.fillMaxWidth().testTag("onboarding_pin_input"),
                    )
                }
            }

            // Extra decorative hint pill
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
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = InkBlack)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Tip: Connect two phones to the same Wi-Fi or hotspot to see live teammates on the 3D SCET map.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkBlack,
                    )
                }
            }

            BrutalPillButton(
                backgroundColor = InkBlack,
                shadowColor = VoltLime,
                shadowOffset = 4.dp,
                shape = RoundedCornerShape(20.dp),
                onClick = { onComplete(callsign, selectedEmoji, selectedRole, selectedZone, optionalPin) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("onboarding_launch_button"),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "ENTER 3D CAMPUS & RADIO",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = VoltLime,
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = VoltLime)
                }
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}
