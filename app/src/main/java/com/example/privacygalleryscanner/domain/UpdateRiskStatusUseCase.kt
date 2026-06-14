package com.example.privacygalleryscanner.domain

import com.example.privacygalleryscanner.data.risk.RiskImageRepository
import com.example.privacygalleryscanner.data.risk.RiskImageStatus
import com.example.privacygalleryscanner.notification.RiskNotificationManager

class UpdateRiskStatusUseCase(
    private val riskImageRepository: RiskImageRepository,
    private val riskNotificationManager: RiskNotificationManager,
) {
    suspend operator fun invoke(riskImageId: Long, status: RiskImageStatus) {
        riskImageRepository.updateStatus(riskImageId, status)
        if (status != RiskImageStatus.PENDING) {
            riskNotificationManager.cancelRiskImage(riskImageId)
        }
    }
}
