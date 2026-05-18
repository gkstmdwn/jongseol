package com.example.privacygalleryscanner.domain

import com.example.privacygalleryscanner.data.risk.RiskImageEntity
import com.example.privacygalleryscanner.data.risk.RiskImageRepository

class LoadRiskImageUseCase(
    private val riskImageRepository: RiskImageRepository,
) {
    suspend operator fun invoke(riskImageId: Long): RiskImageEntity? {
        return riskImageRepository.getById(riskImageId)
    }
}
