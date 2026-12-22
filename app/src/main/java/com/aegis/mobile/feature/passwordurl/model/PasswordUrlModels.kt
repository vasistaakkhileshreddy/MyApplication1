package com.aegis.mobile.feature.passwordurl.model

data class PasswordStrengthResult(
    val length: Int,
    val hasUppercase: Boolean,
    val hasLowercase: Boolean,
    val hasDigit: Boolean,
    val hasSpecial: Boolean,
    val commonPatternMatched: String?,
    val scoreLabel: String,
    val feedback: List<String>
)

sealed interface BreachCheckResult {
    data class Breached(val count: Int) : BreachCheckResult
    data class NotFound(val message: String) : BreachCheckResult
    data class NetworkError(val message: String) : BreachCheckResult
    data object Idle : BreachCheckResult
    data object Checking : BreachCheckResult
}

data class UrlFlag(
    val ruleName: String,
    val reason: String
)

data class UrlCheckResult(
    val url: String,
    val flags: List<UrlFlag>,
    val isClean: Boolean
)
