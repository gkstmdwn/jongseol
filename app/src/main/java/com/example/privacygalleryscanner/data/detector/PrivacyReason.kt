package com.example.privacygalleryscanner.data.detector

import kotlinx.serialization.Serializable

@Serializable
data class PrivacyReason(
    val type: PrivacyType,
    val matched: String,
    val weight: Float,
)
