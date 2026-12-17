package com.arshfaris.xflox.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhoneDisabled
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.arshfaris.xflox.config.AppConfig
import com.arshfaris.xflox.data.findActivity
import com.arshfaris.xflox.model.ChatMessage
import com.arshfaris.xflox.model.FollowStatus
import com.arshfaris.xflox.model.SelfDestructOption
import com.arshfaris.xflox.ui.components.GlassCard
import com.arshfaris.xflox.ui.components.UserAvatar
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
import com.arshfaris.xflox.ui.viewmodel.XfloxViewModel

@Composable
fun ChatScreen(
    peerUid: String,
    viewModel: XfloxViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }

    LaunchedEffect(peerUid) {
        viewModel.openChatWith(peerUid)
    }

    val users by viewModel.users.collectAsStateWithLifecycle()
    val followers by viewModel.followers.collectAsStateWithLifecycle()
    val following by viewModel.following.collectAsStateWithLifecycle()
    val blockedUsers by viewModel.blockedUsers.collectAsStateWithLifecycle()
    val blockedByPeer by viewModel.blockedByActivePeer.collectAsStateWithLifecycle()
    val messages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val mySettings by viewModel.myActiveChatSettings.collectAsStateWithLifecycle()
    val peerSettings by viewModel.peerActiveChatSettings.collectAsStateWithLifecycle()
    val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
    val vaultState by viewModel.vaultState.collectAsStateWithLifecycle()
    val isVaultUnlocked by viewModel.isVaultUnlocked.collectAsStateWithLifecycle()

    val isThisChatLocked = peerUid in vaultState.lockedPeerUids
    val peer = remember(users, peerUid) {
        viewModel.resolvePeerProfile(peerUid)
    }

    var showVaultSetupForChat by remember { mutableStateOf(false) }

    if (isThisChatLocked && !isVaultUnlocked) {
        ChatVaultLockScreen(
            title = "Unlock ${peer.displayName}",
            subtitle = "Protected by Xflox Security Vault",
            targetPeerUid = peerUid,
            viewModel = viewModel,
            onUnlocked = {},
            onBack = onBack
        )
        return
    }

    val followStatus = when {
        peerUid in following && peerUid in followers -> FollowStatus.MUTUAL
        peerUid in following -> FollowStatus.FOLLOWING
        peerUid in followers -> FollowStatus.FOLLOW_BACK
        else -> FollowStatus.NONE
    }
    val isBlockedByMe = peerUid in blockedUsers
    val isMutualUnlocked = followStatus == FollowStatus.MUTUAL && !isBlockedByMe && !blockedByPeer
    val callsLocked = mySettings.callsLocked || peerSettings.callsLocked

    // Toggle FLAG_SECURE on Activity window when Anti-Screenshot Shield is enabled
    DisposableEffect(activity, mySettings.antiScreenshot) {
        if (activity != null) {
            if (mySettings.antiScreenshot) {
                activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            } else {
                activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    var messageDraft by remember { mutableStateOf("") }
    var menuExpanded by remember { mutableStateOf(false) }
    var showTimerDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var pendingCallIsVideo by remember { mutableStateOf<Boolean?>(null) }

    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.setCustomWallpaper(peerUid, uri)
    }

    val photoMessagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.sendPhotoMessage(peerUid, uri)
    }

    val callPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val audioOk = grants[Manifest.permission.RECORD_AUDIO] == true
        val isVideo = pendingCallIsVideo ?: false
        val camOk = !isVideo || grants[Manifest.permission.CAMERA] == true
        pendingCallIsVideo = null
        if (audioOk && camOk) {
            viewModel.startCall(peer, isVideo)
        } else {
            viewModel.postStatusMessage("Microphone/Camera permission required for Agora calls")
        }
    }

    fun launchCallWithPermission(isVideo: Boolean) {
        val needed = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (isVideo) needed.add(Manifest.permission.CAMERA)
        val allGranted = needed.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
        if (allGranted) {
            viewModel.startCall(peer, isVideo)
        } else {
            pendingCallIsVideo = isVideo
            callPermissionLauncher.launch(needed.toTypedArray())
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Custom Chat Wallpaper (uploaded to Supabase, URL stored in Firebase RTDB)
        if (mySettings.wallpaperUrl.isNotBlank()) {
            AsyncImage(
                model = mySettings.wallpaperUrl,
                contentDescription = "Custom chat wallpaper",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CosmicBgTop.copy(alpha = 0.62f))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Ultra-Premium Dark-Neon Glassmorphism Top Bar
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .shadow(
                        elevation = 14.dp,
                        shape = RoundedCornerShape(22.dp),
                        ambientColor = NeonMagenta,
                        spotColor = NeonCyan
                    ),
                cornerRadius = 22.dp,
                borderBrush = Brush.horizontalGradient(
                    listOf(
                        NeonCyan.copy(alpha = 0.55f),
                        NeonMagenta.copy(alpha = 0.55f),
                        NeonViolet.copy(alpha = 0.55f)
                    )
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("chat_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }

                    UserAvatar(
                        photoUrl = peer.photoUrl,
                        displayName = peer.displayName,
                        size = 40.dp
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp)
                    ) {
                        Text(
                            text = peer.displayName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val activeBadges = buildList {
                            if (mySettings.antiScreenshot) add("Shield On")
                            if (mySettings.selfDestructSeconds > 0) {
                                add("Timer ${SelfDestructOption.fromSeconds(mySettings.selfDestructSeconds).label}")
                            }
                            if (callsLocked) add("Calls Locked")
                        }
                        Text(
                            text = if (activeBadges.isNotEmpty()) activeBadges.joinToString(" • ")
                            else if (isMutualUnlocked) "Mutual Unlocked" else "Mutual Lock Active",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isMutualUnlocked) NeonCyan else NeonOrange,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val audioEnabled = isMutualUnlocked && !callsLocked
                    IconButton(
                        onClick = { launchCallWithPermission(isVideo = false) },
                        enabled = audioEnabled,
                        modifier = Modifier.testTag("chat_audio_call_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .then(
                                    if (audioEnabled) Modifier.shadow(
                                        elevation = 10.dp,
                                        shape = CircleShape,
                                        ambientColor = NeonCyan,
                                        spotColor = NeonCyan
                                    ) else Modifier
                                )
                                .clip(CircleShape)
                                .background(
                                    if (audioEnabled) NeonCyan.copy(alpha = 0.18f)
                                    else Color.White.copy(alpha = 0.06f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (audioEnabled) NeonCyan.copy(alpha = 0.75f)
                                    else TextSecondary.copy(alpha = 0.25f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (callsLocked) Icons.Rounded.PhoneDisabled else Icons.Rounded.Call,
                                contentDescription = "Audio Call",
                                tint = if (audioEnabled) NeonCyan else TextSecondary.copy(alpha = 0.45f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = { launchCallWithPermission(isVideo = true) },
                        enabled = audioEnabled,
                        modifier = Modifier.testTag("chat_video_call_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .then(
                                    if (audioEnabled) Modifier.shadow(
                                        elevation = 10.dp,
                                        shape = CircleShape,
                                        ambientColor = NeonMagenta,
                                        spotColor = NeonMagenta
                                    ) else Modifier
                                )
                                .clip(CircleShape)
                                .background(
                                    if (audioEnabled) NeonMagenta.copy(alpha = 0.2f)
                                    else Color.White.copy(alpha = 0.06f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (audioEnabled) NeonMagenta.copy(alpha = 0.8f)
                                    else TextSecondary.copy(alpha = 0.25f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Videocam,
                                contentDescription = "Video Call",
                                tint = if (audioEnabled) NeonMagenta else TextSecondary.copy(alpha = 0.45f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.testTag("chat_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Chat Security & Menu",
                                tint = TextPrimary
                            )
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            containerColor = GlassSurfaceElevated
                        ) {
                            DropdownMenuItem(
                                text = { Text("Custom Wallpaper", color = TextPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Wallpaper, null, tint = NeonCyan)
                                },
                                onClick = {
                                    menuExpanded = false
                                    wallpaperPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            )
                            if (mySettings.wallpaperUrl.isNotBlank()) {
                                DropdownMenuItem(
                                    text = { Text("Reset Wallpaper", color = TextSecondary) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Wallpaper, null, tint = TextSecondary)
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        viewModel.clearCustomWallpaper(peerUid)
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (mySettings.antiScreenshot) "Anti-Screenshot Shield: ON"
                                        else "Anti-Screenshot Shield: OFF",
                                        color = if (mySettings.antiScreenshot) NeonMint else TextPrimary
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Security,
                                        null,
                                        tint = if (mySettings.antiScreenshot) NeonMint else NeonViolet
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    viewModel.toggleAntiScreenshot(peerUid)
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    val label = SelfDestructOption.fromSeconds(mySettings.selfDestructSeconds).label
                                    Text("Self-Destruct Timer ($label)", color = TextPrimary)
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Timer, null, tint = NeonGold)
                                },
                                onClick = {
                                    menuExpanded = false
                                    showTimerDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (mySettings.callsLocked) "Unlock Calls" else "Mute / Lock Calls",
                                        color = TextPrimary
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.PhoneDisabled,
                                        null,
                                        tint = if (mySettings.callsLocked) NeonOrange else TextSecondary
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    viewModel.toggleCallsLocked(peerUid)
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (isBlockedByMe) "Unblock User" else "Block User",
                                        color = if (isBlockedByMe) NeonMint else NeonDanger
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Block,
                                        null,
                                        tint = if (isBlockedByMe) NeonMint else NeonDanger
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    viewModel.toggleBlockPeer(peerUid)
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (isThisChatLocked) "Unlock Chat (Remove from Vault)" else "Lock Chat",
                                        color = if (isThisChatLocked) NeonMint else NeonCyan
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isThisChatLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                        null,
                                        tint = if (isThisChatLocked) NeonMint else NeonCyan
                                    )
                                },
                                modifier = Modifier.testTag("chat_menu_lock_chat"),
                                onClick = {
                                    menuExpanded = false
                                    if (isThisChatLocked) {
                                        viewModel.setChatLocked(peerUid, false)
                                    } else if (vaultState.isConfigured && vaultState.pinHash.isNotBlank()) {
                                        viewModel.setChatLocked(peerUid, true)
                                        viewModel.lockVaultSession()
                                        onBack()
                                    } else {
                                        showVaultSetupForChat = true
                                    }
                                }
                            )
                            HorizontalDivider(color = GlassBorderLight)
                            DropdownMenuItem(
                                text = { Text("Clear Chat History", color = NeonDanger) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.DeleteSweep, null, tint = NeonDanger)
                                },
                                onClick = {
                                    menuExpanded = false
                                    showClearConfirm = true
                                }
                            )
                        }
                    }
                }
            }

            // Messages Stream
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isMutualUnlocked) "No messages yet. Say hello!"
                                else "Chat unlocks once both users follow each other.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    items(messages, key = { it.id }) { msg ->
                        ChatMessageBubble(
                            message = msg,
                            isMine = msg.senderUid == viewModel.currentUserId,
                            nowMillis = nowMillis
                        )
                    }
                }
            }

            // Mutual Follow-Back Lock Banner OR Active Message Composer
            if (!isMutualUnlocked) {
                NeonMutualLockBanner(
                    peerName = peer.displayName,
                    followStatus = followStatus,
                    isBlockedByMe = isBlockedByMe,
                    blockedByPeer = blockedByPeer,
                    onFollowAction = { viewModel.toggleFollow(peerUid) },
                    onUnblockAction = { viewModel.toggleBlockPeer(peerUid) }
                )
            } else {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    cornerRadius = 26.dp,
                    borderBrush = Brush.horizontalGradient(
                        listOf(NeonCyan.copy(alpha = 0.35f), NeonMagenta.copy(alpha = 0.45f))
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = {
                                photoMessagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("chat_photo_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(NeonCyan.copy(alpha = 0.16f))
                                    .border(1.dp, NeonCyan.copy(alpha = 0.55f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Image,
                                    contentDescription = "Send photo",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = messageDraft,
                            onValueChange = { messageDraft = it },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_message_input"),
                            placeholder = { Text("Write a message...", color = TextSecondary) },
                            maxLines = 4,
                            shape = RoundedCornerShape(20.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonMagenta.copy(alpha = 0.7f),
                                unfocusedBorderColor = GlassBorderLight,
                                focusedContainerColor = Color.Black.copy(alpha = 0.32f),
                                unfocusedContainerColor = Color.Black.copy(alpha = 0.22f),
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )

                        IconButton(
                            onClick = {
                                if (messageDraft.isNotBlank()) {
                                    viewModel.sendTextMessage(peerUid, messageDraft)
                                    messageDraft = ""
                                }
                            },
                            modifier = Modifier.testTag("chat_send_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .shadow(
                                        elevation = 10.dp,
                                        shape = CircleShape,
                                        ambientColor = NeonMagenta,
                                        spotColor = NeonOrange
                                    )
                                    .clip(CircleShape)
                                    .background(XfloxPrimaryButtonGradient),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Send",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTimerDialog) {
        AlertDialog(
            onDismissRequest = { showTimerDialog = false },
            containerColor = GlassSurfaceElevated,
            title = { Text("Self-Destruct Timer", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "New messages auto-delete from Firebase after the selected duration:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    SelfDestructOption.entries.forEach { option ->
                        val selected = mySettings.selfDestructSeconds == option.seconds
                        Surface(
                            onClick = {
                                viewModel.updateSelfDestructTimer(peerUid, option.seconds)
                                showTimerDialog = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) NeonMagenta.copy(alpha = 0.25f)
                            else Color.White.copy(alpha = 0.06f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (option == SelfDestructOption.OFF) "Off (Keep Messages)"
                                    else "Auto-delete after ${option.label}",
                                    color = TextPrimary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                                if (selected) {
                                    Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTimerDialog = false }) {
                    Text("Close", color = NeonCyan)
                }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = GlassSurfaceElevated,
            title = { Text("Clear Chat History?", color = TextPrimary) },
            text = {
                Text(
                    "All messages in this conversation will be permanently deleted from Firebase Realtime Database.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearChatHistory(peerUid)
                        showClearConfirm = false
                    }
                ) {
                    Text("Clear All", color = NeonDanger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (showVaultSetupForChat) {
        ChatLockVaultSettingsDialog(
            viewModel = viewModel,
            autoLockPeerUid = peerUid,
            onDismiss = {
                showVaultSetupForChat = false
                if (peerUid in viewModel.vaultState.value.lockedPeerUids) {
                    viewModel.lockVaultSession()
                    onBack()
                }
            }
        )
    }
}

@Composable
private fun NeonMutualLockBanner(
    peerName: String,
    followStatus: FollowStatus,
    isBlockedByMe: Boolean,
    blockedByPeer: Boolean,
    onFollowAction: () -> Unit,
    onUnblockAction: () -> Unit
) {
    val glowBorder = Brush.horizontalGradient(listOf(NeonOrange, NeonMagenta, NeonViolet))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp)
            .shadow(18.dp, RoundedCornerShape(22.dp), ambientColor = NeonMagenta, spotColor = NeonOrange)
            .clip(RoundedCornerShape(22.dp))
            .background(GlassSurface.copy(alpha = 0.94f))
            .border(1.5.dp, glowBorder, RoundedCornerShape(22.dp))
            .padding(18.dp)
            .testTag("mutual_lock_banner")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isBlockedByMe || blockedByPeer) Icons.Rounded.Block else Icons.Rounded.Lock,
                contentDescription = null,
                tint = NeonMagenta,
                modifier = Modifier.size(30.dp)
            )
            Text(
                text = when {
                    isBlockedByMe -> "You blocked $peerName"
                    blockedByPeer -> "Messaging unavailable"
                    followStatus == FollowStatus.FOLLOW_BACK -> "$peerName follows you! Follow back to unlock"
                    followStatus == FollowStatus.FOLLOWING -> "Waiting for $peerName to follow back"
                    else -> "Mutual Follow-Back Required"
                },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(
                text = when {
                    isBlockedByMe -> "Unblock to restore messaging and Agora calling."
                    blockedByPeer -> "This user has restricted messages and calls."
                    else -> "Messages and Agora audio/video calls unlock only when both users follow each other."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )

            if (isBlockedByMe) {
                Button(
                    onClick = onUnblockAction,
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonMint)
                ) {
                    Text("Unblock User", color = CosmicBgTop, fontWeight = FontWeight.Bold)
                }
            } else if (!blockedByPeer && (followStatus == FollowStatus.FOLLOW_BACK || followStatus == FollowStatus.NONE)) {
                Button(
                    onClick = onFollowAction,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("lock_banner_follow_back_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .background(XfloxPrimaryButtonGradient, RoundedCornerShape(16.dp))
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = if (followStatus == FollowStatus.FOLLOW_BACK) "Follow Back" else "Follow",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    isMine: Boolean,
    nowMillis: Long
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        val bubbleShape = RoundedCornerShape(
            topStart = 20.dp,
            topEnd = 20.dp,
            bottomStart = if (isMine) 20.dp else 6.dp,
            bottomEnd = if (isMine) 6.dp else 20.dp
        )
        Column(
            modifier = Modifier
                .widthIn(max = 288.dp)
                .shadow(
                    elevation = 12.dp,
                    shape = bubbleShape,
                    ambientColor = if (isMine) NeonMagenta.copy(alpha = 0.45f) else NeonCyan.copy(alpha = 0.3f),
                    spotColor = if (isMine) NeonViolet.copy(alpha = 0.45f) else NeonCyan.copy(alpha = 0.3f)
                )
                .clip(bubbleShape)
                .background(
                    if (isMine) Brush.linearGradient(listOf(NeonViolet.copy(alpha = 0.78f), NeonMagenta.copy(alpha = 0.78f)))
                    else Brush.linearGradient(listOf(GlassSurfaceElevated.copy(alpha = 0.88f), GlassSurface.copy(alpha = 0.88f)))
                )
                .border(
                    width = 1.dp,
                    color = if (isMine) Color.White.copy(alpha = 0.25f) else NeonCyan.copy(alpha = 0.34f),
                    shape = bubbleShape
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (message.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = message.imageUrl,
                    contentDescription = "Photo message",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
            if (message.text.isNotBlank()) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White
                )
            }
            if (message.expiresAt > 0L) {
                val remainingSec = ((message.expiresAt - nowMillis) / 1000L).coerceAtLeast(0L)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = NeonGold,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Self-destructs in ${remainingSec}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonGold
                    )
                }
            }
        }
    }
}
