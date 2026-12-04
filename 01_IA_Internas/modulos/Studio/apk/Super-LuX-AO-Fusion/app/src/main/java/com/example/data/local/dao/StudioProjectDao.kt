package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.StudioProjectEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO para gestión de proyectos generados o compilados en KDF-Studio.
 */
@Dao
interface StudioProjectDao {

    @Query("SELECT * FROM studio_projects ORDER BY lastBuildTimestamp DESC")
    fun getAllProjectsFlow(): Flow<List<StudioProjectEntity>>

    @Query("SELECT * FROM studio_projects WHERE projectId = :id LIMIT 1")
    suspend fun getProjectById(id: String): StudioProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: StudioProjectEntity)

    @Update
    suspend fun updateProject(project: StudioProjectEntity)

    @Delete
    suspend fun deleteProject(project: StudioProjectEntity)
}
