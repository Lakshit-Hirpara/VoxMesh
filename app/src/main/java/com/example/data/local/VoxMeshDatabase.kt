package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ChannelEntity::class,
        ChatMessageEntity::class,
        TransmissionLogEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class VoxMeshDatabase : RoomDatabase() {
    abstract fun channelDao(): ChannelDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun transmissionLogDao(): TransmissionLogDao

    companion object {
        @Volatile
        private var INSTANCE: VoxMeshDatabase? = null

        fun getInstance(context: Context): VoxMeshDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VoxMeshDatabase::class.java,
                    "voxmesh_local.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
