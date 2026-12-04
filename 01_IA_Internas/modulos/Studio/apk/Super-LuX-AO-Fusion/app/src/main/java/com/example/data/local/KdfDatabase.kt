package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.local.dao.ChatMessageDao
import com.example.data.local.dao.RepairOrderDao
import com.example.data.local.dao.ServerConfigDao
import com.example.data.local.dao.StudioProjectDao
import com.example.data.local.entity.ChatMessageEntity
import com.example.data.local.entity.RepairOrderEntity
import com.example.data.local.entity.ServerConfigEntity
import com.example.data.local.entity.StudioProjectEntity

/**
 * Base de Datos Oficial de Room para Super LuX AO / KDF-Studio / KDF-Tools.
 * Opera 100% offline sobre SQLite nativo con sincronización reactiva hacia Compose.
 */
@Database(
    entities = [
        ChatMessageEntity::class,
        RepairOrderEntity::class,
        ServerConfigEntity::class,
        StudioProjectEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class KdfDatabase : RoomDatabase() {

    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun repairOrderDao(): RepairOrderDao
    abstract fun serverConfigDao(): ServerConfigDao
    abstract fun studioProjectDao(): StudioProjectDao

    companion object {
        private const val DATABASE_NAME = "kdf_studio_lux.db"

        @Volatile
        private var INSTANCE: KdfDatabase? = null

        fun getDatabase(context: Context): KdfDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    KdfDatabase::class.java,
                    DATABASE_NAME
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
