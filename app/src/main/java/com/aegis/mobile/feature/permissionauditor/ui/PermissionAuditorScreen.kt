package com.aegis.mobile.feature.permissionauditor.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.aegis.mobile.feature.appscanner.model.PermissionCategory
import com.aegis.mobile.feature.appscanner.model.PermissionStatus
import com.aegis.mobile.feature.permissionauditor.model.AppPermissionAuditItem
import com.aegis.mobile.feature.permissionauditor.model.AuditorFindingSeverity
import com.aegis.mobile.feature.permissionauditor.model.CategoryAuditStat
import com.aegis.mobile.feature.permissionauditor.model.PermissionAuditorFinding
import com.aegis.mobile.feature.permissionauditor.model.PermissionAuditorSummary
import com.aegis.mobile.feature.permissionauditor.presentation.PermissionAuditorUiState
import com.aegis.mobile.ui.theme.AegisBackground
import com.aegis.mobile.ui.theme.AegisBorder
import com.aegis.mobile.ui.theme.AegisCrimson
import com.aegis.mobile.ui.theme.AegisMuted
import com.aegis.mobile.ui.theme.AegisSilver
import com.aegis.mobile.ui.theme.AegisSurface
import com.aegis.mobile.ui.theme.AegisSurfaceRaised

@Composable
fun PermissionAuditorScreen(
    state: PermissionAuditorUiState,
    onRefresh: () -> Unit,
    onCategorySelected: (PermissionCategory?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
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
                is PermissionAuditorUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize().weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = AegisCrimson)
                            Text("Auditing device permissions...", color = AegisMuted, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                is PermissionAuditorUiState.Error -> {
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

                is PermissionAuditorUiState.Success -> {
                    SuccessContent(
                        state = state,
                        onCategorySelected = onCategorySelected,
                        onSearchQueryChange = onSearchQueryChange,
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
            Text("PERMISSION & PRIVACY", style = MaterialTheme.typography.labelSmall, color = AegisCrimson)
            Text("Auditor", style = MaterialTheme.typography.titleLarge, color = AegisSilver)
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
    state: PermissionAuditorUiState.Success,
    onCategorySelected: (PermissionCategory?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SummaryCard(state.summary)
        }

        item {
            CategoryFilterRow(
                categoryStats = state.categoryStats,
                selectedCategory = state.selectedCategory,
                onCategorySelected = onCategorySelected
            )
        }

        item {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search apps or package name...", color = AegisMuted) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AegisCrimson,
                    unfocusedBorderColor = AegisBorder,
                    focusedTextColor = AegisSilver,
                    unfocusedTextColor = AegisSilver,
                    cursorColor = AegisCrimson,
                    focusedContainerColor = AegisSurface,
                    unfocusedContainerColor = AegisSurface
                )
            )
        }

        if (state.findings.isNotEmpty()) {
            item {
                Text("PRIVACY FINDINGS & RULES", style = MaterialTheme.typography.labelSmall, color = AegisCrimson)
            }
            items(state.findings) { finding ->
                FindingCard(finding)
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("APPLICATIONS (${state.filteredApplications.size})", style = MaterialTheme.typography.labelSmall, color = AegisCrimson)
                Text("Requested / Granted", style = MaterialTheme.typography.labelSmall, color = AegisMuted)
            }
        }

        items(state.filteredApplications, key = { it.packageName }) { app ->
            AppPermissionCard(
                app = app,
                onOpenSettings = {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", app.packageName, null)
                    }
                    runCatching { context.startActivity(intent) }
                }
            )
        }
    }
}

@Composable
private fun SummaryCard(summary: PermissionAuditorSummary) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AegisSurface),
        border = BorderStroke(1.dp, AegisBorder),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SummaryMetricItem(label = "Total Apps", value = summary.totalApps.toString())
                SummaryMetricItem(label = "Sensitive Apps", value = summary.appsWithSensitivePermissions.toString())
                SummaryMetricItem(label = "Granted Perms", value = summary.totalGrantedSensitive.toString())
            }
            if (summary.totalFindings > 0) {
                Surface(
                    color = AegisSurfaceRaised,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AegisCrimson.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("⚠", color = AegisCrimson, fontSize = 16.sp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "${summary.totalFindings} privacy risk rule(s) identified.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AegisSilver
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = AegisMuted)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, color = AegisSilver)
    }
}

@Composable
private fun CategoryFilterRow(
    categoryStats: List<CategoryAuditStat>,
    selectedCategory: PermissionCategory?,
    onCategorySelected: (PermissionCategory?) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            FilterChip(
                label = "All",
                selected = selectedCategory == null,
                onClick = { onCategorySelected(null) }
            )
        }
        items(categoryStats) { stat ->
            FilterChip(
                label = "${stat.label} (${stat.grantedAppsCount}/${stat.requestingAppsCount})",
                selected = selectedCategory == stat.category,
                onClick = { onCategorySelected(stat.category) }
            )
        }
    }
}

@Composable
private fun FilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        color = if (selected) AegisCrimson else AegisSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (selected) AegisCrimson else AegisBorder)
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = if (selected) AegisSilver else AegisMuted
        )
    }
}

@Composable
private fun FindingCard(finding: PermissionAuditorFinding) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AegisSurface),
        border = BorderStroke(1.dp, AegisBorder),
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
                Text(finding.title, style = MaterialTheme.typography.labelSmall, color = AegisSilver)
                Surface(
                    color = AegisSurfaceRaised,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, AegisCrimson.copy(alpha = 0.5f))
                ) {
                    Text(
                        finding.severity.name,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = AegisCrimson
                    )
                }
            }
            Text(finding.reason, style = MaterialTheme.typography.bodySmall, color = AegisMuted)
            Text("Recommendation: ${finding.recommendation}", style = MaterialTheme.typography.bodySmall, color = AegisSilver)
            if (finding.affectedAppNames.isNotEmpty()) {
                Text(
                    "Affected apps: ${finding.affectedAppNames.take(4).joinToString(", ")}${if (finding.affectedAppNames.size > 4) " (+${finding.affectedAppNames.size - 4} more)" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AegisMuted,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun AppPermissionCard(
    app: AppPermissionAuditItem,
    onOpenSettings: () -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
        colors = CardDefaults.cardColors(containerColor = AegisSurface),
        border = BorderStroke(1.dp, AegisBorder),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val iconDrawable = app.icon
                if (iconDrawable != null) {
                    val bitmap = runCatching { iconDrawable.toBitmap(width = 96, height = 96).asImageBitmap() }.getOrNull()
                    if (bitmap != null) {
                        androidx.compose.foundation.Image(
                            bitmap = bitmap,
                            contentDescription = null,
                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))
                        )
                    } else {
                        AppFallbackIcon()
                    }
                } else {
                    AppFallbackIcon()
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = app.applicationName,
                            style = MaterialTheme.typography.titleMedium,
                            color = AegisSilver,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (app.isSystemApplication) {
                            Surface(
                                color = AegisSurfaceRaised,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    "SYS",
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    color = AegisMuted
                                )
                            }
                        }
                    }
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = AegisMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${app.grantedSensitiveCount} / ${app.requestedSensitiveCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (app.grantedSensitiveCount > 0) AegisCrimson else AegisSilver
                    )
                    Text(
                        text = if (expanded) "LESS ▴" else "DETAILS ▾",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = AegisMuted
                    )
                }
            }

            if (expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AegisSurfaceRaised)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("SENSITIVE PERMISSIONS BREAKDOWN", style = MaterialTheme.typography.labelSmall, color = AegisCrimson)
                    if (app.sensitivePermissions.isEmpty()) {
                        Text("No sensitive permissions requested.", style = MaterialTheme.typography.bodySmall, color = AegisMuted)
                    } else {
                        app.sensitivePermissions.forEach { perm ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(perm.name.substringAfterLast('.'), style = MaterialTheme.typography.bodySmall, color = AegisSilver)
                                    Text(perm.category?.label ?: "Other", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = AegisMuted)
                                }
                                Surface(
                                    color = if (perm.isGranted) AegisCrimson.copy(alpha = 0.2f) else AegisSurface,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, if (perm.isGranted) AegisCrimson else AegisBorder)
                                ) {
                                    Text(
                                        text = if (perm.isGranted) "GRANTED" else "DENIED",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        color = if (perm.isGranted) AegisCrimson else AegisMuted
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Button(
                        onClick = onOpenSettings,
                        modifier = Modifier.fillMaxWidth().height(42.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AegisCrimson)
                    ) {
                        Text("OPEN APP SETTINGS", style = MaterialTheme.typography.labelSmall, color = AegisSilver)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppFallbackIcon() {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(AegisSurfaceRaised),
        contentAlignment = Alignment.Center
    ) {
        Text("◇", color = AegisSilver, fontSize = 18.sp)
    }
}
