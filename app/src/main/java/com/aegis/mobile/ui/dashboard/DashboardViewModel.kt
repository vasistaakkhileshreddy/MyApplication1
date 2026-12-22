package com.aegis.mobile.ui.dashboard

import androidx.lifecycle.ViewModel

data class DashboardUiState(
    val securityScore: String = "Not yet calculated",
    val deviceStatus: String = "Overview unavailable",
    val recentActivity: String = "No security activity yet",
)

class DashboardViewModel : ViewModel() {
    val uiState = DashboardUiState()
}
