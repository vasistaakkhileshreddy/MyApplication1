package com.aegis.mobile.feature.permissionauditor.presentation

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aegis.mobile.feature.appscanner.data.AppInventoryCollector
import com.aegis.mobile.feature.appscanner.model.AppInventorySnapshot
import com.aegis.mobile.feature.appscanner.model.PermissionCategory
import com.aegis.mobile.feature.appscanner.model.PermissionStatus
import com.aegis.mobile.feature.permissionauditor.model.AppPermissionAuditItem
import com.aegis.mobile.feature.permissionauditor.model.AppPermissionDetail
import com.aegis.mobile.feature.permissionauditor.model.AuditorFindingSeverity
import com.aegis.mobile.feature.permissionauditor.model.CategoryAuditStat
import com.aegis.mobile.feature.permissionauditor.model.PermissionAuditorFinding
import com.aegis.mobile.feature.permissionauditor.model.PermissionAuditorSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface PermissionAuditorUiState {
    data object Loading : PermissionAuditorUiState
    data class Success(
        val summary: PermissionAuditorSummary,
        val categoryStats: List<CategoryAuditStat>,
        val findings: List<PermissionAuditorFinding>,
        val applications: List<AppPermissionAuditItem>,
        val filteredApplications: List<AppPermissionAuditItem>,
        val selectedCategory: PermissionCategory?,
        val searchQuery: String
    ) : PermissionAuditorUiState
    data class Error(val message: String) : PermissionAuditorUiState
}

class PermissionAuditorViewModel(
    private val inventoryCollector: AppInventoryCollector
) : ViewModel() {

    private val _uiState = MutableStateFlow<PermissionAuditorUiState>(PermissionAuditorUiState.Loading)
    val uiState: StateFlow<PermissionAuditorUiState> = _uiState.asStateFlow()

    private var cachedSnapshot: AppInventorySnapshot? = null
    private var selectedCategoryFilter: PermissionCategory? = null
    private var currentSearchQuery: String = ""

    init {
        loadAuditorData()
    }

    fun refresh() {
        loadAuditorData()
    }

    fun setCategoryFilter(category: PermissionCategory?) {
        selectedCategoryFilter = category
        updateFilteredState()
    }

    fun setSearchQuery(query: String) {
        currentSearchQuery = query
        updateFilteredState()
    }

    private fun loadAuditorData() {
        viewModelScope.launch {
            _uiState.value = PermissionAuditorUiState.Loading
            val snapshot = withContext(Dispatchers.IO) {
                try {
                    inventoryCollector.collectVisibleApplications()
                } catch (e: Exception) {
                    null
                }
            }

            if (snapshot == null) {
                _uiState.value = PermissionAuditorUiState.Error("Failed to collect application permissions.")
                return@launch
            }

            cachedSnapshot = snapshot
            processSnapshot(snapshot)
        }
    }

    private fun processSnapshot(snapshot: AppInventorySnapshot) {
        val appAuditItems = snapshot.applications.map { app ->
            val sensitivePermissions = app.requestedPermissions
                .filter { it.sensitiveCategory != null }
                .map { perm ->
                    AppPermissionDetail(
                        name = perm.name,
                        category = perm.sensitiveCategory,
                        status = perm.status,
                        isGranted = perm.status == PermissionStatus.GRANTED
                    )
                }

            AppPermissionAuditItem(
                applicationName = app.applicationName,
                packageName = app.packageName,
                versionName = app.versionName,
                icon = app.icon,
                isSystemApplication = app.isSystemApplication,
                targetSdkVersion = app.targetSdkVersion,
                requestedSensitiveCount = sensitivePermissions.size,
                grantedSensitiveCount = sensitivePermissions.count { it.isGranted },
                sensitivePermissions = sensitivePermissions
            )
        }

        val totalApps = appAuditItems.size
        val appsWithSensitive = appAuditItems.count { it.requestedSensitiveCount > 0 }
        val totalGrantedSensitive = appAuditItems.sumOf { it.grantedSensitiveCount }

        // Category stats
        val targetCategories = listOf(
            PermissionCategory.CAMERA,
            PermissionCategory.MICROPHONE,
            PermissionCategory.LOCATION,
            PermissionCategory.CONTACTS,
            PermissionCategory.CALLS_AND_MESSAGES,
            PermissionCategory.MEDIA_AND_FILES
        )

        val categoryStats = targetCategories.map { cat ->
            val requesting = appAuditItems.count { item -> item.sensitivePermissions.any { it.category == cat } }
            val granted = appAuditItems.count { item -> item.sensitivePermissions.any { it.category == cat && it.isGranted } }
            CategoryAuditStat(
                category = cat,
                label = cat.label,
                requestingAppsCount = requesting,
                grantedAppsCount = granted
            )
        }

        // Findings generation based on rule-based combinations
        val findings = mutableListOf<PermissionAuditorFinding>()

        val locationAndCameraApps = appAuditItems.filter { item ->
            val hasLocation = item.sensitivePermissions.any { it.category == PermissionCategory.LOCATION && it.isGranted }
            val hasCamera = item.sensitivePermissions.any { it.category == PermissionCategory.CAMERA && it.isGranted }
            hasLocation && hasCamera
        }
        if (locationAndCameraApps.isNotEmpty()) {
            findings.add(
                PermissionAuditorFinding(
                    id = "loc_cam_combo",
                    severity = AuditorFindingSeverity.MEDIUM,
                    title = "Active Location & Camera Access",
                    reason = "One or more apps currently hold both granted Location and Camera permissions, enabling simultaneous positional and visual data access.",
                    recommendation = "Review whether these apps require both location and camera in active use. Revoke if not needed.",
                    affectedAppNames = locationAndCameraApps.map { it.applicationName }
                )
            )
        }

        val contactsAndSmsApps = appAuditItems.filter { item ->
            val hasContacts = item.sensitivePermissions.any { it.category == PermissionCategory.CONTACTS && it.isGranted }
            val hasSms = item.sensitivePermissions.any { it.category == PermissionCategory.CALLS_AND_MESSAGES && it.isGranted }
            hasContacts && hasSms
        }
        if (contactsAndSmsApps.isNotEmpty()) {
            findings.add(
                PermissionAuditorFinding(
                    id = "contacts_sms_combo",
                    severity = AuditorFindingSeverity.MEDIUM,
                    title = "Contacts & Communications Access",
                    reason = "Apps holding both Contacts and SMS/Call log access can potentially inspect communication metadata.",
                    recommendation = "Verify if messaging or contact integration is necessary for these applications.",
                    affectedAppNames = contactsAndSmsApps.map { it.applicationName }
                )
            )
        }

        val highSensitiveApps = appAuditItems.filter { it.grantedSensitiveCount >= 4 }
        if (highSensitiveApps.isNotEmpty()) {
            findings.add(
                PermissionAuditorFinding(
                    id = "high_sensitive_count",
                    severity = AuditorFindingSeverity.LOW,
                    title = "High Sensitive Permission Footprint",
                    reason = "Certain applications hold 4 or more granted sensitive permissions simultaneously.",
                    recommendation = "Check app settings to ensure permissions are limited to essential functionality.",
                    affectedAppNames = highSensitiveApps.map { "${it.applicationName} (${it.grantedSensitiveCount} granted)" }
                )
            )
        }

        val summary = PermissionAuditorSummary(
            totalApps = totalApps,
            appsWithSensitivePermissions = appsWithSensitive,
            totalGrantedSensitive = totalGrantedSensitive,
            totalFindings = findings.size
        )

        _uiState.value = PermissionAuditorUiState.Success(
            summary = summary,
            categoryStats = categoryStats,
            findings = findings,
            applications = appAuditItems,
            filteredApplications = filterApps(appAuditItems, selectedCategoryFilter, currentSearchQuery),
            selectedCategory = selectedCategoryFilter,
            searchQuery = currentSearchQuery
        )
    }

    private fun updateFilteredState() {
        val currentState = _uiState.value as? PermissionAuditorUiState.Success ?: return
        val filtered = filterApps(currentState.applications, selectedCategoryFilter, currentSearchQuery)
        _uiState.value = currentState.copy(
            filteredApplications = filtered,
            selectedCategory = selectedCategoryFilter,
            searchQuery = currentSearchQuery
        )
    }

    private fun filterApps(
        apps: List<AppPermissionAuditItem>,
        category: PermissionCategory?,
        query: String
    ): List<AppPermissionAuditItem> {
        return apps.filter { app ->
            val matchesCategory = category == null || app.sensitivePermissions.any { it.category == category }
            val matchesQuery = query.isBlank() ||
                app.applicationName.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true)
            matchesCategory && matchesQuery
        }
    }
}

class PermissionAuditorViewModelFactory(
    private val context: Context
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PermissionAuditorViewModel::class.java)) {
            val collector = AppInventoryCollector(context.packageManager)
            return PermissionAuditorViewModel(collector) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
