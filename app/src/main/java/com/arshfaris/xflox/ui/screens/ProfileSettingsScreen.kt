package com.arshfaris.xflox.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PermDeviceInformation
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arshfaris.xflox.ui.components.Cyber3DNeonBadge
import com.arshfaris.xflox.ui.components.CyberGlassPillToggle
import com.arshfaris.xflox.ui.components.GlassCard
import com.arshfaris.xflox.ui.components.GradientHeaderTitle
import com.arshfaris.xflox.ui.components.UserAvatar
import com.arshfaris.xflox.ui.theme.GlassBorderLight
import com.arshfaris.xflox.ui.theme.GlassSurface
import com.arshfaris.xflox.ui.theme.NeonCyan
import com.arshfaris.xflox.ui.theme.NeonDanger
import com.arshfaris.xflox.ui.theme.NeonGold
import com.arshfaris.xflox.ui.theme.NeonMagenta
import com.arshfaris.xflox.ui.theme.NeonMint
import com.arshfaris.xflox.ui.theme.NeonOrange
import com.arshfaris.xflox.ui.theme.NeonViolet
import com.arshfaris.xflox.ui.theme.TextPrimary
import com.arshfaris.xflox.ui.theme.TextSecondary
import com.arshfaris.xflox.ui.viewmodel.XfloxViewModel

@Composable
fun ProfileSettingsScreen(
    viewModel: XfloxViewModel,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val profile by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val followers by viewModel.followers.collectAsStateWithLifecycle()
    val following by viewModel.following.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val vaultState by viewModel.vaultState.collectAsStateWithLifecycle()
    val isAdminUser by viewModel.isAdminUser.collectAsStateWithLifecycle()

    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showEditDialog by remember { mutableStateOf(false) }
    var showStoryCreator by remember { mutableStateOf(false) }
    var showVaultSettings by remember { mutableStateOf(false) }
    var showXaiAssistant by remember { mutableStateOf(false) }
    var showLiveSupportChat by remember { mutableStateOf(false) }
    var showAdminPanel by remember { mutableStateOf(false) }
    var activeSheet by remember { mutableStateOf<ActiveSettingsSheet?>(null) }

    fun matchesQuery(title: String, subtitle: String = ""): Boolean {
        if (searchQuery.isBlank()) return true
        return title.contains(searchQuery, ignoreCase = true) ||
            subtitle.contains(searchQuery, ignoreCase = true)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 188.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header with glowing Search Icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    GradientHeaderTitle(text = "Settings")
                    Text(
                        text = "Privacy, Stories, Insights & XAI",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                IconButton(
                    onClick = {
                        showSearchBar = !showSearchBar
                        if (!showSearchBar) searchQuery = ""
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(GlassSurface.copy(alpha = 0.85f))
                        .border(1.dp, NeonCyan.copy(alpha = 0.5f), CircleShape)
                        .testTag("settings_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search settings",
                        tint = NeonCyan
                    )
                }
            }

            AnimatedVisibility(visible = showSearchBar) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search settings, XAI, data saver...", color = TextSecondary) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonCyan) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_search_input"),
                    colors = dialogFieldColors()
                )
            }

            // Profile Identity Card + Your Story (+) + Full Edit Profile (hidden while actively filtering settings)
            if (searchQuery.isBlank()) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        UserAvatar(
                            photoUrl = profile.photoUrl,
                            displayName = profile.displayName,
                            size = 58.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.displayName.ifBlank { "Xflox User" },
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            Text(
                                text = "${profile.handle.ifBlank { "@xflox" }} • ${profile.shortCode}",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonCyan
                            )
                            if (profile.bio.isNotBlank()) {
                                Text(
                                    text = profile.bio,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Text(
                                text = "${prefs.accountType.uppercase()} • ${followers.size} FOLLOWERS • ${following.size} FOLLOWING",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonOrange
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(profile.shortCode))
                                viewModel.postStatusMessage("Copied ${profile.shortCode}")
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("copy_id_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.6f))
                        ) {
                            Text("Copy", color = NeonViolet, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("edit_profile_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.6f))
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit Profile", color = TextPrimary)
                        }

                        OutlinedButton(
                            onClick = { showStoryCreator = true },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("profile_your_story_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f))
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Your Story (+)", color = NeonCyan)
                        }
                    }
                }
            }
            }

            // Secret Admin Control Center (strictly visible ONLY to AppConfig.ADMIN_EMAIL)
            if (isAdminUser && matchesQuery("Admin Control Center", "Suspend users support inbox")) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { showAdminPanel = true }
                            .padding(horizontal = 18.dp, vertical = 14.dp)
                            .testTag("admin_control_center_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Cyber3DNeonBadge(
                            icon = Icons.Rounded.AdminPanelSettings,
                            accent = NeonGold
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Admin Control Center",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = NeonGold
                            )
                            Text(
                                text = "Live user directory, suspend accounts & support inbox",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = NeonGold)
                    }
                }
            }

            // PRIVACY & SECURITY -> CHAT LOCK & VAULT SECURITY
            val showChatVaultRow = matchesQuery(
                "Chat Lock & Vault Security",
                "Biometric Fingerprint Voice Passphrase PIN Intruder Selfie Security Questions"
            )
            if (showChatVaultRow) {
                SettingsSectionCard(title = "PRIVACY & SECURITY", accent = NeonCyan) {
                    SettingsActionRow(
                        icon = Icons.Rounded.Shield,
                        title = "Chat Lock & Vault Security",
                        subtitle = if (vaultState.isConfigured && vaultState.pinHash.isNotBlank()) {
                            "Active • ${vaultState.lockedPeerUids.size} locked chats • ${vaultState.securityQuestions.size} recovery questions"
                        } else {
                            "Set up Fingerprint, Voice Passphrase, PIN, Intruder Selfie & Recovery"
                        },
                        accent = NeonCyan,
                        testTag = "settings_chat_lock_vault",
                        onClick = { showVaultSettings = true }
                    )
                }
            }

            // INTERACTIONS
            val showHiddenWords = matchesQuery("Hidden Words", "filtered words")
            val showInviteFriends = matchesQuery("Follow & Invite Friends", "share xflox")
            if (showHiddenWords || showInviteFriends) {
                SettingsSectionCard(title = "INTERACTIONS", accent = NeonCyan) {
                    if (showHiddenWords) {
                        SettingsActionRow(
                            icon = Icons.Rounded.FilterList,
                            title = "Hidden Words",
                            subtitle = "${prefs.hiddenWords.size} filtered terms active",
                            accent = NeonCyan,
                            testTag = "settings_hidden_words",
                            onClick = { activeSheet = ActiveSettingsSheet.HIDDEN_WORDS }
                        )
                    }
                    if (showHiddenWords && showInviteFriends) SettingsRowDivider()
                    if (showInviteFriends) {
                        SettingsActionRow(
                            icon = Icons.Rounded.Share,
                            title = "Follow & Invite Friends",
                            subtitle = "Share Xflox invite via native share sheet",
                            accent = NeonMagenta,
                            testTag = "settings_invite_friends",
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Join me on Xflox (${profile.handle.ifBlank { profile.shortCode }}) for mutual-follow encrypted chats, 24h Stories & Agora HD calls!"
                                    )
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Invite Friends to Xflox"))
                            }
                        )
                    }
                }
            }

            // WHAT YOU SEE & APP MEDIA
            val mediaItemsVisible = listOf(
                matchesQuery("Favorites"),
                matchesQuery("Muted Accounts"),
                matchesQuery("Content Preferences"),
                matchesQuery("Like & Share Counts"),
                matchesQuery("Device Permissions"),
                matchesQuery("Archiving & Downloading"),
                matchesQuery("Accessibility"),
                matchesQuery("Language & Translations"),
                matchesQuery("Data Usage & Media Quality", "Data Saver ExoPlayer"),
                matchesQuery("Supervision for Teen Accounts")
            ).any { it }

            if (mediaItemsVisible) {
                SettingsSectionCard(title = "WHAT YOU SEE & APP MEDIA", accent = NeonMagenta) {
                    if (matchesQuery("Favorites")) {
                        SettingsActionRow(
                            icon = Icons.Rounded.StarBorder,
                            title = "Favorites",
                            subtitle = "${prefs.favoritesUids.size} creators prioritized",
                            accent = NeonGold,
                            onClick = { activeSheet = ActiveSettingsSheet.FAVORITES }
                        )
                        SettingsRowDivider()
                    }
                    if (matchesQuery("Muted Accounts")) {
                        SettingsActionRow(
                            icon = Icons.AutoMirrored.Rounded.VolumeOff,
                            title = "Muted Accounts",
                            subtitle = "${prefs.mutedUids.size} muted profiles",
                            accent = NeonOrange,
                            onClick = { activeSheet = ActiveSettingsSheet.MUTED_ACCOUNTS }
                        )
                        SettingsRowDivider()
                    }
                    if (matchesQuery("Content Preferences")) {
                        SettingsActionRow(
                            icon = Icons.Rounded.Tune,
                            title = "Content Preferences",
                            subtitle = prefs.contentPreferenceMode,
                            accent = NeonCyan,
                            onClick = { activeSheet = ActiveSettingsSheet.CONTENT_PREFERENCES }
                        )
                        SettingsRowDivider()
                    }
                    if (matchesQuery("Like & Share Counts")) {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.FavoriteBorder,
                            title = "Like & Share Counts",
                            subtitle = "Show like counts on Reels",
                            checked = prefs.showLikeShareCounts,
                            accent = NeonMagenta,
                            testTag = "toggle_like_counts",
                            onCheckedChange = { viewModel.setShowLikeShareCounts(it) }
                        )
                        SettingsRowDivider()
                    }
                    if (matchesQuery("Device Permissions")) {
                        SettingsActionRow(
                            icon = Icons.Rounded.PermDeviceInformation,
                            title = "Device Permissions",
                            subtitle = "Open Android system app permissions",
                            accent = NeonMint,
                            testTag = "settings_device_permissions",
                            onClick = {
                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.fromParts("package", context.packageName, null)
                                }
                                context.startActivity(intent)
                            }
                        )
                        SettingsRowDivider()
                    }
                    if (matchesQuery("Archiving & Downloading")) {
                        SettingsActionRow(
                            icon = Icons.Rounded.Archive,
                            title = "Archiving & Downloading",
                            subtitle = if (prefs.allowDownloads) "Downloads enabled" else "Downloads off",
                            accent = NeonCyan,
                            onClick = { activeSheet = ActiveSettingsSheet.ARCHIVING_DOWNLOADS }
                        )
                        SettingsRowDivider()
                    }
                    if (matchesQuery("Accessibility")) {
                        SettingsActionRow(
                            icon = Icons.Rounded.AccessibilityNew,
                            title = "Accessibility",
                            subtitle = if (prefs.highContrastCaptions) "High-contrast captions on" else "Standard captions",
                            accent = NeonMint,
                            onClick = { activeSheet = ActiveSettingsSheet.ACCESSIBILITY }
                        )
                        SettingsRowDivider()
                    }
                    if (matchesQuery("Language & Translations")) {
                        SettingsActionRow(
                            icon = Icons.Rounded.Language,
                            title = "Language & Translations",
                            subtitle = prefs.languageLabel,
                            accent = NeonCyan,
                            onClick = { activeSheet = ActiveSettingsSheet.LANGUAGE }
                        )
                        SettingsRowDivider()
                    }
                    if (matchesQuery("Data Usage & Media Quality", "Data Saver ExoPlayer")) {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.DataUsage,
                            title = "Data Usage & Media Quality",
                            subtitle = if (prefs.dataSaverEnabled) "ExoPlayer Data Saver ON" else "Full HD Reels streaming",
                            checked = prefs.dataSaverEnabled,
                            accent = NeonOrange,
                            testTag = "toggle_data_saver",
                            onCheckedChange = { viewModel.setDataSaver(it) }
                        )
                        SettingsRowDivider()
                    }
                    if (matchesQuery("Supervision for Teen Accounts")) {
                        SettingsActionRow(
                            icon = Icons.Rounded.FamilyRestroom,
                            title = "Supervision for Teen Accounts",
                            subtitle = if (prefs.teenSupervisionEnabled) "Teen Safety Guard active" else "Configure family safety",
                            accent = NeonMint,
                            onClick = { activeSheet = ActiveSettingsSheet.TEEN_SUPERVISION }
                        )
                    }
                }
            }

            // INSIGHTS, SUPPORT & XAI
            val insightsVisible = listOf(
                matchesQuery("Your Dashboard"),
                matchesQuery("Account Type & Tools"),
                matchesQuery("Orders & Payments"),
                matchesQuery("Help & Support"),
                matchesQuery("XAI Support Assistant", "Gemini AI"),
                matchesQuery("Privacy Center"),
                matchesQuery("Account Status"),
                matchesQuery("About Xflox"),
                matchesQuery("Add Account")
            ).any { it }

            if (insightsVisible) {
                SettingsSectionCard(title = "INSIGHTS, SUPPORT & XAI", accent = NeonGold) {
                    if (matchesQuery("Your Dashboard")) {
                        SettingsActionRow(
                            icon = Icons.Rounded.Analytics,
                            title = "Your Dashboard",
                            subtitle = "${followers.size} followers • ${following.size} following",
                            accent = NeonOrange,
                            onClick = { activeSheet = ActiveSettingsSheet.YOUR_DASHBOARD }
                        )
                        SettingsRowDivider()
                    }
                    if (matchesQuery("Account Type & Tools")) {
                        SettingsActionRow(
                            icon = Icons.Rounded.Badge,
                            title = "Account Type & Tools",
                            subtitle = "${prefs.accountType} Account",
                            accent = NeonMagenta,
                            onClick = { activeSheet = ActiveSettingsSheet.ACCOUNT_TYPE }
                        )
                        SettingsRowDivider()
                    }
                    if (matchesQuery("Orders & Payments")) {
                        SettingsActionRow(
                            icon = Icons.Rounded.Payment,
                            title = "Orders & Payments",
                            subtitle = "Creator payouts & billing status",
                            accent = NeonGold,
                            onClick = { activeSheet = ActiveSettingsSheet.ORDERS_PAYMENTS }
                        )
                        SettingsRowDivider()
                    }
                    if (matchesQuery("Help & Support")) {
                        SettingsActionRow(
                            icon = Icons.AutoMirrored.Rounded.HelpOutline,
                            title = "Help & Support",
                            subtitle = "Submit a ticket or chat with Support Team",
                            accent = NeonMint,
                            testTag = "settings_help_support",
                            onClick = { activeSheet = ActiveSettingsSheet.HELP_SUPPORT }
                        )
                        SettingsRowDivider()
                    }
                    if (matchesQuery("XAI Support Assistant", "Gemini AI")) {
                        SettingsActionRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "XAI Support Assistant",
                            subtitle = "Smart AI assistant + live admin escalation",
                            accent = NeonCyan,
                            testTag = "xai_assistant_button",
                            onClick = { showXaiAssistant = true }
                        )
                        SettingsRowDivider()
                    }
                    if (matchesQuery("Privacy Center")) {
                        SettingsActionRow(
                            icon = Icons.Rounded.PrivacyTip,
                            title = "Privacy Center",
                            subtitle = "Mutual-follow lock, FLAG_SECURE & timers",
                            accent = NeonCyan,
                            onClick = { activeSheet = ActiveSettingsSheet.PRIVACY_CENTER }
                        )
                        SettingsRowDivider()
                    }
                    if (matchesQuery("Account Status")) {
                        SettingsActionRow(
                            icon = Icons.Rounded.VerifiedUser,
                            title = "Account Status",
                            subtitle = if (profile.isSuspended) "Suspended" else "In good standing",
                            accent = NeonMint,
                            onClick = { activeSheet = ActiveSettingsSheet.ACCOUNT_STATUS }
                        )
                        SettingsRowDivider()
                    }
                    if (matchesQuery("About Xflox")) {
                        SettingsActionRow(
                            icon = Icons.Rounded.Info,
                            title = "About Xflox",
                            subtitle = "Version 1.0 • Privacy-first social",
                            accent = NeonViolet,
                            onClick = { activeSheet = ActiveSettingsSheet.ABOUT_XFLOX }
                        )
                        SettingsRowDivider()
                    }
                    if (matchesQuery("Add Account")) {
                        SettingsActionRow(
                            icon = Icons.Rounded.PersonAdd,
                            title = "Add Account",
                            subtitle = "Sign in with another Google or Xflox account",
                            accent = NeonCyan,
                            testTag = "settings_add_account",
                            onClick = onSignOut
                        )
                    }
                }
            }

            // Log Out
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("sign_out_button"),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, NeonDanger.copy(alpha = 0.5f))
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = NeonDanger)
                Spacer(modifier = Modifier.size(10.dp))
                Text(
                    text = "Log Out",
                    color = NeonDanger,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(viewModel = viewModel, onDismiss = { showEditDialog = false })
    }
    if (showStoryCreator) {
        StoryCreatorDialog(viewModel = viewModel, onDismiss = { showStoryCreator = false })
    }
    if (showVaultSettings) {
        ChatLockVaultSettingsDialog(
            viewModel = viewModel,
            onDismiss = { showVaultSettings = false }
        )
    }
    if (showXaiAssistant) {
        XaiSupportAssistantDialog(
            viewModel = viewModel,
            onOpenLiveSupport = {
                showXaiAssistant = false
                showLiveSupportChat = true
            },
            onDismiss = { showXaiAssistant = false }
        )
    }
    if (showLiveSupportChat) {
        LiveSupportChatDialog(
            viewModel = viewModel,
            threadUid = viewModel.currentUserId,
            onDismiss = { showLiveSupportChat = false }
        )
    }
    if (showAdminPanel && isAdminUser) {
        AdminControlCenterDialog(
            viewModel = viewModel,
            onDismiss = { showAdminPanel = false }
        )
    }
    val sheet = activeSheet
    if (sheet != null) {
        SettingsHubDialogHost(
            sheet = sheet,
            viewModel = viewModel,
            onOpenLiveSupport = { showLiveSupportChat = true },
            onDismiss = { activeSheet = null }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    accent: Color,
    content: @Composable () -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(vertical = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
            )
            content()
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    testTag: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Cyber3DNeonBadge(icon = icon, accent = accent)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Cyber3DNeonBadge(icon = icon, accent = accent)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        CyberGlassPillToggle(
            checked = checked,
            onCheckedChange = onCheckedChange,
            accentStart = accent,
            accentEnd = NeonCyan,
            testTag = testTag
        )
    }
}

@Composable
private fun SettingsRowDivider() {
    HorizontalDivider(
        color = GlassBorderLight.copy(alpha = 0.35f),
        modifier = Modifier.padding(horizontal = 18.dp)
    )
}
