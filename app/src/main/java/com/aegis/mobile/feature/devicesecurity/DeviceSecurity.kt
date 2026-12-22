package com.aegis.mobile.feature.devicesecurity

enum class FindingStatus {
    SECURE,
    WARNING,
    UNKNOWN,
    UNAVAILABLE
}

data class DeviceFinding(
    val value: String,
    val status: FindingStatus,
    val detail: String,
)

data class DeviceSecurity(
    val manufacturer: String,
    val model: String,
    val androidVersion: String,
    val apiLevel: Int,
    val securityPatch: DeviceFinding,
    val secureScreenLock: DeviceFinding,
    val usbDebugging: DeviceFinding,
    val encryption: DeviceFinding,
    val rootIndicators: DeviceFinding,
    val collectedAtMillis: Long,
)

interface DeviceSecurityRepository {
    suspend fun collectDeviceSecurity(): DeviceSecurity
}
