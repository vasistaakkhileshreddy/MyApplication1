package com.aegis.mobile.ui.dashboard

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aegis.mobile.ui.theme.AegisBackground
import com.aegis.mobile.ui.theme.AegisBorder
import com.aegis.mobile.ui.theme.AegisCrimson
import com.aegis.mobile.ui.theme.AegisMuted
import com.aegis.mobile.ui.theme.AegisSilver
import com.aegis.mobile.ui.theme.AegisSurface
import com.aegis.mobile.ui.theme.AegisSurfaceRaised

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    modifier: Modifier = Modifier,
    onOpenDeviceSecurity: () -> Unit = {},
    onOpenAppScanner: () -> Unit = {},
    onOpenPermissionAuditor: () -> Unit = {},
    onOpenRiskEngine: () -> Unit = {},
    onOpenNetworkSecurity: () -> Unit = {},
    onOpenPasswordUrl: () -> Unit = {},
    onOpenApkScanner: () -> Unit = {},
    onOpenSecurityHistory: () -> Unit = {},
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(AegisBackground),
    ) {
        val availableWidth = maxWidth
        val isWideLayout = availableWidth >= 600.dp
        val contentWidth = if (availableWidth > 760.dp) 760.dp else availableWidth
        Column(
            modifier = Modifier
                .width(contentWidth)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (maxWidth >= 600.dp) 32.dp else 20.dp)
                .padding(top = 24.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Header()
            ScoreCard(score = state.securityScore, onClick = onOpenRiskEngine)
            DeviceOverview(state.deviceStatus)
            DeviceInspectorShortcut(onClick = onOpenDeviceSecurity)
            SectionHeading("SECURITY TOOLS", "Core checks")
            FeatureGrid(
                isWide = isWideLayout,
                onOpenAppScanner = onOpenAppScanner,
                onOpenPermissionAuditor = onOpenPermissionAuditor,
                onOpenNetworkSecurity = onOpenNetworkSecurity,
                onOpenPasswordUrl = onOpenPasswordUrl,
                onOpenApkScanner = onOpenApkScanner,
                onOpenSecurityHistory = onOpenSecurityHistory
            )
            ScanButton(onClick = onOpenRiskEngine)
            RecentActivity(state.recentActivity)
            Text(
                text = "AEGIS  •  DEFEND EVERY LAYER",
                style = MaterialTheme.typography.labelSmall,
                color = AegisMuted,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
private fun Header() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(AegisSurfaceRaised),
            contentAlignment = Alignment.Center
        ) {
            Text("⬡", color = AegisSilver, fontSize = 30.sp)
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(
                text = "AEGIS",
                style = MaterialTheme.typography.titleLarge,
                color = AegisSilver,
                letterSpacing = 3.sp
            )
            Text(
                text = "DEFEND EVERY LAYER",
                style = MaterialTheme.typography.labelSmall,
                color = AegisMuted
            )
        }
        Spacer(Modifier.weight(1f))
        Text("MOBILE SECURITY", style = MaterialTheme.typography.labelSmall, color = AegisCrimson)
    }
}

@Composable
private fun ScoreCard(score: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = AegisSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, AegisBorder),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("SECURITY SCORE", style = MaterialTheme.typography.labelSmall, color = AegisMuted)
                Spacer(Modifier.height(10.dp))
                Text(score, style = MaterialTheme.typography.titleLarge, color = AegisSilver)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Tap to open Risk Intelligence Engine.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AegisMuted
                )
            }
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(AegisSurfaceRaised),
                contentAlignment = Alignment.Center
            ) {
                Text("›", color = AegisSilver, fontSize = 28.sp, fontWeight = FontWeight.Light)
            }
        }
    }
}

@Composable
private fun DeviceOverview(status: String) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeading("DEVICE SECURITY", "Overview")
        Card(
            colors = CardDefaults.cardColors(containerColor = AegisSurface),
            border = androidx.compose.foundation.BorderStroke(1.dp, AegisBorder),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OverviewLine("Device checks", status)
                OverviewLine("Last scan", "No scans performed")
                OverviewLine("Protection status", "Not assessed")
            }
        }
    }
}

@Composable
private fun DeviceInspectorShortcut(onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = AegisSurfaceRaised),
        border = androidx.compose.foundation.BorderStroke(1.dp, AegisCrimson.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AegisSurface),
                contentAlignment = Alignment.Center
            ) {
                Text("⬡", color = AegisSilver, fontSize = 24.sp)
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("DEVICE SECURITY INSPECTOR", color = AegisSilver, style = MaterialTheme.typography.labelSmall)
                Text(
                    "View device information and protection status",
                    color = AegisMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text("OPEN  ›", color = AegisCrimson, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun OverviewLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = AegisSilver, style = MaterialTheme.typography.bodyMedium)
        Text(
            value,
            color = AegisMuted,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SectionHeading(eyebrow: String, title: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(eyebrow, style = MaterialTheme.typography.labelSmall, color = AegisCrimson)
        Text(title, style = MaterialTheme.typography.titleLarge, color = AegisSilver)
    }
}

@Composable
private fun FeatureGrid(
    isWide: Boolean,
    onOpenAppScanner: () -> Unit,
    onOpenPermissionAuditor: () -> Unit,
    onOpenNetworkSecurity: () -> Unit,
    onOpenPasswordUrl: () -> Unit,
    onOpenApkScanner: () -> Unit,
    onOpenSecurityHistory: () -> Unit
) {
    val features = listOf(
        "APP SCANNER" to "Inspect visible apps",
        "PERMISSION AUDIT" to "Audit sensitive perms",
        "NETWORK SECURITY" to "Analyze connection",
        "PASSWORD SECURITY" to "Check breach & URL",
        "APK & FILE" to "Inspect APKs & files",
        "SECURITY HISTORY" to "View saved scans & PDF"
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        features.chunked(2).forEach { rowFeatures ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                rowFeatures.forEach { (title, status) ->
                    FeatureCard(
                        title = title,
                        status = status,
                        modifier = Modifier.weight(1f),
                        compact = !isWide,
                        onClick = when (title) {
                            "APP SCANNER" -> onOpenAppScanner
                            "PERMISSION AUDIT" -> onOpenPermissionAuditor
                            "NETWORK SECURITY" -> onOpenNetworkSecurity
                            "PASSWORD SECURITY" -> onOpenPasswordUrl
                            "APK & FILE" -> onOpenApkScanner
                            "SECURITY HISTORY" -> onOpenSecurityHistory
                            else -> null
                        }
                    )
                }
                if (rowFeatures.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun FeatureCard(
    title: String,
    status: String,
    modifier: Modifier,
    compact: Boolean,
    onClick: (() -> Unit)?,
) {
    Card(
        modifier = modifier.then(if (onClick == null) Modifier else Modifier.clickable { onClick() }),
        colors = CardDefaults.cardColors(containerColor = AegisSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, AegisBorder),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 104.dp else 116.dp)
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text("◇", color = AegisSilver, fontSize = 20.sp)
            Column {
                Text(
                    title,
                    color = AegisSilver,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(status, color = AegisMuted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ScanButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(58.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = AegisCrimson,
            contentColor = AegisSilver
        )
    ) {
        Text("OPEN RISK INTELLIGENCE", fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}

@Composable
private fun RecentActivity(activity: String) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeading("ACTIVITY", "Recent security activity")
        Surface(
            color = AegisSurface,
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, AegisBorder)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(8.dp).clip(RoundedCornerShape(50)).background(AegisCrimson)
                )
                Spacer(Modifier.width(12.dp))
                Text(activity, color = AegisMuted, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
