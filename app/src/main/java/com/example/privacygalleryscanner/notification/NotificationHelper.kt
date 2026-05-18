package com.example.privacygalleryscanner.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

object NotificationHelper {
    fun createRiskImageChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val channel = NotificationChannel(
            NotificationConstants.RISK_IMAGE_CHANNEL_ID,
            NotificationConstants.RISK_IMAGE_CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH,
        )

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }
}
