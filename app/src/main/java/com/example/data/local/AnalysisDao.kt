package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AnalysisDao {
    @Query("SELECT * FROM analyses WHERE syncState != 'PENDING_DELETE' ORDER BY createdAtMillis DESC")
    fun observeAllActive(): Flow<List<AnalysisEntity>>

    @Query("SELECT * FROM analyses WHERE syncState IN ('LOCAL_ONLY', 'PENDING_SYNC')")
    suspend fun getPendingSync(): List<AnalysisEntity>

    @Query("SELECT * FROM analyses WHERE syncState = 'PENDING_DELETE'")
    suspend fun getPendingDeletes(): List<AnalysisEntity>

    @Query("SELECT * FROM analyses WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AnalysisEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplace(entity: AnalysisEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplaceAll(entities: List<AnalysisEntity>)

    @Query("UPDATE analyses SET favorite = :favorite, updatedAtMillis = :updatedAtMillis, syncState = :syncState WHERE id = :id")
    suspend fun updateFavorite(id: String, favorite: Boolean, updatedAtMillis: Long, syncState: String)

    @Query("UPDATE analyses SET syncState = 'PENDING_DELETE', updatedAtMillis = :updatedAtMillis WHERE id = :id")
    suspend fun markPendingDelete(id: String, updatedAtMillis: Long)

    @Query("DELETE FROM analyses WHERE id = :id")
    suspend fun deleteHard(id: String)

    @Query("DELETE FROM analyses")
    suspend fun clearAll()
}
