package com.example.privacygalleryscanner.ui.permission

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.privacygalleryscanner.core.requiredRuntimePermissions

@Composable
fun PermissionScreen(
    viewModel: PermissionViewModel,
    onImagePermissionGranted: () -> Unit,
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        viewModel.onPermissionResult(context)
    }

    LaunchedEffect(Unit) {
        viewModel.refresh(context)
    }

    LaunchedEffect(uiState.imagePermissionGranted, uiState.notificationPermissionGranted) {
        if (uiState.imagePermissionGranted && uiState.notificationPermissionGranted) {
            onImagePermissionGranted()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start,
    ) {
        Text(
            text = "권한 설정",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "새로 추가된 갤러리 이미지를 기기 안에서만 검사하려면 사진 접근 권한이 필요합니다. Android 13 이상에서는 의심 이미지 알림을 보내기 위해 알림 권한도 요청합니다.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(modifier = Modifier.height(20.dp))
        val permissionMessage = when {
            !uiState.imagePermissionGranted && uiState.hasDeniedPermission ->
                "사진 접근 권한이 없으면 새 이미지를 스캔할 수 없습니다. 권한을 허용해 주세요."
            uiState.imagePermissionGranted && !uiState.notificationPermissionGranted ->
                "알림 권한이 없어도 의심 이미지는 저장되지만, 시스템 알림은 표시되지 않습니다."
            uiState.hasDeniedPermission ->
                "요청한 권한을 모두 허용하면 자동 스캔과 알림을 사용할 수 있습니다."
            else -> null
        }
        if (permissionMessage != null) {
            Text(
                text = permissionMessage,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(modifier = Modifier.height(20.dp))
        }
        Button(
            onClick = {
                permissionLauncher.launch(requiredRuntimePermissions())
            },
        ) {
            Text(text = "권한 요청하기")
        }
        if (uiState.imagePermissionGranted && !uiState.notificationPermissionGranted) {
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onImagePermissionGranted,
            ) {
                Text(text = "알림 없이 홈으로 이동")
            }
        }
    }
}
