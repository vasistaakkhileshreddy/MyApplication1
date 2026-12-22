package com.aegis.mobile.feature.history.ui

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aegis.mobile.feature.history.data.ScanHistoryEntity
import com.aegis.mobile.feature.history.presentation.SecurityHistoryUiState
import com.aegis.mobile.ui.theme.AegisBackground
import com.aegis.mobile.ui.theme.AegisBorder
import com.aegis.mobile.ui.theme.AegisCrimson
import com.aegis.mobile.ui.theme.AegisMuted
import com.aegis.mobile.ui.theme.AegisSilver
import com.aegis.mobile.ui.theme.AegisSurface
import com.aegis.mobile.ui.theme.AegisSurfaceRaised

@Composable
fun SecurityHistoryScreen(
    state: SecurityHistoryUiState,
    onBack: () -> Unit,
    onOpenDetails: (ScanHistoryEntity) -> Unit,
    onDeleteScan: (Long) -> Unit,
    onDeleteAllScans: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDeleteAllDialog by remember { mutableStateOf(false) }
    var scanToDelete by remember { mutableStateOf<ScanHistoryEntity?>(null) }

    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            title = { Text("Delete All History?", color = AegisSilver) },
            text = { Text("Are you sure you want to delete all saved scan history records? This action cannot be undone.", color = AegisMuted) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAllScans()
                        showDeleteAllDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AegisCrimson)
                ) {
                    Text("DELETE ALL", color = AegisSilver)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllDialog = false }) {
                    Text("CANCEL", color = AegisMuted)
                }
            },
            containerColor = AegisSurface,
            titleContentColor = AegisSilver,
            textContentColor = AegisMuted
        )
    }

    scanToDelete?.let { scan ->
        AlertDialog(
            onDismissRequest = { scanToDelete = null },
            title = { Text("Delete Scan Record?", color = AegisSilver) },
            text = { Text("Delete scan from ${scan.formattedDateTime}?", color = AegisMuted) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteScan(scan.id)
                        scanToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AegisCrimson)
                ) {
                    Text("DELETE", color = AegisSilver)
                }
            },
            dismissButton = {
                TextButton(onClick = { scanToDelete = null }) {
                    Text("CANCEL", color = AegisMuted)
                }
            },
            containerColor = AegisSurface,
            titleContentColor = AegisSilver,
            textContentColor = AegisMuted
        )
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
            Header(
                onBack = onBack,
                onDeleteAll = { showDeleteAllDialog = true },
                hasScans = (state as? SecurityHistoryUiState.Success)?.scans?.isNotEmpty() == true
            )

            when (state) {
                is SecurityHistoryUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize().weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = AegisCrimson)
                    }
                }

                is SecurityHistoryUiState.Error -> {
                    Box(
                        modifier = Modifier.fillMaxSize().weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(state.message, color = AegisCrimson, style = MaterialTheme.typography.bodyLarge)
                    }
                }

                is SecurityHistoryUiState.Success -> {
                    if (state.scans.isEmpty()) {
                        EmptyState(modifier = Modifier.weight(1f))
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.scans, key = { it.id }) { scan ->
                                ScanHistoryCard(
                                    scan = scan,
                                    onClick = { onOpenDetails(scan) },
                                    onDelete = { scanToDelete = scan }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(onBack: () -> Unit, onDeleteAll: () -> Unit, hasScans: Boolean) {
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
            Text("SECURITY HISTORY", style = MaterialTheme.typography.labelSmall, color = AegisCrimson)
            Text("Saved Scans", style = MaterialTheme.typography.titleLarge, color = AegisSilver)
        }
        if (hasScans) {
            Surface(
                modifier = Modifier.clickable(onClick = onDeleteAll),
                color = AegisSurfaceRaised,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AegisCrimson.copy(alpha = 0.5f))
            ) {
                Box(modifier = Modifier.height(40.dp).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                    Text("CLEAR ALL", color = AegisCrimson, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = AegisSurface),
            border = BorderStroke(1.dp, AegisBorder),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("📋", fontSize = 36.sp)
                Text("No Saved Scans", style = MaterialTheme.typography.titleMedium, color = AegisSilver)
                Text("Run a risk evaluation and tap 'Save Scan' to record history.", style = MaterialTheme.typography.bodySmall, color = AegisMuted)
            }
        }
    }
}

@Composable
private fun ScanHistoryCard(
    scan: ScanHistoryEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = AegisSurface),
        border = BorderStroke(1.dp, AegisBorder),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = scan.formattedDateTime,
                        style = MaterialTheme.typography.titleMedium,
                        color = AegisSilver,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = AegisSurfaceRaised,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, AegisBorder)
                    ) {
                        Text(
                            text = "v${scan.scoringRulesVersion}",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = AegisMuted
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = scan.score?.let { "Score: $it / 100" } ?: "Insufficient data",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (scan.score != null) AegisSilver else AegisCrimson
                    )
                    Text(
                        text = "•  Coverage: ${scan.coveragePercentage}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = AegisMuted
                    )
                }

                Text(
                    text = "${scan.deviceModel} (Android ${scan.androidVersion})",
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    color = AegisMuted
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = AegisSurfaceRaised,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, ratingBorderColor(scan.rating))
                ) {
                    Text(
                        text = scan.rating.replace('_', ' '),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        color = ratingTextColor(scan.rating),
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AegisSurfaceRaised)
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) {
                    Text("✕", color = AegisMuted, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun ratingBorderColor(rating: String) = when (rating) {
    "LOW" -> AegisSilver.copy(alpha = 0.5f)
    "MEDIUM" -> androidx.compose.ui.graphics.Color(0xFFE5A93B)
    else -> AegisCrimson
}

@Composable
private fun ratingTextColor(rating: String) = when (rating) {
    "LOW" -> AegisSilver
    "MEDIUM" -> androidx.compose.ui.graphics.Color(0xFFE5A93B)
    else -> AegisCrimson
}
