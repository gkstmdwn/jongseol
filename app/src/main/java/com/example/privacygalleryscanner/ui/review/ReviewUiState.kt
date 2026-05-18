package com.example.privacygalleryscanner.ui.review

import com.example.privacygalleryscanner.data.detector.PrivacyReason
import com.example.privacygalleryscanner.data.risk.RiskImageEntity

data class ReviewUiState(
    val isLoading: Boolean = true,
    val riskImage: RiskImageEntity? = null,
    val reasons: List<PrivacyReason> = emptyList(),
    val errorMessage: String? = null,
)
