package com.aegis.mobile.feature.appscanner.ui

import androidx.core.graphics.drawable.toBitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aegis.mobile.feature.appscanner.model.AppPermission
import com.aegis.mobile.feature.appscanner.model.FindingSeverity
import com.aegis.mobile.feature.appscanner.model.InstalledApp
import com.aegis.mobile.feature.appscanner.model.PermissionProtection
import com.aegis.mobile.feature.appscanner.model.PermissionStatus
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
fun AppDetailsScreen(
    app: InstalledApp,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxSize().background(AegisBackground)) {
        val availableWidth = maxWidth
        val contentWidth = if (availableWidth > 820.dp) 820.dp else availableWidth
        Column(
            modifier = Modifier
                .width(contentWidth)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (availableWidth >= 600.dp) 32.dp else 18.dp)
                .padding(top = 18.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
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
                    Text("BACK TO APPS")
                }
                Text("AEGIS", color = AegisSilver, letterSpacing = 2.sp)
            }

            Text("APPLICATION DETAILS", color = AegisCrimson, style = MaterialTheme.typography.labelSmall)
            IdentityCard(app)
            SectionHeading("PACKAGE INFORMATION")
            InformationCard(app)
            SectionHeading("PERMISSIONS")
            PermissionInventory(app)
            SectionHeading("SECURITY OBSERVATIONS")
            RiskFindings(app)
        }
    }
}

@Composable
private fun IdentityCard(app: InstalledApp) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AegisSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, AegisBorder),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val bitmap = remember(app.packageName, app.icon) {
                runCatching { app.icon?.toBitmap(width = 120, height = 120)?.asImageBitmap() }.getOrNull()
            }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = "${app.applicationName} icon",
                    modifier = Modifier.size(60.dp).clip(RoundedCornerShape(14.dp))
                )
            } else {
                Box(
                    modifier = Modifier.size(60.dp).clip(RoundedCornerShape(14.dp)).background(AegisSurfaceRaised),
                    contentAlignment = Alignment.Center
                ) {
                    Text(app.applicationName.take(1).uppercase(), color = AegisSilver)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(app.applicationName, color = AegisSilver, style = MaterialTheme.typography.titleLarge)
                Text(app.packageName, color = AegisMuted, style = MaterialTheme.typography.bodySmall)
                Text(
                    if (app.isSystemApplication) "SYSTEM APPLICATION" else "USER INSTALLED",
                    color = AegisCrimson,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String) {
    Text(title, color = AegisCrimson, style = MaterialTheme.typography.labelSmall)
}

@Composable
private fun InformationCard(app: InstalledApp) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AegisSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, AegisBorder),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            DetailLine("Version name", app.versionName ?: "Not reported")
            DetailLine("Version code", app.versionCode.toString())
            DetailLine("Target SDK", app.targetSdkVersion?.takeIf { it > 0 }?.toString() ?: "Unavailable")
            DetailLine(
                "First installed",
                app.firstInstallTime?.let {
                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it))
                } ?: "Unavailable"
            )
            DetailLine(
                "Last updated",
                app.lastUpdateTime?.let {
                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it))
                } ?: "Unavailable"
            )
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, color = AegisMuted, style = MaterialTheme.typography.bodySmall)
        Text(value, color = AegisSilver, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun PermissionInventory(app: InstalledApp) {
    val requested = app.requestedPermissions
    val runtimePermissions = requested.filter { it.protection == PermissionProtection.RUNTIME }
    val grantedRuntimePermissions = runtimePermissions.count { it.status == PermissionStatus.GRANTED }
    val grantedFlags = requested.count { it.status == PermissionStatus.GRANTED }
    val deniedFlags = requested.count { it.status == PermissionStatus.DENIED }
    val notAssessable = requested.count { it.status == PermissionStatus.NOT_ASSESSABLE }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CountCard("Requested permissions", requested.size.toString())
        CountCard("Runtime permissions", runtimePermissions.size.toString())
        CountCard("Granted runtime permissions", grantedRuntimePermissions.toString())
        CountCard("PackageManager reports granted", grantedFlags.toString())
        CountCard("PackageManager reports denied", deniedFlags.toString())
        CountCard("Not assessable", notAssessable.toString())

        if (requested.isEmpty()) {
            NoteCard("No requested permissions were reported by PackageManager.")
        } else {
            requested.forEach { permission ->
                PermissionCard(permission)
            }
        }
        Text(
            "Granted and denied counts include only states reported by PackageManager. Normal permissions can be granted at install time; that does not mean the user explicitly approved them. Runtime consent is not applicable to normal or signature permissions. Special access and unavailable states are not counted as granted or denied.",
            color = AegisMuted,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun CountCard(label: String, value: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AegisSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, AegisBorder),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = AegisSilver)
            Text(value, color = AegisSilver, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun PermissionCard(permission: AppPermission) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AegisSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, AegisBorder),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                permission.name.substringAfterLast('.'),
                color = AegisSilver,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(permission.name, color = AegisMuted, style = MaterialTheme.typography.bodySmall)
            val protectionLabel = when (permission.protection) {
                PermissionProtection.RUNTIME -> "RUNTIME"
                PermissionProtection.NORMAL -> "NORMAL · INSTALL-TIME"
                PermissionProtection.SIGNATURE -> "SIGNATURE-LEVEL"
                PermissionProtection.SPECIAL -> "SPECIAL ACCESS"
                PermissionProtection.UNKNOWN -> "TYPE UNAVAILABLE"
            }
            val statusLabel = when (permission.status) {
                PermissionStatus.GRANTED -> when (permission.protection) {
                    PermissionProtection.NORMAL -> "GRANTED · INSTALL-TIME"
                    else -> "GRANTED · PACKAGEMANAGER"
                }
                PermissionStatus.DENIED -> "DENIED · PACKAGEMANAGER"
                PermissionStatus.NOT_APPLICABLE -> "NOT APPLICABLE"
                PermissionStatus.NOT_ASSESSABLE -> when (permission.protection) {
                    PermissionProtection.SPECIAL -> "NOT ASSESSABLE · SPECIAL ACCESS STATUS IS NOT EXPOSED"
                    else -> "NOT ASSESSABLE · ANDROID DID NOT PROVIDE A RELIABLE STATUS"
                }
            }
            val runtimeConsentLabel = when (permission.runtimeConsentStatus) {
                PermissionStatus.NOT_APPLICABLE -> "RUNTIME CONSENT NOT APPLICABLE"
                PermissionStatus.NOT_ASSESSABLE -> "RUNTIME CONSENT NOT ASSESSABLE"
                else -> null
            }
            val category = permission.sensitiveCategory?.label
            Text(
                listOfNotNull(protectionLabel, statusLabel, runtimeConsentLabel, category).joinToString("  •  "),
                color = if (permission.status == PermissionStatus.DENIED) AegisCrimson else AegisMuted,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun RiskFindings(app: InstalledApp) {
    if (app.riskFindings.isEmpty()) {
        NoteCard("No configured rules were triggered. This is not a malware verdict or a complete safety assessment.")
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            app.riskFindings.forEach { finding ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = AegisSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AegisBorder),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(finding.title, color = AegisSilver, style = MaterialTheme.typography.titleMedium)
                            Text(
                                finding.severity.name,
                                color = if (finding.severity == FindingSeverity.MEDIUM) AegisCrimson else AegisMuted,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Text(finding.reason, color = AegisSilver, style = MaterialTheme.typography.bodySmall)
                        Text("Evidence: ${finding.evidence.joinToString()}", color = AegisMuted, style = MaterialTheme.typography.bodySmall)
                        Text("Confidence: ${finding.confidence}", color = AegisMuted, style = MaterialTheme.typography.bodySmall)
                        Text("Limitations: ${finding.limitations}", color = AegisMuted, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteCard(text: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AegisSurfaceRaised),
        border = androidx.compose.foundation.BorderStroke(1.dp, AegisBorder),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text(
            text,
            modifier = Modifier.fillMaxWidth().padding(15.dp),
            color = AegisMuted,
            style = MaterialTheme.typography.bodySmall
        )
    }
}
