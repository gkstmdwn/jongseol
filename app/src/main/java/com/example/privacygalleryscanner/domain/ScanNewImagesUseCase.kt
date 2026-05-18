package com.example.privacygalleryscanner.domain

import android.util.Log
import com.example.privacygalleryscanner.core.AppDispatchers
import com.example.privacygalleryscanner.core.Constants
import com.example.privacygalleryscanner.data.datastore.ScanStateRepository
import com.example.privacygalleryscanner.data.detector.PrivacyReason
import com.example.privacygalleryscanner.data.media.MediaRepository
import com.example.privacygalleryscanner.data.risk.RiskImageEntity
import com.example.privacygalleryscanner.data.risk.RiskImageRepository
import com.example.privacygalleryscanner.data.risk.RiskImageStatus
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class ScanNewImagesUseCase(
    private val mediaRepository: MediaRepository,
    private val scanStateRepository: ScanStateRepository,
    private val classifyPrivacyImageUseCase: ClassifyPrivacyImageUseCase,
    private val riskImageRepository: RiskImageRepository,
    private val notifyRiskImageUseCase: NotifyRiskImageUseCase,
    private val json: Json,
    private val dispatchers: AppDispatchers,
) {
    suspend operator fun invoke(): Int = withContext(dispatchers.io) {
        val lastMediaId = scanStateRepository.getLastMediaId()
        val newImages = mediaRepository.getImagesAddedAfter(lastMediaId)
        if (newImages.isEmpty()) return@withContext 0

        var maxProcessedMediaId = lastMediaId

        newImages.forEach { image ->
            maxProcessedMediaId = maxOf(maxProcessedMediaId, image.mediaId)

            val detectionResult = runCatching {
                classifyPrivacyImageUseCase(image.uri)
            }.onFailure { throwable ->
                Log.w(TAG, "OCR privacy detection failed for mediaId=${image.mediaId}", throwable)
            }.getOrNull() ?: return@forEach

            if (detectionResult.score < Constants.PRIVACY_SCORE_THRESHOLD) {
                return@forEach
            }

            val riskImageId = runCatching {
                riskImageRepository.insert(
                    RiskImageEntity(
                        mediaId = image.mediaId,
                        uri = image.uri.toString(),
                        score = detectionResult.score.coerceIn(0f, 1f),
                        status = RiskImageStatus.PENDING.name,
                        detectedText = detectionResult.detectedText.take(MAX_DETECTED_TEXT_LENGTH),
                        reasonsJson = json.encodeToString<List<PrivacyReason>>(detectionResult.reasons),
                        createdAt = System.currentTimeMillis(),
                    ),
                )
            }.onFailure { throwable ->
                Log.w(TAG, "Failed to insert risk image for mediaId=${image.mediaId}", throwable)
            }.getOrDefault(IGNORED_INSERT_ID)

            if (riskImageId > 0L) {
                runCatching {
                    notifyRiskImageUseCase(riskImageId, detectionResult.score)
                }.onFailure { throwable ->
                    Log.w(TAG, "Failed to send risk notification for riskImageId=$riskImageId", throwable)
                }
            }
        }

        scanStateRepository.setLastMediaId(maxProcessedMediaId)
        newImages.size
    }

    private companion object {
        const val TAG = "ScanNewImagesUseCase"
        const val IGNORED_INSERT_ID = -1L
        const val MAX_DETECTED_TEXT_LENGTH = 4_000
    }
}
