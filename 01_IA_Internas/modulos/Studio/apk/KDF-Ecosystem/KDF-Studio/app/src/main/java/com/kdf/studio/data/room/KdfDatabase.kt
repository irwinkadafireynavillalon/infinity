package com.kdf.studio.data.room

import androidx.room.Database
import androidx.room.RoomDatabase

// Base de datos protegida con SQLCipher (AES-256)
@Database(entities = [KdfLogEntity::class], version = 1, exportSchema = false)
abstract class KdfDatabase : RoomDatabase() {
    abstract fun kdfDao(): KdfDao
}

@androidx.room.Entity(tableName = "kdf_logs")
data class KdfLogEntity(
    @androidx.room.PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val level: String,
    val message: String
)

@androidx.room.Dao
interface KdfDao {
    @androidx.room.Query("SELECT * FROM kdf_logs ORDER BY timestamp DESC")
    suspend fun getAllLogs(): List<KdfLogEntity>

    @androidx.room.Insert
    suspend fun insertLog(log: KdfLogEntity)
}
