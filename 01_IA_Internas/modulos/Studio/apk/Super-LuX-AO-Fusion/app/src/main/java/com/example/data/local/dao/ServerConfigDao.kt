package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.ServerConfigEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO para persistencia de configuraciones de red, servidor eterno y llaves maestras.
 */
@Dao
interface ServerConfigDao {

    @Query("SELECT * FROM server_configs")
    fun getAllConfigsFlow(): Flow<List<ServerConfigEntity>>

    @Query("SELECT configValue FROM server_configs WHERE configKey = :key LIMIT 1")
    suspend fun getConfigValue(key: String): String?

    @Query("SELECT configValue FROM server_configs WHERE configKey = :key LIMIT 1")
    fun getConfigValueFlow(key: String): Flow<String?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setConfig(config: ServerConfigEntity)

    @Query("DELETE FROM server_configs WHERE configKey = :key")
    suspend fun removeConfig(key: String)
}
