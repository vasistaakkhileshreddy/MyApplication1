package com.aegis.mobile.feature.riskengine.presentation

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aegis.mobile.feature.appscanner.data.AppInventoryCollector
import com.aegis.mobile.feature.devicesecurity.DeviceSecurityRepository
import com.aegis.mobile.feature.networksecurity.data.ConnectivityNetworkSecurityRepository
import com.aegis.mobile.feature.networksecurity.model.NetworkSecurityRepository
import com.aegis.mobile.feature.riskengine.domain.RiskIntelligenceEngine
import com.aegis.mobile.feature.riskengine.model.RiskReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface RiskEngineUiState {
    data object Loading : RiskEngineUiState
    data class Success(val report: RiskReport) : RiskEngineUiState
    data class Error(val message: String) : RiskEngineUiState
}

class RiskEngineViewModel(
    private val deviceSecurityRepository: DeviceSecurityRepository,
    private val inventoryCollector: AppInventoryCollector,
    private val networkSecurityRepository: NetworkSecurityRepository,
    private val riskEngine: RiskIntelligenceEngine = RiskIntelligenceEngine()
) : ViewModel() {

    private val _uiState = MutableStateFlow<RiskEngineUiState>(RiskEngineUiState.Loading)
    val uiState: StateFlow<RiskEngineUiState> = _uiState.asStateFlow()

    init {
        loadRiskReport()
    }

    fun refresh() {
        loadRiskReport()
    }

    private fun loadRiskReport() {
        viewModelScope.launch {
            _uiState.value = RiskEngineUiState.Loading
            val result = withContext(Dispatchers.IO) {
                try {
                    val deviceSecurity = runCatching { deviceSecurityRepository.collectDeviceSecurity() }.getOrNull()
                    val snapshot = runCatching { inventoryCollector.collectVisibleApplications() }.getOrNull()
                    val networkSecurity = runCatching { networkSecurityRepository.collectNetworkSecurity() }.getOrNull()

                    val highPrivacyAppsCount = snapshot?.applications?.count { app ->
                        !app.isSystemApplication && (app.riskFindings.isNotEmpty() || app.requestedPermissions.count { it.sensitiveCategory != null } >= 3)
                    } ?: 0

                    riskEngine.evaluate(deviceSecurity, highPrivacyAppsCount, networkSecurity)
                } catch (_: Exception) {
                    null
                }
            }

            if (result == null) {
                _uiState.value = RiskEngineUiState.Error("Failed to compute risk intelligence report.")
            } else {
                _uiState.value = RiskEngineUiState.Success(result)
            }
        }
    }
}

class RiskEngineViewModelFactory(
    private val context: Context,
    private val deviceSecurityRepository: DeviceSecurityRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(RiskEngineViewModel::class.java)) {
            val collector = AppInventoryCollector(context.packageManager)
            val networkRepo = ConnectivityNetworkSecurityRepository(context)
            return RiskEngineViewModel(deviceSecurityRepository, collector, networkRepo) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
