package com.example.privacygalleryscanner.domain

import com.example.privacygalleryscanner.notification.RiskNotificationManager

class NotifyRiskImageUseCase(
    private val riskNotificationManager: RiskNotificationManager,
) {
    operator fun invoke(riskImageId: Long, score: Float) {
        riskNotificationManager.notifyRiskImage(riskImageId, score)
    }
}
