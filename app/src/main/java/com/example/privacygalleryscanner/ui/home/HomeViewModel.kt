package com.example.privacygalleryscanner.ui.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.privacygalleryscanner.data.datastore.ScanStateRepository
import com.example.privacygalleryscanner.worker.ScanWorkScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val lastMediaId: Long = 0L,
    val lastActionMessage: String? = null,
)

class HomeViewModel(
    private val scanStateRepository: ScanStateRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            scanStateRepository.lastMediaIdFlow.collect { lastMediaId ->
                _uiState.update { it.copy(lastMediaId = lastMediaId) }
            }
        }
    }

    fun runTestScan(context: Context) {
        ScanWorkScheduler.enqueueOneTimeScan(context)
        _uiState.update {
            it.copy(lastActionMessage = "테스트 스캔을 요청했습니다.")
        }
    }

    companion object {
        fun factory(scanStateRepository: ScanStateRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HomeViewModel(scanStateRepository) as T
                }
            }
        }
    }
}
