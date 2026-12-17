package com.arshfaris.xflox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.arshfaris.xflox.R
import com.arshfaris.xflox.data.AuthHelper
import com.arshfaris.xflox.data.SupabaseAuthService
import com.arshfaris.xflox.data.SupabaseSession
import com.arshfaris.xflox.ui.components.CosmicBackdrop
import com.arshfaris.xflox.ui.components.GlassCard
import com.arshfaris.xflox.ui.components.GradientHeaderTitle
import com.arshfaris.xflox.ui.theme.GlassBorderLight
import com.arshfaris.xflox.ui.theme.GlassSurface
import com.arshfaris.xflox.ui.theme.GlassSurfaceElevated
import com.arshfaris.xflox.ui.theme.NeonCyan
import com.arshfaris.xflox.ui.theme.NeonDanger
import com.arshfaris.xflox.ui.theme.NeonMagenta
import com.arshfaris.xflox.ui.theme.NeonMint
import com.arshfaris.xflox.ui.theme.NeonOrange
import com.arshfaris.xflox.ui.theme.NeonViolet
import com.arshfaris.xflox.ui.theme.TextPrimary
import com.arshfaris.xflox.ui.theme.TextSecondary
import com.arshfaris.xflox.ui.theme.XfloxPrimaryButtonGradient
import kotlinx.coroutines.launch

private enum class AuthTab {
    LOGIN,
    CREATE_ACCOUNT
}

@Composable
fun AuthScreen(
    onGoogleAuthSuccess: () -> Unit,
    onSupabaseAuthSuccess: (SupabaseSession) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val supabaseAuth = remember { SupabaseAuthService() }

    var selectedTab by remember { mutableStateOf(AuthTab.LOGIN) }
    var fullName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    // Email OTP verification modal state (for Create Account activation)
    var pendingOtpEmail by remember { mutableStateOf<String?>(null) }
    var otpCode by remember { mutableStateOf("") }

    // Forgot Password OTP + reset dialog state
    var showForgotDialog by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }
    var resetOtpSent by remember { mutableStateOf(false) }
    var resetOtpCode by remember { mutableStateOf("") }
    var newPasswordInput by remember { mutableStateOf("") }
    var resetStatus by remember { mutableStateOf<String?>(null) }

    CosmicBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp)
                .widthIn(max = 480.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Glowing Xflox Logo
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .shadow(
                        elevation = 22.dp,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = NeonMagenta,
                        spotColor = NeonOrange
                    )
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF0D081C))
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(listOf(NeonOrange, NeonMagenta, NeonViolet)),
                        shape = RoundedCornerShape(24.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.xflox_logo_fg_1797493608305),
                    contentDescription = "Xflox Logo",
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            GradientHeaderTitle(text = "Xflox")

            Spacer(modifier = Modifier.height(20.dp))

            // Single Authentication Card
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Primary Glowing Continue with Google Button at top
                    Button(
                        onClick = {
                            isLoading = true
                            errorMessage = null
                            infoMessage = null
                            AuthHelper.onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    isLoading = false
                                    onGoogleAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("google_sign_in_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .background(XfloxPrimaryButtonGradient, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = "Continue with Google",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = GlassBorderLight)
                        Text("OR", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        HorizontalDivider(modifier = Modifier.weight(1f), color = GlassBorderLight)
                    }

                    // 2. Segmented Tab Switcher: Login with Password | Create New Account
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = 0.35f))
                            .border(1.dp, GlassBorderLight, RoundedCornerShape(14.dp))
                            .padding(4.dp)
                    ) {
                        val isLogin = selectedTab == AuthTab.LOGIN
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    if (isLogin) XfloxPrimaryButtonGradient
                                    else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                                )
                                .clickable {
                                    selectedTab = AuthTab.LOGIN
                                    errorMessage = null
                                    infoMessage = null
                                }
                                .testTag("tab_login"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Login",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isLogin) Color.White else TextSecondary
                            )
                        }

                        val isCreate = selectedTab == AuthTab.CREATE_ACCOUNT
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    if (isCreate) XfloxPrimaryButtonGradient
                                    else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                                )
                                .clickable {
                                    selectedTab = AuthTab.CREATE_ACCOUNT
                                    errorMessage = null
                                    infoMessage = null
                                }
                                .testTag("tab_create_account"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Create Account",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isCreate) Color.White else TextSecondary
                            )
                        }
                    }

                    // 3. Form Fields
                    if (selectedTab == AuthTab.CREATE_ACCOUNT) {
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("full_name_input"),
                            label = { Text("Full Name", color = TextSecondary) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = NeonOrange)
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = authTextFieldColors()
                        )

                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it.replace(" ", "").lowercase() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("username_input"),
                            label = { Text("Unique Username", color = TextSecondary) },
                            leadingIcon = {
                                Icon(Icons.Rounded.AlternateEmail, contentDescription = null, tint = NeonMagenta)
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = authTextFieldColors()
                        )
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("email_input"),
                        label = { Text("Email", color = TextSecondary) },
                        placeholder = {
                            Text("arshfaris5507@gmail.com", color = TextSecondary.copy(alpha = 0.6f))
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Email, contentDescription = null, tint = NeonCyan)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(14.dp),
                        colors = authTextFieldColors()
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("password_input"),
                        label = {
                            Text(
                                text = if (selectedTab == AuthTab.CREATE_ACCOUNT) "Create Password" else "Password",
                                color = TextSecondary
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = NeonViolet)
                        },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Toggle password visibility",
                                    tint = TextSecondary
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        shape = RoundedCornerShape(14.dp),
                        colors = authTextFieldColors()
                    )

                    if (selectedTab == AuthTab.LOGIN) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    resetEmail = email
                                    resetOtpSent = false
                                    resetOtpCode = ""
                                    newPasswordInput = ""
                                    resetStatus = null
                                    showForgotDialog = true
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("forgot_password_button")
                            ) {
                                Text("Forgot Password?", color = NeonCyan)
                            }
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = NeonDanger,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (!infoMessage.isNullOrBlank()) {
                        Text(
                            text = infoMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = NeonMint,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Button(
                        onClick = {
                            isLoading = true
                            errorMessage = null
                            infoMessage = null
                            scope.launch {
                                if (selectedTab == AuthTab.LOGIN) {
                                    supabaseAuth.signInWithPassword(email, password).fold(
                                        onSuccess = { session ->
                                            isLoading = false
                                            onSupabaseAuthSuccess(session)
                                        },
                                        onFailure = { err ->
                                            isLoading = false
                                            errorMessage = err.localizedMessage ?: "Login failed"
                                        }
                                    )
                                } else {
                                    supabaseAuth.signUpWithEmail(fullName, username, email, password).fold(
                                        onSuccess = { msg ->
                                            isLoading = false
                                            infoMessage = msg
                                            pendingOtpEmail = email.trim()
                                            otpCode = ""
                                        },
                                        onFailure = { err ->
                                            isLoading = false
                                            errorMessage = err.localizedMessage ?: "Sign up failed"
                                        }
                                    )
                                }
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("email_auth_submit_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonViolet.copy(alpha = 0.28f),
                            contentColor = Color.White
                        ),
                        border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = if (selectedTab == AuthTab.LOGIN) "Sign In with Email"
                            else "Send Verification OTP",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }

        }
    }

    // Signup Email OTP Verification Dialog
    val otpEmailTarget = pendingOtpEmail
    if (otpEmailTarget != null) {
        AlertDialog(
            onDismissRequest = { pendingOtpEmail = null },
            containerColor = GlassSurfaceElevated,
            title = { Text("Verify Email OTP", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter the 6-digit OTP code sent to $otpEmailTarget (or tap the verification link in Gmail).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = otpCode,
                        onValueChange = { otpCode = it },
                        label = { Text("Email OTP Code") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = authTextFieldColors()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            isLoading = true
                            supabaseAuth.verifyEmailOtp(otpEmailTarget, otpCode, type = "signup").fold(
                                onSuccess = { session ->
                                    isLoading = false
                                    pendingOtpEmail = null
                                    onSupabaseAuthSuccess(session)
                                },
                                onFailure = { err ->
                                    isLoading = false
                                    errorMessage = err.localizedMessage ?: "Invalid OTP"
                                    pendingOtpEmail = null
                                }
                            )
                        }
                    }
                ) {
                    Text("Verify & Activate", color = NeonMint)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingOtpEmail = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    // Forgot Password OTP & New Password Dialog
    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            containerColor = GlassSurfaceElevated,
            title = { Text("Reset Password", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        label = { Text("Account Email") },
                        placeholder = {
                            Text("arshfaris5507@gmail.com", color = TextSecondary.copy(alpha = 0.6f))
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        colors = authTextFieldColors()
                    )

                    if (resetOtpSent) {
                        OutlinedTextField(
                            value = resetOtpCode,
                            onValueChange = { resetOtpCode = it },
                            label = { Text("Recovery OTP Code") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = authTextFieldColors()
                        )
                        OutlinedTextField(
                            value = newPasswordInput,
                            onValueChange = { newPasswordInput = it },
                            label = { Text("New Password") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            colors = authTextFieldColors()
                        )
                    }

                    if (!resetStatus.isNullOrBlank()) {
                        Text(
                            text = resetStatus.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = NeonCyan
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            if (!resetOtpSent) {
                                supabaseAuth.sendPasswordResetOtp(resetEmail).fold(
                                    onSuccess = { msg ->
                                        resetOtpSent = true
                                        resetStatus = msg
                                    },
                                    onFailure = { err ->
                                        resetStatus = err.localizedMessage ?: "Failed to send reset OTP"
                                    }
                                )
                            } else {
                                supabaseAuth.resetPasswordWithOtp(
                                    email = resetEmail,
                                    otpToken = resetOtpCode,
                                    newPassword = newPasswordInput
                                ).fold(
                                    onSuccess = { session ->
                                        showForgotDialog = false
                                        onSupabaseAuthSuccess(session)
                                    },
                                    onFailure = { err ->
                                        resetStatus = err.localizedMessage ?: "Reset failed"
                                    }
                                )
                            }
                        }
                    }
                ) {
                    Text(
                        text = if (!resetOtpSent) "Send Reset OTP" else "Update Password",
                        color = NeonMint
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) {
                    Text("Close", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun authTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = NeonMagenta,
    unfocusedBorderColor = GlassBorderLight,
    focusedContainerColor = GlassSurface.copy(alpha = 0.72f),
    unfocusedContainerColor = GlassSurface.copy(alpha = 0.52f),
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary
)
