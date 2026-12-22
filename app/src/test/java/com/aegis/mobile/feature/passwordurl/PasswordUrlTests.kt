package com.aegis.mobile.feature.passwordurl

import com.aegis.mobile.feature.passwordurl.domain.PasswordChecker
import com.aegis.mobile.feature.passwordurl.domain.UrlChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordUrlTests {

    private val passwordChecker = PasswordChecker()
    private val urlChecker = UrlChecker()

    @Test
    fun testSha1AndRangeParser() {
        val sha1 = passwordChecker.computeSha1("password")
        assertEquals("5BAA61E4C9B93F3F0682250B6CF8331B7EE68FD8", sha1)

        val responseBody = """
            0018A458D0EFF3F665964573D6874B9C2D3:3
            C9B93F3F0682250B6CF8331B7EE68FD8:1542
            EE68FD8:1
        """.trimIndent()

        val count = passwordChecker.parseRangeResponse(responseBody, "C9B93F3F0682250B6CF8331B7EE68FD8")
        assertEquals(1542, count)

        val zeroCount = passwordChecker.parseRangeResponse(responseBody, "NONEXISTENTSUFFIX")
        assertEquals(0, zeroCount)
    }

    @Test
    fun testPasswordStrength() {
        val weak = passwordChecker.evaluateStrength("123456")
        assertEquals("Very Weak", weak.scoreLabel)

        val strong = passwordChecker.evaluateStrength("CorrectHorseBatteryStaple!9")
        assertEquals("Strong", strong.scoreLabel)
    }

    @Test
    fun testUrlNotHttps() {
        val result = urlChecker.checkUrl("http://example.com")
        assertFalse(result.isClean)
        assertTrue(result.flags.any { it.ruleName == "Not HTTPS" })
    }

    @Test
    fun testUrlIpAddressHost() {
        val result = urlChecker.checkUrl("https://192.168.1.1/login")
        assertFalse(result.isClean)
        assertTrue(result.flags.any { it.ruleName == "IP Address Host" })
    }

    @Test
    fun testUrlAtInAuthority() {
        val result = urlChecker.checkUrl("https://user:pass@example.com")
        assertFalse(result.isClean)
        assertTrue(result.flags.any { it.ruleName == "Credential Injection / Obfuscation" })
    }

    @Test
    fun testUrlPunycode() {
        val result = urlChecker.checkUrl("https://xn--pple-43d.com")
        assertFalse(result.isClean)
        assertTrue(result.flags.any { it.ruleName == "Punycode Domain" })
    }

    @Test
    fun testUrlExcessiveLength() {
        val longPath = "a".repeat(105)
        val result = urlChecker.checkUrl("https://example.com/$longPath")
        assertFalse(result.isClean)
        assertTrue(result.flags.any { it.ruleName == "Excessive URL Length" })
    }

    @Test
    fun testUrlMultipleSubdomains() {
        val result = urlChecker.checkUrl("https://a.b.c.example.com")
        assertFalse(result.isClean)
        assertTrue(result.flags.any { it.ruleName == "Multiple Subdomains" })
    }

    @Test
    fun testUrlShortener() {
        val result = urlChecker.checkUrl("https://bit.ly/3xyz")
        assertFalse(result.isClean)
        assertTrue(result.flags.any { it.ruleName == "Known URL Shortener" })
    }

    @Test
    fun testCleanUrl() {
        val result = urlChecker.checkUrl("https://example.com")
        assertTrue(result.isClean)
        assertEquals(0, result.flags.size)
    }
}
