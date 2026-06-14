package com.example.privacygalleryscanner.ui.review

import com.example.privacygalleryscanner.data.detector.PrivacyReason
import com.example.privacygalleryscanner.data.risk.RiskImageEntity
import com.example.privacygalleryscanner.domain.MaskStyle
import com.example.privacygalleryscanner.domain.NormalizedMaskRect

data class ReviewUiState(
    val isLoading: Boolean = true,
    val riskImage: RiskImageEntity? = null,
    val reasons: List<PrivacyReason> = emptyList(),
    val selectedMaskRects: List<NormalizedMaskRect> = emptyList(),
    val maskStyle: MaskStyle = MaskStyle.BLUR,
    val isMasking: Boolean = false,
    val savedMaskedUri: String? = null,
    val actionMessage: String? = null,
    val errorMessage: String? = null,
)
