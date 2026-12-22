package com.aegis.mobile.feature.apkfilescanner.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aegis.mobile.feature.apkfilescanner.model.ApkAnalysisReport
import com.aegis.mobile.feature.apkfilescanner.model.FileInspectionReport
import com.aegis.mobile.feature.apkfilescanner.presentation.ApkFileUiState
import com.aegis.mobile.feature.apkfilescanner.presentation.ApkFileViewModel
import com.aegis.mobile.ui.theme.AegisBackground
import com.aegis.mobile.ui.theme.AegisBorder
import com.aegis.mobile.ui.theme.AegisCrimson
import com.aegis.mobile.ui.theme.AegisMuted
import com.aegis.mobile.ui.theme.AegisSilver
import com.aegis.mobile.ui.theme.AegisSurface
import com.aegis.mobile.ui.theme.AegisSurfaceRaised

@Composable
fun ApkFileScannerScreen(
    viewModel: ApkFileViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectDocument(uri, context)
        }
    }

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
            Header(onBack = onBack)

            Button(
                onClick = { filePickerLauncher.launch(arrayOf("*/*")) },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AegisCrimson)
            ) {
                Text("PICK FILE WITH STORAGE ACCESS FRAMEWORK", fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp, color = AegisSilver)
            }

            when (val state = uiState) {
                is ApkFileUiState.Idle -> {
                    Box(
                        modifier = Modifier.fillMaxSize().weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Text("📁", fontSize = 36.sp)
                            Text("No File Selected", style = MaterialTheme.typography.titleMedium, color = AegisSilver)
                            Text(
                                "Pick any file (documents, images, APKs) to inspect its SHA-256 hash, header bytes, extension flags, and package contents securely off the main thread.",
                                style = MaterialTheme.typography.bodySmall,
                                color = AegisMuted,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }

                is ApkFileUiState.Scanning -> {
                    Box(
                        modifier = Modifier.fillMaxSize().weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = AegisCrimson)
                            Text("Reading file in chunks & analyzing...", color = AegisMuted, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                is ApkFileUiState.Error -> {
                    Box(
                        modifier = Modifier.fillMaxSize().weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(state.message, color = AegisCrimson, style = MaterialTheme.typography.bodyLarge)
                    }
                }

                is ApkFileUiState.Success -> {
                    SuccessContent(
                        fileReport = state.fileReport,
                        apkReport = state.apkReport,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun Header(onBack: () -> Unit) {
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
            Text("APK & FILE SECURITY", style = MaterialTheme.typography.labelSmall, color = AegisCrimson)
            Text("Scanner", style = MaterialTheme.typography.titleLarge, color = AegisSilver)
        }
    }
}

@Composable
private fun SuccessContent(
    fileReport: FileInspectionReport,
    apkReport: ApkAnalysisReport?,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            FileSummaryCard(fileReport)
        }

        if (fileReport.flags.isNotEmpty()) {
            item {
                Text("FILE ANOMALIES & FLAGS (${fileReport.flags.size})", style = MaterialTheme.typography.labelSmall, color = AegisCrimson)
            }
            items(fileReport.flags) { flag ->
                FlagCard(flag)
            }
        }

        if (apkReport != null) {
            item {
                Text("APK ARCHIVE ANALYSIS", style = MaterialTheme.typography.labelSmall, color = AegisCrimson)
            }
            item {
                ApkDetailsCard(apkReport)
            }
        }
    }
}

@Composable
private fun FileSummaryCard(report: FileInspectionReport) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AegisSurface),
        border = BorderStroke(1.dp, AegisBorder),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("FILE INSPECTION SUMMARY", style = MaterialTheme.typography.labelSmall, color = AegisMuted)

            InfoRow(label = "File Name", value = report.fileName)
            InfoRow(label = "File Size", value = "${report.fileSize} bytes (${report.fileSize / 1024} KB)")
            InfoRow(label = "Reported Type", value = report.reportedType)
            InfoRow(label = "Header Magic Type", value = report.detectedHeaderType)

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("SHA-256 Hash", style = MaterialTheme.typography.labelSmall, color = AegisMuted)
                Text(
                    text = report.sha256,
                    style = MaterialTheme.typography.bodySmall,
                    color = AegisSilver,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun FlagCard(flag: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AegisSurface),
        border = BorderStroke(1.dp, AegisCrimson.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("⚠", color = AegisCrimson, fontSize = 18.sp)
            Spacer(Modifier.width(12.dp))
            Text(flag, style = MaterialTheme.typography.bodySmall, color = AegisSilver, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ApkDetailsCard(apk: ApkAnalysisReport) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AegisSurface),
        border = BorderStroke(1.dp, AegisBorder),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("APK PACKAGE INFO", style = MaterialTheme.typography.labelSmall, color = AegisCrimson)

            InfoRow(label = "Package Name", value = apk.packageName)
            InfoRow(label = "Version", value = "${apk.versionName ?: "Unknown"} (Code: ${apk.versionCode})")
            InfoRow(label = "Target SDK", value = apk.targetSdkVersion?.toString() ?: "Unknown")
            InfoRow(label = "Requested Permissions", value = "${apk.requestedPermissions.size} permission(s)")
            InfoRow(label = "Installed Comparison", value = apk.installedComparisonStatus)

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Signing Certificate SHA-256", style = MaterialTheme.typography.labelSmall, color = AegisMuted)
                Text(
                    text = apk.signingCertSha256,
                    style = MaterialTheme.typography.bodySmall,
                    color = AegisSilver,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = AegisMuted)
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            color = AegisSilver,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
}
