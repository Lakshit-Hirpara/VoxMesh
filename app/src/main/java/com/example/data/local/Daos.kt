package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ChannelDao {
    @Query("SELECT * FROM channels ORDER BY id ASC")
    fun getAllChannels(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE id = :id LIMIT 1")
    suspend fun getChannelById(id: Int): ChannelEntity?

    @Query("SELECT COUNT(*) FROM channels")
    suspend fun getChannelCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChannel(channel: ChannelEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChannels(channels: List<ChannelEntity>)

    @Query("DELETE FROM channels WHERE id = :id AND isDefault = 0")
    suspend fun deleteCustomChannel(id: Int)
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages WHERE channelId = :channelId AND peerNodeId IS NULL ORDER BY timestampMs ASC")
    fun getChannelMessages(channelId: Int): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE peerNodeId = :peerNodeId ORDER BY timestampMs ASC")
    fun getDirectMessages(peerNodeId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE messageType = 'SOS' ORDER BY timestampMs DESC")
    fun getSosMessages(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY timestampMs DESC LIMIT 200")
    fun getAllMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("UPDATE chat_messages SET deliveryStatus = :status WHERE messageUid = :messageUid")
    suspend fun updateDeliveryStatus(messageUid: String, status: String)

    @Query("SELECT COUNT(*) FROM chat_messages WHERE messageUid = :messageUid")
    suspend fun existsByUid(messageUid: String): Int

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}

@Dao
interface TransmissionLogDao {
    @Query("SELECT * FROM transmission_logs ORDER BY timestampMs DESC LIMIT 100")
    fun getRecentLogs(): Flow<List<TransmissionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: TransmissionLogEntity)

    @Query("DELETE FROM transmission_logs")
    suspend fun clearAll()
}
