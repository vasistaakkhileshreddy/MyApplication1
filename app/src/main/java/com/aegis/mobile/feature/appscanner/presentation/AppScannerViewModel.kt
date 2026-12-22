package com.aegis.mobile.feature.appscanner.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aegis.mobile.feature.appscanner.data.AppInventoryRepository
import com.aegis.mobile.feature.appscanner.model.AppInventorySnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AppScannerUiState {
    data object Loading : AppScannerUiState
    data class Success(val inventory: AppInventorySnapshot) : AppScannerUiState
    data object Error : AppScannerUiState
}

class AppScannerViewModel(
    private val repository: AppInventoryRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow<AppScannerUiState>(AppScannerUiState.Loading)
    val uiState: StateFlow<AppScannerUiState> = _uiState.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = AppScannerUiState.Loading
            try {
                val inventory = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    repository.loadVisibleApplications()
                }
                _uiState.value = AppScannerUiState.Success(inventory)
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                _uiState.value = AppScannerUiState.Error
            }
        }
    }
}

class AppScannerViewModelFactory(
    private val repository: AppInventoryRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(AppScannerViewModel::class.java))
        return AppScannerViewModel(repository) as T
    }
}
