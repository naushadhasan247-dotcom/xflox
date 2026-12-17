package com.arshfaris.xflox.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arshfaris.xflox.model.FollowStatus
import com.arshfaris.xflox.model.UserProfile
import com.arshfaris.xflox.ui.components.FollowActionButton
import com.arshfaris.xflox.ui.components.GlassCard
import com.arshfaris.xflox.ui.components.GradientHeaderTitle
import com.arshfaris.xflox.ui.components.TopProfileCrownButton
import com.arshfaris.xflox.ui.components.UserAvatar
import com.arshfaris.xflox.ui.theme.GlassSurface
import com.arshfaris.xflox.ui.theme.NeonCyan
import com.arshfaris.xflox.ui.theme.NeonMagenta
import com.arshfaris.xflox.ui.theme.NeonMint
import com.arshfaris.xflox.ui.theme.NeonOrange
import com.arshfaris.xflox.ui.theme.NeonViolet
import com.arshfaris.xflox.ui.theme.TextPrimary
import com.arshfaris.xflox.ui.theme.TextSecondary
import com.arshfaris.xflox.ui.viewmodel.XfloxViewModel

@Composable
fun ChatListScreen(
    viewModel: XfloxViewModel,
    onOpenChat: (String) -> Unit,
    onBackHome: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val users by viewModel.chatPeers.collectAsStateWithLifecycle()
    val followers by viewModel.followers.collectAsStateWithLifecycle()
    val following by viewModel.following.collectAsStateWithLifecycle()
    val blockedUsers by viewModel.blockedUsers.collectAsStateWithLifecycle()
    val vaultState by viewModel.vaultState.collectAsStateWithLifecycle()
    val isVaultUnlocked by viewModel.isVaultUnlocked.collectAsStateWithLifecycle()

    var showMutualOnly by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showVaultGate by remember { mutableStateOf(false) }
    var showVaultSettings by remember { mutableStateOf(false) }

    val basePeers = remember(users, followers, following, showMutualOnly, searchQuery, viewModel.currentUserId) {
        users
            .filter { it.uid != viewModel.currentUserId && !it.isSuspended }
            .filter { user ->
                searchQuery.isBlank() ||
                    user.displayName.contains(searchQuery, ignoreCase = true) ||
                    user.handle.contains(searchQuery, ignoreCase = true) ||
                    user.shortCode.contains(searchQuery, ignoreCase = true)
            }
            .filter { user ->
                if (!showMutualOnly) true
                else (user.uid in following && user.uid in followers)
            }
            .sortedByDescending { (it.uid in following && it.uid in followers) }
    }

    val lockedPeers = remember(users, vaultState.lockedPeerUids, viewModel.currentUserId) {
        users.filter {
            it.uid != viewModel.currentUserId && !it.isSuspended && it.uid in vaultState.lockedPeerUids
        }
    }

    val peers = remember(basePeers, vaultState.lockedPeerUids) {
        basePeers.filter { it.uid !in vaultState.lockedPeerUids }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onBackHome,
                        modifier = Modifier.testTag("chat_list_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Home",
                            tint = TextPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        GradientHeaderTitle(text = "Messages")
                        Text(
                            text = "Mutual follow-back unlocks encrypted chat & Agora calls",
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
                            .border(1.dp, NeonCyan.copy(alpha = 0.55f), CircleShape)
                            .testTag("chat_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search chats",
                            tint = NeonCyan
                        )
                    }
                    TopProfileCrownButton(
                        onClick = onOpenProfile,
                        testTag = "top_profile_button"
                    )
                }
            }

            item {
                AnimatedVisibility(visible = showSearchBar) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search chats by name or @username", color = TextSecondary) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonCyan) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_search_input"),
                        colors = dialogFieldColors()
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = !showMutualOnly,
                        onClick = { showMutualOnly = false },
                        label = { Text("All Connections") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonMagenta.copy(alpha = 0.24f),
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("filter_all_chats")
                    )
                    FilterChip(
                        selected = showMutualOnly,
                        onClick = { showMutualOnly = true },
                        label = { Text("Mutual Unlocked") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonMint.copy(alpha = 0.2f),
                            selectedLabelColor = NeonCyan
                        ),
                        modifier = Modifier.testTag("filter_mutual_chats")
                    )
                }
            }

            if (lockedPeers.isNotEmpty()) {
                item(key = "locked_chats_vault_section") {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable {
                                if (!isVaultUnlocked) {
                                    if (vaultState.isConfigured && vaultState.pinHash.isNotBlank()) {
                                        showVaultGate = true
                                    } else {
                                        showVaultSettings = true
                                    }
                                }
                            }
                            .testTag("locked_chats_vault_card"),
                        borderBrush = Brush.horizontalGradient(
                            listOf(NeonCyan.copy(alpha = 0.65f), NeonMagenta.copy(alpha = 0.65f), NeonViolet.copy(alpha = 0.65f))
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(NeonViolet.copy(alpha = 0.25f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isVaultUnlocked) Icons.Rounded.LockOpen else Icons.Rounded.Security,
                                        contentDescription = "Locked Chats Vault",
                                        tint = if (isVaultUnlocked) NeonMint else NeonCyan
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Locked Chats (${lockedPeers.size})",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = if (isVaultUnlocked) {
                                            "Vault unlocked • Tap a chat to enter"
                                        } else {
                                            "Tap to unlock with Fingerprint, Voice or PIN"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isVaultUnlocked) NeonMint else NeonCyan
                                    )
                                }
                                if (isVaultUnlocked) {
                                    OutlinedButton(
                                        onClick = { viewModel.lockVaultSession() },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.6f))
                                    ) {
                                        Text("Lock", color = NeonMagenta)
                                    }
                                }
                            }

                            if (isVaultUnlocked) {
                                lockedPeers.forEach { lockedPeer ->
                                    LockedPeerRow(
                                        peer = lockedPeer,
                                        onOpen = { onOpenChat(lockedPeer.uid) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (peers.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (showMutualOnly) "No Mutual Connections Yet" else "No Chats Available",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Follow users in Discover and have them follow you back to unlock private messaging and Agora video calls.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(peers, key = { it.uid }) { peer ->
                    val status = when {
                        peer.uid in following && peer.uid in followers -> FollowStatus.MUTUAL
                        peer.uid in following -> FollowStatus.FOLLOWING
                        peer.uid in followers -> FollowStatus.FOLLOW_BACK
                        else -> FollowStatus.NONE
                    }
                    val isBlocked = peer.uid in blockedUsers
                    val isMutual = status == FollowStatus.MUTUAL && !isBlocked

                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { onOpenChat(peer.uid) }
                            .testTag("chat_list_item_${peer.uid}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            UserAvatar(
                                photoUrl = peer.photoUrl,
                                displayName = peer.displayName,
                                size = 50.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = peer.displayName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isMutual) Icons.Rounded.VerifiedUser else Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = if (isMutual) NeonMint else NeonOrange,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = when {
                                            isBlocked -> "Blocked"
                                            isMutual -> "Unlocked • Tap to message or call"
                                            status == FollowStatus.FOLLOW_BACK -> "Follow back to unlock"
                                            status == FollowStatus.FOLLOWING -> "Waiting for follow back"
                                            else -> "Locked • Follow each other"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isMutual) NeonCyan else TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (!isMutual && !isBlocked) {
                                FollowActionButton(
                                    status = status,
                                    onClick = { viewModel.toggleFollow(peer.uid) },
                                    testTag = "chat_list_follow_${peer.uid}"
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(NeonMint.copy(alpha = 0.14f))
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = if (isBlocked) "Blocked" else "Open",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isBlocked) NeonOrange else NeonMint
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showVaultGate && !isVaultUnlocked) {
            BackHandler { showVaultGate = false }
            ChatVaultLockScreen(
                title = "Locked Chats Vault",
                subtitle = "${lockedPeers.size} protected conversations",
                targetPeerUid = lockedPeers.firstOrNull()?.uid.orEmpty(),
                viewModel = viewModel,
                onUnlocked = { showVaultGate = false },
                onBack = { showVaultGate = false }
            )
        }

        if (showVaultSettings) {
            ChatLockVaultSettingsDialog(
                viewModel = viewModel,
                onDismiss = { showVaultSettings = false }
            )
        }
    }
}

@Composable
private fun LockedPeerRow(
    peer: UserProfile,
    onOpen: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GlassSurface.copy(alpha = 0.72f))
            .clickable(onClick = onOpen)
            .padding(10.dp)
            .testTag("locked_vault_peer_${peer.uid}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        UserAvatar(
            photoUrl = peer.photoUrl,
            displayName = peer.displayName,
            size = 40.dp
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = peer.displayName,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = peer.handle.ifBlank { peer.shortCode },
                style = MaterialTheme.typography.labelSmall,
                color = NeonCyan
            )
        }
        Icon(
            imageVector = Icons.Rounded.LockOpen,
            contentDescription = "Open unlocked chat",
            tint = NeonMint,
            modifier = Modifier.size(18.dp)
        )
    }
}
