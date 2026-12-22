package com.aegis.mobile.feature.riskengine.domain

import com.aegis.mobile.feature.devicesecurity.DeviceFinding
import com.aegis.mobile.feature.devicesecurity.DeviceSecurity
import com.aegis.mobile.feature.devicesecurity.FindingStatus
import com.aegis.mobile.feature.networksecurity.model.ConnectionType
import com.aegis.mobile.feature.networksecurity.model.NetworkSecurityState
import com.aegis.mobile.feature.networksecurity.model.WifiSecurityType
import com.aegis.mobile.feature.riskengine.model.RiskRating
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class RiskIntelligenceEngineTest {

    private val engine = RiskIntelligenceEngine()

    @Test
    fun testAllSafeDevice() {
        val todayPatch = LocalDate.now().toString()
        val deviceSecurity = DeviceSecurity(
            manufacturer = "Google",
            model = "Pixel",
            androidVersion = "15",
            apiLevel = 35,
            securityPatch = DeviceFinding(todayPatch, FindingStatus.UNKNOWN, "Recent patch"),
            secureScreenLock = DeviceFinding("Secure", FindingStatus.SECURE, "Pin set"),
            usbDebugging = DeviceFinding("Disabled", FindingStatus.SECURE, "Off"),
            encryption = DeviceFinding("Active", FindingStatus.SECURE, "Encrypted"),
            rootIndicators = DeviceFinding("None", FindingStatus.UNKNOWN, "Clean"),
            collectedAtMillis = System.currentTimeMillis()
        )

        val report = engine.evaluate(deviceSecurity, highPrivacyAppsCount = 0)

        assertNotNull(report.score)
        assertEquals(100, report.score)
        assertEquals(RiskRating.LOW, report.rating)
        assertEquals(100, report.coveragePercentage)
        assertEquals(0, report.deductions.size)
    }

    @Test
    fun testSeveralRisks() {
        val oldPatch = LocalDate.now().minusDays(120).toString()
        val deviceSecurity = DeviceSecurity(
            manufacturer = "Google",
            model = "Pixel",
            androidVersion = "14",
            apiLevel = 34,
            securityPatch = DeviceFinding(oldPatch, FindingStatus.UNKNOWN, "Old patch"),
            secureScreenLock = DeviceFinding("None", FindingStatus.WARNING, "No lock"),
            usbDebugging = DeviceFinding("Enabled", FindingStatus.WARNING, "ADB on"),
            encryption = DeviceFinding("Active", FindingStatus.SECURE, "Encrypted"),
            rootIndicators = DeviceFinding("Found", FindingStatus.WARNING, "su binary found"),
            collectedAtMillis = System.currentTimeMillis()
        )

        val report = engine.evaluate(deviceSecurity, highPrivacyAppsCount = 1)

        assertNotNull(report.score)
        // Deductions:
        // Screen lock: 25 (High)
        // Root indicators: 12 (High, heuristic)
        // USB debugging: 10 (Medium)
        // Security patch: 10 (Medium)
        // App privacy (1 app): 3 * 0.5 = 1.5 -> 2 (Medium, heuristic)
        // Total deductions = 25 + 12 + 10 + 10 + 2 = 59
        // Score = 100 - 59 = 41
        assertEquals(41, report.score)
        assertEquals(RiskRating.HIGH, report.rating)
        assertEquals(5, report.deductions.size)
    }

    @Test
    fun testOpenWifiDeduction() {
        val todayPatch = LocalDate.now().toString()
        val deviceSecurity = DeviceSecurity(
            manufacturer = "Google",
            model = "Pixel",
            androidVersion = "15",
            apiLevel = 35,
            securityPatch = DeviceFinding(todayPatch, FindingStatus.UNKNOWN, "Recent patch"),
            secureScreenLock = DeviceFinding("Secure", FindingStatus.SECURE, "Pin set"),
            usbDebugging = DeviceFinding("Disabled", FindingStatus.SECURE, "Off"),
            encryption = DeviceFinding("Active", FindingStatus.SECURE, "Encrypted"),
            rootIndicators = DeviceFinding("None", FindingStatus.UNKNOWN, "Clean"),
            collectedAtMillis = System.currentTimeMillis()
        )
        val networkSecurity = NetworkSecurityState(
            connectionType = ConnectionType.WIFI,
            connectionTypeName = "Wi-Fi",
            wifiSecurity = WifiSecurityType.OPEN,
            wifiSecurityName = "Open (Insecure)",
            isVpnActive = false,
            isPrivateDnsActive = false,
            isInternetValidated = true,
            isCaptivePortalDetected = false,
            collectedAtMillis = System.currentTimeMillis()
        )

        val report = engine.evaluate(deviceSecurity, highPrivacyAppsCount = 0, networkSecurity = networkSecurity)

        assertNotNull(report.score)
        assertEquals(85, report.score)
        assertEquals(RiskRating.LOW, report.rating)
        assertEquals(1, report.deductions.size)
    }

    @Test
    fun testInsufficientData() {
        val deviceSecurity = DeviceSecurity(
            manufacturer = "Unknown",
            model = "Unknown",
            androidVersion = "14",
            apiLevel = 34,
            securityPatch = DeviceFinding("Unavailable", FindingStatus.UNAVAILABLE, "No patch"),
            secureScreenLock = DeviceFinding("Unavailable", FindingStatus.UNAVAILABLE, "No lock info"),
            usbDebugging = DeviceFinding("Unavailable", FindingStatus.UNAVAILABLE, "No adb info"),
            encryption = DeviceFinding("Unavailable", FindingStatus.UNAVAILABLE, "No encryption info"),
            rootIndicators = DeviceFinding("Unavailable", FindingStatus.UNAVAILABLE, "No root info"),
            collectedAtMillis = System.currentTimeMillis()
        )

        val report = engine.evaluate(deviceSecurity, highPrivacyAppsCount = 0)

        assertNull(report.score)
        assertEquals(RiskRating.INSUFFICIENT_DATA, report.rating)
    }
}
