package com.example.privacygalleryscanner.ui.review

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.privacygalleryscanner.core.Constants
import com.example.privacygalleryscanner.data.detector.PrivacyReason
import com.example.privacygalleryscanner.data.detector.PrivacyType
import java.io.IOException
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ReviewScreen(
    viewModel: ReviewViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    when {
        uiState.isLoading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        }

        uiState.errorMessage != null -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = uiState.errorMessage.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyLarge,
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onBack) {
                    Text(text = "돌아가기")
                }
            }
        }

        uiState.riskImage != null -> {
            val riskImage = uiState.riskImage ?: return
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
            ) {
                Text(
                    text = "의심 이미지 검토",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(16.dp))
                UriImage(
                    uriString = riskImage.uri,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 220.dp, max = 420.dp),
                )
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "의심 점수 ${(riskImage.score.coerceIn(0f, 1f) * 100).roundToInt()}%",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "감지 사유",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (uiState.reasons.isEmpty()) {
                    Text(
                        text = "저장된 감지 사유가 없습니다.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    uiState.reasons.forEach { reason ->
                        ReasonRow(reason = reason)
                    }
                }
                if (Constants.SHOW_RAW_OCR_TEXT_IN_REVIEW && !riskImage.detectedText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "OCR 텍스트",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = riskImage.detectedText,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = {
                        Toast.makeText(
                            context,
                            "마스킹 기능은 Sprint 2에서 제공됩니다.",
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                ) {
                    Text(text = "마스킹하기")
                }
            }
        }
    }
}

@Composable
private fun UriImage(
    uriString: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, uriString) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val uri = uriString.toUri()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(
                        ImageDecoder.createSource(context.contentResolver, uri),
                    )
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
            }.recoverCatching {
                context.contentResolver.openInputStream(uriString.toUri()).use { inputStream ->
                    if (inputStream == null) throw IOException("Unable to open image stream.")
                    BitmapFactory.decodeStream(inputStream)
                }
            }.getOrNull()
        }
    }

    Box(
        modifier = modifier.background(Color(0xFFE5E7EB)),
        contentAlignment = Alignment.Center,
    ) {
        val imageBitmap = bitmap
        if (imageBitmap == null) {
            Text(
                text = "이미지를 불러올 수 없습니다.",
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            Image(
                bitmap = imageBitmap.asImageBitmap(),
                contentDescription = "의심 이미지",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
            )
        }
    }
}

@Composable
private fun ReasonRow(reason: PrivacyReason) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .padding(top = 7.dp)
                .background(MaterialTheme.colorScheme.primary),
        )
        Column {
            Text(
                text = reason.type.koreanLabel(),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "가중치 ${(reason.weight * 100).roundToInt()}% · 감지값 ${reason.matched}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun PrivacyType.koreanLabel(): String {
    return when (this) {
        PrivacyType.PHONE -> "전화번호"
        PrivacyType.EMAIL -> "이메일"
        PrivacyType.RESIDENT_ID -> "주민등록번호 유사 패턴"
        PrivacyType.CARD_NUMBER -> "카드번호 유사 패턴"
        PrivacyType.ACCOUNT_NUMBER -> "계좌번호 유사 패턴"
        PrivacyType.ADDRESS -> "주소 관련 표현"
        PrivacyType.OTP -> "인증번호 관련 표현"
        PrivacyType.DOCUMENT_KEYWORD -> "개인 문서 키워드"
    }
}
