package com.example.privacygalleryscanner.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.privacygalleryscanner.PrivacyGalleryApplication
import com.example.privacygalleryscanner.core.hasGalleryImagePermission
import com.example.privacygalleryscanner.ui.home.HomeScreen
import com.example.privacygalleryscanner.ui.home.HomeViewModel
import com.example.privacygalleryscanner.ui.permission.PermissionScreen
import com.example.privacygalleryscanner.ui.permission.PermissionViewModel
import com.example.privacygalleryscanner.ui.review.ReviewScreen
import com.example.privacygalleryscanner.ui.review.ReviewViewModel
import com.example.privacygalleryscanner.worker.ScanWorkScheduler

@Composable
fun AppNavHost(
    navController: NavHostController,
    startDestination: String,
    initialReviewRiskImageId: Long? = null,
) {
    val context = LocalContext.current
    val app = context.applicationContext as PrivacyGalleryApplication

    NavHost(
        navController = navController,
        startDestination = startDestination,
    ) {
        composable(Routes.Permission) {
            val permissionViewModel: PermissionViewModel = viewModel()
            PermissionScreen(
                viewModel = permissionViewModel,
                onImagePermissionGranted = {
                    ScanWorkScheduler.schedulePeriodicScan(context)
                    navController.navigate(Routes.Home) {
                        popUpTo(Routes.Permission) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(Routes.Home) {
            val homeViewModel: HomeViewModel = viewModel(
                factory = HomeViewModel.factory(app.scanStateRepository),
            )
            HomeScreen(viewModel = homeViewModel)
        }

        composable(
            route = Routes.Review,
            arguments = listOf(
                navArgument(Routes.ReviewArgument) {
                    type = NavType.LongType
                    initialReviewRiskImageId?.let { defaultValue = it }
                },
            ),
        ) { backStackEntry ->
            val riskImageId = backStackEntry.arguments?.getLong(Routes.ReviewArgument) ?: return@composable
            val reviewViewModel: ReviewViewModel = viewModel(
                key = "review-$riskImageId",
                factory = ReviewViewModel.factory(
                    riskImageId = riskImageId,
                    loadRiskImageUseCase = app.loadRiskImageUseCase,
                    applyMaskUseCase = app.applyMaskUseCase,
                    saveMaskedImageUseCase = app.saveMaskedImageUseCase,
                    updateRiskStatusUseCase = app.updateRiskStatusUseCase,
                    json = app.json,
                ),
            )
            ReviewScreen(
                viewModel = reviewViewModel,
                onBack = {
                    if (!navController.popBackStack()) {
                        val fallback = if (context.hasGalleryImagePermission()) Routes.Home else Routes.Permission
                        navController.navigate(fallback) {
                            launchSingleTop = true
                        }
                    }
                },
            )
        }
    }
}
