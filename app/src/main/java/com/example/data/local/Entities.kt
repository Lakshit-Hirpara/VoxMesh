package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "channels")
data class ChannelEntity(
    @PrimaryKey val id: Int,
    val code: String,
    val name: String,
    val frequencyMhz: String,
    val description: String,
    val colorHex: Long,
    val passkey: String = "",
    val isDefault: Boolean = false,
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val messageUid: String,
    val channelId: Int,
    val peerNodeId: String? = null, // non-null for 1-to-1 DMs
    val senderNodeId: String,
    val senderCallsign: String,
    val senderEmoji: String,
    val senderZone: String,
    val text: String,
    val messageType: String = "TEXT", // "TEXT", "VOICE", "SOS", "PRESET"
    val voiceFilePath: String? = null,
    val voiceDurationMs: Long = 0L,
    val isOutgoing: Boolean,
    val isEncrypted: Boolean = false,
    val deliveryStatus: String = "SENT", // "SENT", "ACK", "LOCAL"
    val timestampMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "transmission_logs")
data class TransmissionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val direction: String, // "TX", "RX", "SOS", "TEST"
    val channelId: Int,
    val peerCallsign: String,
    val peerEmoji: String,
    val durationMs: Long,
    val peakDb: Float,
    val timestampMs: Long = System.currentTimeMillis(),
)
