package com.aegis.mobile.feature.networksecurity.presentation

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aegis.mobile.feature.networksecurity.model.NetworkSecurityRepository
import com.aegis.mobile.feature.networksecurity.model.NetworkSecurityState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface NetworkSecurityUiState {
    data object Loading : NetworkSecurityUiState
    data class Success(val networkState: NetworkSecurityState) : NetworkSecurityUiState
    data class Error(val message: String) : NetworkSecurityUiState
}

class NetworkSecurityViewModel(
    private val networkSecurityRepository: NetworkSecurityRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<NetworkSecurityUiState>(NetworkSecurityUiState.Loading)
    val uiState: StateFlow<NetworkSecurityUiState> = _uiState.asStateFlow()

    init {
        loadNetworkSecurity()
    }

    fun refresh() {
        loadNetworkSecurity()
    }

    private fun loadNetworkSecurity() {
        viewModelScope.launch {
            _uiState.value = NetworkSecurityUiState.Loading
            val result = withContext(Dispatchers.IO) {
                try {
                    networkSecurityRepository.collectNetworkSecurity()
                } catch (e: Exception) {
                    null
                }
            }

            if (result == null) {
                _uiState.value = NetworkSecurityUiState.Error("Failed to collect network security properties.")
            } else {
                _uiState.value = NetworkSecurityUiState.Success(result)
            }
        }
    }
}

class NetworkSecurityViewModelFactory(
    private val networkSecurityRepository: NetworkSecurityRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(NetworkSecurityViewModel::class.java)) {
            return NetworkSecurityViewModel(networkSecurityRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
