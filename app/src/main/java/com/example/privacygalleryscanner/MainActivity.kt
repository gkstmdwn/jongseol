package com.example.privacygalleryscanner

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.privacygalleryscanner.notification.NotificationConstants

class MainActivity : ComponentActivity() {
    private var notificationRiskImageId by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        notificationRiskImageId = readRiskImageId(intent)

        setContent {
            PrivacyGalleryApp(
                notificationRiskImageId = notificationRiskImageId,
                onNotificationRiskImageHandled = {
                    notificationRiskImageId = null
                },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        notificationRiskImageId = readRiskImageId(intent)
    }

    private fun readRiskImageId(intent: Intent?): Long? {
        if (intent?.hasExtra(NotificationConstants.EXTRA_RISK_IMAGE_ID) != true) return null
        return intent.getLongExtra(NotificationConstants.EXTRA_RISK_IMAGE_ID, -1L)
            .takeIf { it > 0L }
    }
}
