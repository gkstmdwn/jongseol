package com.example.privacygalleryscanner.notification

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.privacygalleryscanner.MainActivity
import com.example.privacygalleryscanner.R
import com.example.privacygalleryscanner.core.hasRiskNotificationPermission
import kotlin.math.roundToInt

class RiskNotificationManager(
    context: Context,
) {
    private val appContext = context.applicationContext

    fun notifyRiskImage(riskImageId: Long, score: Float) {
        if (!appContext.hasRiskNotificationPermission()) return

        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(NotificationConstants.EXTRA_RISK_IMAGE_ID, riskImageId)
        }

        val pendingIntent = PendingIntent.getActivity(
            appContext,
            riskImageId.toRequestCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val percent = (score.coerceIn(0f, 1f) * 100).roundToInt()
        val notification = NotificationCompat.Builder(
            appContext,
            NotificationConstants.RISK_IMAGE_CHANNEL_ID,
        )
            .setSmallIcon(R.drawable.ic_stat_privacy)
            .setContentTitle("개인정보 의심 이미지가 발견됐어요")
            .setContentText("의심 점수 ${percent}%의 이미지를 확인해 주세요.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(appContext).notify(
            riskImageId.toNotificationId(),
            notification,
        )
    }

    fun cancelRiskImage(riskImageId: Long) {
        NotificationManagerCompat.from(appContext).cancel(riskImageId.toNotificationId())
    }

    private fun Long.toNotificationId(): Int {
        return (this and 0x7FFFFFFFL).toInt()
    }

    private fun Long.toRequestCode(): Int {
        return toNotificationId()
    }
}
