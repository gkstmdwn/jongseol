package com.example.privacygalleryscanner

import android.app.Application
import androidx.room.Room
import com.example.privacygalleryscanner.core.AppDispatchers
import com.example.privacygalleryscanner.core.Constants
import com.example.privacygalleryscanner.core.JsonProvider
import com.example.privacygalleryscanner.data.datastore.ScanStateDataStore
import com.example.privacygalleryscanner.data.datastore.ScanStateRepository
import com.example.privacygalleryscanner.data.detector.MlKitOcrTextExtractor
import com.example.privacygalleryscanner.data.detector.OcrPrivacyDetector
import com.example.privacygalleryscanner.data.detector.PiiPatternScorer
import com.example.privacygalleryscanner.data.media.MediaStoreMediaRepository
import com.example.privacygalleryscanner.data.risk.RiskImageDatabase
import com.example.privacygalleryscanner.data.risk.RoomRiskImageRepository
import com.example.privacygalleryscanner.domain.ApplyMaskUseCase
import com.example.privacygalleryscanner.domain.ClassifyPrivacyImageUseCase
import com.example.privacygalleryscanner.domain.LoadRiskImageUseCase
import com.example.privacygalleryscanner.domain.NotifyRiskImageUseCase
import com.example.privacygalleryscanner.domain.SaveMaskedImageUseCase
import com.example.privacygalleryscanner.domain.ScanNewImagesUseCase
import com.example.privacygalleryscanner.domain.UpdateRiskStatusUseCase
import com.example.privacygalleryscanner.notification.NotificationHelper
import com.example.privacygalleryscanner.notification.RiskNotificationManager

class PrivacyGalleryApplication : Application() {
    val dispatchers: AppDispatchers by lazy { AppDispatchers() }
    val json by lazy { JsonProvider.json }

    val scanStateRepository: ScanStateRepository by lazy {
        ScanStateRepository(ScanStateDataStore(this))
    }

    val riskImageDatabase: RiskImageDatabase by lazy {
        Room.databaseBuilder(
            applicationContext,
            RiskImageDatabase::class.java,
            Constants.RISK_IMAGE_DATABASE_NAME,
        ).build()
    }

    val riskImageRepository: RoomRiskImageRepository by lazy {
        RoomRiskImageRepository(riskImageDatabase.riskImageDao())
    }

    val mediaRepository: MediaStoreMediaRepository by lazy {
        MediaStoreMediaRepository(applicationContext)
    }

    val privacyDetector: OcrPrivacyDetector by lazy {
        OcrPrivacyDetector(
            textExtractor = MlKitOcrTextExtractor(applicationContext),
            scorer = PiiPatternScorer(),
            dispatchers = dispatchers,
        )
    }

    val riskNotificationManager: RiskNotificationManager by lazy {
        RiskNotificationManager(applicationContext)
    }

    val classifyPrivacyImageUseCase: ClassifyPrivacyImageUseCase by lazy {
        ClassifyPrivacyImageUseCase(privacyDetector)
    }

    val notifyRiskImageUseCase: NotifyRiskImageUseCase by lazy {
        NotifyRiskImageUseCase(riskNotificationManager)
    }

    val loadRiskImageUseCase: LoadRiskImageUseCase by lazy {
        LoadRiskImageUseCase(riskImageRepository)
    }

    val applyMaskUseCase: ApplyMaskUseCase by lazy {
        ApplyMaskUseCase(
            context = applicationContext,
            dispatchers = dispatchers,
        )
    }

    val saveMaskedImageUseCase: SaveMaskedImageUseCase by lazy {
        SaveMaskedImageUseCase(mediaRepository)
    }

    val updateRiskStatusUseCase: UpdateRiskStatusUseCase by lazy {
        UpdateRiskStatusUseCase(
            riskImageRepository = riskImageRepository,
            riskNotificationManager = riskNotificationManager,
        )
    }

    val scanNewImagesUseCase: ScanNewImagesUseCase by lazy {
        ScanNewImagesUseCase(
            mediaRepository = mediaRepository,
            scanStateRepository = scanStateRepository,
            classifyPrivacyImageUseCase = classifyPrivacyImageUseCase,
            riskImageRepository = riskImageRepository,
            notifyRiskImageUseCase = notifyRiskImageUseCase,
            json = json,
            dispatchers = dispatchers,
        )
    }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createRiskImageChannel(this)
    }
}
