package com.example.privacygalleryscanner

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.rememberNavController
import com.example.privacygalleryscanner.core.hasGalleryImagePermission
import com.example.privacygalleryscanner.core.hasRiskNotificationPermission
import com.example.privacygalleryscanner.navigation.AppNavHost
import com.example.privacygalleryscanner.navigation.Routes
import com.example.privacygalleryscanner.worker.ScanWorkScheduler

@Composable
fun PrivacyGalleryApp(
    notificationRiskImageId: Long?,
    onNotificationRiskImageHandled: () -> Unit,
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val initialRiskImageId = remember { notificationRiskImageId }
    var initialNotificationHandled by remember { mutableStateOf(false) }
    val startDestination = remember {
        when {
            initialRiskImageId != null -> Routes.Review
            context.hasGalleryImagePermission() && context.hasRiskNotificationPermission() -> Routes.Home
            else -> Routes.Permission
        }
    }

    LaunchedEffect(context) {
        if (context.hasGalleryImagePermission()) {
            ScanWorkScheduler.schedulePeriodicScan(context)
        }
    }

    LaunchedEffect(notificationRiskImageId) {
        val riskImageId = notificationRiskImageId ?: return@LaunchedEffect
        if (initialRiskImageId != null && !initialNotificationHandled) {
            initialNotificationHandled = true
            onNotificationRiskImageHandled()
            return@LaunchedEffect
        }

        navController.navigate(Routes.review(riskImageId)) {
            launchSingleTop = true
        }
        onNotificationRiskImageHandled()
    }

    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            AppNavHost(
                navController = navController,
                startDestination = startDestination,
                initialReviewRiskImageId = initialRiskImageId,
            )
        }
    }
}
