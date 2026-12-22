package com.aegis.mobile.feature.history.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aegis.mobile.feature.history.data.ScanHistoryEntity
import com.aegis.mobile.feature.history.data.ScanHistoryRepository
import com.aegis.mobile.feature.history.domain.PdfReportGenerator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.OutputStream

sealed interface SecurityHistoryUiState {
    data object Loading : SecurityHistoryUiState
    data class Success(val scans: List<ScanHistoryEntity>) : SecurityHistoryUiState
    data class Error(val message: String) : SecurityHistoryUiState
}

class SecurityHistoryViewModel(
    private val repository: ScanHistoryRepository,
    private val pdfReportGenerator: PdfReportGenerator = PdfReportGenerator()
) : ViewModel() {

    val uiState: StateFlow<SecurityHistoryUiState> = repository.allScans
        .map<List<ScanHistoryEntity>, SecurityHistoryUiState> { scans ->
            SecurityHistoryUiState.Success(scans)
        }
        .catch { e ->
            emit(SecurityHistoryUiState.Error(e.message ?: "Failed to load scan history"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SecurityHistoryUiState.Loading
        )

    fun deleteScan(id: Long) {
        viewModelScope.launch {
            repository.deleteScan(id)
        }
    }

    fun deleteAllScans() {
        viewModelScope.launch {
            repository.deleteAllScans()
        }
    }

    suspend fun exportPdfReport(scan: ScanHistoryEntity, outputStream: OutputStream) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            pdfReportGenerator.generateReport(scan, outputStream)
        } catch (_: Exception) { }
    }
}

class SecurityHistoryViewModelFactory(
    private val repository: ScanHistoryRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SecurityHistoryViewModel::class.java)) {
            return SecurityHistoryViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
