package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.RepairOrderEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO para gestión del Laboratorio y Taller de KDF-Tools.
 * Soporta búsquedas, filtros por estado (Pendiente, En Proceso, Completado) y cálculos.
 */
@Dao
interface RepairOrderDao {

    @Query("SELECT * FROM repair_orders ORDER BY createdAt DESC")
    fun getAllOrdersFlow(): Flow<List<RepairOrderEntity>>

    @Query("SELECT * FROM repair_orders WHERE status = :status ORDER BY createdAt DESC")
    fun getOrdersByStatusFlow(status: String): Flow<List<RepairOrderEntity>>

    @Query("SELECT * FROM repair_orders WHERE folio = :folio LIMIT 1")
    suspend fun getOrderByFolio(folio: String): RepairOrderEntity?

    @Query("""
        SELECT * FROM repair_orders 
        WHERE clientName LIKE '%' || :query || '%' 
           OR deviceModel LIKE '%' || :query || '%' 
           OR serialOrImei LIKE '%' || :query || '%' 
           OR folio LIKE '%' || :query || '%'
        ORDER BY createdAt DESC
    """)
    fun searchOrdersFlow(query: String): Flow<List<RepairOrderEntity>>

    @Query("SELECT COUNT(*) FROM repair_orders WHERE status = 'PENDIENTE'")
    fun getPendingCountFlow(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: RepairOrderEntity)

    @Update
    suspend fun updateOrder(order: RepairOrderEntity)

    @Query("UPDATE repair_orders SET status = :newStatus, completedAt = :completedAt WHERE folio = :folio")
    suspend fun updateOrderStatus(folio: String, newStatus: String, completedAt: Long? = null)

    @Delete
    suspend fun deleteOrder(order: RepairOrderEntity)

    @Query("DELETE FROM repair_orders WHERE folio = :folio")
    suspend fun deleteByFolio(folio: String)
}
