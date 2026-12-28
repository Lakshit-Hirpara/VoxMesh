package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.SettingsInputAntenna
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.SettingsInputAntenna
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppTab
import com.example.data.model.SosAlertState
import com.example.ui.components.BrutalCard
import com.example.ui.components.PinLockOverlay
import com.example.ui.screens.CommsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.OperatorHubScreen
import com.example.ui.screens.RadarScreen
import com.example.ui.screens.RadioConsoleScreen
import com.example.ui.screens.ScetCampusMapScreen
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PaperCanvas
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.VoltLime
import com.example.ui.viewmodel.VoxMeshViewModel

@Composable
fun VoxMeshApp(viewModel: VoxMeshViewModel) {
    val context = LocalContext.current
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val channels by viewModel.channels.collectAsStateWithLifecycle()
    val activeChannelId by viewModel.activeChannelId.collectAsStateWithLifecycle()
    val peers by viewModel.peers.collectAsStateWithLifecycle()
    val directTargetPeer by viewModel.directTargetPeer.collectAsStateWithLifecycle()
    val chatFilterPeer by viewModel.chatFilterPeer.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val transmission by viewModel.transmissionState.collectAsStateWithLifecycle()
    val audioSettings by viewModel.audioSettings.collectAsStateWithLifecycle()
    val messages by viewModel.currentMessages.collectAsStateWithLifecycle()
    val sosMessages by viewModel.sosMessages.collectAsStateWithLifecycle()
    val logs by viewModel.transmissionLogs.collectAsStateWithLifecycle()
    val sosAlert by viewModel.sosAlert.collectAsStateWithLifecycle()
    val voicePlayback by viewModel.voicePlayback.collectAsStateWithLifecycle()
    val isRecordingNote by viewModel.isRecordingNote.collectAsStateWithLifecycle()
    val pinEnabled by viewModel.pinEnabled.collectAsStateWithLifecycle()
    val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()
    val micGranted by viewModel.micPermissionGranted.collectAsStateWithLifecycle()

    val currentBuildingId by viewModel.currentBuildingId.collectAsStateWithLifecycle()
    val selectedBuildingId by viewModel.selectedBuildingId.collectAsStateWithLifecycle()
    val routeTargetId by viewModel.routeTargetId.collectAsStateWithLifecycle()
    val missions by viewModel.missions.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onMicPermissionChanged(granted)
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.onMicPermissionChanged(granted)
        if (!granted) {
            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (!profile.isOnboarded) {
        OnboardingScreen(
            initialProfile = profile,
            onComplete = { callsign, emoji, role, zone, pin ->
                viewModel.completeOnboarding(callsign, emoji, role, zone, pin)
            },
        )
        return
    }

    if (isLocked) {
        PinLockOverlay(onVerify = { pin -> viewModel.unlockWithPin(pin) })
        return
    }

    if (currentTab != AppTab.CAMPUS) {
        BackHandler { viewModel.selectTab(AppTab.CAMPUS) }
    }

    val activeChannel = channels.firstOrNull { it.id == activeChannelId } ?: channels.firstOrNull()

    Box(modifier = Modifier.fillMaxSize().background(PaperCanvas)) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = PureWhite,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        Spacer(Modifier.height(12.dp))
                        AppTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { Icon(tabIcon(tab, selected), contentDescription = tab.label) },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = InkBlack,
                                    selectedTextColor = InkBlack,
                                    indicatorColor = VoltLime,
                                ),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(130)) },
                        label = "tab_content",
                    ) { tab ->
                        val bottomInsetPad = if (!useRail && tab == AppTab.CAMPUS) 78.dp else 0.dp
                        Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomInsetPad)) {
                            when (tab) {
                                AppTab.CAMPUS -> ScetCampusMapScreen(
                                    profile = profile,
                                    peers = peers,
                                    telemetry = telemetry,
                                    currentBuildingId = currentBuildingId,
                                    selectedBuildingId = selectedBuildingId,
                                    routeTargetId = routeTargetId,
                                    missions = missions,
                                    onSelectBuilding = { viewModel.selectBuilding(it) },
                                    onNavigateToBuilding = { viewModel.navigateToBuilding(it) },
                                    onClearRoute = { viewModel.clearCampusRoute() },
                                    onCheckInBuilding = { viewModel.checkInAtBuilding(it) },
                                    onTuneChannelAndTalk = { chId ->
                                        viewModel.selectChannel(chId)
                                        viewModel.selectTab(AppTab.RADIO)
                                    },
                                    onDirectPttPeer = { peer -> viewModel.lockDirectPeer(peer, switchToRadio = true) },
                                )

                                AppTab.RADIO -> RadioConsoleScreen(
                                    profile = profile,
                                    channels = channels,
                                    activeChannelId = activeChannelId,
                                    peers = peers,
                                    directTargetPeer = directTargetPeer,
                                    telemetry = telemetry,
                                    transmission = transmission,
                                    audioSettings = audioSettings,
                                    micGranted = micGranted,
                                    onSelectChannel = { viewModel.selectChannel(it) },
                                    onLockDirectPeer = { peer -> viewModel.lockDirectPeer(peer, false) },
                                    onClearDirectPeer = { viewModel.lockDirectPeer(null, false) },
                                    onStartPtt = { viewModel.startPtt() },
                                    onStopPtt = { viewModel.stopPtt() },
                                    onToggleMute = { viewModel.toggleMute() },
                                    onToggleLatchMode = {
                                        viewModel.updateAudioSettings { it.copy(latchModeEnabled = !it.latchModeEnabled) }
                                    },
                                    onToggleVox = {
                                        viewModel.updateAudioSettings { it.copy(voxEnabled = !it.voxEnabled) }
                                    },
                                    onToggleLoopback = { viewModel.toggleLoopbackTest() },
                                    onTriggerSos = { viewModel.triggerEmergencySos() },
                                    onOpenRadar = { viewModel.selectTab(AppTab.RADAR) },
                                    onRequestMicPermission = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                )

                                AppTab.RADAR -> RadarScreen(
                                    profile = profile,
                                    peers = peers,
                                    telemetry = telemetry,
                                    onManualScan = { viewModel.triggerManualScan() },
                                    onDirectPtt = { peer -> viewModel.lockDirectPeer(peer, switchToRadio = true) },
                                    onOpenChat = { peer -> viewModel.openPeerChat(peer) },
                                    onPingPeer = { peer -> viewModel.pingPeer(peer) },
                                )

                                AppTab.COMMS -> CommsScreen(
                                    activeChannel = activeChannel,
                                    chatFilterPeer = chatFilterPeer,
                                    messages = messages,
                                    sosMessages = sosMessages,
                                    isRecordingNote = isRecordingNote,
                                    voicePlayback = voicePlayback,
                                    onClearPeerFilter = { viewModel.clearChatPeerFilter() },
                                    onSendMessage = { text, isPreset -> viewModel.sendTextMessage(text, isPreset) },
                                    onToggleRecordNote = { viewModel.toggleVoiceNoteRecording() },
                                    onPlayVoiceNote = { msg -> viewModel.toggleVoiceNotePlayback(msg) },
                                )

                                AppTab.PROFILE -> OperatorHubScreen(
                                    profile = profile,
                                    channels = channels,
                                    activeChannelId = activeChannelId,
                                    peers = peers,
                                    logs = logs,
                                    audioSettings = audioSettings,
                                    telemetry = telemetry,
                                    pinEnabled = pinEnabled,
                                    onSelectChannel = {
                                        viewModel.selectChannel(it)
                                        viewModel.selectTab(AppTab.RADIO)
                                    },
                                    onCreateChannel = { n, f, d, c, p -> viewModel.createCustomChannel(n, f, d, c, p) },
                                    onUpdatePasskey = { ch, key -> viewModel.updateChannelPasskey(ch, key) },
                                    onDeleteChannel = { ch -> viewModel.deleteCustomChannel(ch) },
                                    onUpdateProfile = { cs, e, r, z, s -> viewModel.updateProfile(cs, e, r, z, s) },
                                    onUpdateAudio = { transform -> viewModel.updateAudioSettings(transform) },
                                    onSetPin = { pin -> viewModel.setPinLock(pin) },
                                    onLockNow = { viewModel.lockNow() },
                                    onRunMicTest = {
                                        viewModel.selectTab(AppTab.RADIO)
                                        viewModel.toggleLoopbackTest()
                                    },
                                    onClearHistory = { viewModel.clearAllHistory() },
                                )
                            }
                        }
                    }

                    // Floating Apple-Style Capsule Pill Bottom Navigation Bar (Screenshot 1 signature!)
                    if (!useRail) {
                        FloatingCapsuleNavBar(
                            currentTab = currentTab,
                            onSelectTab = { viewModel.selectTab(it) },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        )
                    }

                    // Floating snackbar positioned cleanly above capsule bar
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(bottom = 86.dp),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = sosAlert.active,
            modifier = Modifier.align(Alignment.Center),
        ) {
            SosOverlayLightDialog(
                alert = sosAlert,
                onDismiss = { viewModel.dismissSosAlert() },
                onRespond = {
                    viewModel.dismissSosAlert()
                    viewModel.selectTab(AppTab.COMMS)
                },
            )
        }
    }
}

@Composable
private fun FloatingCapsuleNavBar(
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = InkBlack,
        shape = RoundedCornerShape(34.dp),
        modifier = modifier
            .shadow(elevation = 14.dp, shape = RoundedCornerShape(34.dp))
            .border(1.5.dp, Color(0xFF2D3138), RoundedCornerShape(34.dp))
            .height(64.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            AppTab.entries.forEach { tab ->
                val selected = tab == currentTab
                val pillBg by animateColorAsState(
                    targetValue = if (selected) VoltLime else Color.Transparent,
                    animationSpec = spring(stiffness = 480f),
                    label = "pill_bg",
                )
                val iconTint by animateColorAsState(
                    targetValue = if (selected) InkBlack else Color(0xFFB4BCC8),
                    animationSpec = spring(stiffness = 480f),
                    label = "icon_tint",
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(26.dp))
                        .background(pillBg)
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = if (selected) 14.dp else 11.dp, vertical = 10.dp)
                        .testTag("nav_${tab.name.lowercase()}"),
                ) {
                    Icon(
                        imageVector = tabIcon(tab, selected),
                        contentDescription = tab.label,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp),
                    )
                    if (selected) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkBlack,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SosOverlayLightDialog(
    alert: SosAlertState,
    onDismiss: () -> Unit,
    onRespond: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(InkBlack.copy(alpha = 0.65f))
            .padding(24.dp),
    ) {
        BrutalCard(
            backgroundColor = PureWhite,
            borderColor = InkBlack,
            shadowColor = SignalCoral,
            cornerRadius = 28.dp,
            shadowOffset = 5.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(22.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(62.dp).clip(CircleShape).background(SignalCoral).border(2.dp, InkBlack, CircleShape),
                ) {
                    Icon(Icons.Rounded.Warning, contentDescription = "SOS", tint = PureWhite, modifier = Modifier.size(34.dp))
                }
                Text("EMERGENCY SOS", style = MaterialTheme.typography.headlineMedium, color = SignalCoral, fontWeight = FontWeight.Bold)
                Text("${alert.senderEmoji} ${alert.senderCallsign} · ${alert.senderZone}", style = MaterialTheme.typography.titleMedium, color = InkBlack)
                Text(alert.message, style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                Text("LAN IP: ${alert.senderIp}", style = MaterialTheme.typography.labelSmall, color = InkBlack, fontSize = 11.sp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = PaperCanvas, contentColor = InkBlack),
                        modifier = Modifier.weight(1f).height(48.dp).border(1.5.dp, InkBlack, RoundedCornerShape(14.dp)),
                    ) { Text("DISMISS") }
                    Button(
                        onClick = onRespond,
                        colors = ButtonDefaults.buttonColors(containerColor = SignalCoral),
                        modifier = Modifier.weight(1f).height(48.dp).border(1.5.dp, InkBlack, RoundedCornerShape(14.dp)),
                    ) { Text("OPEN COMMS", style = MaterialTheme.typography.labelLarge) }
                }
            }
        }
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.CAMPUS -> if (selected) Icons.Rounded.Map else Icons.Outlined.Map
    AppTab.RADIO -> if (selected) Icons.Rounded.SettingsInputAntenna else Icons.Outlined.SettingsInputAntenna
    AppTab.RADAR -> if (selected) Icons.Rounded.Radar else Icons.Outlined.Radar
    AppTab.COMMS -> if (selected) Icons.Rounded.Forum else Icons.Outlined.Forum
    AppTab.PROFILE -> if (selected) Icons.Rounded.Person else Icons.Outlined.Person
}
