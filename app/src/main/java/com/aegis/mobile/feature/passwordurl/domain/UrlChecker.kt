package com.aegis.mobile.feature.passwordurl.domain

import com.aegis.mobile.feature.passwordurl.model.UrlCheckResult
import com.aegis.mobile.feature.passwordurl.model.UrlFlag
import java.net.URI

class UrlChecker {

    fun checkUrl(rawUrl: String): UrlCheckResult {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return UrlCheckResult(
                url = rawUrl,
                flags = listOf(UrlFlag("Empty URL", "No URL provided for analysis.")),
                isClean = false
            )
        }

        val flags = mutableListOf<UrlFlag>()

        // Prepend https:// if no scheme is specified for URI parsing purposes
        val parsedUri = try {
            val fullUrl = if (!trimmed.contains("://")) "https://$trimmed" else trimmed
            URI(fullUrl)
        } catch (_: Exception) {
            null
        }

        // 1. Not HTTPS check
        val scheme = parsedUri?.scheme?.lowercase() ?: ""
        if (scheme != "https") {
            flags.add(
                UrlFlag(
                    ruleName = "Not HTTPS",
                    reason = "URL does not use secure HTTPS protocol (scheme is '${if (scheme.isEmpty()) "none" else scheme}')."
                )
            )
        }

        // 2. IP address as host check
        val host = parsedUri?.host?.lowercase() ?: ""
        if (isIpAddress(host)) {
            flags.add(
                UrlFlag(
                    ruleName = "IP Address Host",
                    reason = "Host is specified as a raw IP address ('$host') rather than a registered domain name."
                )
            )
        }

        // 3. '@' in authority part check
        val authority = parsedUri?.authority ?: ""
        if (authority.contains("@")) {
            flags.add(
                UrlFlag(
                    ruleName = "Credential Injection / Obfuscation",
                    reason = "Contains '@' symbol in the authority component, which can be used to obscure the true destination domain."
                )
            )
        }

        // 4. Punycode check (xn--)
        val rawToCheck = trimmed.lowercase()
        if (rawToCheck.contains("xn--") || host.contains("xn--")) {
            flags.add(
                UrlFlag(
                    ruleName = "Punycode Domain",
                    reason = "Uses Punycode encoding ('xn--'), which can be associated with IDN homograph spoofing attacks."
                )
            )
        }

        // 5. Very long URL (> 100 chars)
        if (trimmed.length > 100) {
            flags.add(
                UrlFlag(
                    ruleName = "Excessive URL Length",
                    reason = "URL exceeds 100 characters in length (${trimmed.length} chars), which is common in obfuscated phishing links."
                )
            )
        }

        // 6. Multiple subdomains (>= 3 subdomains)
        if (!isIpAddress(host)) {
            val subdomains = extractSubdomains(host)
            if (subdomains >= 3) {
                flags.add(
                    UrlFlag(
                        ruleName = "Multiple Subdomains",
                        reason = "Contains $subdomains or more subdomains, which may indicate domain spoofing or deceptive structure."
                    )
                )
            }
        }

        // 7. Known shorteners check
        val shorteners = setOf("bit.ly", "goo.gl", "t.co", "tinyurl.com", "ow.ly", "is.gd", "buff.ly", "adf.ly", "bit.do")
        if (shorteners.any { host == it || host.endsWith(".$it") }) {
            flags.add(
                UrlFlag(
                    ruleName = "Known URL Shortener",
                    reason = "Uses a known URL shortening service ('$host'), which conceals the true target destination until visited."
                )
            )
        }

        return UrlCheckResult(
            url = rawUrl,
            flags = flags,
            isClean = flags.isEmpty()
        )
    }

    private fun isIpAddress(host: String): Boolean {
        if (host.isEmpty()) return false
        // IPv4 simple regex or IPv6 bracket check
        val ipv4Pattern = Regex("""^(\d{1,3}\.){3}\d{1,3}$""")
        val ipv6Pattern = Regex("""^\[?[0-9a-fA-F:]+]?$""")
        return ipv4Pattern.matches(host) || (host.startsWith("[") && host.endsWith("]")) || ipv6Pattern.matches(host)
    }

    private fun extractSubdomains(host: String): Int {
        if (host.isEmpty()) return 0
        val parts = host.split('.')
        // e.g. login.secure.bank.com -> parts: [login, secure, bank, com] -> subdomains count = parts.size - 2
        return if (parts.size > 2) parts.size - 2 else 0
    }
}
