package com.arshfaris.xflox.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.arshfaris.xflox.data.findActivity
import com.arshfaris.xflox.security.IntruderSelfieCapturer
import com.arshfaris.xflox.security.VaultBiometricHelper
import com.arshfaris.xflox.security.VaultVoiceRecognizer
import com.arshfaris.xflox.ui.components.GlassCard
import com.arshfaris.xflox.ui.theme.CosmicBgTop
import com.arshfaris.xflox.ui.theme.GlassBorderLight
import com.arshfaris.xflox.ui.theme.GlassSurface
import com.arshfaris.xflox.ui.theme.GlassSurfaceElevated
import com.arshfaris.xflox.ui.theme.NeonCyan
import com.arshfaris.xflox.ui.theme.NeonDanger
import com.arshfaris.xflox.ui.theme.NeonGold
import com.arshfaris.xflox.ui.theme.NeonMagenta
import com.arshfaris.xflox.ui.theme.NeonMint
import com.arshfaris.xflox.ui.theme.NeonOrange
import com.arshfaris.xflox.ui.theme.NeonViolet
import com.arshfaris.xflox.ui.theme.TextPrimary
import com.arshfaris.xflox.ui.theme.TextSecondary
import com.arshfaris.xflox.ui.theme.XfloxPrimaryButtonGradient
import com.arshfaris.xflox.ui.viewmodel.VaultUnlockOutcome
import com.arshfaris.xflox.ui.viewmodel.XfloxViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChatVaultLockScreen(
    title: String,
    subtitle: String,
    targetPeerUid: String,
    viewModel: XfloxViewModel,
    onUnlocked: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val activity = remember(context) { context.findActivity() as? FragmentActivity }
    val scope = rememberCoroutineScope()

    val vaultState by viewModel.vaultState.collectAsStateWithLifecycle()
    val voiceRecognizer = remember(context) { VaultVoiceRecognizer(context) }

    DisposableEffect(voiceRecognizer) {
        onDispose { voiceRecognizer.stop() }
    }

    var pinInput by remember { mutableStateOf("") }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var isErrorFeedback by remember { mutableStateOf(false) }
    var isListeningVoice by remember { mutableStateOf(false) }
    var showRecoveryDialog by remember { mutableStateOf(false) }

    val biometricReady = remember(context, vaultState.biometricEnabled) {
        vaultState.biometricEnabled && VaultBiometricHelper.isAvailable(context) && activity != null
    }

    fun triggerBiometric() {
        val host = activity ?: return
        VaultBiometricHelper.authenticate(
            activity = host,
            title = "Unlock Xflox Chat Vault",
            subtitle = "Confirm your fingerprint or face to open protected chats",
            onAuthenticated = {
                viewModel.unlockWithBiometric()
                onUnlocked()
            },
            onFailureOrError = { err ->
                feedbackMessage = err
                isErrorFeedback = true
            }
        )
    }

    LaunchedEffect(biometricReady) {
        if (biometricReady) {
            triggerBiometric()
        }
    }

    fun handleFailedOutcome(outcome: VaultUnlockOutcome, baseMessage: String) {
        feedbackMessage = "$baseMessage (Attempt ${outcome.failedAttempts})"
        isErrorFeedback = true
        if (outcome.shouldCaptureIntruderSelfie) {
            scope.launch {
                val capture = IntruderSelfieCapturer.captureFrontSelfie(context, lifecycleOwner)
                capture.fold(
                    onSuccess = { res ->
                        viewModel.recordIntruderSelfie(
                            savedUri = res.savedUri,
                            locationLabel = res.locationLabel,
                            targetPeerUid = targetPeerUid,
                            attemptCount = outcome.failedAttempts
                        )
                    },
                    onFailure = {
                        viewModel.recordIntruderSelfie(
                            savedUri = "",
                            locationLabel = "Pictures/Xflox_Security (Camera permission needed)",
                            targetPeerUid = targetPeerUid,
                            attemptCount = outcome.failedAttempts
                        )
                    }
                )
            }
        }
    }

    fun submitPin(pinToVerify: String) {
        if (pinToVerify.length < 4) {
            feedbackMessage = "Enter at least 4 digits"
            isErrorFeedback = true
            return
        }
        scope.launch {
            val outcome = viewModel.attemptPinUnlock(pinToVerify)
            if (outcome.success) {
                pinInput = ""
                onUnlocked()
            } else {
                pinInput = ""
                handleFailedOutcome(outcome, "Incorrect Vault PIN")
            }
        }
    }

    fun startVoiceUnlock() {
        voiceRecognizer.startListening(
            onListeningChanged = { isListeningVoice = it },
            onResults = { matches ->
                if (matches.isEmpty()) {
                    feedbackMessage = "No speech recognized. Try again."
                    isErrorFeedback = true
                    return@startListening
                }
                scope.launch {
                    val outcome = viewModel.attemptVoiceUnlock(matches)
                    if (outcome.success) {
                        onUnlocked()
                    } else {
                        handleFailedOutcome(outcome, "Voice passphrase did not match")
                    }
                }
            },
            onError = { msg ->
                feedbackMessage = msg
                isErrorFeedback = true
            }
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceUnlock()
        } else {
            feedbackMessage = "Microphone permission is required for Voice Passphrase unlock"
            isErrorFeedback = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicBgTop.copy(alpha = 0.96f))
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("vault_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonCyan
                    )
                }
            }

            // Glowing Vault Emblem
            Box(
                modifier = Modifier
                    .size(82.dp)
                    .shadow(22.dp, CircleShape, ambientColor = NeonMagenta, spotColor = NeonCyan)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(NeonViolet.copy(alpha = 0.5f), GlassSurface)
                        )
                    )
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(listOf(NeonCyan, NeonMagenta)),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Chat Vault Locked",
                    tint = NeonCyan,
                    modifier = Modifier.size(36.dp)
                )
            }

            // Intruder Alert Banner if unauthorized attempts were captured
            val latestIntruder = vaultState.intruderEvents.lastOrNull()
            AnimatedVisibility(visible = vaultState.hasUnseenIntruderAlert && latestIntruder != null) {
                if (latestIntruder != null) {
                    val dateText = remember(latestIntruder.timestamp) {
                        SimpleDateFormat("MMM d, hh:mm a", Locale.getDefault())
                            .format(Date(latestIntruder.timestamp))
                    }
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vault_intruder_alert_card"),
                        borderBrush = Brush.horizontalGradient(listOf(NeonDanger, NeonOrange))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (latestIntruder.savedUri.isNotBlank()) {
                                AsyncImage(
                                    model = latestIntruder.savedUri,
                                    contentDescription = "Intruder capture",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, NeonDanger, RoundedCornerShape(12.dp))
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = NeonDanger,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Intruder Alert (${latestIntruder.attemptCount} failed attempts)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = NeonDanger
                                )
                                Text(
                                    text = "$dateText • Saved in ${latestIntruder.savedLocationLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            TextButton(onClick = { viewModel.dismissIntruderAlert() }) {
                                Text("Dismiss", color = NeonCyan)
                            }
                        }
                    }
                }
            }

            // Biometric + Voice Quick Unlock Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (biometricReady) {
                            triggerBiometric()
                        } else {
                            feedbackMessage = "Fingerprint / Biometric hardware not enrolled on this device"
                            isErrorFeedback = true
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag("vault_biometric_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.65f))
                ) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = NeonCyan)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Fingerprint", color = NeonCyan, fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = {
                        if (vaultState.voicePassphraseHash.isBlank()) {
                            feedbackMessage = "Voice passphrase not set yet. Configure it in Settings."
                            isErrorFeedback = true
                        } else if (
                            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                            PackageManager.PERMISSION_GRANTED
                        ) {
                            startVoiceUnlock()
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag("vault_voice_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isListeningVoice) NeonMint else NeonMagenta.copy(alpha = 0.65f)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = null,
                        tint = if (isListeningVoice) NeonMint else NeonMagenta
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isListeningVoice) "Listening..." else "Voice Unlock",
                        color = if (isListeningVoice) NeonMint else NeonMagenta,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Backup Numeric PIN Card
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Enter Backup PIN",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary
                    )

                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() }.take(8)
                            pinInput = clean
                        },
                        label = { Text("Vault PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vault_pin_input"),
                        colors = dialogFieldColors()
                    )

                    // Sleek Touch Keypad (0-9)
                    val keypadRows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("CLR", "0", "DEL")
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        keypadRows.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                row.forEach { keyLabel ->
                                    Surface(
                                        onClick = {
                                            when (keyLabel) {
                                                "CLR" -> pinInput = ""
                                                "DEL" -> if (pinInput.isNotEmpty()) pinInput = pinInput.dropLast(1)
                                                else -> if (pinInput.length < 8) pinInput += keyLabel
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = GlassSurfaceElevated.copy(alpha = 0.85f),
                                        border = BorderStroke(1.dp, GlassBorderLight),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("vault_keypad_$keyLabel")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (keyLabel == "DEL") {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                                    contentDescription = "Backspace",
                                                    tint = TextSecondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            } else {
                                                Text(
                                                    text = keyLabel,
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = if (keyLabel == "CLR") NeonOrange else TextPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!feedbackMessage.isNullOrBlank()) {
                        Text(
                            text = feedbackMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isErrorFeedback) NeonDanger else NeonMint,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("vault_feedback_text")
                        )
                    }

                    Button(
                        onClick = { submitPin(pinInput) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("vault_pin_submit_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .background(XfloxPrimaryButtonGradient, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Unlock Vault",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Forgot Password / Reset Lock button
            TextButton(
                onClick = { showRecoveryDialog = true },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("vault_forgot_password_button")
            ) {
                Icon(Icons.Rounded.Key, contentDescription = null, tint = NeonGold, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Forgot Password / Reset Lock?",
                    color = NeonGold,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    if (showRecoveryDialog) {
        VaultRecoveryQuestionsDialog(
            viewModel = viewModel,
            onDismiss = { showRecoveryDialog = false },
            onResetSuccess = {
                showRecoveryDialog = false
                onUnlocked()
            }
        )
    }
}

@Composable
private fun VaultRecoveryQuestionsDialog(
    viewModel: XfloxViewModel,
    onDismiss: () -> Unit,
    onResetSuccess: () -> Unit
) {
    val vaultState by viewModel.vaultState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val answers = remember { mutableStateMapOf<String, String>() }
    var newPin by remember { mutableStateOf("") }
    var newVoice by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceElevated,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = NeonGold)
                Text("Security Questions Recovery", color = TextPrimary, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (vaultState.securityQuestions.isEmpty()) {
                    Text(
                        text = "No security questions were saved for this vault yet. Set them up in Settings -> Chat Lock & Vault Security.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NeonOrange
                    )
                } else {
                    Text(
                        text = "Answer your saved security questions to reset your Vault PIN & Voice Passphrase:",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    vaultState.securityQuestions.forEachIndexed { index, q ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Q${index + 1}: ${q.question}",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonCyan
                            )
                            OutlinedTextField(
                                value = answers[q.id].orEmpty(),
                                onValueChange = { answers[q.id] = it },
                                label = { Text("Your Answer") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recovery_answer_$index"),
                                colors = dialogFieldColors()
                            )
                        }
                    }

                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { newPin = it.filter { c -> c.isDigit() }.take(8) },
                        label = { Text("Set New Backup PIN (4–6 digits)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recovery_new_pin_input"),
                        colors = dialogFieldColors()
                    )

                    OutlinedTextField(
                        value = newVoice,
                        onValueChange = { newVoice = it },
                        label = { Text("New Voice Passphrase (optional)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recovery_new_voice_input"),
                        colors = dialogFieldColors()
                    )
                }

                if (!errorText.isNullOrBlank()) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonDanger
                    )
                }
            }
        },
        confirmButton = {
            if (vaultState.securityQuestions.isNotEmpty()) {
                Button(
                    onClick = {
                        scope.launch {
                            viewModel.verifySecurityAnswersAndReset(
                                answersByQuestionId = answers.toMap(),
                                newRawPin = newPin,
                                newRawVoicePhrase = newVoice
                            ).fold(
                                onSuccess = { onResetSuccess() },
                                onFailure = { err ->
                                    errorText = err.localizedMessage ?: "Verification failed"
                                }
                            )
                        }
                    },
                    modifier = Modifier.testTag("recovery_submit_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta)
                ) {
                    Text("Verify & Reset Lock", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
