package com.example.privacygalleryscanner.data.risk

import kotlinx.coroutines.flow.Flow

class RoomRiskImageRepository(
    private val dao: RiskImageDao,
) : RiskImageRepository {
    override suspend fun insert(entity: RiskImageEntity): Long {
        return dao.insert(entity)
    }

    override suspend fun getById(id: Long): RiskImageEntity? {
        return dao.getById(id)
    }

    override fun observeByStatus(status: RiskImageStatus): Flow<List<RiskImageEntity>> {
        return dao.observeByStatus(status.name)
    }

    override suspend fun updateStatus(id: Long, status: RiskImageStatus) {
        dao.updateStatus(id, status.name)
    }
}
