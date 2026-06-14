package com.example.privacygalleryscanner.ui.review

import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.privacygalleryscanner.data.detector.PrivacyReason
import com.example.privacygalleryscanner.data.risk.RiskImageStatus
import com.example.privacygalleryscanner.domain.ApplyMaskUseCase
import com.example.privacygalleryscanner.domain.LoadRiskImageUseCase
import com.example.privacygalleryscanner.domain.MaskStyle
import com.example.privacygalleryscanner.domain.NormalizedMaskRect
import com.example.privacygalleryscanner.domain.SaveMaskedImageUseCase
import com.example.privacygalleryscanner.domain.UpdateRiskStatusUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

class ReviewViewModel(
    private val riskImageId: Long,
    private val loadRiskImageUseCase: LoadRiskImageUseCase,
    private val applyMaskUseCase: ApplyMaskUseCase,
    private val saveMaskedImageUseCase: SaveMaskedImageUseCase,
    private val updateRiskStatusUseCase: UpdateRiskStatusUseCase,
    private val json: Json,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ReviewUiState())
    val uiState: StateFlow<ReviewUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            val entity = loadRiskImageUseCase(riskImageId)
            if (entity == null) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "의심 이미지 기록을 찾을 수 없습니다.",
                    )
                }
                return@launch
            }

            val reasons = runCatching {
                json.decodeFromString(
                    ListSerializer(PrivacyReason.serializer()),
                    entity.reasonsJson.orEmpty(),
                )
            }.getOrDefault(emptyList())

            _uiState.update {
                it.copy(
                    isLoading = false,
                    riskImage = entity,
                    reasons = reasons,
                    errorMessage = null,
                )
            }
        }
    }

    fun addMaskRect(rect: NormalizedMaskRect) {
        if (!rect.isUsable()) return

        _uiState.update {
            it.copy(
                selectedMaskRects = it.selectedMaskRects + rect.orderedClamped(),
                actionMessage = null,
                errorMessage = null,
            )
        }
    }

    fun removeMaskRect(index: Int) {
        _uiState.update { state ->
            if (index !in state.selectedMaskRects.indices) return@update state

            state.copy(
                selectedMaskRects = state.selectedMaskRects.filterIndexed { rectIndex, _ ->
                    rectIndex != index
                },
                actionMessage = null,
                errorMessage = null,
            )
        }
    }

    fun clearMaskRects() {
        _uiState.update {
            it.copy(
                selectedMaskRects = emptyList(),
                actionMessage = null,
                errorMessage = null,
            )
        }
    }

    fun setMaskStyle(maskStyle: MaskStyle) {
        _uiState.update {
            it.copy(
                maskStyle = maskStyle,
                actionMessage = null,
                errorMessage = null,
            )
        }
    }

    fun applyMask() {
        val currentState = _uiState.value
        val riskImage = currentState.riskImage ?: return
        if (currentState.isMasking) return
        if (currentState.selectedMaskRects.isEmpty()) {
            _uiState.update {
                it.copy(errorMessage = "마스킹할 영역을 먼저 선택해 주세요.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isMasking = true,
                    actionMessage = null,
                    errorMessage = null,
                )
            }

            val sourceUri = riskImage.uri.toUri()
            val result = runCatching {
                val maskedBitmap = applyMaskUseCase(
                    sourceUri = sourceUri,
                    maskRects = currentState.selectedMaskRects,
                    maskStyle = currentState.maskStyle,
                )

                try {
                    val savedUri = saveMaskedImageUseCase(sourceUri, maskedBitmap)
                    updateRiskStatusUseCase(riskImage.id, RiskImageStatus.MASKED)
                    savedUri
                } finally {
                    maskedBitmap.recycle()
                }
            }

            result.onSuccess { savedUri ->
                _uiState.update {
                    it.copy(
                        isMasking = false,
                        riskImage = riskImage.copy(status = RiskImageStatus.MASKED.name),
                        selectedMaskRects = emptyList(),
                        savedMaskedUri = savedUri.toString(),
                        actionMessage = "마스킹된 사본을 갤러리에 저장했습니다.",
                        errorMessage = null,
                    )
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isMasking = false,
                        errorMessage = throwable.message ?: "마스킹 처리 중 오류가 발생했습니다.",
                    )
                }
            }
        }
    }

    companion object {
        fun factory(
            riskImageId: Long,
            loadRiskImageUseCase: LoadRiskImageUseCase,
            applyMaskUseCase: ApplyMaskUseCase,
            saveMaskedImageUseCase: SaveMaskedImageUseCase,
            updateRiskStatusUseCase: UpdateRiskStatusUseCase,
            json: Json,
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ReviewViewModel(
                        riskImageId = riskImageId,
                        loadRiskImageUseCase = loadRiskImageUseCase,
                        applyMaskUseCase = applyMaskUseCase,
                        saveMaskedImageUseCase = saveMaskedImageUseCase,
                        updateRiskStatusUseCase = updateRiskStatusUseCase,
                        json = json,
                    ) as T
                }
            }
        }
    }
}
