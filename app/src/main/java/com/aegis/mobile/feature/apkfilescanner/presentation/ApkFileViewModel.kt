package com.aegis.mobile.feature.apkfilescanner.presentation

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aegis.mobile.feature.apkfilescanner.domain.ApkInspector
import com.aegis.mobile.feature.apkfilescanner.domain.FileInspector
import com.aegis.mobile.feature.apkfilescanner.model.ApkAnalysisReport
import com.aegis.mobile.feature.apkfilescanner.model.FileInspectionReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ApkFileUiState {
    data object Idle : ApkFileUiState
    data object Scanning : ApkFileUiState
    data class Success(
        val fileReport: FileInspectionReport,
        val apkReport: ApkAnalysisReport?
    ) : ApkFileUiState
    data class Error(val message: String) : ApkFileUiState
}

class ApkFileViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<ApkFileUiState>(ApkFileUiState.Idle)
    val uiState: StateFlow<ApkFileUiState> = _uiState.asStateFlow()

    fun inspectDocument(uri: Uri, context: Context) {
        viewModelScope.launch {
            _uiState.value = ApkFileUiState.Scanning
            try {
                val fileInspector = FileInspector(context.contentResolver)
                val fileReport = fileInspector.inspectFile(uri)

                // If file extension or header indicates APK, inspect as APK
                val isApk = fileReport.fileName.lowercase().endsWith(".apk") ||
                    fileReport.detectedHeaderType == "ZIP Archive / APK" ||
                    fileReport.reportedType.contains("android.package-archive", ignoreCase = true)

                val apkReport = if (isApk) {
                    val apkInspector = ApkInspector(context)
                    apkInspector.inspectApk(uri)
                } else {
                    null
                }

                _uiState.value = ApkFileUiState.Success(fileReport, apkReport)
            } catch (_: Exception) {
                _uiState.value = ApkFileUiState.Error("Failed to read and inspect selected file.")
            }
        }
    }
}
