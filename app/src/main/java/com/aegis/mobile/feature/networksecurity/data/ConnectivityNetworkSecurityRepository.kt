package com.aegis.mobile.feature.networksecurity.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import com.aegis.mobile.feature.networksecurity.model.ConnectionType
import com.aegis.mobile.feature.networksecurity.model.NetworkSecurityState
import com.aegis.mobile.feature.networksecurity.model.NetworkSecurityRepository
import com.aegis.mobile.feature.networksecurity.model.WifiSecurityType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ConnectivityNetworkSecurityRepository(
    context: Context
) : NetworkSecurityRepository {
    private val appContext = context.applicationContext

    override suspend fun collectNetworkSecurity(): NetworkSecurityState = withContext(Dispatchers.IO) {
        val connectivityManager = appContext.getSystemService(ConnectivityManager::class.java)
        if (connectivityManager == null) {
            return@withContext NetworkSecurityState(
                connectionType = ConnectionType.NONE,
                connectionTypeName = "None",
                wifiSecurity = WifiSecurityType.NOT_APPLICABLE,
                wifiSecurityName = "Unavailable",
                isVpnActive = false,
                isPrivateDnsActive = false,
                isInternetValidated = false,
                isCaptivePortalDetected = false,
                collectedAtMillis = System.currentTimeMillis()
            )
        }

        val activeNetwork = connectivityManager.activeNetwork
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork)

        val connectionType = when {
            capabilities == null -> ConnectionType.NONE
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> ConnectionType.WIFI
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> ConnectionType.MOBILE
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> ConnectionType.UNKNOWN
            else -> ConnectionType.NONE
        }

        val connectionTypeName = when (connectionType) {
            ConnectionType.WIFI -> "Wi-Fi"
            ConnectionType.MOBILE -> "Mobile Data"
            ConnectionType.UNKNOWN -> "Ethernet / Other"
            ConnectionType.NONE -> "None / Offline"
        }

        val isVpnActive = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) ?: false

        val isPrivateDnsActive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && activeNetwork != null) {
            try {
                val linkProperties = connectivityManager.getLinkProperties(activeNetwork)
                val privateDnsServer = linkProperties?.privateDnsServerName
                !privateDnsServer.isNullOrBlank()
            } catch (_: Exception) {
                false
            }
        } else {
            false
        }

        val isInternetValidated = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) ?: false
        val isCaptivePortalDetected = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL) ?: false

        val wifiSecurity = if (connectionType == ConnectionType.WIFI) {
            // Wi-Fi security cannot be read without location permission on modern Android.
            // Since AEGIS does not request location permission, report as Unavailable (never Safe).
            WifiSecurityType.UNAVAILABLE
        } else {
            WifiSecurityType.NOT_APPLICABLE
        }

        val wifiSecurityName = when (wifiSecurity) {
            WifiSecurityType.OPEN -> "Open (Insecure)"
            WifiSecurityType.WEP -> "WEP (Insecure)"
            WifiSecurityType.WPA2 -> "WPA2"
            WifiSecurityType.WPA3 -> "WPA3"
            WifiSecurityType.UNAVAILABLE -> "Unavailable (Location permission required)"
            WifiSecurityType.NOT_APPLICABLE -> "Not applicable (Not on Wi-Fi)"
        }

        NetworkSecurityState(
            connectionType = connectionType,
            connectionTypeName = connectionTypeName,
            wifiSecurity = wifiSecurity,
            wifiSecurityName = wifiSecurityName,
            isVpnActive = isVpnActive,
            isPrivateDnsActive = isPrivateDnsActive,
            isInternetValidated = isInternetValidated,
            isCaptivePortalDetected = isCaptivePortalDetected,
            collectedAtMillis = System.currentTimeMillis()
        )
    }
}
