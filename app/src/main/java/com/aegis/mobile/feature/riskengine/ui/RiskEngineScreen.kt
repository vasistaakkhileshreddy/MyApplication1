package com.aegis.mobile.feature.riskengine.ui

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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.aegis.mobile.feature.riskengine.model.DeductionSeverity
import com.aegis.mobile.feature.riskengine.model.RiskDeduction
import com.aegis.mobile.feature.riskengine.model.RiskRating
import com.aegis.mobile.feature.riskengine.model.RiskReport
import com.aegis.mobile.feature.riskengine.model.UnassessedCheck
import com.aegis.mobile.feature.riskengine.presentation.RiskEngineUiState
import com.aegis.mobile.ui.theme.AegisBackground
import com.aegis.mobile.ui.theme.AegisBorder
import com.aegis.mobile.ui.theme.AegisCrimson
import com.aegis.mobile.ui.theme.AegisMuted
import com.aegis.mobile.ui.theme.AegisSilver
import com.aegis.mobile.ui.theme.AegisSurface
import com.aegis.mobile.ui.theme.AegisSurfaceRaised

@Composable
fun RiskEngineScreen(
    state: RiskEngineUiState,
    onRefresh: () -> Unit,
    onSaveScan: () -> Unit,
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
                is RiskEngineUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize().weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = AegisCrimson)
                            Text("Evaluating risk intelligence...", color = AegisMuted, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                is RiskEngineUiState.Error -> {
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

                is RiskEngineUiState.Success -> {
                    SuccessContent(
                        report = state.report,
                        onSaveScan = onSaveScan,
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
            Text("RISK INTELLIGENCE", style = MaterialTheme.typography.labelSmall, color = AegisCrimson)
            Text("Engine & Score", style = MaterialTheme.typography.titleLarge, color = AegisSilver)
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
    report: RiskReport,
    onSaveScan: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isSaved by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ScoreOverviewCard(report)
        }

        item {
            Button(
                onClick = {
                    onSaveScan()
                    isSaved = true
                },
                enabled = !isSaved,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AegisCrimson,
                    contentColor = AegisSilver
                )
            ) {
                Text(
                    text = if (isSaved) "SCAN SAVED TO HISTORY ✓" else "SAVE SCAN TO HISTORY",
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }

        if (report.deductions.isNotEmpty()) {
            item {
                Text("SECURITY DEDUCTIONS (${report.deductions.size})", style = MaterialTheme.typography.labelSmall, color = AegisCrimson)
            }
            items(report.deductions) { deduction ->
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

        if (report.unassessedChecks.isNotEmpty()) {
            item {
                Text("UNASSESSED / UNAVAILABLE CHECKS (${report.unassessedChecks.size})", style = MaterialTheme.typography.labelSmall, color = AegisMuted)
            }
            items(report.unassessedChecks) { check ->
                UnassessedCard(check)
            }
        }
    }
}

@Composable
private fun ScoreOverviewCard(report: RiskReport) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AegisSurface),
        border = BorderStroke(1.dp, AegisBorder),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("SECURITY SCORE", style = MaterialTheme.typography.labelSmall, color = AegisMuted)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = report.score?.toString() ?: "Insufficient data",
                        style = MaterialTheme.typography.titleLarge,
                        fontSize = 36.sp,
                        color = if (report.score != null) AegisSilver else AegisCrimson
                    )
                }

                Surface(
                    color = AegisSurfaceRaised,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ratingBorderColor(report.rating))
                ) {
                    Text(
                        text = report.rating.name.replace('_', ' '),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = ratingTextColor(report.rating),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Assessment Coverage", style = MaterialTheme.typography.bodySmall, color = AegisMuted)
                    Text("${report.coveragePercentage}% (${report.assessedWeight}/${report.totalWeight} wt)", style = MaterialTheme.typography.bodySmall, color = AegisSilver)
                }
                LinearProgressIndicator(
                    progress = { report.coveragePercentage / 100f },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = AegisCrimson,
                    trackColor = AegisSurfaceRaised,
                )
                if (report.rating == RiskRating.INSUFFICIENT_DATA) {
                    Text(
                        "Coverage is below 70% threshold. Additional checks are unavailable.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AegisCrimson
                    )
                }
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

            if (deduction.isHeuristic) {
                Text(
                    "Heuristic check (counted at half weight)",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = AegisMuted
                )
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
            Text(check.reason, style = MaterialTheme.typography.bodySmall, color = AegisMuted)
        }
    }
}

@Composable
private fun ratingBorderColor(rating: RiskRating) = when (rating) {
    RiskRating.LOW -> AegisSilver.copy(alpha = 0.5f)
    RiskRating.MEDIUM -> androidx.compose.ui.graphics.Color(0xFFE5A93B)
    RiskRating.HIGH, RiskRating.INSUFFICIENT_DATA -> AegisCrimson
}

@Composable
private fun ratingTextColor(rating: RiskRating) = when (rating) {
    RiskRating.LOW -> AegisSilver
    RiskRating.MEDIUM -> androidx.compose.ui.graphics.Color(0xFFE5A93B)
    RiskRating.HIGH, RiskRating.INSUFFICIENT_DATA -> AegisCrimson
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
