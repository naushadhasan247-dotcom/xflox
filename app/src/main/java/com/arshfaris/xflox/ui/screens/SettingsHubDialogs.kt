package com.arshfaris.xflox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arshfaris.xflox.ui.components.CyberGlassPillToggle
import com.arshfaris.xflox.ui.components.GlassCard
import com.arshfaris.xflox.ui.components.UserAvatar
import com.arshfaris.xflox.ui.theme.GlassBorderLight
import com.arshfaris.xflox.ui.theme.GlassSurface
import com.arshfaris.xflox.ui.theme.GlassSurfaceElevated
import com.arshfaris.xflox.ui.theme.NeonCyan
import com.arshfaris.xflox.ui.theme.NeonGold
import com.arshfaris.xflox.ui.theme.NeonMagenta
import com.arshfaris.xflox.ui.theme.NeonMint
import com.arshfaris.xflox.ui.theme.NeonOrange
import com.arshfaris.xflox.ui.theme.TextPrimary
import com.arshfaris.xflox.ui.theme.TextSecondary
import com.arshfaris.xflox.ui.viewmodel.XfloxViewModel

enum class ActiveSettingsSheet {
    HIDDEN_WORDS,
    FAVORITES,
    MUTED_ACCOUNTS,
    CONTENT_PREFERENCES,
    ARCHIVING_DOWNLOADS,
    ACCESSIBILITY,
    LANGUAGE,
    DATA_USAGE,
    TEEN_SUPERVISION,
    YOUR_DASHBOARD,
    ACCOUNT_TYPE,
    ORDERS_PAYMENTS,
    HELP_SUPPORT,
    PRIVACY_CENTER,
    ACCOUNT_STATUS,
    ABOUT_XFLOX
}

@Composable
fun SettingsHubDialogHost(
    sheet: ActiveSettingsSheet,
    viewModel: XfloxViewModel,
    onOpenLiveSupport: () -> Unit,
    onDismiss: () -> Unit
) {
    when (sheet) {
        ActiveSettingsSheet.HIDDEN_WORDS -> HiddenWordsDialog(viewModel, onDismiss)
        ActiveSettingsSheet.FAVORITES -> UserFilterListDialog(
            title = "Favorites",
            subtitle = "Prioritize Reels and Discover updates from your favorite creators.",
            isFavorites = true,
            viewModel = viewModel,
            onDismiss = onDismiss
        )
        ActiveSettingsSheet.MUTED_ACCOUNTS -> UserFilterListDialog(
            title = "Muted Accounts",
            subtitle = "Muted creators are hidden from your Home Discover & Reels feeds.",
            isFavorites = false,
            viewModel = viewModel,
            onDismiss = onDismiss
        )
        ActiveSettingsSheet.CONTENT_PREFERENCES -> ContentPreferencesDialog(viewModel, onDismiss)
        ActiveSettingsSheet.ARCHIVING_DOWNLOADS -> ArchivingDownloadsDialog(viewModel, onDismiss)
        ActiveSettingsSheet.ACCESSIBILITY -> AccessibilityDialog(viewModel, onDismiss)
        ActiveSettingsSheet.LANGUAGE -> LanguageDialog(viewModel, onDismiss)
        ActiveSettingsSheet.DATA_USAGE -> DataUsageDialog(viewModel, onDismiss)
        ActiveSettingsSheet.TEEN_SUPERVISION -> TeenSupervisionDialog(viewModel, onDismiss)
        ActiveSettingsSheet.YOUR_DASHBOARD -> DashboardDialog(viewModel, onDismiss)
        ActiveSettingsSheet.ACCOUNT_TYPE -> AccountTypeDialog(viewModel, onDismiss)
        ActiveSettingsSheet.ORDERS_PAYMENTS -> OrdersPaymentsDialog(viewModel, onDismiss)
        ActiveSettingsSheet.HELP_SUPPORT -> HelpSupportDialog(viewModel, onOpenLiveSupport, onDismiss)
        ActiveSettingsSheet.PRIVACY_CENTER -> PrivacyCenterDialog(onDismiss)
        ActiveSettingsSheet.ACCOUNT_STATUS -> AccountStatusDialog(viewModel, onDismiss)
        ActiveSettingsSheet.ABOUT_XFLOX -> AboutXfloxDialog(onDismiss)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HiddenWordsDialog(viewModel: XfloxViewModel, onDismiss: () -> Unit) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    var wordInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceElevated,
        title = { Text("Hidden Words", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Reels and bio captions containing these words will be automatically filtered from your feed.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = wordInput,
                        onValueChange = { wordInput = it },
                        label = { Text("Add filtered word") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = dialogFieldColors()
                    )
                    IconButton(
                        onClick = {
                            if (wordInput.isNotBlank()) {
                                viewModel.addHiddenWord(wordInput)
                                wordInput = ""
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add hidden word", tint = NeonCyan)
                    }
                }
                if (prefs.hiddenWords.isEmpty()) {
                    Text("No hidden words configured yet.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        prefs.hiddenWords.forEach { word ->
                            InputChip(
                                selected = true,
                                onClick = { viewModel.removeHiddenWord(word) },
                                label = { Text(word) },
                                trailingIcon = {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove $word", modifier = Modifier.size(16.dp))
                                },
                                colors = InputChipDefaults.inputChipColors(
                                    selectedContainerColor = NeonMagenta.copy(alpha = 0.22f),
                                    selectedLabelColor = TextPrimary
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done", color = NeonCyan) }
        }
    )
}

@Composable
private fun UserFilterListDialog(
    title: String,
    subtitle: String,
    isFavorites: Boolean,
    viewModel: XfloxViewModel,
    onDismiss: () -> Unit
) {
    val users by viewModel.users.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val activeSet = if (isFavorites) prefs.favoritesUids else prefs.mutedUids
    val candidates = users.filter { it.uid != viewModel.currentUserId }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceElevated,
        title = { Text(title, color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(subtitle, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                if (candidates.isEmpty()) {
                    Text(
                        text = "No creator accounts loaded yet.",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    candidates.forEach { user ->
                        val selected = user.uid in activeSet
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable {
                                    if (isFavorites) viewModel.toggleFavoriteUser(user.uid)
                                    else viewModel.toggleMutedUser(user.uid)
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            UserAvatar(photoUrl = user.photoUrl, displayName = user.displayName, size = 38.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.displayName, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                                Text(user.handle.ifBlank { user.shortCode }, color = NeonCyan, style = MaterialTheme.typography.labelSmall)
                            }
                            CyberGlassPillToggle(
                                checked = selected,
                                onCheckedChange = {
                                    if (isFavorites) viewModel.toggleFavoriteUser(user.uid)
                                    else viewModel.toggleMutedUser(user.uid)
                                },
                                accentStart = NeonMagenta,
                                accentEnd = NeonCyan
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done", color = NeonCyan) }
        }
    )
}

@Composable
private fun ContentPreferencesDialog(viewModel: XfloxViewModel, onDismiss: () -> Unit) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val modes = listOf("Balanced", "Strict Sensitive Filter", "Creator Discovery Boost")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceElevated,
        title = { Text("Content Preferences", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                modes.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { viewModel.setContentPreferenceMode(mode) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = prefs.contentPreferenceMode == mode,
                            onClick = { viewModel.setContentPreferenceMode(mode) },
                            colors = RadioButtonDefaults.colors(selectedColor = NeonMagenta)
                        )
                        Text(mode, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Save", color = NeonCyan) } }
    )
}

@Composable
private fun ArchivingDownloadsDialog(viewModel: XfloxViewModel, onDismiss: () -> Unit) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceElevated,
        title = { Text("Archiving & Downloading", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Allow saving Stories & Reels locally", color = TextPrimary, modifier = Modifier.weight(1f))
                CyberGlassPillToggle(
                    checked = prefs.allowDownloads,
                    onCheckedChange = { viewModel.setAllowDownloads(it) },
                    accentStart = NeonCyan,
                    accentEnd = NeonMint
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done", color = NeonCyan) } }
    )
}

@Composable
private fun AccessibilityDialog(viewModel: XfloxViewModel, onDismiss: () -> Unit) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceElevated,
        title = { Text("Accessibility", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("High-contrast Reels & Story captions", color = TextPrimary, modifier = Modifier.weight(1f))
                CyberGlassPillToggle(
                    checked = prefs.highContrastCaptions,
                    onCheckedChange = { viewModel.setHighContrastCaptions(it) },
                    accentStart = NeonMint,
                    accentEnd = NeonCyan
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done", color = NeonCyan) } }
    )
}

@Composable
private fun LanguageDialog(viewModel: XfloxViewModel, onDismiss: () -> Unit) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val languages = listOf(
        "English (Auto-Translate)",
        "Hindi (हिन्दी)",
        "Spanish (Español)",
        "French (Français)",
        "Arabic (العربية)",
        "Japanese (日本語)"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceElevated,
        title = { Text("Language & Translations", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                languages.forEach { lang ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { viewModel.setLanguageLabel(lang) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = prefs.languageLabel == lang,
                            onClick = { viewModel.setLanguageLabel(lang) },
                            colors = RadioButtonDefaults.colors(selectedColor = NeonCyan)
                        )
                        Text(lang, color = TextPrimary)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Apply", color = NeonCyan) } }
    )
}

@Composable
private fun DataUsageDialog(viewModel: XfloxViewModel, onDismiss: () -> Unit) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceElevated,
        title = { Text("Data Usage & Media Quality", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "When Data Saver is enabled, Media3 ExoPlayer caps Reels video bitrate to 750 kbps / SD resolution to conserve mobile data.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("ExoPlayer Data Saver", color = TextPrimary)
                    CyberGlassPillToggle(
                        checked = prefs.dataSaverEnabled,
                        onCheckedChange = { viewModel.setDataSaver(it) },
                        accentStart = NeonOrange,
                        accentEnd = NeonMagenta
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done", color = NeonCyan) } }
    )
}

@Composable
private fun TeenSupervisionDialog(viewModel: XfloxViewModel, onDismiss: () -> Unit) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceElevated,
        title = { Text("Supervision for Teen Accounts", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enforces strict mutual-only messaging, filtered discovery, and daily wellness limits for teen profiles.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Enable Teen Safety Guard", color = TextPrimary, modifier = Modifier.weight(1f))
                    CyberGlassPillToggle(
                        checked = prefs.teenSupervisionEnabled,
                        onCheckedChange = { viewModel.setTeenSupervision(it) },
                        accentStart = NeonMint,
                        accentEnd = NeonCyan
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done", color = NeonCyan) } }
    )
}

@Composable
private fun DashboardDialog(viewModel: XfloxViewModel, onDismiss: () -> Unit) {
    val followers by viewModel.followers.collectAsStateWithLifecycle()
    val following by viewModel.following.collectAsStateWithLifecycle()
    val reels by viewModel.reels.collectAsStateWithLifecycle()
    val stories by viewModel.stories.collectAsStateWithLifecycle()
    val profile by viewModel.currentUserProfile.collectAsStateWithLifecycle()

    val myReels = reels.filter { it.authorUid == viewModel.currentUserId }
    val totalLikes = myReels.sumOf { it.likes.size }
    val myStories = stories.count { it.authorUid == viewModel.currentUserId }
    val mutualCount = followers.intersect(following).size

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceElevated,
        title = { Text("Your Dashboard", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Account Mode: ${profile.accountType}",
                    style = MaterialTheme.typography.labelLarge,
                    color = NeonGold
                )
                DashboardStatRow("Followers", followers.size.toString(), NeonOrange)
                DashboardStatRow("Following", following.size.toString(), NeonMagenta)
                DashboardStatRow("Mutual Unlocked Chats", mutualCount.toString(), NeonMint)
                DashboardStatRow("Reels Published", myReels.size.toString(), NeonCyan)
                DashboardStatRow("Total Reel Likes", totalLikes.toString(), NeonGold)
                DashboardStatRow("Active 24h Stories", myStories.toString(), NeonCyan)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = NeonCyan) } }
    )
}

@Composable
private fun DashboardStatRow(label: String, value: String, accent: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(GlassSurface, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
        Text(value, color = accent, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
    }
}

@Composable
private fun AccountTypeDialog(viewModel: XfloxViewModel, onDismiss: () -> Unit) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val types = listOf("Personal", "Creator")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceElevated,
        title = { Text("Account Type & Tools", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Switch between Personal privacy mode and Creator tools with analytics & monetization insights.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                types.forEach { type ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { viewModel.switchAccountType(type) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = prefs.accountType == type,
                            onClick = { viewModel.switchAccountType(type) },
                            colors = RadioButtonDefaults.colors(selectedColor = NeonMagenta)
                        )
                        Text("$type Account", color = TextPrimary)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done", color = NeonCyan) } }
    )
}

@Composable
private fun OrdersPaymentsDialog(viewModel: XfloxViewModel, onDismiss: () -> Unit) {
    val profile by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceElevated,
        title = { Text("Orders & Payments", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Account Standing: ${profile.accountType}",
                    style = MaterialTheme.typography.titleSmall,
                    color = NeonGold
                )
                Text(
                    text = "No active subscription charges or pending orders. Creator payouts and verified digital purchases will appear here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = NeonCyan) } }
    )
}

@Composable
private fun HelpSupportDialog(
    viewModel: XfloxViewModel,
    onOpenLiveSupport: () -> Unit,
    onDismiss: () -> Unit
) {
    val tickets by viewModel.supportTickets.collectAsStateWithLifecycle()
    var category by remember { mutableStateOf("Account") }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceElevated,
        title = { Text("Help & Support", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenLiveSupport()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("help_open_live_chat_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NeonMint.copy(alpha = 0.7f))
                ) {
                    Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = NeonMint)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Live Chat with Xflox Support Team", color = NeonMint)
                }

                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category (Account / Calls / Reels)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = dialogFieldColors()
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_ticket_subject_input"),
                    colors = dialogFieldColors()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Describe your issue") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_ticket_message_input"),
                    colors = dialogFieldColors()
                )

                Button(
                    onClick = {
                        viewModel.submitSupportTicket(category, subject, message) {
                            subject = ""
                            message = ""
                        }
                    },
                    enabled = subject.isNotBlank() && message.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("submit_support_ticket_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta)
                ) {
                    Text("Submit Ticket", color = Color.White, fontWeight = FontWeight.Bold)
                }

                if (tickets.isNotEmpty()) {
                    Text("Your Tickets (${tickets.size})", color = NeonCyan, style = MaterialTheme.typography.labelLarge)
                    tickets.take(3).forEach { ticket ->
                        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(ticket.subject, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                                Text("${ticket.category} • ${ticket.status}", color = NeonMint, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = NeonCyan) } }
    )
}

@Composable
private fun PrivacyCenterDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceElevated,
        title = { Text("Xflox Privacy Center", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PrivacyBullet("Mutual Follow-Back Rule: Messages and Agora calls stay locked until both accounts follow back.")
                PrivacyBullet("Anti-Screenshot Shield: FLAG_SECURE blocks screenshots and screen recordings inside protected chats.")
                PrivacyBullet("Self-Destruct Timers: Configure 10s, 1m, or 24h auto-deletion per conversation.")
                PrivacyBullet("Call Locks & Instant Block: Mute incoming calls while keeping text chat active, or block instantly.")
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Got It", color = NeonCyan) } }
    )
}

@Composable
private fun PrivacyBullet(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
        Icon(Icons.Rounded.Shield, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
        Text(text, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun AccountStatusDialog(viewModel: XfloxViewModel, onDismiss: () -> Unit) {
    val profile by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceElevated,
        title = { Text("Account Status", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = NeonMint, modifier = Modifier.size(28.dp))
                Column {
                    Text(
                        text = if (profile.isSuspended) "Restricted" else "In Good Standing",
                        color = NeonMint,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Your account complies with Xflox Community & Privacy Standards.",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = NeonCyan) } }
    )
}

@Composable
private fun AboutXfloxDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceElevated,
        title = { Text("About Xflox", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Xflox Social • Version 1.0", color = NeonCyan, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Privacy-first social network combining mutual-follow encrypted messaging, 24h Stories, vertical Media3 Reels, Agora RTC HD calls, and XAI smart support.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = NeonCyan) } }
    )
}
