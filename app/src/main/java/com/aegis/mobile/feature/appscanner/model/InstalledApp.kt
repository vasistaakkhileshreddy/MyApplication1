package com.aegis.mobile.feature.appscanner.model

import android.graphics.drawable.Drawable

enum class PermissionCategory(val label: String) {
    LOCATION("Location"),
    CAMERA("Camera"),
    MICROPHONE("Microphone"),
    CONTACTS("Contacts"),
    CALLS_AND_MESSAGES("Calls and messages"),
    CALENDAR("Calendar"),
    SENSORS("Sensors and activity"),
    MEDIA_AND_FILES("Media and files"),
    NEARBY_DEVICES("Nearby devices"),
    NOTIFICATIONS("Notifications")
}

enum class PermissionProtection {
    RUNTIME,
    NORMAL,
    SIGNATURE,
    SPECIAL,
    UNKNOWN
}

enum class PermissionStatus {
    GRANTED,
    DENIED,
    NOT_APPLICABLE,
    NOT_ASSESSABLE
}

data class AppPermission(
    val name: String,
    val protection: PermissionProtection,
    val status: PermissionStatus,
    val runtimeConsentStatus: PermissionStatus,
    val sensitiveCategory: PermissionCategory?
)

enum class FindingSeverity {
    LOW,
    MEDIUM
}

data class PermissionRiskFinding(
    val severity: FindingSeverity,
    val title: String,
    val reason: String,
    val evidence: List<String>,
    val confidence: String,
    val limitations: String
)

data class InstalledApp(
    val applicationName: String,
    val packageName: String,
    val versionName: String?,
    val versionCode: Long,
    val targetSdkVersion: Int?,
    val firstInstallTime: Long?,
    val lastUpdateTime: Long?,
    val isSystemApplication: Boolean,
    val icon: Drawable?,
    val requestedPermissions: List<AppPermission>,
    val riskFindings: List<PermissionRiskFinding>
)

data class AppInventorySnapshot(
    val applications: List<InstalledApp>,
    val deviceApiLevel: Int,
    val collectedAtMillis: Long
)
