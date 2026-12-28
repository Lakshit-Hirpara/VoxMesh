package com.example.engine

import com.example.data.local.ChatMessageEntity
import com.example.data.model.MeshConstants
import com.example.data.model.MeshCrypto
import com.example.data.model.OperatorProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.UUID

/**
 * Reliable offline UDP chat & emergency SOS broadcast engine on port 45456.
 * Supports ACK confirmation, group channels, 1-to-1 DMs, and AES-256-GCM encryption.
 */
class LanMessagingEngine(
    private val discoveryEngine: LanDiscoveryEngine,
    private val onMessageReceived: (ChatMessageEntity) -> Unit,
    private val onAckReceived: (messageUid: String) -> Unit,
    private val onSosReceived: (callsign: String, emoji: String, zone: String, ip: String, text: String) -> Unit,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var socket: DatagramSocket? = null
    private var listenJob: Job? = null

    @Volatile
    private var selfProfile: OperatorProfile = OperatorProfile()

    @Volatile
    private var selfIpProvider: () -> String = { "0.0.0.0" }

    @Volatile
    private var channelPasskeyProvider: (Int) -> String = { "" }

    fun configure(
        profile: OperatorProfile,
        selfIpProvider: () -> String,
        channelPasskeyProvider: (Int) -> String,
    ) {
        selfProfile = profile
        this.selfIpProvider = selfIpProvider
        this.channelPasskeyProvider = channelPasskeyProvider
    }

    fun start() {
        if (listenJob?.isActive == true) return
        listenJob = scope.launch {
            runCatching {
                val s = DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    bind(InetSocketAddress(MeshConstants.CHAT_PORT))
                }
                socket = s
                val buf = ByteArray(8192)
                while (isActive && !s.isClosed) {
                    val pkt = DatagramPacket(buf, buf.size)
                    s.receive(pkt)
                    val senderIp = pkt.address.hostAddress ?: continue
                    if (senderIp == selfIpProvider()) continue
                    val raw = String(pkt.data, pkt.offset, pkt.length, Charsets.UTF_8)
                    handleIncoming(raw, senderIp)
                }
            }
        }
    }

    fun sendChatMessage(
        channelId: Int,
        plainText: String,
        messageType: String = "TEXT",
        targetPeerIp: String? = null,
        targetPeerNodeId: String? = null,
    ): ChatMessageEntity {
        val uid = UUID.randomUUID().toString()
        val passkey = if (messageType == "SOS") "" else channelPasskeyProvider(channelId)
        val encrypted = passkey.isNotBlank() && messageType != "SOS"
        val wireText = if (encrypted) MeshCrypto.encrypt(plainText, passkey) else plainText

        val localEntity = ChatMessageEntity(
            messageUid = uid,
            channelId = channelId,
            peerNodeId = targetPeerNodeId,
            senderNodeId = selfProfile.nodeId,
            senderCallsign = selfProfile.callsign,
            senderEmoji = selfProfile.avatarEmoji,
            senderZone = selfProfile.zone,
            text = plainText,
            messageType = messageType,
            isOutgoing = true,
            isEncrypted = encrypted,
            deliveryStatus = "SENT",
            timestampMs = System.currentTimeMillis(),
        )

        val payload = JSONObject().apply {
            put("kind", "MSG")
            put("uid", uid)
            put("channelId", channelId)
            put("isDirect", targetPeerNodeId != null)
            put("senderNodeId", selfProfile.nodeId)
            put("senderCallsign", selfProfile.callsign)
            put("senderEmoji", selfProfile.avatarEmoji)
            put("senderZone", selfProfile.zone)
            put("text", wireText)
            put("messageType", messageType)
            put("isEncrypted", encrypted)
            put("ts", localEntity.timestampMs)
        }.toString().toByteArray(Charsets.UTF_8)

        scope.launch {
            val targets = if (targetPeerIp != null) {
                listOf(targetPeerIp)
            } else {
                discoveryEngine.getBroadcastTargets()
            }
            targets.forEach { ip ->
                runCatching {
                    sendBytes(payload, InetAddress.getByName(ip))
                    discoveryEngine.recordAudioPacketStat(payload.size, isTx = true)
                }
            }
        }

        return localEntity
    }

    private fun handleIncoming(jsonText: String, senderIp: String) {
        runCatching {
            val obj = JSONObject(jsonText)
            val kind = obj.optString("kind", "")
            when (kind) {
                "ACK" -> {
                    val uid = obj.optString("uid", "")
                    if (uid.isNotBlank()) onAckReceived(uid)
                }

                "MSG" -> {
                    val senderId = obj.optString("senderNodeId", "")
                    if (senderId.isBlank() || senderId == selfProfile.nodeId) return
                    val uid = obj.optString("uid", UUID.randomUUID().toString())
                    val channelId = obj.optInt("channelId", 1)
                    val isDirect = obj.optBoolean("isDirect", false)
                    val isEncrypted = obj.optBoolean("isEncrypted", false)
                    val wireText = obj.optString("text", "")
                    val messageType = obj.optString("messageType", "TEXT")
                    val decryptedText = if (isEncrypted) {
                        MeshCrypto.decrypt(wireText, channelPasskeyProvider(channelId))
                    } else {
                        wireText
                    }

                    val entity = ChatMessageEntity(
                        messageUid = uid,
                        channelId = channelId,
                        peerNodeId = if (isDirect) senderId else null,
                        senderNodeId = senderId,
                        senderCallsign = obj.optString("senderCallsign", "PEER"),
                        senderEmoji = obj.optString("senderEmoji", "📡"),
                        senderZone = obj.optString("senderZone", "LAN"),
                        text = decryptedText,
                        messageType = messageType,
                        isOutgoing = false,
                        isEncrypted = isEncrypted,
                        deliveryStatus = "ACK",
                        timestampMs = obj.optLong("ts", System.currentTimeMillis()),
                    )
                    onMessageReceived(entity)
                    discoveryEngine.recordAudioPacketStat(jsonText.length, isTx = false)

                    if (messageType == "SOS") {
                        onSosReceived(
                            entity.senderCallsign,
                            entity.senderEmoji,
                            entity.senderZone,
                            senderIp,
                            decryptedText,
                        )
                    }

                    // Send reliable ACK back to sender
                    val ack = JSONObject().apply {
                        put("kind", "ACK")
                        put("uid", uid)
                    }.toString().toByteArray(Charsets.UTF_8)
                    scope.launch {
                        runCatching { sendBytes(ack, InetAddress.getByName(senderIp)) }
                    }
                }
            }
        }
    }

    private fun sendBytes(bytes: ByteArray, address: InetAddress) {
        val active = socket ?: DatagramSocket().apply { broadcast = true }
        active.send(DatagramPacket(bytes, bytes.size, address, MeshConstants.CHAT_PORT))
        if (active !== socket) active.close()
    }

    fun release() {
        listenJob?.cancel()
        runCatching { socket?.close() }
        socket = null
    }
}
