package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ChannelEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.model.AvatarCatalog
import com.example.data.model.DiscoveredPeer
import com.example.data.model.VoiceNotePlaybackState
import com.example.ui.components.BrutalBadge
import com.example.ui.components.BrutalCard
import com.example.ui.components.DotGridBackground
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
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

@Composable
fun CommsScreen(
    activeChannel: ChannelEntity?,
    chatFilterPeer: DiscoveredPeer?,
    messages: List<ChatMessageEntity>,
    sosMessages: List<ChatMessageEntity>,
    isRecordingNote: Boolean,
    voicePlayback: VoiceNotePlaybackState,
    onClearPeerFilter: () -> Unit,
    onSendMessage: (String, Boolean) -> Unit,
    onToggleRecordNote: () -> Unit,
    onPlayVoiceNote: (ChatMessageEntity) -> Unit,
) {
    var draft by remember { mutableStateOf("") }
    var showSosOnly by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val displayed = if (showSosOnly) sosMessages else messages

    LaunchedEffect(displayed.size) {
        if (displayed.isNotEmpty() && !showSosOnly) {
            listState.animateScrollToItem(displayed.lastIndex)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        DotGridBackground()

        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .padding(bottom = 82.dp), // clearance for floating capsule nav bar
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (chatFilterPeer != null) "${chatFilterPeer.avatarEmoji} ${chatFilterPeer.callsign}" else "${activeChannel?.code ?: "CH-01"} Comms",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkBlack,
                    )
                    Text(
                        text = when {
                            showSosOnly -> "Emergency SOS Feed (${sosMessages.size})"
                            chatFilterPeer != null -> "1-to-1 Direct · ${chatFilterPeer.ipAddress}"
                            else -> "${activeChannel?.name ?: "PLANT OPS"} · Offline LAN UDP"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted,
                    )
                }

                if (chatFilterPeer != null) {
                    IconButton(onClick = onClearPeerFilter) {
                        Icon(Icons.Rounded.Close, contentDescription = "Back to channel", tint = InkBlack)
                    }
                } else {
                    BrutalBadge(
                        label = "SOS (${sosMessages.size})",
                        backgroundColor = if (showSosOnly) SignalCoral else PureWhite,
                        textColor = if (showSosOnly) PureWhite else InkBlack,
                        dotColor = if (showSosOnly) PureWhite else SignalCoral,
                        modifier = Modifier
                            .clickable { showSosOnly = !showSosOnly }
                            .testTag("comms_sos_filter"),
                    )
                }
            }

            // Messages list
            if (displayed.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                ) {
                    BrutalCard(backgroundColor = PureWhite, cornerRadius = 24.dp, shadowOffset = 3.dp) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(24.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(SunbeamYellow)
                                    .border(1.5.dp, InkBlack, CircleShape),
                            ) { Icon(Icons.Rounded.Forum, contentDescription = null, tint = InkBlack) }
                            Text("No messages yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InkBlack)
                            Text("Tap a preset below or record a local voice note — zero internet required.", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(displayed, key = { it.id }) { msg ->
                        BrutalChatBubble(
                            message = msg,
                            playback = voicePlayback,
                            onPlayVoiceNote = { onPlayVoiceNote(msg) },
                        )
                    }
                }
            }

            // Quick tactical preset pills
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(AvatarCatalog.quickPresets) { preset ->
                    BrutalBadge(
                        label = preset,
                        backgroundColor = SoftCream,
                        modifier = Modifier.clickable { onSendMessage(preset, true) },
                    )
                }
            }

            if (isRecordingNote) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SignalCoralSoft)
                        .border(1.dp, InkBlack)
                        .padding(vertical = 7.dp),
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = SignalCoral, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("RECORDING VOICE NOTE · TAP STOP", style = MaterialTheme.typography.labelMedium, color = InkBlack, fontWeight = FontWeight.Bold)
                }
            }

            // Composer bar
            BrutalCard(
                backgroundColor = PureWhite,
                cornerRadius = 22.dp,
                shadowOffset = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(8.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (isRecordingNote) SignalCoral else VoltLime)
                            .border(1.5.dp, InkBlack, CircleShape)
                            .clickable(onClick = onToggleRecordNote)
                            .testTag("record_voice_note_button"),
                    ) {
                        Icon(
                            imageVector = if (isRecordingNote) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = "Voice note",
                            tint = if (isRecordingNote) PureWhite else InkBlack,
                        )
                    }

                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = {
                            Text(
                                if (chatFilterPeer != null) "Message ${chatFilterPeer.callsign}..."
                                else "Broadcast to ${activeChannel?.code ?: "CH-01"}...",
                                maxLines = 1,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).testTag("comms_message_input"),
                    )

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (draft.isNotBlank()) SunbeamYellow else SoftCream)
                            .border(1.5.dp, InkBlack, CircleShape)
                            .clickable {
                                if (draft.isNotBlank()) {
                                    onSendMessage(draft, false)
                                    draft = ""
                                }
                            }
                            .testTag("comms_send_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = InkBlack)
                    }
                }
            }
        }
    }
}

@Composable
private fun BrutalChatBubble(
    message: ChatMessageEntity,
    playback: VoiceNotePlaybackState,
    onPlayVoiceNote: () -> Unit,
) {
    val isSos = message.messageType == "SOS"
    val isVoice = message.messageType == "VOICE"
    val isPlaying = playback.messageId == message.id && playback.isPlaying
    val timeText = remember(message.timestampMs) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestampMs))
    }

    val bg = when {
        isSos -> SignalCoralSoft
        message.isOutgoing -> SunbeamYellow
        else -> PureWhite
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isOutgoing) Arrangement.End else Arrangement.Start,
    ) {
        BrutalCard(
            backgroundColor = bg,
            cornerRadius = 18.dp,
            shadowOffset = 2.dp,
            modifier = Modifier.widthIn(max = 300.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(message.senderEmoji, fontSize = 13.sp)
                    Text(message.senderCallsign, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = InkBlack)
                    Text("· ${message.senderZone}", style = MaterialTheme.typography.labelSmall, color = InkMuted, maxLines = 1)
                }

                if (isVoice) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(onClick = onPlayVoiceNote) {
                            Icon(
                                if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = "Play voice note",
                                tint = InkBlack,
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(message.text, style = MaterialTheme.typography.bodyMedium, color = InkBlack)
                            LinearProgressIndicator(
                                progress = { if (isPlaying) playback.progress else 0f },
                                color = InkBlack,
                                trackColor = VoltLimeSoft,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                } else {
                    Text(message.text, style = MaterialTheme.typography.bodyLarge, color = InkBlack)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.align(Alignment.End),
                ) {
                    if (message.isEncrypted) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Encrypted", tint = InkBlack, modifier = Modifier.size(11.dp))
                    }
                    Text(timeText, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                    if (message.isOutgoing) {
                        Icon(
                            Icons.Rounded.DoneAll,
                            contentDescription = message.deliveryStatus,
                            tint = if (message.deliveryStatus == "ACK") InkBlack else InkMuted,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
        }
    }
}
