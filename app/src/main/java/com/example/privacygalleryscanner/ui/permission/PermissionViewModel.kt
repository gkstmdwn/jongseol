package com.example.privacygalleryscanner.ui.permission

import android.content.Context
import androidx.lifecycle.ViewModel
import com.example.privacygalleryscanner.core.hasGalleryImagePermission
import com.example.privacygalleryscanner.core.hasRiskNotificationPermission
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PermissionUiState(
    val imagePermissionGranted: Boolean = false,
    val notificationPermissionGranted: Boolean = false,
    val hasDeniedPermission: Boolean = false,
)

class PermissionViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(PermissionUiState())
    val uiState: StateFlow<PermissionUiState> = _uiState.asStateFlow()

    fun refresh(context: Context) {
        _uiState.update {
            it.copy(
                imagePermissionGranted = context.hasGalleryImagePermission(),
                notificationPermissionGranted = context.hasRiskNotificationPermission(),
            )
        }
    }

    fun onPermissionResult(context: Context) {
        val imageGranted = context.hasGalleryImagePermission()
        val notificationGranted = context.hasRiskNotificationPermission()
        _uiState.update {
            it.copy(
                imagePermissionGranted = imageGranted,
                notificationPermissionGranted = notificationGranted,
                hasDeniedPermission = !imageGranted || !notificationGranted,
            )
        }
    }
}
