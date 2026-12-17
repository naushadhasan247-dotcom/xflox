package com.arshfaris.xflox.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraFront
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.arshfaris.xflox.model.SecurityQuestionRecord
import com.arshfaris.xflox.model.VaultPresetQuestions
import com.arshfaris.xflox.security.VaultVoiceRecognizer
import com.arshfaris.xflox.ui.components.CyberGlassPillToggle
import com.arshfaris.xflox.ui.components.GlassCard
import com.arshfaris.xflox.ui.components.UserAvatar
import com.arshfaris.xflox.ui.theme.GlassBorderLight
import com.arshfaris.xflox.ui.theme.GlassSurface
import com.arshfaris.xflox.ui.theme.GlassSurfaceElevated
import com.arshfaris.xflox.ui.theme.NeonCyan
import com.arshfaris.xflox.ui.theme.NeonDanger
import com.arshfaris.xflox.ui.theme.NeonGold
import com.arshfaris.xflox.ui.theme.NeonMagenta
import com.arshfaris.xflox.ui.theme.NeonMint
import com.arshfaris.xflox.ui.theme.NeonOrange
import com.arshfaris.xflox.ui.theme.TextPrimary
import com.arshfaris.xflox.ui.theme.TextSecondary
import com.arshfaris.xflox.ui.viewmodel.SecurityQuestionDraft
import com.arshfaris.xflox.ui.viewmodel.XfloxViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatLockVaultSettingsDialog(
    viewModel: XfloxViewModel,
    autoLockPeerUid: String? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val vaultState by viewModel.vaultState.collectAsStateWithLifecycle()
    val users by viewModel.users.collectAsStateWithLifecycle()
    val voiceRecognizer = remember(context) { VaultVoiceRecognizer(context) }

    DisposableEffect(voiceRecognizer) {
        onDispose { voiceRecognizer.stop() }
    }

    var pinInput by remember { mutableStateOf("") }
    var voicePhraseInput by remember { mutableStateOf("") }
    var biometricEnabled by remember(vaultState.biometricEnabled) {
        mutableStateOf(vaultState.biometricEnabled)
    }
    var intruderSelfieEnabled by remember(vaultState.intruderSelfieEnabled) {
        mutableStateOf(vaultState.intruderSelfieEnabled)
    }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val retainedQuestions = remember(vaultState.securityQuestions) {
        mutableStateListOf<SecurityQuestionRecord>().apply {
            addAll(vaultState.securityQuestions)
        }
    }
    val newDraftQuestions = remember {
        mutableStateListOf<SecurityQuestionDraft>().apply {
            if (vaultState.securityQuestions.isEmpty()) {
                add(
                    SecurityQuestionDraft(
                        question = VaultPresetQuestions.first(),
                        plainAnswer = ""
                    )
                )
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        intruderSelfieEnabled = granted
        if (!granted) {
            errorMessage = "Camera permission is needed for automatic Intruder Selfie capture"
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceRecognizer.startListening(
                onListeningChanged = { isRecordingVoice = it },
                onResults = { matches ->
                    matches.firstOrNull()?.let { voicePhraseInput = it }
                },
                onError = { msg -> errorMessage = msg }
            )
        } else {
            errorMessage = "Microphone permission is needed to record your voice passphrase"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceElevated,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = NeonCyan)
                Text("Chat Lock & Vault Security", color = TextPrimary, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Protect private conversations with Fingerprint, Voice Passphrase, Backup PIN, Intruder Selfie capture & Custom Recovery Questions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                // Backup Numeric PIN
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { pinInput = it.filter { c -> c.isDigit() }.take(8) },
                    label = {
                        Text(
                            if (vaultState.pinHash.isNotBlank()) "Backup PIN (Saved — leave blank to keep)"
                            else "Set Backup Numeric PIN (4–6 digits)"
                        )
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_setup_pin_input"),
                    colors = dialogFieldColors()
                )

                // Voice Passphrase + Record Mic Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = voicePhraseInput,
                        onValueChange = { voicePhraseInput = it },
                        label = {
                            Text(
                                if (vaultState.voicePassphraseHash.isNotBlank())
                                    "Voice Passphrase (Saved — enter to replace)"
                                else "Secret Voice Passphrase (optional)"
                            )
                        },
                        placeholder = { Text("e.g. open my xflox vault", color = TextSecondary) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("vault_setup_voice_input"),
                        colors = dialogFieldColors()
                    )
                    IconButton(
                        onClick = {
                            if (
                                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                                PackageManager.PERMISSION_GRANTED
                            ) {
                                voiceRecognizer.startListening(
                                    onListeningChanged = { isRecordingVoice = it },
                                    onResults = { matches ->
                                        matches.firstOrNull()?.let { voicePhraseInput = it }
                                    },
                                    onError = { msg -> errorMessage = msg }
                                )
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier.testTag("vault_setup_voice_mic_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Record voice passphrase",
                            tint = if (isRecordingVoice) NeonMint else NeonMagenta
                        )
                    }
                }

                // Toggles: Biometric & Intruder Selfie
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                        Column {
                            Text("Fingerprint / Biometric Unlock", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                            Text("Use native Android BiometricPrompt", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    CyberGlassPillToggle(
                        checked = biometricEnabled,
                        onCheckedChange = { biometricEnabled = it },
                        accentStart = NeonMagenta,
                        accentEnd = NeonCyan,
                        testTag = "vault_toggle_biometric"
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.CameraFront, contentDescription = null, tint = NeonOrange, modifier = Modifier.size(20.dp))
                        Column {
                            Text("Intruder Selfie (2 Fails)", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                            Text("Saves front-cam photo to Pictures/Xflox_Security", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    CyberGlassPillToggle(
                        checked = intruderSelfieEnabled,
                        onCheckedChange = { checked ->
                            if (checked && ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            } else {
                                intruderSelfieEnabled = checked
                            }
                        },
                        accentStart = NeonOrange,
                        accentEnd = NeonMagenta,
                        testTag = "vault_toggle_intruder_selfie"
                    )
                }

                HorizontalDivider(color = GlassBorderLight)

                // Custom Security Questions Section
                Text(
                    text = "Security Questions (Forgot Password Recovery)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = NeonGold
                )

                // Existing saved questions
                retainedQuestions.forEachIndexed { idx, existing ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(existing.question, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                                Text("Saved & encrypted", color = NeonMint, style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(
                                onClick = { retainedQuestions.removeAt(idx) },
                                modifier = Modifier.testTag("remove_saved_question_$idx")
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remove question", tint = NeonDanger)
                            }
                        }
                    }
                }

                // New/Editable Draft Questions
                newDraftQuestions.forEachIndexed { index, draft ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 14.dp) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Question #${retainedQuestions.size + index + 1}", color = NeonCyan, style = MaterialTheme.typography.labelMedium)
                                IconButton(
                                    onClick = { newDraftQuestions.removeAt(index) }
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove draft", tint = TextSecondary)
                                }
                            }
                            OutlinedTextField(
                                value = draft.question,
                                onValueChange = { updated ->
                                    newDraftQuestions[index] = draft.copy(question = updated)
                                },
                                label = { Text("Security Question (Preset or Custom)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_question_text_$index"),
                                colors = dialogFieldColors()
                            )
                            OutlinedTextField(
                                value = draft.plainAnswer,
                                onValueChange = { updated ->
                                    newDraftQuestions[index] = draft.copy(plainAnswer = updated)
                                },
                                label = { Text("Secret Answer") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_answer_text_$index"),
                                colors = dialogFieldColors()
                            )
                        }
                    }
                }

                // Preset Chips + "Add Your Own Custom Question"
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VaultPresetQuestions.forEach { preset ->
                        AssistChip(
                            onClick = {
                                newDraftQuestions.add(
                                    SecurityQuestionDraft(
                                        id = UUID.randomUUID().toString(),
                                        question = preset,
                                        plainAnswer = ""
                                    )
                                )
                            },
                            label = { Text("+ ${preset.take(24)}...", maxLines = 1) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = GlassSurface,
                                labelColor = NeonCyan
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        newDraftQuestions.add(
                            SecurityQuestionDraft(
                                id = UUID.randomUUID().toString(),
                                question = "",
                                plainAnswer = ""
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("add_custom_question_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.7f))
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = NeonGold)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Your Own Custom Question", color = NeonGold, fontWeight = FontWeight.SemiBold)
                }

                // Manage Locked Chats directly from Settings
                val peers = users.filter { it.uid != viewModel.currentUserId && !it.isSuspended }
                if (peers.isNotEmpty()) {
                    HorizontalDivider(color = GlassBorderLight)
                    Text(
                        text = "Locked Chats (${vaultState.lockedPeerUids.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = NeonMagenta
                    )
                    peers.take(8).forEach { peer ->
                        val isLocked = peer.uid in vaultState.lockedPeerUids
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            UserAvatar(photoUrl = peer.photoUrl, displayName = peer.displayName, size = 34.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(peer.displayName, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                                Text(peer.handle.ifBlank { peer.shortCode }, color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                            }
                            CyberGlassPillToggle(
                                checked = isLocked,
                                onCheckedChange = { locked -> viewModel.setChatLocked(peer.uid, locked) },
                                accentStart = NeonMagenta,
                                accentEnd = NeonCyan
                            )
                        }
                    }
                }

                // Intruder Capture Log inside Settings
                if (vaultState.intruderEvents.isNotEmpty()) {
                    HorizontalDivider(color = GlassBorderLight)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Intruder Selfie Log (${vaultState.intruderEvents.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = NeonDanger
                        )
                        TextButton(onClick = { viewModel.clearIntruderEvents() }) {
                            Text("Clear", color = TextSecondary)
                        }
                    }
                    vaultState.intruderEvents.reversed().take(3).forEach { ev ->
                        val dateText = SimpleDateFormat("MMM d, hh:mm a", Locale.getDefault())
                            .format(Date(ev.timestamp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(GlassSurface, RoundedCornerShape(12.dp))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (ev.savedUri.isNotBlank()) {
                                AsyncImage(
                                    model = ev.savedUri,
                                    contentDescription = "Captured intruder photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            } else {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = NeonDanger)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Failed Attempt #${ev.attemptCount}", color = NeonDanger, style = MaterialTheme.typography.labelMedium)
                                Text("$dateText • ${ev.savedLocationLabel}", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonDanger,
                        modifier = Modifier.testTag("vault_setup_error_text")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    errorMessage = null
                    viewModel.saveVaultConfiguration(
                        rawPin = pinInput,
                        rawVoicePhrase = voicePhraseInput,
                        keepExistingPinIfBlank = vaultState.pinHash.isNotBlank(),
                        keepExistingVoiceIfBlank = vaultState.voicePassphraseHash.isNotBlank(),
                        biometricEnabled = biometricEnabled,
                        intruderSelfieEnabled = intruderSelfieEnabled,
                        retainedExistingQuestions = retainedQuestions.toList(),
                        newQuestionDrafts = newDraftQuestions.toList(),
                        autoLockPeerUid = autoLockPeerUid,
                        onSuccess = onDismiss,
                        onError = { err -> errorMessage = err }
                    )
                },
                modifier = Modifier.testTag("vault_setup_save_button"),
                colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta)
            ) {
                Text(
                    text = if (!autoLockPeerUid.isNullOrBlank()) "Save & Lock Chat" else "Save Vault",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
