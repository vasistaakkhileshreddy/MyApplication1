package com.aegis.mobile.feature.appscanner.domain

import com.aegis.mobile.feature.appscanner.model.AppPermission
import com.aegis.mobile.feature.appscanner.model.FindingSeverity
import com.aegis.mobile.feature.appscanner.model.PermissionCategory
import com.aegis.mobile.feature.appscanner.model.PermissionRiskFinding
import com.aegis.mobile.feature.appscanner.model.PermissionStatus

class PermissionRiskAnalyzer {
    fun analyze(
        targetSdkVersion: Int?,
        deviceApiLevel: Int,
        permissions: List<AppPermission>
    ): List<PermissionRiskFinding> {
        val findings = mutableListOf<PermissionRiskFinding>()
        val sensitivePermissions = permissions.filter { it.sensitiveCategory != null }
        val categories = sensitivePermissions.mapNotNull { it.sensitiveCategory }.toSet()

        if (sensitivePermissions.isNotEmpty()) {
            findings += PermissionRiskFinding(
                severity = FindingSeverity.LOW,
                title = "Sensitive permissions requested",
                reason = "The app requests permissions that can expose personal data or device capabilities.",
                evidence = sensitivePermissions.map { it.name },
                confidence = "High for manifest requests",
                limitations = "A request does not show that the permission is granted, actively used, or misused."
            )
        }

        if (sensitivePermissions.size >= 2) {
            findings += PermissionRiskFinding(
                severity = FindingSeverity.MEDIUM,
                title = "Multiple sensitive permissions requested",
                reason = "The app requests more than one permission that can expose personal data or device capabilities.",
                evidence = sensitivePermissions.map { it.name },
                confidence = "High for manifest requests",
                limitations = "This describes potential access only; it is not evidence of malicious behavior."
            )
        }

        val combinations = listOf(
            PermissionCategory.LOCATION to PermissionCategory.CAMERA,
            PermissionCategory.LOCATION to PermissionCategory.MICROPHONE,
            PermissionCategory.CONTACTS to PermissionCategory.CALLS_AND_MESSAGES
        )
        combinations.forEach { (first, second) ->
            if (first in categories && second in categories) {
                findings += PermissionRiskFinding(
                    severity = FindingSeverity.MEDIUM,
                    title = "Sensitive permission combination",
                    reason = "The requested combination could provide access to multiple kinds of personal context.",
                    evidence = sensitivePermissions
                        .filter { it.sensitiveCategory == first || it.sensitiveCategory == second }
                        .map { it.name },
                    confidence = "High for manifest requests",
                    limitations = "The combination alone does not establish that data is collected or misused."
                )
            }
        }

        val sensitiveNotGranted = sensitivePermissions.filter { it.status == PermissionStatus.DENIED }
        if (sensitiveNotGranted.isNotEmpty()) {
            findings += PermissionRiskFinding(
                severity = FindingSeverity.LOW,
                title = "Sensitive permission not currently granted",
                reason = "The app declares sensitive permissions that Android reports as not currently granted.",
                evidence = sensitiveNotGranted.map { it.name },
                confidence = "High when Android provided a grant flag",
                limitations = "Permission state can change later. A denied request is not proof of unsafe behavior."
            )
        }

        if (targetSdkVersion != null && targetSdkVersion < deviceApiLevel - OUTDATED_TARGET_API_GAP) {
            findings += PermissionRiskFinding(
                severity = FindingSeverity.MEDIUM,
                title = "Target SDK is several releases behind",
                reason = "The app targets an Android API level substantially below this device's API level.",
                evidence = listOf(
                    "App target API: $targetSdkVersion",
                    "Device API: $deviceApiLevel"
                ),
                confidence = "Moderate; based on API-level distance only",
                limitations = "A lower target may mean newer platform behavior is not opted into. It does not prove a vulnerability or malware."
            )
        }

        return findings
    }

    private companion object {
        const val OUTDATED_TARGET_API_GAP = 2
    }
}
