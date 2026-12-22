package com.aegis.mobile.feature.networksecurity.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aegis.mobile.feature.networksecurity.model.NetworkSecurityState
import com.aegis.mobile.feature.networksecurity.model.WifiSecurityType
import com.aegis.mobile.feature.networksecurity.presentation.NetworkSecurityUiState
import com.aegis.mobile.ui.theme.AegisBackground
import com.aegis.mobile.ui.theme.AegisBorder
import com.aegis.mobile.ui.theme.AegisCrimson
import com.aegis.mobile.ui.theme.AegisMuted
import com.aegis.mobile.ui.theme.AegisSilver
import com.aegis.mobile.ui.theme.AegisSurface
import com.aegis.mobile.ui.theme.AegisSurfaceRaised

@Composable
fun NetworkSecurityScreen(
    state: NetworkSecurityUiState,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(AegisBackground)
    ) {
        val availableWidth = maxWidth
        val contentWidth = if (availableWidth > 760.dp) 760.dp else availableWidth

        Column(
            modifier = Modifier
                .width(contentWidth)
                .align(Alignment.TopCenter)
                .fillMaxSize()
                .padding(horizontal = if (availableWidth >= 600.dp) 32.dp else 16.dp)
                .padding(top = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Header(onBack = onBack, onRefresh = onRefresh)

            when (state) {
                is NetworkSecurityUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize().weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = AegisCrimson)
                            Text("Analyzing network security...", color = AegisMuted, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                is NetworkSecurityUiState.Error -> {
                    Box(
                        modifier = Modifier.fillMaxSize().weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(state.message, color = AegisCrimson, style = MaterialTheme.typography.bodyLarge)
                            Button(
                                onClick = onRefresh,
                                colors = ButtonDefaults.buttonColors(containerColor = AegisCrimson)
                            ) {
                                Text("RETRY", color = AegisSilver)
                            }
                        }
                    }
                }

                is NetworkSecurityUiState.Success -> {
                    SuccessContent(
                        netState = state.networkState,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun Header(onBack: () -> Unit, onRefresh: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.clickable(onClick = onBack),
            color = AegisSurfaceRaised,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, AegisBorder)
        ) {
            Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                Text("‹", color = AegisSilver, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text("NETWORK SECURITY", style = MaterialTheme.typography.labelSmall, color = AegisCrimson)
            Text("Analysis", style = MaterialTheme.typography.titleLarge, color = AegisSilver)
        }
        Surface(
            modifier = Modifier.clickable(onClick = onRefresh),
            color = AegisSurfaceRaised,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, AegisBorder)
        ) {
            Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                Text("↻", color = AegisSilver, fontSize = 18.sp)
            }
        }
    }
}

@Composable
private fun SuccessContent(
    netState: NetworkSecurityState,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            NetworkOverviewCard(netState)
        }

        item {
            Text("CONNECTION PROPERTIES", style = MaterialTheme.typography.labelSmall, color = AegisCrimson)
        }

        item {
            PropertyCard(
                title = "Connection Type",
                value = netState.connectionTypeName,
                detail = "Current active transport mechanism reported by Android ConnectivityManager."
            )
        }

        item {
            PropertyCard(
                title = "Wi-Fi Security Type",
                value = netState.wifiSecurityName,
                detail = if (netState.wifiSecurity == WifiSecurityType.UNAVAILABLE)
                    "Android restricts Wi-Fi security detail without location permission. AEGIS respects user privacy and reports unavailable rather than guessing."
                else
                    "Encryption protocol of the connected Wi-Fi access point."
            )
        }

        item {
            PropertyCard(
                title = "VPN Status",
                value = if (netState.isVpnActive) "Active (VPN connected)" else "Inactive",
                detail = "Indicates whether network traffic is currently routed through an active VPN tunnel."
            )
        }

        item {
            PropertyCard(
                title = "Private DNS Status",
                value = if (netState.isPrivateDnsActive) "Active (TLS / DoT configured)" else "Inactive or Default",
                detail = "DNS-over-TLS status for encrypted domain name queries."
            )
        }

        item {
            PropertyCard(
                title = "Internet Validation",
                value = if (netState.isInternetValidated) "Validated" else "Not validated / Offline",
                detail = "Platform connectivity check confirming internet access is operational."
            )
        }

        item {
            PropertyCard(
                title = "Captive Portal",
                value = if (netState.isCaptivePortalDetected) "Detected" else "Not detected",
                detail = "Indicates whether a login portal (e.g. public Wi-Fi hotspot) is intercepting connection."
            )
        }
    }
}

@Composable
private fun NetworkOverviewCard(netState: NetworkSecurityState) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AegisSurface),
        border = BorderStroke(1.dp, AegisBorder),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("NETWORK OVERVIEW", style = MaterialTheme.typography.labelSmall, color = AegisMuted)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(netState.connectionTypeName, style = MaterialTheme.typography.titleLarge, color = AegisSilver)
                Surface(
                    color = AegisSurfaceRaised,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (netState.isInternetValidated) AegisSilver.copy(alpha = 0.5f) else AegisCrimson)
                ) {
                    Text(
                        if (netState.isInternetValidated) "VALIDATED" else "OFFLINE / UNVALIDATED",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = if (netState.isInternetValidated) AegisSilver else AegisCrimson
                    )
                }
            }
            if (netState.wifiSecurity == WifiSecurityType.OPEN || netState.wifiSecurity == WifiSecurityType.WEP) {
                Text(
                    "Warning: Connected to an unencrypted (Open or WEP) Wi-Fi network.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AegisCrimson
                )
            }
        }
    }
}

@Composable
private fun PropertyCard(title: String, value: String, detail: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AegisSurface),
        border = BorderStroke(1.dp, AegisBorder),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = AegisSilver)
                Text(value, style = MaterialTheme.typography.labelSmall, color = if (value.contains("Open") || value.contains("WEP")) AegisCrimson else AegisSilver)
            }
            Text(detail, style = MaterialTheme.typography.bodySmall, color = AegisMuted)
        }
    }
}
