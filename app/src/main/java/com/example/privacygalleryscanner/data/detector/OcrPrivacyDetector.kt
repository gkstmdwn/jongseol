package com.example.privacygalleryscanner.data.detector

import android.net.Uri
import com.example.privacygalleryscanner.core.AppDispatchers
import kotlinx.coroutines.withContext

class OcrPrivacyDetector(
    private val textExtractor: MlKitOcrTextExtractor,
    private val scorer: PiiPatternScorer,
    private val dispatchers: AppDispatchers,
) : PrivacyDetector {
    override suspend fun detect(uri: Uri): PrivacyDetectionResult = withContext(dispatchers.io) {
        val text = textExtractor.extractText(uri)
        scorer.score(text)
    }
}
