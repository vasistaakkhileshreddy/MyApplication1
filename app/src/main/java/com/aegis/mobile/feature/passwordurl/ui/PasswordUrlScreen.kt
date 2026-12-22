package com.aegis.mobile.feature.passwordurl.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aegis.mobile.feature.passwordurl.model.BreachCheckResult
import com.aegis.mobile.feature.passwordurl.presentation.PasswordUrlViewModel
import com.aegis.mobile.ui.theme.AegisBackground
import com.aegis.mobile.ui.theme.AegisBorder
import com.aegis.mobile.ui.theme.AegisCrimson
import com.aegis.mobile.ui.theme.AegisMuted
import com.aegis.mobile.ui.theme.AegisSilver
import com.aegis.mobile.ui.theme.AegisSurface
import com.aegis.mobile.ui.theme.AegisSurfaceRaised

@Composable
fun PasswordUrlScreen(
    viewModel: PasswordUrlViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val passwordInput by viewModel.passwordInput.collectAsState()
    val passwordStrength by viewModel.passwordStrength.collectAsState()
    val breachResult by viewModel.breachResult.collectAsState()
    val urlInput by viewModel.urlInput.collectAsState()
    val urlCheckResult by viewModel.urlCheckResult.collectAsState()

    var selectedTab by rememberSaveable { mutableStateOf(0) } // 0: Password, 1: URL

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(AegisBackground)
    ) {
        val availableWidth = maxWidth
        val contentWidth = if (availableWidth > 760.dp) 760.dp else availableWidth

        Column(
            modifier = Modifier
                .width(contentWidth)
                .align(Alignment.TopCenter)
                .fillMaxSize()
                .padding(horizontal = if (availableWidth >= 600.dp) 32.dp else 16.dp)
                .padding(top = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Header(onBack = onBack)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TabButton(
                    title = "Password Security",
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.weight(1f)
                )
                TabButton(
                    title = "URL Inspector",
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f)
                )
            }

            if (selectedTab == 0) {
                PasswordSection(
                    passwordInput = passwordInput,
                    passwordStrength = passwordStrength,
                    breachResult = breachResult,
                    onPasswordChanged = viewModel::onPasswordChanged,
                    onCheckBreach = viewModel::checkPasswordBreach,
                    modifier = Modifier.weight(1f)
                )
            } else {
                UrlSection(
                    urlInput = urlInput,
                    urlCheckResult = urlCheckResult,
                    onUrlChanged = viewModel::onUrlChanged,
                    onCheckUrl = viewModel::checkUrlSecurity,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun Header(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.clickable(onClick = onBack),
            color = AegisSurfaceRaised,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, AegisBorder)
        ) {
            Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                Text("‹", color = AegisSilver, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text("PASSWORD & URL", style = MaterialTheme.typography.labelSmall, color = AegisCrimson)
            Text("Security Analysis", style = MaterialTheme.typography.titleLarge, color = AegisSilver)
        }
    }
}

@Composable
private fun TabButton(title: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        color = if (selected) AegisCrimson else AegisSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (selected) AegisCrimson else AegisBorder)
    ) {
        Box(
            modifier = Modifier.padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) AegisSilver else AegisMuted,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PasswordSection(
    passwordInput: String,
    passwordStrength: com.aegis.mobile.feature.passwordurl.model.PasswordStrengthResult,
    breachResult: BreachCheckResult,
    onPasswordChanged: (String) -> Unit,
    onCheckBreach: () -> Unit,
    modifier: Modifier = Modifier
) {
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = AegisSurface),
                border = BorderStroke(1.dp, AegisBorder),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("PASSWORD STRENGTH & BREACH CHECK", style = MaterialTheme.typography.labelSmall, color = AegisCrimson)
                    Text("Inputs are masked on device. Passwords and full hashes are never saved or transmitted.", style = MaterialTheme.typography.bodySmall, color = AegisMuted)

                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = onPasswordChanged,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Enter password to check...", color = AegisMuted) },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AegisCrimson,
                            unfocusedBorderColor = AegisBorder,
                            focusedTextColor = AegisSilver,
                            unfocusedTextColor = AegisSilver,
                            cursorColor = AegisCrimson,
                            focusedContainerColor = AegisSurfaceRaised,
                            unfocusedContainerColor = AegisSurfaceRaised
                        ),
                        trailingIcon = {
                            Text(
                                text = if (passwordVisible) "HIDE" else "SHOW",
                                modifier = Modifier.clickable { passwordVisible = !passwordVisible }.padding(8.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = AegisCrimson
                            )
                        }
                    )

                    Button(
                        onClick = onCheckBreach,
                        enabled = passwordInput.isNotEmpty() && breachResult !is BreachCheckResult.Checking,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AegisCrimson)
                    ) {
                        if (breachResult is BreachCheckResult.Checking) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = AegisSilver, strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("CHECKING HIBP RANGE...", color = AegisSilver, fontWeight = FontWeight.Bold)
                        } else {
                            Text("CHECK BREACHES (HIBP API)", color = AegisSilver, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = AegisSurface),
                border = BorderStroke(1.dp, AegisBorder),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Strength Assessment", style = MaterialTheme.typography.titleMedium, color = AegisSilver)
                        Text(passwordStrength.scoreLabel, style = MaterialTheme.typography.labelSmall, color = AegisCrimson)
                    }
                    passwordStrength.feedback.forEach { tip ->
                        Text("• $tip", style = MaterialTheme.typography.bodySmall, color = AegisMuted)
                    }
                }
            }
        }

        when (breachResult) {
            is BreachCheckResult.Breached -> {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AegisSurface),
                        border = BorderStroke(1.dp, AegisCrimson),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("⚠ PASSWORD FOUND IN BREACH DATASETS", style = MaterialTheme.typography.labelSmall, color = AegisCrimson)
                            Text("This password appeared in known data breaches approximately ${breachResult.count} time(s).", style = MaterialTheme.typography.bodyMedium, color = AegisSilver)
                            Text("Recommendation: Do not use this password anywhere. Change it immediately.", style = MaterialTheme.typography.bodySmall, color = AegisMuted)
                        }
                    }
                }
            }
            is BreachCheckResult.NotFound -> {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AegisSurface),
                        border = BorderStroke(1.dp, AegisBorder),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("✔ HIBP RANGE CHECK RESULT", style = MaterialTheme.typography.labelSmall, color = AegisSilver)
                            Text(breachResult.message, style = MaterialTheme.typography.bodySmall, color = AegisMuted)
                        }
                    }
                }
            }
            is BreachCheckResult.NetworkError -> {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AegisSurface),
                        border = BorderStroke(1.dp, AegisCrimson.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("⚠ CONNECTION ERROR", style = MaterialTheme.typography.labelSmall, color = AegisCrimson)
                            Text(breachResult.message, style = MaterialTheme.typography.bodySmall, color = AegisMuted)
                        }
                    }
                }
            }
            else -> {}
        }
    }
}

@Composable
private fun UrlSection(
    urlInput: String,
    urlCheckResult: com.aegis.mobile.feature.passwordurl.model.UrlCheckResult?,
    onUrlChanged: (String) -> Unit,
    onCheckUrl: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = AegisSurface),
                border = BorderStroke(1.dp, AegisBorder),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("OFFLINE URL SECURITY INSPECTOR", style = MaterialTheme.typography.labelSmall, color = AegisCrimson)
                    Text("URLs are analyzed offline using rule-based heuristics. URLs are never opened or fetched.", style = MaterialTheme.typography.bodySmall, color = AegisMuted)

                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = onUrlChanged,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Enter URL to analyze (e.g. example.com)...", color = AegisMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AegisCrimson,
                            unfocusedBorderColor = AegisBorder,
                            focusedTextColor = AegisSilver,
                            unfocusedTextColor = AegisSilver,
                            cursorColor = AegisCrimson,
                            focusedContainerColor = AegisSurfaceRaised,
                            unfocusedContainerColor = AegisSurfaceRaised
                        )
                    )

                    Button(
                        onClick = onCheckUrl,
                        enabled = urlInput.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AegisCrimson)
                    ) {
                        Text("ANALYZE URL", color = AegisSilver, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (urlCheckResult != null) {
            if (urlCheckResult.isClean) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AegisSurface),
                        border = BorderStroke(1.dp, AegisBorder),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("✔ NO WARNING SIGNS FOUND", style = MaterialTheme.typography.labelSmall, color = AegisSilver)
                            Text("Offline heuristics found no common phishing or obfuscation indicators in this URL.", style = MaterialTheme.typography.bodySmall, color = AegisMuted)
                        }
                    }
                }
            } else {
                item {
                    Text("URL FLAGS (${urlCheckResult.flags.size})", style = MaterialTheme.typography.labelSmall, color = AegisCrimson)
                }
                items(urlCheckResult.flags) { flag ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AegisSurface),
                        border = BorderStroke(1.dp, AegisCrimson.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(flag.ruleName, style = MaterialTheme.typography.titleMedium, color = AegisSilver)
                            Text(flag.reason, style = MaterialTheme.typography.bodySmall, color = AegisMuted)
                        }
                    }
                }
            }
        }
    }
}
