package com.aegis.mobile.feature.riskengine.domain

import com.aegis.mobile.feature.devicesecurity.DeviceFinding
import com.aegis.mobile.feature.devicesecurity.DeviceSecurity
import com.aegis.mobile.feature.devicesecurity.FindingStatus
import com.aegis.mobile.feature.networksecurity.model.ConnectionType
import com.aegis.mobile.feature.networksecurity.model.NetworkSecurityState
import com.aegis.mobile.feature.networksecurity.model.WifiSecurityType
import com.aegis.mobile.feature.riskengine.model.DeductionSeverity
import com.aegis.mobile.feature.riskengine.model.RiskDeduction
import com.aegis.mobile.feature.riskengine.model.RiskRating
import com.aegis.mobile.feature.riskengine.model.RiskReport
import com.aegis.mobile.feature.riskengine.model.UnassessedCheck
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

class RiskIntelligenceEngine {

    fun evaluate(
        deviceSecurity: DeviceSecurity?,
        highPrivacyAppsCount: Int,
        networkSecurity: NetworkSecurityState? = null
    ): RiskReport {
        val deductions = mutableListOf<RiskDeduction>()
        val unassessedChecks = mutableListOf<UnassessedCheck>()
        var assessedWeight = 0

        if (deviceSecurity == null) {
            return RiskReport(
                score = null,
                rating = RiskRating.INSUFFICIENT_DATA,
                coveragePercentage = 0,
                assessedWeight = 0,
                totalWeight = BASE_TOTAL_WEIGHT,
                deductions = emptyList(),
                unassessedChecks = listOf(UnassessedCheck("Device Security", "Device security data is unavailable."))
            )
        }

        // Determine total dynamic weight based on whether Wi-Fi security check is applicable
        val isWifiActive = networkSecurity != null && networkSecurity.connectionType == ConnectionType.WIFI
        val totalWeight = if (isWifiActive) BASE_TOTAL_WEIGHT + WEIGHT_WIFI_SECURITY else BASE_TOTAL_WEIGHT

        // 1. Secure Screen Lock (Weight: 25)
        when (deviceSecurity.secureScreenLock.status) {
            FindingStatus.SECURE -> {
                assessedWeight += WEIGHT_SCREEN_LOCK
            }
            FindingStatus.WARNING -> {
                assessedWeight += WEIGHT_SCREEN_LOCK
                deductions.add(
                    RiskDeduction(
                        title = "No secure screen lock",
                        reason = deviceSecurity.secureScreenLock.detail,
                        recommendation = "Set up a PIN, pattern, or password screen lock in Android Settings.",
                        pointsDeducted = DEDUCTION_SCREEN_LOCK,
                        severity = DeductionSeverity.HIGH,
                        isHeuristic = false
                    )
                )
            }
            FindingStatus.UNAVAILABLE, FindingStatus.UNKNOWN -> {
                unassessedChecks.add(UnassessedCheck("Screen Lock", deviceSecurity.secureScreenLock.detail))
            }
        }

        // 2. Storage Encryption (Weight: 25)
        when (deviceSecurity.encryption.status) {
            FindingStatus.SECURE -> {
                assessedWeight += WEIGHT_ENCRYPTION
            }
            FindingStatus.WARNING -> {
                assessedWeight += WEIGHT_ENCRYPTION
                deductions.add(
                    RiskDeduction(
                        title = "Storage not fully encrypted",
                        reason = deviceSecurity.encryption.detail,
                        recommendation = "Ensure device encryption is active and enabled in security settings.",
                        pointsDeducted = DEDUCTION_ENCRYPTION,
                        severity = DeductionSeverity.HIGH,
                        isHeuristic = false
                    )
                )
            }
            FindingStatus.UNAVAILABLE, FindingStatus.UNKNOWN -> {
                unassessedChecks.add(UnassessedCheck("Storage Encryption", deviceSecurity.encryption.detail))
            }
        }

        // 3. Root Indicators (Weight: 25, Heuristic -> half weight)
        if (deviceSecurity.rootIndicators.status != FindingStatus.UNAVAILABLE) {
            assessedWeight += WEIGHT_ROOT_INDICATORS
            if (deviceSecurity.rootIndicators.value.contains("Potential", ignoreCase = true) ||
                deviceSecurity.rootIndicators.detail.contains("Found", ignoreCase = true)) {
                val fullPoints = 25
                val halfPoints = kotlin.math.round(fullPoints * HEURISTIC_WEIGHT_MULTIPLIER).toInt()
                deductions.add(
                    RiskDeduction(
                        title = "Root indicators found",
                        reason = deviceSecurity.rootIndicators.detail,
                        recommendation = "Investigate custom ROM status or testing keys. Root access increases vulnerability.",
                        pointsDeducted = halfPoints,
                        severity = DeductionSeverity.HIGH,
                        isHeuristic = true
                    )
                )
            }
        } else {
            unassessedChecks.add(UnassessedCheck("Root Indicators", deviceSecurity.rootIndicators.detail))
        }

        // 4. USB Debugging (Weight: 10)
        when (deviceSecurity.usbDebugging.status) {
            FindingStatus.SECURE -> {
                assessedWeight += WEIGHT_USB_DEBUGGING
            }
            FindingStatus.WARNING -> {
                assessedWeight += WEIGHT_USB_DEBUGGING
                deductions.add(
                    RiskDeduction(
                        title = "USB debugging enabled",
                        reason = deviceSecurity.usbDebugging.detail,
                        recommendation = "Disable USB debugging in Developer Options when not actively developing.",
                        pointsDeducted = DEDUCTION_USB_DEBUGGING,
                        severity = DeductionSeverity.MEDIUM,
                        isHeuristic = false
                    )
                )
            }
            FindingStatus.UNAVAILABLE, FindingStatus.UNKNOWN -> {
                unassessedChecks.add(UnassessedCheck("USB Debugging", deviceSecurity.usbDebugging.detail))
            }
        }

        // 5. Security Patch Age (> 90 days) (Weight: 10)
        val patchStatus = evaluateSecurityPatch(deviceSecurity.securityPatch)
        if (patchStatus.assessed) {
            assessedWeight += WEIGHT_SECURITY_PATCH
            if (patchStatus.isOutdated) {
                deductions.add(
                    RiskDeduction(
                        title = "Security patch outdated (> 90 days)",
                        reason = "The device security patch level is older than 90 days.",
                        recommendation = "Check for system updates in device settings and apply the latest security patch.",
                        pointsDeducted = DEDUCTION_SECURITY_PATCH,
                        severity = DeductionSeverity.MEDIUM,
                        isHeuristic = false
                    )
                )
            }
        } else {
            unassessedChecks.add(UnassessedCheck("Security Patch", deviceSecurity.securityPatch.detail))
        }

        // 6. User Apps with High Privacy Findings (Weight: 15, Heuristic -> half weight)
        assessedWeight += WEIGHT_APP_PRIVACY
        if (highPrivacyAppsCount > 0) {
            val rawDeduction = kotlin.math.min(highPrivacyAppsCount * 3, 15)
            val halfWeightDeduction = kotlin.math.round(rawDeduction * HEURISTIC_WEIGHT_MULTIPLIER).toInt()
            if (halfWeightDeduction > 0) {
                deductions.add(
                    RiskDeduction(
                        title = "Apps with sensitive permission risks",
                        reason = "$highPrivacyAppsCount app(s) exhibit multiple sensitive permission requests or high exposure.",
                        recommendation = "Review app permissions in the Permission Auditor and revoke unused sensitive accesses.",
                        pointsDeducted = halfWeightDeduction,
                        severity = DeductionSeverity.MEDIUM,
                        isHeuristic = true
                    )
                )
            }
        }

        // 7. Network Wi-Fi Security (Weight: 15 when applicable)
        if (isWifiActive && networkSecurity != null) {
            when (networkSecurity.wifiSecurity) {
                WifiSecurityType.WPA2, WifiSecurityType.WPA3 -> {
                    assessedWeight += WEIGHT_WIFI_SECURITY
                }
                WifiSecurityType.OPEN, WifiSecurityType.WEP -> {
                    assessedWeight += WEIGHT_WIFI_SECURITY
                    deductions.add(
                        RiskDeduction(
                            title = "Insecure Wi-Fi network (Open or WEP)",
                            reason = "Connected to an unencrypted Wi-Fi access point (${networkSecurity.wifiSecurityName}).",
                            recommendation = "Switch to a secure WPA2/WPA3 Wi-Fi network or use a trusted VPN.",
                            pointsDeducted = DEDUCTION_WIFI_SECURITY,
                            severity = DeductionSeverity.MEDIUM,
                            isHeuristic = false
                        )
                    )
                }
                WifiSecurityType.UNAVAILABLE -> {
                    unassessedChecks.add(
                        UnassessedCheck(
                            "Wi-Fi Security",
                            "Wi-Fi security details require location permissions which AEGIS does not request."
                        )
                    )
                }
                WifiSecurityType.NOT_APPLICABLE -> {
                    // Ignored
                }
            }
        }

        val coveragePercentage = kotlin.math.round((assessedWeight.toDouble() / totalWeight) * 100).toInt()

        if (coveragePercentage < COVERAGE_THRESHOLD_PERCENT) {
            return RiskReport(
                score = null,
                rating = RiskRating.INSUFFICIENT_DATA,
                coveragePercentage = coveragePercentage,
                assessedWeight = assessedWeight,
                totalWeight = totalWeight,
                deductions = deductions,
                unassessedChecks = unassessedChecks
            )
        }

        val totalDeductions = deductions.sumOf { it.pointsDeducted }
        val score = kotlin.math.max(0, 100 - totalDeductions)

        val hasHighSeverity = deductions.any { it.severity == DeductionSeverity.HIGH }

        var rating = when {
            score >= 80 -> RiskRating.LOW
            score >= 50 -> RiskRating.MEDIUM
            else -> RiskRating.HIGH
        }

        // Rule: Any High severity finding means the rating cannot be Low
        if (hasHighSeverity && rating == RiskRating.LOW) {
            rating = RiskRating.MEDIUM
        }

        return RiskReport(
            score = score,
            rating = rating,
            coveragePercentage = coveragePercentage,
            assessedWeight = assessedWeight,
            totalWeight = totalWeight,
            deductions = deductions,
            unassessedChecks = unassessedChecks
        )
    }

    private data class PatchEvaluation(val assessed: Boolean, val isOutdated: Boolean)

    private fun evaluateSecurityPatch(finding: DeviceFinding): PatchEvaluation {
        val patchStr = finding.value.trim()
        if (patchStr.isBlank() || patchStr.equals("Unavailable", ignoreCase = true)) {
            return PatchEvaluation(false, false)
        }
        val patchDate = try {
            when {
                patchStr.length == 7 -> LocalDate.parse("$patchStr-01", DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                else -> LocalDate.parse(patchStr, DateTimeFormatter.ofPattern("yyyy-MM-dd"))
            }
        } catch (_: Exception) {
            return PatchEvaluation(false, false)
        }

        val currentDate = LocalDate.now()
        val daysBetween = ChronoUnit.DAYS.between(patchDate, currentDate)
        return PatchEvaluation(true, daysBetween > 90)
    }

    companion object {
        const val BASE_TOTAL_WEIGHT = 110
        const val COVERAGE_THRESHOLD_PERCENT = 70

        const val WEIGHT_SCREEN_LOCK = 25
        const val WEIGHT_ENCRYPTION = 25
        const val WEIGHT_ROOT_INDICATORS = 25
        const val WEIGHT_USB_DEBUGGING = 10
        const val WEIGHT_SECURITY_PATCH = 10
        const val WEIGHT_APP_PRIVACY = 15
        const val WEIGHT_WIFI_SECURITY = 15

        const val DEDUCTION_SCREEN_LOCK = 25
        const val DEDUCTION_ENCRYPTION = 25
        const val DEDUCTION_USB_DEBUGGING = 10
        const val DEDUCTION_SECURITY_PATCH = 10
        const val DEDUCTION_WIFI_SECURITY = 15

        const val HEURISTIC_WEIGHT_MULTIPLIER = 0.5
    }
}
