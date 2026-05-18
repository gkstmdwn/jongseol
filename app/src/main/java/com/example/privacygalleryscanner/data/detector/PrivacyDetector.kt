package com.example.privacygalleryscanner.data.detector

import android.net.Uri

interface PrivacyDetector {
    suspend fun detect(uri: Uri): PrivacyDetectionResult
}
