package com.aegis.mobile.feature.networksecurity.model

enum class ConnectionType {
    WIFI,
    MOBILE,
    NONE,
    UNKNOWN
}

enum class WifiSecurityType {
    OPEN,
    WEP,
    WPA2,
    WPA3,
    UNAVAILABLE,
    NOT_APPLICABLE
}

data class NetworkSecurityState(
    val connectionType: ConnectionType,
    val connectionTypeName: String,
    val wifiSecurity: WifiSecurityType,
    val wifiSecurityName: String,
    val isVpnActive: Boolean,
    val isPrivateDnsActive: Boolean,
    val isInternetValidated: Boolean,
    val isCaptivePortalDetected: Boolean,
    val collectedAtMillis: Long
)

interface NetworkSecurityRepository {
    suspend fun collectNetworkSecurity(): NetworkSecurityState
}
