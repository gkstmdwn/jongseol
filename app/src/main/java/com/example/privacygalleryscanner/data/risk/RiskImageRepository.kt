package com.example.privacygalleryscanner.data.risk

import kotlinx.coroutines.flow.Flow

interface RiskImageRepository {
    suspend fun insert(entity: RiskImageEntity): Long
    suspend fun getById(id: Long): RiskImageEntity?
    fun observeByStatus(status: RiskImageStatus): Flow<List<RiskImageEntity>>
    suspend fun updateStatus(id: Long, status: RiskImageStatus)
}
