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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aegis.mobile.feature.history.data.ScanHistoryEntity
import com.aegis.mobile.feature.riskengine.model.DeductionSeverity
import com.aegis.mobile.feature.riskengine.model.RiskDeduction
import com.aegis.mobile.feature.riskengine.model.UnassessedCheck
import com.aegis.mobile.ui.theme.AegisBackground
import com.aegis.mobile.ui.theme.AegisBorder
import com.aegis.mobile.ui.theme.AegisCrimson
import com.aegis.mobile.ui.theme.AegisMuted
import com.aegis.mobile.ui.theme.AegisSilver
import com.aegis.mobile.ui.theme.AegisSurface
import com.aegis.mobile.ui.theme.AegisSurfaceRaised

@Composable
fun SecurityHistoryDetailsScreen(
    scan: ScanHistoryEntity,
    onBack: () -> Unit,
    onExportPdf: (ScanHistoryEntity) -> Unit,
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
            Header(onBack = onBack, date = scan.formattedDateTime)

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    OverviewCard(scan)
                }

                item {
                    Button(
                        onClick = { onExportPdf(scan) },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AegisCrimson,
                            contentColor = AegisSilver
                        )
                    ) {
                        Text("EXPORT PDF REPORT", fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    }
                }

                val deductions = scan.getDeductionsList()
                if (deductions.isNotEmpty()) {
                    item {
                        Text("SECURITY DEDUCTIONS (${deductions.size})", style = MaterialTheme.typography.labelSmall, color = AegisCrimson)
                    }
                    items(deductions) { deduction ->
                        DeductionCard(deduction)
                    }
                } else {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = AegisSurface),
                            border = BorderStroke(1.dp, AegisBorder),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("🛡", fontSize = 28.sp)
                                Text("No Deductions Found", style = MaterialTheme.typography.titleMedium, color = AegisSilver)
                                Text("All evaluated checks passed successfully.", style = MaterialTheme.typography.bodySmall, color = AegisMuted)
                            }
                        }
                    }
                }

                val unassessed = scan.getUnassessedChecksList()
                if (unassessed.isNotEmpty()) {
                    item {
                        Text("UNASSESSED CHECKS (${unassessed.size})", style = MaterialTheme.typography.labelSmall, color = AegisMuted)
                    }
                    items(unassessed) { check ->
                        UnassessedCard(check)
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(onBack: () -> Unit, date: String) {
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
            Text("SAVED SCAN DETAILS", style = MaterialTheme.typography.labelSmall, color = AegisCrimson)
            Text(date, style = MaterialTheme.typography.titleLarge, color = AegisSilver)
        }
    }
}

@Composable
private fun OverviewCard(scan: ScanHistoryEntity) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AegisSurface),
        border = BorderStroke(1.dp, AegisBorder),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("SECURITY SCORE", style = MaterialTheme.typography.labelSmall, color = AegisMuted)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = scan.score?.toString() ?: "Insufficient data",
                        style = MaterialTheme.typography.titleLarge,
                        fontSize = 32.sp,
                        color = if (scan.score != null) AegisSilver else AegisCrimson
                    )
                }

                Surface(
                    color = AegisSurfaceRaised,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ratingBorderColor(scan.rating))
                ) {
                    Text(
                        text = scan.rating.replace('_', ' '),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = ratingTextColor(scan.rating),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Assessment Coverage", style = MaterialTheme.typography.bodySmall, color = AegisMuted)
                Text("${scan.coveragePercentage}%", style = MaterialTheme.typography.bodySmall, color = AegisSilver)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Device Info", style = MaterialTheme.typography.bodySmall, color = AegisMuted)
                Text("${scan.deviceModel} (Android ${scan.androidVersion})", style = MaterialTheme.typography.bodySmall, color = AegisSilver)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Scoring Rules Version", style = MaterialTheme.typography.bodySmall, color = AegisMuted)
                Text("v${scan.scoringRulesVersion}", style = MaterialTheme.typography.bodySmall, color = AegisSilver)
            }
        }
    }
}

@Composable
private fun DeductionCard(deduction: RiskDeduction) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AegisSurface),
        border = BorderStroke(1.dp, AegisBorder),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(deduction.title, style = MaterialTheme.typography.titleMedium, color = AegisSilver, modifier = Modifier.weight(1f))
                Surface(
                    color = AegisSurfaceRaised,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, severityBorderColor(deduction.severity))
                ) {
                    Text(
                        "-${deduction.pointsDeducted} pts (${deduction.severity.name})",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = severityTextColor(deduction.severity)
                    )
                }
            }

            Text(
                text = if (deduction.isHeuristic) "Evidence Type: Heuristic Check (Half Weight)" else "Evidence Type: Verified Finding",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.sp,
                color = AegisCrimson
            )

            Text(deduction.reason, style = MaterialTheme.typography.bodySmall, color = AegisMuted)

            Surface(
                color = AegisSurfaceRaised,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, AegisBorder)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text("RECOMMENDATION", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = AegisCrimson)
                    Text(deduction.recommendation, style = MaterialTheme.typography.bodySmall, color = AegisSilver)
                }
            }
        }
    }
}

@Composable
private fun UnassessedCard(check: UnassessedCheck) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AegisSurface),
        border = BorderStroke(1.dp, AegisBorder),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(check.checkName, style = MaterialTheme.typography.labelSmall, color = AegisSilver)
            Text("Evidence Type: Unavailable", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = AegisMuted)
            Text(check.reason, style = MaterialTheme.typography.bodySmall, color = AegisMuted)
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

@Composable
private fun severityBorderColor(severity: DeductionSeverity) = when (severity) {
    DeductionSeverity.HIGH -> AegisCrimson
    DeductionSeverity.MEDIUM -> androidx.compose.ui.graphics.Color(0xFFE5A93B)
    DeductionSeverity.LOW -> AegisSilver.copy(alpha = 0.5f)
}

@Composable
private fun severityTextColor(severity: DeductionSeverity) = when (severity) {
    DeductionSeverity.HIGH -> AegisCrimson
    DeductionSeverity.MEDIUM -> androidx.compose.ui.graphics.Color(0xFFE5A93B)
    DeductionSeverity.LOW -> AegisSilver
}
