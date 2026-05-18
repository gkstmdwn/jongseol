package com.example.privacygalleryscanner.worker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object ScanWorkScheduler {
    private const val UNIQUE_PERIODIC_SCAN_WORK = "periodic_gallery_scan"

    fun schedulePeriodicScan(context: Context) {
        val request = PeriodicWorkRequestBuilder<ScanWorker>(
            repeatInterval = 15,
            repeatIntervalTimeUnit = TimeUnit.MINUTES,
        ).build()

        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC_SCAN_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    fun enqueueOneTimeScan(context: Context) {
        val request = OneTimeWorkRequestBuilder<ScanWorker>().build()
        WorkManager.getInstance(context.applicationContext).enqueue(request)
    }
}
