package com.example.privacygalleryscanner.domain

import android.net.Uri
import com.example.privacygalleryscanner.data.detector.PrivacyDetectionResult
import com.example.privacygalleryscanner.data.detector.PrivacyDetector

class ClassifyPrivacyImageUseCase(
    private val detector: PrivacyDetector,
) {
    suspend operator fun invoke(uri: Uri): PrivacyDetectionResult {
        return detector.detect(uri)
    }
}
