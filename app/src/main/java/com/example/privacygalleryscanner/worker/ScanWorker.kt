package com.example.privacygalleryscanner.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.privacygalleryscanner.PrivacyGalleryApplication
import com.example.privacygalleryscanner.core.hasGalleryImagePermission

class ScanWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        if (!applicationContext.hasGalleryImagePermission()) {
            Log.i(TAG, "Gallery image permission is missing. Skipping scan.")
            return Result.success()
        }

        val app = applicationContext as? PrivacyGalleryApplication
        if (app == null) {
            Log.w(TAG, "Application is not PrivacyGalleryApplication. Skipping scan.")
            return Result.success()
        }

        return runCatching {
            app.scanNewImagesUseCase.invoke()
            Result.success()
        }.getOrElse { throwable ->
            if (throwable is SecurityException) {
                Log.w(TAG, "Gallery scan skipped due to missing media permission.", throwable)
                Result.success()
            } else {
                Log.w(TAG, "Gallery scan failed safely.", throwable)
                Result.success()
            }
        }
    }

    private companion object {
        const val TAG = "ScanWorker"
    }
}
