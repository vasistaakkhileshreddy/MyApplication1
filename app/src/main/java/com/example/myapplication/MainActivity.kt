package com.aegis.mobile

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.aegis.mobile.feature.apkfilescanner.presentation.ApkFileViewModel
import com.aegis.mobile.feature.apkfilescanner.ui.ApkFileScannerScreen
import com.aegis.mobile.feature.appscanner.data.PackageManagerAppInventoryRepository
import com.aegis.mobile.feature.appscanner.presentation.AppScannerUiState
import com.aegis.mobile.feature.appscanner.presentation.AppScannerViewModel
import com.aegis.mobile.feature.appscanner.presentation.AppScannerViewModelFactory
import com.aegis.mobile.feature.appscanner.ui.AppDetailsScreen
import com.aegis.mobile.feature.appscanner.ui.AppInventoryFilter
import com.aegis.mobile.feature.appscanner.ui.AppScannerScreen
import com.aegis.mobile.feature.devicesecurity.AndroidDeviceSecurityRepository
import com.aegis.mobile.feature.devicesecurity.DeviceSecurityScreen
import com.aegis.mobile.feature.devicesecurity.DeviceSecurityUiState
import com.aegis.mobile.feature.devicesecurity.DeviceSecurityViewModel
import com.aegis.mobile.feature.devicesecurity.DeviceSecurityViewModelFactory
import com.aegis.mobile.feature.history.data.AegisDatabase
import com.aegis.mobile.feature.history.data.ScanHistoryEntity
import com.aegis.mobile.feature.history.data.ScanHistoryRepository
import com.aegis.mobile.feature.history.presentation.SecurityHistoryUiState
import com.aegis.mobile.feature.history.presentation.SecurityHistoryViewModel
import com.aegis.mobile.feature.history.presentation.SecurityHistoryViewModelFactory
import com.aegis.mobile.feature.history.ui.SecurityHistoryDetailsScreen
import com.aegis.mobile.feature.history.ui.SecurityHistoryScreen
import com.aegis.mobile.feature.networksecurity.data.ConnectivityNetworkSecurityRepository
import com.aegis.mobile.feature.networksecurity.presentation.NetworkSecurityViewModel
import com.aegis.mobile.feature.networksecurity.presentation.NetworkSecurityViewModelFactory
import com.aegis.mobile.feature.networksecurity.ui.NetworkSecurityScreen
import com.aegis.mobile.feature.passwordurl.presentation.PasswordUrlViewModel
import com.aegis.mobile.feature.passwordurl.ui.PasswordUrlScreen
import com.aegis.mobile.feature.permissionauditor.presentation.PermissionAuditorViewModel
import com.aegis.mobile.feature.permissionauditor.presentation.PermissionAuditorViewModelFactory
import com.aegis.mobile.feature.permissionauditor.ui.PermissionAuditorScreen
import com.aegis.mobile.feature.riskengine.presentation.RiskEngineUiState
import com.aegis.mobile.feature.riskengine.presentation.RiskEngineViewModel
import com.aegis.mobile.feature.riskengine.presentation.RiskEngineViewModelFactory
import com.aegis.mobile.feature.riskengine.ui.RiskEngineScreen
import com.aegis.mobile.ui.dashboard.DashboardScreen
import com.aegis.mobile.ui.dashboard.DashboardViewModel
import com.aegis.mobile.ui.theme.AegisBackground
import com.aegis.mobile.ui.theme.AegisCrimson
import com.aegis.mobile.ui.theme.AegisSilver
import com.aegis.mobile.ui.theme.AegisTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val scanHistoryDatabase = AegisDatabase.getInstance(applicationContext)
        val scanHistoryRepository = ScanHistoryRepository(scanHistoryDatabase.scanHistoryDao())

        val dashboardViewModel = ViewModelProvider(this)[DashboardViewModel::class.java]
        val deviceSecurityViewModel = ViewModelProvider(
            this,
            DeviceSecurityViewModelFactory(AndroidDeviceSecurityRepository(applicationContext))
        )[DeviceSecurityViewModel::class.java]
        val appScannerViewModel = ViewModelProvider(
            this,
            AppScannerViewModelFactory(PackageManagerAppInventoryRepository(applicationContext))
        )[AppScannerViewModel::class.java]
        val permissionAuditorViewModel = ViewModelProvider(
            this,
            PermissionAuditorViewModelFactory(applicationContext)
        )[PermissionAuditorViewModel::class.java]
        val riskEngineViewModel = ViewModelProvider(
            this,
            RiskEngineViewModelFactory(applicationContext, AndroidDeviceSecurityRepository(applicationContext))
        )[RiskEngineViewModel::class.java]
        val networkSecurityViewModel = ViewModelProvider(
            this,
            NetworkSecurityViewModelFactory(ConnectivityNetworkSecurityRepository(applicationContext))
        )[NetworkSecurityViewModel::class.java]
        val passwordUrlViewModel = ViewModelProvider(this)[PasswordUrlViewModel::class.java]
        val apkFileViewModel = ViewModelProvider(this)[ApkFileViewModel::class.java]
        val securityHistoryViewModel = ViewModelProvider(
            this,
            SecurityHistoryViewModelFactory(scanHistoryRepository)
        )[SecurityHistoryViewModel::class.java]

        setContent {
            var routeName by rememberSaveable { mutableStateOf(AegisRoute.DASHBOARD.name) }
            var selectedPackageName by rememberSaveable { mutableStateOf("") }
            var selectedScanId by rememberSaveable { mutableStateOf(-1L) }
            var searchQuery by rememberSaveable { mutableStateOf("") }
            var selectedFilterName by rememberSaveable { mutableStateOf(AppInventoryFilter.ALL.name) }
            var pendingExportScan by remember { mutableStateOf<ScanHistoryEntity?>(null) }

            val createPdfLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/pdf")
            ) { uri ->
                val scan = pendingExportScan
                if (uri != null && scan != null) {
                    lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                        runCatching {
                            contentResolver.openOutputStream(uri)?.use { outputStream ->
                                securityHistoryViewModel.exportPdfReport(scan, outputStream)
                            }
                        }
                    }
                }
            }

            val deviceSecurityState by deviceSecurityViewModel.uiState.collectAsState()
            val appScannerState by appScannerViewModel.uiState.collectAsState()
            val permissionAuditorState by permissionAuditorViewModel.uiState.collectAsState()
            val riskEngineState by riskEngineViewModel.uiState.collectAsState()
            val networkSecurityState by networkSecurityViewModel.uiState.collectAsState()
            val historyState by securityHistoryViewModel.uiState.collectAsState()

            val dashboardState = dashboardViewModel.uiState.let { base ->
                val riskReport = (riskEngineState as? RiskEngineUiState.Success)?.report
                val devSec = (deviceSecurityState as? DeviceSecurityUiState.Success)?.deviceSecurity

                val scoreText = if (riskReport != null) {
                    riskReport.score?.let { "$it / 100 (${riskReport.rating.name.replace('_', ' ')})" } ?: "Insufficient data"
                } else base.securityScore

                val devStatusText = if (devSec != null) {
                    "${devSec.manufacturer} ${devSec.model} (Android ${devSec.androidVersion})"
                } else base.deviceStatus

                base.copy(
                    securityScore = scoreText,
                    deviceStatus = devStatusText
                )
            }

            val currentRoute = AegisRoute.entries.firstOrNull { it.name == routeName }
                ?: AegisRoute.DASHBOARD
            val selectedFilter = AppInventoryFilter.entries.firstOrNull {
                it.name == selectedFilterName
            } ?: AppInventoryFilter.ALL
            val selectedApp = (appScannerState as? AppScannerUiState.Success)
                ?.inventory?.applications?.firstOrNull { it.packageName == selectedPackageName }
            val selectedScan = (historyState as? SecurityHistoryUiState.Success)
                ?.scans?.firstOrNull { it.id == selectedScanId }

            BackHandler(enabled = currentRoute != AegisRoute.DASHBOARD) {
                routeName = when (currentRoute) {
                    AegisRoute.APP_DETAILS -> AegisRoute.APP_SCANNER.name
                    AegisRoute.SECURITY_HISTORY_DETAILS -> AegisRoute.SECURITY_HISTORY.name
                    else -> AegisRoute.DASHBOARD.name
                }
            }

            AegisTheme {
                when (currentRoute) {
                    AegisRoute.DASHBOARD -> DashboardScreen(
                        state = dashboardState,
                        onOpenDeviceSecurity = { routeName = AegisRoute.DEVICE_SECURITY.name },
                        onOpenAppScanner = { routeName = AegisRoute.APP_SCANNER.name },
                        onOpenPermissionAuditor = { routeName = AegisRoute.PERMISSION_AUDITOR.name },
                        onOpenRiskEngine = { routeName = AegisRoute.RISK_ENGINE.name },
                        onOpenNetworkSecurity = { routeName = AegisRoute.NETWORK_SECURITY.name },
                        onOpenPasswordUrl = { routeName = AegisRoute.PASSWORD_URL.name },
                        onOpenApkScanner = { routeName = AegisRoute.APK_FILE_SCANNER.name },
                        onOpenSecurityHistory = { routeName = AegisRoute.SECURITY_HISTORY.name }
                    )

                    AegisRoute.DEVICE_SECURITY -> DeviceSecurityScreen(
                        state = deviceSecurityState,
                        onRefresh = deviceSecurityViewModel::refresh,
                        onBack = { routeName = AegisRoute.DASHBOARD.name }
                    )

                    AegisRoute.APP_SCANNER -> AppScannerScreen(
                        state = appScannerState,
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        selectedFilter = selectedFilter,
                        onFilterChange = { selectedFilterName = it.name },
                        onRefresh = appScannerViewModel::refresh,
                        onBack = { routeName = AegisRoute.DASHBOARD.name },
                        onOpenDetails = {
                            selectedPackageName = it.packageName
                            routeName = AegisRoute.APP_DETAILS.name
                        }
                    )

                    AegisRoute.APP_DETAILS -> {
                        if (selectedApp != null) {
                            AppDetailsScreen(
                                app = selectedApp,
                                onBack = { routeName = AegisRoute.APP_SCANNER.name }
                            )
                        } else {
                            AppDetailsUnavailable(
                                onBack = { routeName = AegisRoute.APP_SCANNER.name }
                            )
                        }
                    }

                    AegisRoute.PERMISSION_AUDITOR -> PermissionAuditorScreen(
                        state = permissionAuditorState,
                        onRefresh = permissionAuditorViewModel::refresh,
                        onCategorySelected = permissionAuditorViewModel::setCategoryFilter,
                        onSearchQueryChange = permissionAuditorViewModel::setSearchQuery,
                        onBack = { routeName = AegisRoute.DASHBOARD.name }
                    )

                    AegisRoute.RISK_ENGINE -> RiskEngineScreen(
                        state = riskEngineState,
                        onRefresh = riskEngineViewModel::refresh,
                        onSaveScan = {
                            val report = (riskEngineState as? RiskEngineUiState.Success)?.report
                            if (report != null) {
                                lifecycleScope.launch {
                                    val deviceModel = Build.MODEL ?: "Unknown Device"
                                    val androidVersion = Build.VERSION.RELEASE ?: "Unknown"
                                    scanHistoryRepository.saveScan(report, deviceModel, androidVersion)
                                }
                            }
                        },
                        onBack = { routeName = AegisRoute.DASHBOARD.name }
                    )

                    AegisRoute.NETWORK_SECURITY -> NetworkSecurityScreen(
                        state = networkSecurityState,
                        onRefresh = networkSecurityViewModel::refresh,
                        onBack = { routeName = AegisRoute.DASHBOARD.name }
                    )

                    AegisRoute.PASSWORD_URL -> PasswordUrlScreen(
                        viewModel = passwordUrlViewModel,
                        onBack = { routeName = AegisRoute.DASHBOARD.name }
                    )

                    AegisRoute.APK_FILE_SCANNER -> ApkFileScannerScreen(
                        viewModel = apkFileViewModel,
                        onBack = { routeName = AegisRoute.DASHBOARD.name }
                    )

                    AegisRoute.SECURITY_HISTORY -> SecurityHistoryScreen(
                        state = historyState,
                        onBack = { routeName = AegisRoute.DASHBOARD.name },
                        onOpenDetails = { scan ->
                            selectedScanId = scan.id
                            routeName = AegisRoute.SECURITY_HISTORY_DETAILS.name
                        },
                        onDeleteScan = securityHistoryViewModel::deleteScan,
                        onDeleteAllScans = securityHistoryViewModel::deleteAllScans
                    )

                    AegisRoute.SECURITY_HISTORY_DETAILS -> {
                        if (selectedScan != null) {
                            SecurityHistoryDetailsScreen(
                                scan = selectedScan,
                                onBack = { routeName = AegisRoute.SECURITY_HISTORY.name },
                                onExportPdf = { scan ->
                                    pendingExportScan = scan
                                    val safeDate = scan.formattedDateTime.replace(' ', '_').replace(':', '-')
                                    val fileName = "AEGIS-Security-Report-$safeDate.pdf"
                                    createPdfLauncher.launch(fileName)
                                }
                            )
                        } else {
                            AppDetailsUnavailable(
                                onBack = { routeName = AegisRoute.SECURITY_HISTORY.name }
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class AegisRoute {
    DASHBOARD,
    DEVICE_SECURITY,
    APP_SCANNER,
    APP_DETAILS,
    PERMISSION_AUDITOR,
    RISK_ENGINE,
    NETWORK_SECURITY,
    PASSWORD_URL,
    APK_FILE_SCANNER,
    SECURITY_HISTORY,
    SECURITY_HISTORY_DETAILS
}

@androidx.compose.runtime.Composable
private fun AppDetailsUnavailable(onBack: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().background(AegisBackground).padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Details are no longer available.", color = AegisSilver)
            Button(
                onClick = onBack,
                colors = ButtonDefaults.buttonColors(containerColor = AegisCrimson)
            ) {
                Text("BACK", color = AegisSilver)
            }
        }
    }
}
