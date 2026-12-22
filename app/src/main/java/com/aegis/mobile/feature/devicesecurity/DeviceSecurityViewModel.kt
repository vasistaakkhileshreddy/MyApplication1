package com.aegis.mobile.feature.devicesecurity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface DeviceSecurityUiState {
    data object Loading : DeviceSecurityUiState
    data class Success(val deviceSecurity: DeviceSecurity) : DeviceSecurityUiState
    data object Error : DeviceSecurityUiState
}

class DeviceSecurityViewModel(
    private val repository: DeviceSecurityRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow<DeviceSecurityUiState>(DeviceSecurityUiState.Loading)
    val uiState: StateFlow<DeviceSecurityUiState> = _uiState.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = DeviceSecurityUiState.Loading
            try {
                _uiState.value = DeviceSecurityUiState.Success(repository.collectDeviceSecurity())
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                _uiState.value = DeviceSecurityUiState.Error
            }
        }
    }
}

class DeviceSecurityViewModelFactory(
    private val repository: DeviceSecurityRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(DeviceSecurityViewModel::class.java))
        return DeviceSecurityViewModel(repository) as T
    }
}
