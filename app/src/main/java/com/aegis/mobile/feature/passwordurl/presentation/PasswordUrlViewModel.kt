package com.aegis.mobile.feature.passwordurl.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aegis.mobile.feature.passwordurl.domain.PasswordChecker
import com.aegis.mobile.feature.passwordurl.domain.UrlChecker
import com.aegis.mobile.feature.passwordurl.model.BreachCheckResult
import com.aegis.mobile.feature.passwordurl.model.PasswordStrengthResult
import com.aegis.mobile.feature.passwordurl.model.UrlCheckResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PasswordUrlViewModel(
    private val passwordChecker: PasswordChecker = PasswordChecker(),
    private val urlChecker: UrlChecker = UrlChecker()
) : ViewModel() {

    private val _passwordInput = MutableStateFlow("")
    val passwordInput: StateFlow<String> = _passwordInput.asStateFlow()

    private val _passwordStrength = MutableStateFlow<PasswordStrengthResult>(passwordChecker.evaluateStrength(""))
    val passwordStrength: StateFlow<PasswordStrengthResult> = _passwordStrength.asStateFlow()

    private val _breachResult = MutableStateFlow<BreachCheckResult>(BreachCheckResult.Idle)
    val breachResult: StateFlow<BreachCheckResult> = _breachResult.asStateFlow()

    private val _urlInput = MutableStateFlow("")
    val urlInput: StateFlow<String> = _urlInput.asStateFlow()

    private val _urlCheckResult = MutableStateFlow<UrlCheckResult?>(null)
    val urlCheckResult: StateFlow<UrlCheckResult?> = _urlCheckResult.asStateFlow()

    fun onPasswordChanged(password: String) {
        _passwordInput.value = password
        _passwordStrength.value = passwordChecker.evaluateStrength(password)
        _breachResult.value = BreachCheckResult.Idle
    }

    fun checkPasswordBreach() {
        val password = _passwordInput.value
        if (password.isEmpty()) return

        viewModelScope.launch {
            _breachResult.value = BreachCheckResult.Checking
            val result = passwordChecker.checkBreach(password)
            _breachResult.value = result
        }
    }

    fun onUrlChanged(url: String) {
        _urlInput.value = url
        if (url.isBlank()) {
            _urlCheckResult.value = null
        }
    }

    fun checkUrlSecurity() {
        val url = _urlInput.value
        if (url.isBlank()) return
        _urlCheckResult.value = urlChecker.checkUrl(url)
    }
}
