package com.aegis.mobile.feature.passwordurl.domain

import com.aegis.mobile.feature.passwordurl.model.BreachCheckResult
import com.aegis.mobile.feature.passwordurl.model.PasswordStrengthResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

class PasswordChecker {

    fun evaluateStrength(password: String): PasswordStrengthResult {
        if (password.isEmpty()) {
            return PasswordStrengthResult(
                length = 0,
                hasUppercase = false,
                hasLowercase = false,
                hasDigit = false,
                hasSpecial = false,
                commonPatternMatched = null,
                scoreLabel = "Empty",
                feedback = listOf("Enter a password to analyze strength.")
            )
        }

        val length = password.length
        val hasUppercase = password.any { it.isUpperCase() }
        val hasLowercase = password.any { it.isLowerCase() }
        val hasDigit = password.any { it.isDigit() }
        val hasSpecial = password.any { !it.isLetterOrDigit() }

        val commonPatterns = listOf("password", "123456", "qwerty", "admin", "letmein", "welcome", "111111", "monkey")
        val matchedPattern = commonPatterns.firstOrNull { password.lowercase().contains(it) }

        val feedback = mutableListOf<String>()
        if (length < 8) feedback.w("Password is short (less than 8 characters).")
        if (!hasUppercase) feedback.w("Missing uppercase letter.")
        if (!hasLowercase) feedback.w("Missing lowercase letter.")
        if (!hasDigit) feedback.w("Missing number.")
        if (!hasSpecial) feedback.w("Missing special character.")
        if (matchedPattern != null) feedback.w("Contains common weak pattern ('$matchedPattern').")

        val scoreLabel = when {
            matchedPattern != null || length < 6 -> "Very Weak"
            length < 8 || (listOf(hasUppercase, hasLowercase, hasDigit, hasSpecial).count { it } < 3) -> "Weak"
            length >= 12 && hasUppercase && hasLowercase && hasDigit && hasSpecial -> "Strong"
            else -> "Moderate"
        }

        return PasswordStrengthResult(
            length = length,
            hasUppercase = hasUppercase,
            hasLowercase = hasLowercase,
            hasDigit = hasDigit,
            hasSpecial = hasSpecial,
            commonPatternMatched = matchedPattern,
            scoreLabel = scoreLabel,
            feedback = if (feedback.isEmpty()) listOf("Meets basic complexity guidelines.") else feedback
        )
    }

    suspend fun checkBreach(password: String): BreachCheckResult = withContext(Dispatchers.IO) {
        if (password.isEmpty()) return@withContext BreachCheckResult.Idle

        try {
            val sha1Hash = computeSha1(password)
            if (sha1Hash.length < 5) return@withContext BreachCheckResult.NetworkError("Invalid password hash.")

            val prefix = sha1Hash.substring(0, 5).uppercase()
            val suffix = sha1Hash.substring(5).uppercase()

            val apiUrl = "https://api.pwnedpasswords.com/range/$prefix"
            val url = URL(apiUrl)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Add-Padding", "true")
                connectTimeout = 10000
                readTimeout = 10000
            }

            val responseCode = connection.responseCode
            if (responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext BreachCheckResult.NetworkError("Could not check (HTTP error $responseCode).")
            }

            val responseBody = connection.inputStream.bufferedReader().use { it.readText() }
            val count = parseRangeResponse(responseBody, suffix)

            if (count > 0) {
                BreachCheckResult.Breached(count)
            } else {
                BreachCheckResult.NotFound("Not found in known breach datasets. (This does not prove the password is secure against brute-force or offline cracking).")
            }
        } catch (_: Exception) {
            BreachCheckResult.NetworkError("Could not check (network or connection error).")
        }
    }

    fun computeSha1(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }.uppercase()
    }

    fun parseRangeResponse(responseBody: String, targetSuffix: String): Int {
        val lines = responseBody.lines()
        for (line in lines) {
            val parts = line.trim().split(':')
            if (parts.size == 2) {
                val fileSuffix = parts[0].trim().uppercase()
                if (fileSuffix == targetSuffix) {
                    return parts[1].trim().toIntOrNull() ?: 0
                }
            }
        }
        return 0
    }

    private fun MutableList<String>.w(msg: String) {
        add(msg)
    }
}
