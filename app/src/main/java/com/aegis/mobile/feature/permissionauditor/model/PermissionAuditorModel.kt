package com.aegis.mobile.feature.permissionauditor.model

import android.graphics.drawable.Drawable
import com.aegis.mobile.feature.appscanner.model.PermissionCategory
import com.aegis.mobile.feature.appscanner.model.PermissionStatus

data class PermissionAuditorSummary(
    val totalApps: Int,
    val appsWithSensitivePermissions: Int,
    val totalGrantedSensitive: Int,
    val totalFindings: Int
)

data class CategoryAuditStat(
    val category: PermissionCategory,
    val label: String,
    val requestingAppsCount: Int,
    val grantedAppsCount: Int
)

enum class AuditorFindingSeverity {
    LOW,
    MEDIUM,
    HIGH
}

data class PermissionAuditorFinding(
    val id: String,
    val severity: AuditorFindingSeverity,
    val title: String,
    val reason: String,
    val recommendation: String,
    val affectedAppNames: List<String>
)

data class AppPermissionAuditItem(
    val applicationName: String,
    val packageName: String,
    val versionName: String?,
    val icon: Drawable?,
    val isSystemApplication: Boolean,
    val targetSdkVersion: Int?,
    val requestedSensitiveCount: Int,
    val grantedSensitiveCount: Int,
    val sensitivePermissions: List<AppPermissionDetail>
)

data class AppPermissionDetail(
    val name: String,
    val category: PermissionCategory?,
    val status: PermissionStatus,
    val isGranted: Boolean
)
