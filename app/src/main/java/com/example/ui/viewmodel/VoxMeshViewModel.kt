package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ChannelEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.LocalPreferences
import com.example.data.local.TransmissionLogEntity
import com.example.data.local.VoxMeshDatabase
import com.example.data.model.ActiveTransmission
import com.example.data.model.AppTab
import com.example.data.model.AudioSettings
import com.example.data.model.CampusMission
import com.example.data.model.DiscoveredPeer
import com.example.data.model.NetworkTelemetry
import com.example.data.model.OperatorProfile
import com.example.data.model.ScetBuilding
import com.example.data.model.ScetCampusData
import com.example.data.model.SosAlertState
import com.example.data.model.VoiceNotePlaybackState
import com.example.data.repository.VoxMeshRepository
import com.example.engine.LanDiscoveryEngine
import com.example.engine.LanMessagingEngine
import com.example.engine.PttAudioEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class VoxMeshViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = LocalPreferences(application)
    private val db = VoxMeshDatabase.getInstance(application)
    private val repository = VoxMeshRepository(
        channelDao = db.channelDao(),
        chatMessageDao = db.chatMessageDao(),
        logDao = db.transmissionLogDao(),
    )

    private val _currentTab = MutableStateFlow(AppTab.CAMPUS)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _currentBuildingId = MutableStateFlow("tifac")
    val currentBuildingId: StateFlow<String> = _currentBuildingId.asStateFlow()

    private val _selectedBuildingId = MutableStateFlow<String?>(null)
    val selectedBuildingId: StateFlow<String?> = _selectedBuildingId.asStateFlow()

    private val _routeTargetId = MutableStateFlow<String?>("dome")
    val routeTargetId: StateFlow<String?> = _routeTargetId.asStateFlow()

    private val _missions = MutableStateFlow(ScetCampusData.defaultMissions)
    val missions: StateFlow<List<CampusMission>> = _missions.asStateFlow()

    private val _profile = MutableStateFlow(prefs.getOperatorProfile())
    val profile: StateFlow<OperatorProfile> = _profile.asStateFlow()

    private val _activeChannelId = MutableStateFlow(prefs.getActiveChannelId())
    val activeChannelId: StateFlow<Int> = _activeChannelId.asStateFlow()

    private val _audioSettings = MutableStateFlow(prefs.getAudioSettings())
    val audioSettings: StateFlow<AudioSettings> = _audioSettings.asStateFlow()

    private val _directTargetPeer = MutableStateFlow<DiscoveredPeer?>(null)
    val directTargetPeer: StateFlow<DiscoveredPeer?> = _directTargetPeer.asStateFlow()

    private val _chatFilterPeer = MutableStateFlow<DiscoveredPeer?>(null)
    val chatFilterPeer: StateFlow<DiscoveredPeer?> = _chatFilterPeer.asStateFlow()

    private val _sosAlert = MutableStateFlow(SosAlertState())
    val sosAlert: StateFlow<SosAlertState> = _sosAlert.asStateFlow()

    private val _pinEnabled = MutableStateFlow(prefs.isPinEnabled())
    val pinEnabled: StateFlow<Boolean> = _pinEnabled.asStateFlow()

    private val _isLocked = MutableStateFlow(prefs.isPinEnabled())
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _micPermissionGranted = MutableStateFlow(false)
    val micPermissionGranted: StateFlow<Boolean> = _micPermissionGranted.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val channels: StateFlow<List<ChannelEntity>> = repository.channels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transmissionLogs: StateFlow<List<TransmissionLogEntity>> = repository.transmissionLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sosMessages: StateFlow<List<ChatMessageEntity>> = repository.sosMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentMessages: StateFlow<List<ChatMessageEntity>> = combine(
        _activeChannelId,
        _chatFilterPeer,
    ) { chId, peer -> chId to peer }
        .flatMapLatest { (chId, peer) ->
            if (peer != null) repository.getDirectMessages(peer.nodeId)
            else repository.getChannelMessages(chId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val discoveryEngine = LanDiscoveryEngine(application)

    private val audioEngine = PttAudioEngine(
        context = application,
        discoveryEngine = discoveryEngine,
        onLogTransmission = { dir, chId, peerCallsign, peerEmoji, durMs, peakDb ->
            viewModelScope.launch {
                repository.logTransmission(
                    TransmissionLogEntity(
                        direction = dir,
                        channelId = chId,
                        peerCallsign = peerCallsign,
                        peerEmoji = peerEmoji,
                        durationMs = durMs,
                        peakDb = peakDb,
                    )
                )
            }
        },
    )

    private val messagingEngine = LanMessagingEngine(
        discoveryEngine = discoveryEngine,
        onMessageReceived = { msg ->
            viewModelScope.launch {
                repository.insertMessageIfNew(msg)
            }
        },
        onAckReceived = { uid ->
            viewModelScope.launch {
                repository.markMessageAck(uid)
            }
        },
        onSosReceived = { callsign, emoji, zone, ip, text ->
            triggerIncomingSos(callsign, emoji, zone, ip, text)
        },
    )

    val peers: StateFlow<List<DiscoveredPeer>> = discoveryEngine.peers
    val telemetry: StateFlow<NetworkTelemetry> = discoveryEngine.telemetry
    val transmissionState: StateFlow<ActiveTransmission> = audioEngine.transmissionState
    val voicePlayback: StateFlow<VoiceNotePlaybackState> = audioEngine.voicePlayback
    val isRecordingNote: StateFlow<Boolean> = audioEngine.isRecordingNote

    init {
        viewModelScope.launch {
            repository.seedDefaultChannelsIfNeeded()
        }
        syncEngineConfigs()
        if (_profile.value.isOnboarded) {
            startMeshServices()
        }
        // Keep engine configs in sync when channels change (for AES passkeys)
        viewModelScope.launch {
            channels.collect {
                syncEngineConfigs()
            }
        }
    }

    private fun startMeshServices() {
        syncEngineConfigs()
        discoveryEngine.start(_profile.value, _activeChannelId.value)
        audioEngine.startListening()
        messagingEngine.start()
    }

    private fun syncEngineConfigs() {
        val currentChannel = channels.value.firstOrNull { it.id == _activeChannelId.value }
        audioEngine.updateConfig(
            channelId = _activeChannelId.value,
            passkey = currentChannel?.passkey.orEmpty(),
            settings = _audioSettings.value,
            peersProvider = { peers.value },
            selfIpProvider = { telemetry.value.localIp },
        )
        messagingEngine.configure(
            profile = _profile.value,
            selfIpProvider = { telemetry.value.localIp },
            channelPasskeyProvider = { chId ->
                channels.value.firstOrNull { it.id == chId }?.passkey.orEmpty()
            },
        )
    }

    fun onMicPermissionChanged(granted: Boolean) {
        _micPermissionGranted.value = granted
    }

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun selectBuilding(buildingId: String?) {
        _selectedBuildingId.value = buildingId
    }

    fun navigateToBuilding(buildingId: String) {
        _routeTargetId.value = buildingId
        _selectedBuildingId.value = buildingId
        vibrateShort()
        val name = ScetCampusData.byId(buildingId)?.shortName ?: "building"
        emitMessage("3D route plotted to $name")
    }

    fun clearCampusRoute() {
        _routeTargetId.value = null
    }

    fun checkInAtBuilding(building: ScetBuilding) {
        _currentBuildingId.value = building.id
        if (_routeTargetId.value == building.id) _routeTargetId.value = null
        val updatedProfile = _profile.value.copy(zone = building.fullName.substringBefore("·").trim())
        prefs.saveOperatorProfile(updatedProfile)
        _profile.value = updatedProfile
        discoveryEngine.updateIdentity(updatedProfile, _activeChannelId.value)

        // Complete matching mission if not already done
        _missions.value = _missions.value.map { m ->
            if (m.buildingId == building.id) m.copy(isCompleted = true) else m
        }

        // Broadcast real check-in update to LAN teammates
        val checkInMsg = messagingEngine.sendChatMessage(
            channelId = building.recommendedChannelId,
            plainText = "Checked in at ${building.shortName} (SCET Surat)",
            messageType = "PRESET",
        )
        viewModelScope.launch { repository.insertMessageIfNew(checkInMsg) }
        vibrateShort()
        emitMessage("Checked in at ${building.shortName} · Broadcast sent")
    }

    fun completeOnboarding(callsign: String, avatarEmoji: String, role: String, zone: String, optionalPin: String) {
        val updated = _profile.value.copy(
            callsign = callsign.trim().uppercase().ifBlank { _profile.value.callsign },
            avatarEmoji = avatarEmoji,
            role = role,
            zone = zone.trim().ifBlank { "Assembly Line A" },
            status = "STANDBY",
            isOnboarded = true,
        )
        prefs.saveOperatorProfile(updated)
        _profile.value = updated
        if (optionalPin.length == 4) {
            prefs.setPin(optionalPin)
            _pinEnabled.value = true
            _isLocked.value = false
        }
        startMeshServices()
        vibrateShort()
        emitMessage("Online on local LAN as ${updated.callsign}")
    }

    fun updateProfile(callsign: String, avatarEmoji: String, role: String, zone: String, status: String) {
        val updated = _profile.value.copy(
            callsign = callsign.trim().uppercase().ifBlank { _profile.value.callsign },
            avatarEmoji = avatarEmoji,
            role = role,
            zone = zone.trim().ifBlank { "Sector A" },
            status = status,
        )
        prefs.saveOperatorProfile(updated)
        _profile.value = updated
        discoveryEngine.updateIdentity(updated, _activeChannelId.value)
        syncEngineConfigs()
        emitMessage("Operator identity updated")
    }

    fun selectChannel(channelId: Int) {
        _activeChannelId.value = channelId
        _directTargetPeer.value = null
        prefs.setActiveChannelId(channelId)
        discoveryEngine.updateIdentity(_profile.value, channelId)
        syncEngineConfigs()
        vibrateShort()
    }

    fun lockDirectPeer(peer: DiscoveredPeer?, switchToRadio: Boolean = true) {
        _directTargetPeer.value = peer
        if (peer != null && switchToRadio) {
            _currentTab.value = AppTab.RADIO
            emitMessage("Direct intercom locked: ${peer.callsign}")
        }
        vibrateShort()
    }

    fun openPeerChat(peer: DiscoveredPeer) {
        _chatFilterPeer.value = peer
        _currentTab.value = AppTab.COMMS
    }

    fun clearChatPeerFilter() {
        _chatFilterPeer.value = null
    }

    fun startPtt(isSos: Boolean = false) {
        if (!_micPermissionGranted.value) {
            emitMessage("Grant Microphone permission to transmit voice")
            return
        }
        vibrateShort()
        discoveryEngine.updateIdentity(_profile.value.copy(status = if (isSos) "SOS" else "TX"), _activeChannelId.value)
        audioEngine.startTransmit(
            targetPeer = if (isSos) null else _directTargetPeer.value,
            isSos = isSos,
            senderNodeId = _profile.value.nodeId,
        )
    }

    fun stopPtt() {
        audioEngine.stopTransmit()
        discoveryEngine.updateIdentity(_profile.value, _activeChannelId.value)
    }

    fun toggleMute() {
        val next = !transmissionState.value.isMuted
        audioEngine.setMuted(next)
        vibrateShort()
        emitMessage(if (next) "Speaker muted (SOS still breaks through)" else "Speaker active")
    }

    fun toggleLoopbackTest() {
        if (!_micPermissionGranted.value) {
            emitMessage("Grant Microphone permission for Mic Self-Test")
            return
        }
        audioEngine.toggleLoopbackTest()
    }

    fun triggerManualScan() {
        discoveryEngine.triggerManualScan()
        vibrateShort()
        emitMessage("Scanning local Wi-Fi & mDNS...")
    }

    fun pingPeer(peer: DiscoveredPeer) {
        discoveryEngine.pingPeer(peer.ipAddress)
        emitMessage("Ping sent to ${peer.callsign} (${peer.ipAddress})")
    }

    fun triggerEmergencySos() {
        vibrateSos()
        audioEngine.playSosAlertSiren()
        val msg = messagingEngine.sendChatMessage(
            channelId = _activeChannelId.value,
            plainText = "EMERGENCY SOS from ${_profile.value.callsign} (${_profile.value.operatorNumber}) at ${_profile.value.zone}. Immediate assistance requested!",
            messageType = "SOS",
        )
        viewModelScope.launch {
            repository.insertMessageIfNew(msg)
        }
        _sosAlert.value = SosAlertState(
            active = true,
            senderCallsign = _profile.value.callsign,
            senderEmoji = _profile.value.avatarEmoji,
            senderZone = _profile.value.zone,
            senderIp = telemetry.value.localIp,
            message = msg.text,
            timestampMs = System.currentTimeMillis(),
        )
        emitMessage("SOS All-Call broadcasted across LAN")
    }

    private fun triggerIncomingSos(callsign: String, emoji: String, zone: String, ip: String, text: String) {
        vibrateSos()
        audioEngine.playSosAlertSiren()
        _sosAlert.value = SosAlertState(
            active = true,
            senderCallsign = callsign,
            senderEmoji = emoji,
            senderZone = zone,
            senderIp = ip,
            message = text,
            timestampMs = System.currentTimeMillis(),
        )
    }

    fun dismissSosAlert() {
        _sosAlert.value = SosAlertState()
    }

    fun sendTextMessage(text: String, isPreset: Boolean = false) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val targetPeer = _chatFilterPeer.value
        val msg = messagingEngine.sendChatMessage(
            channelId = _activeChannelId.value,
            plainText = clean,
            messageType = if (isPreset) "PRESET" else "TEXT",
            targetPeerIp = targetPeer?.ipAddress,
            targetPeerNodeId = targetPeer?.nodeId,
        )
        viewModelScope.launch {
            repository.insertMessageIfNew(msg)
        }
        vibrateShort()
    }

    fun toggleVoiceNoteRecording() {
        if (!_micPermissionGranted.value) {
            emitMessage("Grant Microphone permission to record voice notes")
            return
        }
        if (isRecordingNote.value) {
            val result = audioEngine.stopVoiceNoteRecording() ?: return
            val (path, durMs) = result
            val secs = (durMs / 1000f)
            val entity = ChatMessageEntity(
                messageUid = UUID.randomUUID().toString(),
                channelId = _activeChannelId.value,
                peerNodeId = _chatFilterPeer.value?.nodeId,
                senderNodeId = _profile.value.nodeId,
                senderCallsign = _profile.value.callsign,
                senderEmoji = _profile.value.avatarEmoji,
                senderZone = _profile.value.zone,
                text = "Voice note · ${"%.1f".format(secs)}s",
                messageType = "VOICE",
                voiceFilePath = path,
                voiceDurationMs = durMs,
                isOutgoing = true,
                deliveryStatus = "LOCAL",
                timestampMs = System.currentTimeMillis(),
            )
            viewModelScope.launch {
                repository.insertMessageIfNew(entity)
            }
            vibrateShort()
            emitMessage("Voice note saved locally")
        } else {
            vibrateShort()
            audioEngine.startVoiceNoteRecording()
        }
    }

    fun toggleVoiceNotePlayback(message: ChatMessageEntity) {
        val path = message.voiceFilePath ?: return
        audioEngine.toggleVoiceNotePlayback(message.id, path)
    }

    fun createCustomChannel(name: String, freqMhz: String, description: String, colorHex: Long, passkey: String) {
        val cleanName = name.trim().uppercase()
        if (cleanName.isBlank()) return
        viewModelScope.launch {
            val nextId = (channels.value.maxOfOrNull { it.id } ?: 5) + 1
            val entity = ChannelEntity(
                id = nextId,
                code = "CH-${nextId.toString().padStart(2, '0')}",
                name = cleanName,
                frequencyMhz = freqMhz.trim().ifBlank { "446.${150 + nextId * 25}" },
                description = description.trim().ifBlank { "Custom team channel" },
                colorHex = colorHex,
                passkey = passkey.trim(),
                isDefault = false,
            )
            repository.saveChannel(entity)
            selectChannel(nextId)
            emitMessage("Created ${entity.code} · ${entity.name}")
        }
    }

    fun updateChannelPasskey(channel: ChannelEntity, newPasskey: String) {
        viewModelScope.launch {
            repository.saveChannel(channel.copy(passkey = newPasskey.trim()))
            syncEngineConfigs()
            emitMessage(if (newPasskey.isBlank()) "${channel.code} encryption disabled" else "${channel.code} AES-256 passkey updated")
        }
    }

    fun deleteCustomChannel(channel: ChannelEntity) {
        if (channel.isDefault) return
        viewModelScope.launch {
            repository.deleteCustomChannel(channel.id)
            if (_activeChannelId.value == channel.id) selectChannel(1)
            emitMessage("Deleted ${channel.code}")
        }
    }

    fun updateAudioSettings(transform: (AudioSettings) -> AudioSettings) {
        val next = transform(_audioSettings.value)
        _audioSettings.value = next
        prefs.saveAudioSettings(next)
        syncEngineConfigs()
    }

    fun setPinLock(pin: String) {
        prefs.setPin(pin)
        _pinEnabled.value = pin.isNotBlank()
        _isLocked.value = false
        emitMessage(if (pin.isNotBlank()) "4-digit local PIN enabled" else "PIN lock removed")
    }

    fun unlockWithPin(pin: String): Boolean {
        val ok = prefs.verifyPin(pin)
        if (ok) _isLocked.value = false
        return ok
    }

    fun lockNow() {
        if (_pinEnabled.value) _isLocked.value = true
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAllLocalHistory()
            emitMessage("Local chats & logs cleared")
        }
    }

    private fun emitMessage(msg: String) {
        _snackbarEvents.tryEmit(msg)
    }

    private fun vibrateShort() {
        runCatching {
            val vib = getVibrator() ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(32L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(32L)
            }
        }
    }

    private fun vibrateSos() {
        runCatching {
            val vib = getVibrator() ?: return
            val pattern = longArrayOf(0, 180, 90, 180, 90, 380)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(pattern, -1)
            }
        }
    }

    private fun getVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getApplication<Application>().getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getApplication<Application>().getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    override fun onCleared() {
        super.onCleared()
        discoveryEngine.stop()
        audioEngine.release()
        messagingEngine.release()
    }
}
