package com.example.privacygalleryscanner.data.risk

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RiskImageDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: RiskImageEntity): Long

    @Query("SELECT * FROM risk_images WHERE id = :id")
    suspend fun getById(id: Long): RiskImageEntity?

    @Query("SELECT * FROM risk_images WHERE status = :status ORDER BY createdAt DESC")
    fun observeByStatus(status: String): Flow<List<RiskImageEntity>>

    @Query("UPDATE risk_images SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)
}
