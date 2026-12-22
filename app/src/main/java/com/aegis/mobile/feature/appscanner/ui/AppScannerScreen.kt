package com.aegis.mobile.feature.appscanner.ui

import androidx.core.graphics.drawable.toBitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aegis.mobile.feature.appscanner.model.AppInventorySnapshot
import com.aegis.mobile.feature.appscanner.model.FindingSeverity
import com.aegis.mobile.feature.appscanner.model.InstalledApp
import com.aegis.mobile.feature.appscanner.presentation.AppScannerUiState
import com.aegis.mobile.ui.theme.AegisBackground
import com.aegis.mobile.ui.theme.AegisBorder
import com.aegis.mobile.ui.theme.AegisCrimson
import com.aegis.mobile.ui.theme.AegisMuted
import com.aegis.mobile.ui.theme.AegisSilver
import com.aegis.mobile.ui.theme.AegisSurface
import com.aegis.mobile.ui.theme.AegisSurfaceRaised

enum class AppInventoryFilter(val label: String) {
    ALL("All visible"),
    USER("User installed"),
    SYSTEM("System"),
    SENSITIVE("Sensitive permissions")
}

@Composable
fun AppScannerScreen(
    state: AppScannerUiState,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedFilter: AppInventoryFilter,
    onFilterChange: (AppInventoryFilter) -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    onOpenDetails: (InstalledApp) -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(Unit) {
        if (state is AppScannerUiState.Loading) onRefresh()
    }

    BoxWithConstraints(modifier.fillMaxSize().background(AegisBackground)) {
        val availableWidth = maxWidth
        val contentWidth = if (availableWidth > 820.dp) 820.dp else availableWidth
        Column(
            modifier = Modifier
                .width(contentWidth)
                .align(Alignment.TopCenter)
                .padding(horizontal = if (availableWidth >= 600.dp) 32.dp else 16.dp)
                .padding(top = 18.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ScannerHeader(
                isLoading = state is AppScannerUiState.Loading,
                onBack = onBack,
                onRefresh = onRefresh
            )
            Text(
                "APPLICATION INTELLIGENCE",
                style = MaterialTheme.typography.labelSmall,
                color = AegisCrimson
            )
            Text(
                "Visible applications",
                style = MaterialTheme.typography.headlineMedium,
                color = AegisSilver
            )
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Search name or package") },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AegisCrimson,
                    unfocusedBorderColor = AegisBorder,
                    focusedTextColor = AegisSilver,
                    unfocusedTextColor = AegisSilver,
                    focusedLabelColor = AegisCrimson,
                    unfocusedLabelColor = AegisMuted,
                    cursorColor = AegisCrimson
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppInventoryFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { onFilterChange(filter) },
                        label = { Text(filter.label) }
                    )
                }
            }

            when (state) {
                AppScannerUiState.Loading -> LoadingState(Modifier.weight(1f))
                AppScannerUiState.Error -> ErrorState(onRefresh, Modifier.weight(1f))
                is AppScannerUiState.Success -> {
                    InventoryResults(
                        inventory = state.inventory,
                        searchQuery = searchQuery,
                        selectedFilter = selectedFilter,
                        onOpenDetails = onOpenDetails,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ScannerHeader(isLoading: Boolean, onBack: () -> Unit, onRefresh: () -> Unit) {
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
        Text("AEGIS", color = AegisSilver, letterSpacing = 2.sp)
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
            Text(if (isLoading) "SCANNING" else "REFRESH")
        }
    }
}

@Composable
private fun InventoryResults(
    inventory: AppInventorySnapshot,
    searchQuery: String,
    selectedFilter: AppInventoryFilter,
    onOpenDetails: (InstalledApp) -> Unit,
    modifier: Modifier,
) {
    val filteredApps = remember(inventory.applications, searchQuery, selectedFilter) {
        inventory.applications.filter { app ->
            val matchesQuery = searchQuery.isBlank() ||
                app.applicationName.contains(searchQuery, ignoreCase = true) ||
                app.packageName.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (selectedFilter) {
                AppInventoryFilter.ALL -> true
                AppInventoryFilter.USER -> !app.isSystemApplication
                AppInventoryFilter.SYSTEM -> app.isSystemApplication
                AppInventoryFilter.SENSITIVE ->
                    app.requestedPermissions.any { it.sensitiveCategory != null }
            }
            matchesQuery && matchesFilter
        }
    }

    Text(
        "Showing ${filteredApps.size} of ${inventory.applications.size} visible apps",
        style = MaterialTheme.typography.titleMedium,
        color = AegisSilver
    )
    CoverageNotice()
    if (filteredApps.isEmpty()) {
        EmptyState(
            hasAnyApps = inventory.applications.isNotEmpty(),
            modifier = modifier.fillMaxSize()
        )
    } else {
        LazyColumn(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filteredApps, key = { it.packageName }) { app ->
                AppCard(app = app, onClick = { onOpenDetails(app) })
            }
        }
    }
}

@Composable
private fun CoverageNotice() {
    Card(
        colors = CardDefaults.cardColors(containerColor = AegisSurfaceRaised),
        border = androidx.compose.foundation.BorderStroke(1.dp, AegisBorder),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text(
            "Android limits which installed packages ordinary apps can see. Hidden applications may not appear; this is not a complete device-wide list. REVIEW means a configured rule matched, not that an app is malware.",
            modifier = Modifier.padding(13.dp),
            color = AegisMuted,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun AppCard(app: InstalledApp, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = AegisSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, AegisBorder),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ApplicationIcon(app, Modifier.size(48.dp))
            Spacer(Modifier.width(13.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    app.applicationName,
                    style = MaterialTheme.typography.titleMedium,
                    color = AegisSilver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = AegisMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val type = if (app.isSystemApplication) "SYSTEM" else "USER INSTALLED"
                Text(
                    "$type  •  ${app.requestedPermissions.count { it.sensitiveCategory != null }} sensitive permission(s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = AegisCrimson
                )
            }
            val topSeverity = app.riskFindings.maxOfOrNull { it.severity.ordinal }
            if (topSeverity != null) {
                Text(
                    if (topSeverity >= FindingSeverity.MEDIUM.ordinal) "REVIEW" else "INFO",
                    color = if (topSeverity >= FindingSeverity.MEDIUM.ordinal) AegisCrimson else AegisMuted,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun ApplicationIcon(app: InstalledApp, modifier: Modifier = Modifier) {
    val bitmap = remember(app.packageName, app.icon) {
        runCatching { app.icon?.toBitmap(width = 96, height = 96)?.asImageBitmap() }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = "${app.applicationName} icon",
            modifier = modifier.clip(RoundedCornerShape(12.dp))
        )
    } else {
        Box(
            modifier = modifier.clip(RoundedCornerShape(12.dp)).background(AegisSurfaceRaised),
            contentAlignment = Alignment.Center
        ) {
            Text(app.applicationName.take(1).uppercase(), color = AegisSilver)
        }
    }
}

@Composable
private fun LoadingState(modifier: Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(color = AegisCrimson)
        Spacer(Modifier.height(14.dp))
        Text("Reading visible application information…", color = AegisMuted)
    }
}

@Composable
private fun ErrorState(onRefresh: () -> Unit, modifier: Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Application inventory unavailable", color = AegisSilver, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text("Android did not provide the visible application list. Try refreshing.", color = AegisMuted)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRefresh, colors = ButtonDefaults.buttonColors(containerColor = AegisCrimson)) {
            Text("TRY AGAIN", color = AegisSilver)
        }
    }
}

@Composable
private fun EmptyState(hasAnyApps: Boolean, modifier: Modifier) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            if (hasAnyApps) "No visible applications match this search or filter."
            else "Android returned no applications visible to AEGIS.",
            color = AegisMuted
        )
    }
}
