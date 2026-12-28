package com.example.data.repository

import com.example.data.local.ChannelDao
import com.example.data.local.ChannelEntity
import com.example.data.local.ChatMessageDao
import com.example.data.local.ChatMessageEntity
import com.example.data.local.TransmissionLogDao
import com.example.data.local.TransmissionLogEntity
import kotlinx.coroutines.flow.Flow

class VoxMeshRepository(
    private val channelDao: ChannelDao,
    private val chatMessageDao: ChatMessageDao,
    private val logDao: TransmissionLogDao,
) {
    val channels: Flow<List<ChannelEntity>> = channelDao.getAllChannels()
    val allMessages: Flow<List<ChatMessageEntity>> = chatMessageDao.getAllMessages()
    val sosMessages: Flow<List<ChatMessageEntity>> = chatMessageDao.getSosMessages()
    val transmissionLogs: Flow<List<TransmissionLogEntity>> = logDao.getRecentLogs()

    fun getChannelMessages(channelId: Int): Flow<List<ChatMessageEntity>> =
        chatMessageDao.getChannelMessages(channelId)

    fun getDirectMessages(peerNodeId: String): Flow<List<ChatMessageEntity>> =
        chatMessageDao.getDirectMessages(peerNodeId)

    suspend fun seedDefaultChannelsIfNeeded() {
        if (channelDao.getChannelCount() == 0) {
            channelDao.upsertChannels(defaultChannels)
        }
    }

    suspend fun getChannelById(id: Int): ChannelEntity? = channelDao.getChannelById(id)

    suspend fun saveChannel(channel: ChannelEntity) = channelDao.upsertChannel(channel)

    suspend fun deleteCustomChannel(id: Int) = channelDao.deleteCustomChannel(id)

    suspend fun insertMessageIfNew(message: ChatMessageEntity): Boolean {
        if (chatMessageDao.existsByUid(message.messageUid) > 0) return false
        return chatMessageDao.insertMessage(message) != -1L
    }

    suspend fun markMessageAck(messageUid: String) {
        chatMessageDao.updateDeliveryStatus(messageUid, "ACK")
    }

    suspend fun logTransmission(log: TransmissionLogEntity) {
        logDao.insertLog(log)
    }

    suspend fun clearAllLocalHistory() {
        chatMessageDao.clearAll()
        logDao.clearAll()
    }

    companion object {
        val defaultChannels = listOf(
            ChannelEntity(
                id = 1,
                code = "CH-01",
                name = "PLANT OPS",
                frequencyMhz = "446.025",
                description = "Main factory floor & assembly coordination",
                colorHex = 0xFFFF6B1A,
                isDefault = true,
            ),
            ChannelEntity(
                id = 2,
                code = "CH-02",
                name = "SAFETY",
                frequencyMhz = "446.050",
                description = "Hazards, fire marshals & basement checks",
                colorHex = 0xFF00E5C3,
                isDefault = true,
            ),
            ChannelEntity(
                id = 3,
                code = "CH-03",
                name = "LOGISTICS",
                frequencyMhz = "446.075",
                description = "Forklifts, loading bays & warehouse dispatch",
                colorHex = 0xFFFBBF24,
                isDefault = true,
            ),
            ChannelEntity(
                id = 4,
                code = "CH-04",
                name = "RESCUE",
                frequencyMhz = "446.100",
                description = "Emergency response & medical priority",
                colorHex = 0xFFFF3B47,
                isDefault = true,
            ),
            ChannelEntity(
                id = 5,
                code = "CH-05",
                name = "COMMAND",
                frequencyMhz = "446.125",
                description = "Supervisors & campus control desk",
                colorHex = 0xFF638BFF,
                isDefault = true,
            ),
        )
    }
}
