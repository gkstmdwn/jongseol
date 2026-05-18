package com.example.privacygalleryscanner.data.detector

import kotlinx.serialization.Serializable

@Serializable
enum class PrivacyType {
    PHONE,
    EMAIL,
    RESIDENT_ID,
    CARD_NUMBER,
    ACCOUNT_NUMBER,
    ADDRESS,
    OTP,
    DOCUMENT_KEYWORD,
}
