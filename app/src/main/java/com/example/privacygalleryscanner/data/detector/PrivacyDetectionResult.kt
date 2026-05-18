package com.example.privacygalleryscanner.data.detector

import kotlinx.serialization.Serializable

@Serializable
data class PrivacyDetectionResult(
    val score: Float,
    val detectedText: String,
    val reasons: List<PrivacyReason>,
)
