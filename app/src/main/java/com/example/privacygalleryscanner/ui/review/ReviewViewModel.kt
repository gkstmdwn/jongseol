package com.example.privacygalleryscanner.ui.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.privacygalleryscanner.data.detector.PrivacyReason
import com.example.privacygalleryscanner.domain.LoadRiskImageUseCase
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

    companion object {
        fun factory(
            riskImageId: Long,
            loadRiskImageUseCase: LoadRiskImageUseCase,
            json: Json,
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ReviewViewModel(riskImageId, loadRiskImageUseCase, json) as T
                }
            }
        }
    }
}
