package com.aegis.mobile.feature.devicesecurity

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aegis.mobile.ui.theme.AegisBackground
import com.aegis.mobile.ui.theme.AegisBorder
import com.aegis.mobile.ui.theme.AegisCrimson
import com.aegis.mobile.ui.theme.AegisMuted
import com.aegis.mobile.ui.theme.AegisSilver
import com.aegis.mobile.ui.theme.AegisSurface
import com.aegis.mobile.ui.theme.AegisSurfaceRaised
import java.text.DateFormat
import java.util.Date

@Composable
fun DeviceSecurityScreen(
    state: DeviceSecurityUiState,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(Unit) { onRefresh() }
    BackHandler(onBack = onBack)

    BoxWithConstraints(
        modifier = modifier.fillMaxSize().background(AegisBackground)
    ) {
        val availableWidth = maxWidth
        val horizontalPadding = if (availableWidth >= 600.dp) 32.dp else 20.dp
        val contentWidth = if (availableWidth > 760.dp) 760.dp else availableWidth
        Column(
            modifier = Modifier
                .width(contentWidth)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalPadding)
                .padding(top = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Header(onBack = onBack, onRefresh = onRefresh, isLoading = state is DeviceSecurityUiState.Loading)
            Text(
                "DEVICE SECURITY INSPECTOR",
                style = MaterialTheme.typography.labelSmall,
                color = AegisCrimson
            )
            Text(
                "On-device security overview",
                style = MaterialTheme.typography.headlineMedium,
                color = AegisSilver
            )

            when (state) {
                DeviceSecurityUiState.Loading -> LoadingState()
                is DeviceSecurityUiState.Success -> DeviceDetails(state.deviceSecurity)
                DeviceSecurityUiState.Error -> ErrorState(onRefresh)
            }

            Text(
                "These checks report only information exposed to an ordinary app. They do not certify that the device is completely secure.",
                style = MaterialTheme.typography.bodySmall,
                color = AegisMuted
            )
        }
    }
}

@Composable
private fun Header(onBack: () -> Unit, onRefresh: () -> Unit, isLoading: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Button(
            onClick = onBack,
            colors = ButtonDefaults.buttonColors(
                containerColor = AegisSurfaceRaised,
                contentColor = AegisSilver
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("BACK")
        }
        Text(
            "AEGIS",
            style = MaterialTheme.typography.titleLarge,
            color = AegisSilver,
            letterSpacing = 2.sp
        )
        Button(
            onClick = onRefresh,
            enabled = !isLoading,
            colors = ButtonDefaults.buttonColors(
                containerColor = AegisCrimson,
                contentColor = AegisSilver,
                disabledContainerColor = AegisCrimson.copy(alpha = 0.45f)
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(if (isLoading) "CHECKING" else "REFRESH")
        }
    }
}

@Composable
private fun LoadingState() {
    Card(
        colors = CardDefaults.cardColors(containerColor = AegisSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, AegisBorder),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator(color = AegisCrimson, modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
            Text("Collecting device information…", color = AegisSilver)
        }
    }
}

@Composable
private fun DeviceDetails(device: DeviceSecurity) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionTitle("DEVICE")
        Card(
            colors = CardDefaults.cardColors(containerColor = AegisSurface),
            border = androidx.compose.foundation.BorderStroke(1.dp, AegisBorder),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                InfoRow("Manufacturer", device.manufacturer)
                InfoRow("Model", device.model)
                InfoRow("Android version", device.androidVersion)
                InfoRow("API level", device.apiLevel.toString())
                FindingRow(device.securityPatch)
            }
        }

        SectionTitle("DEVICE PROTECTIONS")
        FindingCard("Secure screen lock", device.secureScreenLock)
        FindingCard("USB debugging", device.usbDebugging)
        FindingCard("Storage encryption", device.encryption)
        FindingCard("Root indicators", device.rootIndicators)

        Text(
            "Updated ${DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(device.collectedAtMillis))}",
            style = MaterialTheme.typography.bodySmall,
            color = AegisMuted
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.labelSmall, color = AegisCrimson)
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = AegisMuted)
        Text(value, style = MaterialTheme.typography.bodyLarge, color = AegisSilver)
    }
}

@Composable
private fun FindingCard(title: String, finding: DeviceFinding) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AegisSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, AegisBorder),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, color = AegisSilver, style = MaterialTheme.typography.titleMedium)
                StatusBadge(finding.status)
            }
            Text(finding.value, color = AegisSilver, style = MaterialTheme.typography.bodyLarge)
            Text(finding.detail, color = AegisMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun FindingRow(finding: DeviceFinding) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Security patch level", style = MaterialTheme.typography.bodySmall, color = AegisMuted)
            StatusBadge(finding.status)
        }
        Text(finding.value, style = MaterialTheme.typography.bodyLarge, color = AegisSilver)
        Text(finding.detail, style = MaterialTheme.typography.bodySmall, color = AegisMuted)
    }
}

@Composable
private fun StatusBadge(status: FindingStatus) {
    val (label, color) = when (status) {
        FindingStatus.SECURE -> "SECURE" to AegisSilver
        FindingStatus.WARNING -> "WARNING" to AegisCrimson
        FindingStatus.UNKNOWN -> "UNKNOWN" to AegisMuted
        FindingStatus.UNAVAILABLE -> "UNAVAILABLE" to AegisMuted
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.13f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = color, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun ErrorState(onRefresh: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AegisSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, AegisBorder),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Device information unavailable", color = AegisSilver, style = MaterialTheme.typography.titleLarge)
            Text(
                "AEGIS could not collect the device information. Refresh to try again.",
                color = AegisMuted,
                style = MaterialTheme.typography.bodyMedium
            )
            Button(
                onClick = onRefresh,
                colors = ButtonDefaults.buttonColors(containerColor = AegisCrimson)
            ) {
                Text("TRY AGAIN", color = AegisSilver, fontWeight = FontWeight.Bold)
            }
        }
    }
}
