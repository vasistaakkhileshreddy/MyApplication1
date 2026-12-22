package com.aegis.mobile.feature.riskengine.model

enum class RiskRating {
    LOW,
    MEDIUM,
    HIGH,
    INSUFFICIENT_DATA
}

enum class DeductionSeverity {
    HIGH,
    MEDIUM,
    LOW
}

data class RiskDeduction(
    val title: String,
    val reason: String,
    val recommendation: String,
    val pointsDeducted: Int,
    val severity: DeductionSeverity,
    val isHeuristic: Boolean
)

data class UnassessedCheck(
    val checkName: String,
    val reason: String
)

data class RiskReport(
    val score: Int?, // null if insufficient data
    val rating: RiskRating,
    val coveragePercentage: Int, // 0 to 100
    val assessedWeight: Int,
    val totalWeight: Int = 110,
    val deductions: List<RiskDeduction>,
    val unassessedChecks: List<UnassessedCheck>
)
