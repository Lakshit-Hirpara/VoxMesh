package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CrimsonSos
import com.example.ui.theme.RadarCyan
import com.example.ui.theme.RadioIndigo
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalLime
import com.example.ui.theme.WarningGold

enum class AppTab(val label: String) {
    CAMPUS("Campus"),
    RADIO("Radio"),
    RADAR("Radar"),
    COMMS("Comms"),
    PROFILE("Operator"),
}

data class OperatorProfile(
    val nodeId: String = "",
    val callsign: String = "UNIT-01",
    val operatorNumber: String = "VM-1042",
    val avatarEmoji: String = "👷",
    val role: String = "Field Engineer",
    val zone: String = "Sector A · Floor 1",
    val status: String = "STANDBY",
    val isOnboarded: Boolean = false,
)

data class DiscoveredPeer(
    val nodeId: String,
    val callsign: String,
    val operatorNumber: String,
    val avatarEmoji: String,
    val role: String,
    val zone: String,
    val ipAddress: String,
    val audioPort: Int,
    val channelId: Int,
    val batteryPct: Int,
    val status: String,
    val rttMs: Int,
    val discoverySource: String, // "UDP" or "mDNS" or "UDP+mDNS"
    val lastSeenMs: Long,
    val isOnline: Boolean = true,
) {
    val signalQuality: Float
        get() = when {
            rttMs <= 0 -> 0.85f
            rttMs < 15 -> 0.96f
            rttMs < 35 -> 0.80f
            rttMs < 80 -> 0.60f
            rttMs < 150 -> 0.40f
            else -> 0.25f
        }
}

data class NetworkTelemetry(
    val isWifiConnected: Boolean = false,
    val isHotspotActive: Boolean = false,
    val localIp: String = "0.0.0.0",
    val subnetBroadcast: String = "255.255.255.255",
    val networkLabel: String = "Disconnected",
    val udpDiscoveryActive: Boolean = false,
    val mdnsDiscoveryActive: Boolean = false,
    val packetsTx: Long = 0L,
    val packetsRx: Long = 0L,
    val bytesLanLocal: Long = 0L,
    val lastScanMs: Long = 0L,
    val linkSpeedMbps: Int = 0,
) {
    val isLanReady: Boolean
        get() = localIp != "0.0.0.0" && localIp.isNotBlank() && (isWifiConnected || isHotspotActive)
}

data class AudioSettings(
    val voxEnabled: Boolean = false,
    val voxThresholdDb: Float = -28f,
    val noiseGateEnabled: Boolean = true,
    val rogerBeepEnabled: Boolean = true,
    val latchModeEnabled: Boolean = false,
    val volumeKeyPttEnabled: Boolean = true,
    val speakerphoneEnabled: Boolean = true,
    val micGain: Float = 1.25f,
    val echoCancelAvailable: Boolean = false,
    val noiseSuppressAvailable: Boolean = false,
)

data class ActiveTransmission(
    val isTransmitting: Boolean = false,
    val isReceiving: Boolean = false,
    val isLoopbackTesting: Boolean = false,
    val isSosActive: Boolean = false,
    val speakerCallsign: String = "",
    val speakerEmoji: String = "📡",
    val speakerIp: String = "",
    val speakerChannelId: Int = 1,
    val amplitudeLevel: Float = 0f, // 0f..1f normalized for waveform visualizer
    val rmsDb: Float = -60f,
    val startedAtMs: Long = 0L,
    val isMuted: Boolean = false,
)

data class SosAlertState(
    val active: Boolean = false,
    val senderCallsign: String = "",
    val senderEmoji: String = "🚨",
    val senderZone: String = "",
    val senderIp: String = "",
    val message: String = "",
    val timestampMs: Long = 0L,
)

data class VoiceNotePlaybackState(
    val messageId: Long = -1L,
    val isPlaying: Boolean = false,
    val progress: Float = 0f,
)

object MeshConstants {
    const val DISCOVERY_PORT = 45454
    const val AUDIO_PORT = 45455
    const val CHAT_PORT = 45456
    const val MDNS_SERVICE_TYPE = "_voxmesh._udp."
    const val MDNS_SERVICE_NAME_PREFIX = "VoxMesh-"
    const val AUDIO_SAMPLE_RATE = 16000
    const val AUDIO_FRAME_BYTES = 640 // 20ms of 16kHz 16-bit mono PCM (low latency!)
    const val MAGIC_BYTE_1: Byte = 0x56 // 'V'
    const val MAGIC_BYTE_2: Byte = 0x58 // 'X'
    const val PKT_AUDIO_GROUP: Byte = 0x01
    const val PKT_AUDIO_DIRECT: Byte = 0x02
    const val PKT_AUDIO_SOS: Byte = 0x03
    const val PKT_AUDIO_END: Byte = 0x04
    const val BEACON_INTERVAL_MS = 2000L
    const val PEER_STALE_MS = 10000L
    const val PEER_REMOVE_MS = 30000L
}

object AvatarCatalog {
    val emojis = listOf(
        "👷", "🛡️", "⚡", "🚜", "🔧", "🧯",
        "🚨", "🛰️", "🎧", "🏭", "🧭", "🔬",
        "🏗️", "⚙️", "🩺", "🚁", "📡", "🤖",
    )

    val roles = listOf(
        "Field Engineer",
        "Plant Supervisor",
        "Safety Officer",
        "Maintenance Tech",
        "Disaster Rescue",
        "Logistics Lead",
        "Site Medic",
        "Command Control",
    )

    val zones = listOf(
        "TIFAC CORE Hall",
        "SCET Dome",
        "Central Library",
        "CE / IT / AI Block",
        "Admin Block",
        "EC / Elec Block",
        "Mech & Civil Workshop",
        "Chemical Block",
        "Arch & Design Studio",
        "SCET Canteen",
        "Sports Ground",
        "Main Gate · Athwalines",
    )

    val quickPresets = listOf(
        "Copy that ✓",
        "Zone is clear",
        "Need technician",
        "Check in please",
        "Power fault here",
        "Moving to Bay 2",
        "Standby on CH-01",
    )

    val channelColors = listOf(
        0xFFFF6B1A.toLong() to SignalAmber,
        0xFF00E5C3.toLong() to RadarCyan,
        0xFFFF3B47.toLong() to CrimsonSos,
        0xFF4ADE80.toLong() to SignalLime,
        0xFFFBBF24.toLong() to WarningGold,
        0xFF638BFF.toLong() to RadioIndigo,
    )

    fun colorFromLong(value: Long): Color = Color(value)
}
