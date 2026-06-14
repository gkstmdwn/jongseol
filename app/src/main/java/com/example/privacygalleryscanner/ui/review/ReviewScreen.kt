package com.example.privacygalleryscanner.ui.review

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect as ComposeRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.privacygalleryscanner.core.Constants
import com.example.privacygalleryscanner.data.detector.PrivacyReason
import com.example.privacygalleryscanner.data.detector.PrivacyType
import com.example.privacygalleryscanner.data.risk.RiskImageStatus
import com.example.privacygalleryscanner.domain.MaskStyle
import com.example.privacygalleryscanner.domain.NormalizedMaskRect
import java.io.IOException
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ReviewScreen(
    viewModel: ReviewViewModel,
    onBack: () -> Unit,
) {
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

        uiState.riskImage == null && uiState.errorMessage != null -> {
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
            val isAlreadyMasked = riskImage.status == RiskImageStatus.MASKED.name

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
                MaskSelectionImage(
                    uriString = riskImage.uri,
                    selectedRects = uiState.selectedMaskRects,
                    enabled = !uiState.isMasking && !isAlreadyMasked,
                    onRectSelected = viewModel::addMaskRect,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp),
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
                Text(
                    text = "마스킹 영역",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(8.dp))
                SelectedMaskRectList(
                    selectedRects = uiState.selectedMaskRects,
                    enabled = !uiState.isMasking && !isAlreadyMasked,
                    onRemove = viewModel::removeMaskRect,
                    onClear = viewModel::clearMaskRects,
                )
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "마스킹 방식",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(8.dp))
                MaskStyleSelector(
                    selectedStyle = uiState.maskStyle,
                    enabled = !uiState.isMasking && !isAlreadyMasked,
                    onSelected = viewModel::setMaskStyle,
                )
                uiState.errorMessage?.let { message ->
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                uiState.actionMessage?.let { message ->
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                uiState.savedMaskedUri?.let { savedUri ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = savedUri,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (isAlreadyMasked && uiState.actionMessage == null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "이미 마스킹 처리된 항목입니다.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = viewModel::applyMask,
                        enabled = uiState.selectedMaskRects.isNotEmpty() &&
                            !uiState.isMasking &&
                            !isAlreadyMasked,
                    ) {
                        if (uiState.isMasking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = if (uiState.isMasking) {
                                "저장 중"
                            } else {
                                "마스킹 적용 및 저장"
                            },
                        )
                    }
                    OutlinedButton(
                        onClick = onBack,
                        enabled = !uiState.isMasking,
                    ) {
                        Text(text = "돌아가기")
                    }
                }
            }
        }
    }
}

@Composable
private fun MaskSelectionImage(
    uriString: String,
    selectedRects: List<NormalizedMaskRect>,
    enabled: Boolean,
    onRectSelected: (NormalizedMaskRect) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bitmap by rememberUriBitmap(uriString)
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragCurrent by remember { mutableStateOf<Offset?>(null) }
    val imageBounds = remember(bitmap?.width, bitmap?.height, containerSize) {
        val image = bitmap ?: return@remember null
        calculateFittedImageBounds(
            bitmapWidth = image.width,
            bitmapHeight = image.height,
            containerSize = containerSize,
        )
    }
    val overlayFill = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
    val overlayStroke = MaterialTheme.colorScheme.primary
    val activeFill = MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)
    val activeStroke = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier
            .background(Color(0xFFE5E7EB), RoundedCornerShape(8.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
            .onSizeChanged { containerSize = it }
            .then(
                imageBounds
                    ?.takeIf { enabled }
                    ?.let { bounds ->
                        Modifier.pointerInput(bounds) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                if (bounds.contains(offset)) {
                                    val clamped = offset.coerceIn(bounds)
                                    dragStart = clamped
                                    dragCurrent = clamped
                                }
                            },
                            onDragCancel = {
                                dragStart = null
                                dragCurrent = null
                            },
                            onDragEnd = {
                                val start = dragStart
                                val current = dragCurrent
                                if (start != null && current != null) {
                                    val rect = normalizedRectFromOffsets(start, current, bounds)
                                    if (rect.isUsable()) {
                                        onRectSelected(rect)
                                    }
                                }
                                dragStart = null
                                dragCurrent = null
                            },
                            onDrag = { change, _ ->
                                if (dragStart != null) {
                                    dragCurrent = change.position.coerceIn(bounds)
                                    change.consume()
                                }
                            },
                        )
                    }
                    }
                    ?: Modifier,
            ),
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
            Canvas(modifier = Modifier.fillMaxSize()) {
                val bounds = imageBounds ?: return@Canvas
                selectedRects.forEach { rect ->
                    val canvasRect = rect.toCanvasRect(bounds)
                    drawRect(
                        color = overlayFill,
                        topLeft = Offset(canvasRect.left, canvasRect.top),
                        size = Size(canvasRect.width, canvasRect.height),
                    )
                    drawRect(
                        color = overlayStroke,
                        topLeft = Offset(canvasRect.left, canvasRect.top),
                        size = Size(canvasRect.width, canvasRect.height),
                        style = Stroke(width = 3f),
                    )
                }

                val start = dragStart
                val current = dragCurrent
                if (start != null && current != null) {
                    val activeRect = normalizedRectFromOffsets(start, current, bounds)
                        .toCanvasRect(bounds)
                    drawRect(
                        color = activeFill,
                        topLeft = Offset(activeRect.left, activeRect.top),
                        size = Size(activeRect.width, activeRect.height),
                    )
                    drawRect(
                        color = activeStroke,
                        topLeft = Offset(activeRect.left, activeRect.top),
                        size = Size(activeRect.width, activeRect.height),
                        style = Stroke(width = 3f),
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberUriBitmap(uriString: String) = run {
    val context = LocalContext.current
    produceState<Bitmap?>(initialValue = null, uriString, context) {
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
}

@Composable
private fun SelectedMaskRectList(
    selectedRects: List<NormalizedMaskRect>,
    enabled: Boolean,
    onRemove: (Int) -> Unit,
    onClear: () -> Unit,
) {
    if (selectedRects.isEmpty()) {
        Text(
            text = "선택된 영역이 없습니다.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${selectedRects.size}개 영역 선택됨",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(
                onClick = onClear,
                enabled = enabled,
            ) {
                Text(text = "전체 해제")
            }
        }

        selectedRects.forEachIndexed { index, rect ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "영역 ${index + 1} · ${rect.toPercentSummary()}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = { onRemove(index) },
                    enabled = enabled,
                ) {
                    Text(text = "삭제")
                }
            }
        }
    }
}

@Composable
private fun MaskStyleSelector(
    selectedStyle: MaskStyle,
    enabled: Boolean,
    onSelected: (MaskStyle) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MaskStyle.values().forEach { style ->
            FilterChip(
                selected = selectedStyle == style,
                onClick = { onSelected(style) },
                enabled = enabled,
                label = {
                    Text(text = style.koreanLabel())
                },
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

private fun calculateFittedImageBounds(
    bitmapWidth: Int,
    bitmapHeight: Int,
    containerSize: IntSize,
): ComposeRect? {
    if (
        bitmapWidth <= 0 ||
        bitmapHeight <= 0 ||
        containerSize.width <= 0 ||
        containerSize.height <= 0
    ) {
        return null
    }

    val containerWidth = containerSize.width.toFloat()
    val containerHeight = containerSize.height.toFloat()
    val bitmapAspectRatio = bitmapWidth.toFloat() / bitmapHeight.toFloat()
    val containerAspectRatio = containerWidth / containerHeight
    val fittedWidth: Float
    val fittedHeight: Float

    if (containerAspectRatio > bitmapAspectRatio) {
        fittedHeight = containerHeight
        fittedWidth = fittedHeight * bitmapAspectRatio
    } else {
        fittedWidth = containerWidth
        fittedHeight = fittedWidth / bitmapAspectRatio
    }

    val left = (containerWidth - fittedWidth) / 2f
    val top = (containerHeight - fittedHeight) / 2f
    return ComposeRect(
        left = left,
        top = top,
        right = left + fittedWidth,
        bottom = top + fittedHeight,
    )
}

private fun normalizedRectFromOffsets(
    start: Offset,
    end: Offset,
    imageBounds: ComposeRect,
): NormalizedMaskRect {
    val clampedStart = start.coerceIn(imageBounds)
    val clampedEnd = end.coerceIn(imageBounds)
    return NormalizedMaskRect(
        left = (clampedStart.x - imageBounds.left) / imageBounds.width,
        top = (clampedStart.y - imageBounds.top) / imageBounds.height,
        right = (clampedEnd.x - imageBounds.left) / imageBounds.width,
        bottom = (clampedEnd.y - imageBounds.top) / imageBounds.height,
    ).orderedClamped()
}

private fun NormalizedMaskRect.toCanvasRect(imageBounds: ComposeRect): ComposeRect {
    val rect = orderedClamped()
    return ComposeRect(
        left = imageBounds.left + rect.left * imageBounds.width,
        top = imageBounds.top + rect.top * imageBounds.height,
        right = imageBounds.left + rect.right * imageBounds.width,
        bottom = imageBounds.top + rect.bottom * imageBounds.height,
    )
}

private fun Offset.coerceIn(bounds: ComposeRect): Offset {
    return Offset(
        x = x.coerceIn(bounds.left, bounds.right),
        y = y.coerceIn(bounds.top, bounds.bottom),
    )
}

private fun NormalizedMaskRect.toPercentSummary(): String {
    val rect = orderedClamped()
    val left = (rect.left * 100).roundToInt()
    val top = (rect.top * 100).roundToInt()
    val width = ((rect.right - rect.left) * 100).roundToInt()
    val height = ((rect.bottom - rect.top) * 100).roundToInt()
    return "x $left%, y $top%, w $width%, h $height%"
}

private fun MaskStyle.koreanLabel(): String {
    return when (this) {
        MaskStyle.BLUR -> "블러"
        MaskStyle.BLACK_BOX -> "블랙박스"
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
        PrivacyType.PASSPORT_NUMBER -> "여권번호 유사 패턴"
        PrivacyType.PASSPORT_DOCUMENT -> "여권 문서"
        PrivacyType.BUSINESS_REGISTRATION_NUMBER -> "사업자등록번호 유사 패턴"
        PrivacyType.CONTRACT_DOCUMENT -> "계약서 문서"
        PrivacyType.DOCUMENT_KEYWORD -> "개인 문서 키워드"
    }
}
