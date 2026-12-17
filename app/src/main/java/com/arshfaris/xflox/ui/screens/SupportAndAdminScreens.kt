package com.arshfaris.xflox.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.arshfaris.xflox.ui.components.CosmicBackdrop
import com.arshfaris.xflox.ui.components.GlassCard
import com.arshfaris.xflox.ui.components.GradientHeaderTitle
import com.arshfaris.xflox.ui.components.UserAvatar
import com.arshfaris.xflox.ui.theme.CosmicBgTop
import com.arshfaris.xflox.ui.theme.GlassBorderLight
import com.arshfaris.xflox.ui.theme.GlassSurface
import com.arshfaris.xflox.ui.theme.NeonCyan
import com.arshfaris.xflox.ui.theme.NeonDanger
import com.arshfaris.xflox.ui.theme.NeonGold
import com.arshfaris.xflox.ui.theme.NeonMagenta
import com.arshfaris.xflox.ui.theme.NeonMint
import com.arshfaris.xflox.ui.theme.NeonOrange
import com.arshfaris.xflox.ui.theme.TextPrimary
import com.arshfaris.xflox.ui.theme.TextSecondary
import com.arshfaris.xflox.ui.theme.XfloxPrimaryButtonGradient
import com.arshfaris.xflox.ui.viewmodel.XfloxViewModel

@Composable
fun XaiSupportAssistantDialog(
    viewModel: XfloxViewModel,
    onOpenLiveSupport: () -> Unit,
    onDismiss: () -> Unit
) {
    val messages by viewModel.xaiMessages.collectAsStateWithLifecycle()
    val isStreaming by viewModel.xaiStreaming.collectAsStateWithLifecycle()
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val quickPrompts = remember {
        listOf(
            "How do mutual chats unlock?",
            "How do Agora calls & privacy locks work?",
            "How do I appeal an account suspension?"
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CosmicBackdrop {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .imePadding()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NeonCyan)
                        Column {
                            Text(
                                text = "XAI Support Assistant",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            Text(
                                text = "Powered by Xflox Smart Support",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("xai_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close XAI Assistant", tint = TextPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickPrompts) { prompt ->
                        AssistChip(
                            onClick = { viewModel.sendXaiPrompt(prompt) },
                            label = { Text(prompt, maxLines = 1) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = GlassSurface,
                                labelColor = NeonCyan
                            ),
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (msg.isFromUser) Arrangement.End else Arrangement.Start
                        ) {
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 310.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        when {
                                            msg.isError -> NeonDanger.copy(alpha = 0.16f)
                                            msg.isFromUser -> NeonMagenta.copy(alpha = 0.24f)
                                            else -> GlassSurface.copy(alpha = 0.85f)
                                        }
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = when {
                                            msg.isError -> NeonDanger.copy(alpha = 0.5f)
                                            msg.isFromUser -> NeonMagenta.copy(alpha = 0.55f)
                                            else -> NeonCyan.copy(alpha = 0.35f)
                                        },
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .padding(14.dp)
                            ) {
                                if (!msg.isFromUser && msg.text.isBlank() && isStreaming) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = NeonCyan,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (msg.isError) NeonDanger else TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onOpenLiveSupport,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("escalate_live_support_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .background(XfloxPrimaryButtonGradient, RoundedCornerShape(14.dp))
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Chat with Xflox Support Team",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = { Text("Ask XAI anything...", color = TextSecondary) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("xai_prompt_input"),
                        maxLines = 3,
                        shape = RoundedCornerShape(18.dp),
                        colors = dialogFieldColors()
                    )
                    IconButton(
                        enabled = input.isNotBlank() && !isStreaming,
                        onClick = {
                            val prompt = input
                            input = ""
                            viewModel.sendXaiPrompt(prompt)
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(NeonCyan.copy(alpha = 0.2f))
                            .testTag("xai_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Ask XAI", tint = NeonCyan)
                    }
                }
            }
        }
    }
}

@Composable
fun LiveSupportChatDialog(
    viewModel: XfloxViewModel,
    threadUid: String,
    titleOverride: String? = null,
    onDismiss: () -> Unit
) {
    LaunchedEffect(threadUid) {
        viewModel.openSupportThread(threadUid)
    }

    val messages by viewModel.supportChatMessages.collectAsStateWithLifecycle()
    val profile by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdminUser.collectAsStateWithLifecycle()
    var text by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val attachmentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.sendSupportChatMessage(
                threadUid = threadUid,
                text = text.ifBlank { "Appeal screenshot attached" },
                attachmentUri = uri
            )
            text = ""
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CosmicBackdrop {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .imePadding()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = NeonMint)
                        Column {
                            Text(
                                text = titleOverride ?: "Xflox Admin Support",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "UID: ${threadUid.take(12)} • ${profile.handle.ifBlank { profile.shortCode }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("support_chat_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close Support Chat", tint = TextPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (messages.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Send your message or appeal screenshot here. Every message syncs directly to Xflox Admin Support.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(messages, key = { it.id }) { msg ->
                            val isMine = if (isAdmin && threadUid != viewModel.currentUserId) {
                                msg.isAdmin
                            } else {
                                !msg.isAdmin && msg.senderUid == viewModel.currentUserId
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                            ) {
                                Column(
                                    modifier = Modifier
                                        .widthIn(max = 300.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(
                                            if (msg.isAdmin) NeonCyan.copy(alpha = 0.2f)
                                            else NeonMagenta.copy(alpha = 0.22f)
                                        )
                                        .border(
                                            1.dp,
                                            if (msg.isAdmin) NeonCyan.copy(alpha = 0.55f)
                                            else GlassBorderLight,
                                            RoundedCornerShape(18.dp)
                                        )
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (msg.isAdmin) "Xflox Admin" else msg.senderName.ifBlank { msg.senderHandle },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (msg.isAdmin) NeonCyan else NeonGold
                                    )
                                    if (msg.attachmentUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = msg.attachmentUrl,
                                            contentDescription = "Support attachment",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(160.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                    }
                                    if (msg.text.isNotBlank()) {
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            attachmentPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("support_chat_attach_button")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = "Attach screenshot", tint = NeonCyan)
                    }
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        placeholder = { Text("Write to Xflox Support...", color = TextSecondary) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("support_chat_input"),
                        maxLines = 3,
                        shape = RoundedCornerShape(18.dp),
                        colors = dialogFieldColors()
                    )
                    IconButton(
                        enabled = text.isNotBlank(),
                        onClick = {
                            val draft = text
                            text = ""
                            viewModel.sendSupportChatMessage(threadUid = threadUid, text = draft)
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(NeonMint.copy(alpha = 0.2f))
                            .testTag("support_chat_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send support message", tint = NeonMint)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminControlCenterDialog(
    viewModel: XfloxViewModel,
    onDismiss: () -> Unit
) {
    val allUsers by viewModel.users.collectAsStateWithLifecycle()
    val threads by viewModel.allSupportThreads.collectAsStateWithLifecycle()
    val tickets by viewModel.allAdminTickets.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(0) } // 0 = Users, 1 = Support Inbox
    var search by remember { mutableStateOf("") }
    var activeReplyThreadUid by remember { mutableStateOf<String?>(null) }
    var activeReplyTitle by remember { mutableStateOf<String?>(null) }

    val filteredUsers = remember(allUsers, search) {
        allUsers.filter { u ->
            search.isBlank() ||
                u.displayName.contains(search, ignoreCase = true) ||
                u.handle.contains(search, ignoreCase = true) ||
                u.email.contains(search, ignoreCase = true)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CosmicBackdrop {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = NeonGold)
                        Column {
                            Text(
                                text = "Admin Control Center",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            Text(
                                text = "${allUsers.size} Users • ${threads.size} Live Chats • ${tickets.size} Tickets",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonGold
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close Admin Panel", tint = TextPrimary)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        label = { Text("User Directory") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonMagenta.copy(alpha = 0.25f),
                            selectedLabelColor = Color.White
                        )
                    )
                    FilterChip(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        label = { Text("Support Inbox (${threads.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan.copy(alpha = 0.25f),
                            selectedLabelColor = NeonCyan
                        )
                    )
                }

                if (activeTab == 0) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search @username or email", color = TextSecondary) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonCyan) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = dialogFieldColors()
                    )

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredUsers, key = { it.uid }) { user ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        UserAvatar(photoUrl = user.photoUrl, displayName = user.displayName, size = 44.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = user.displayName.ifBlank { user.handle },
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextPrimary
                                            )
                                            Text(
                                                text = "${user.handle.ifBlank { user.shortCode }} • ${user.email.ifBlank { "No email" }}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NeonCyan,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = if (user.isSuspended) "SUSPENDED" else "ACTIVE",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (user.isSuspended) NeonDanger else NeonMint
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                viewModel.toggleUserSuspended(user.uid, !user.isSuspended)
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (user.isSuspended) NeonMint else NeonDanger
                                            )
                                        ) {
                                            Icon(
                                                imageVector = if (user.isSuspended) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                                                contentDescription = null,
                                                tint = if (user.isSuspended) NeonMint else NeonDanger
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (user.isSuspended) "Unsuspend" else "Suspend",
                                                color = if (user.isSuspended) NeonMint else NeonDanger
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                activeReplyThreadUid = user.uid
                                                activeReplyTitle = "Support • ${user.handle.ifBlank { user.displayName }}"
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f))
                                        ) {
                                            Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = NeonCyan)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Reply", color = NeonCyan)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(threads, key = { it.userUid }) { thread ->
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable {
                                        activeReplyThreadUid = thread.userUid
                                        activeReplyTitle = "Chat • ${thread.handle.ifBlank { thread.displayName }}"
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${thread.displayName} (${thread.handle})",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        if (thread.isSuspended) {
                                            Text("SUSPENDED", color = NeonDanger, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    Text(
                                        text = thread.email.ifBlank { "UID: ${thread.userUid}" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan
                                    )
                                    Text(
                                        text = thread.lastMessage,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (tickets.isNotEmpty()) {
                            item {
                                Text(
                                    text = "RECENT SUPPORT TICKETS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NeonOrange,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                            items(tickets, key = { it.id }) { ticket ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "[${ticket.category}] ${ticket.subject}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "${ticket.displayName} • ${ticket.email}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NeonCyan
                                        )
                                        Text(
                                            text = ticket.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val replyTarget = activeReplyThreadUid
    if (replyTarget != null) {
        LiveSupportChatDialog(
            viewModel = viewModel,
            threadUid = replyTarget,
            titleOverride = activeReplyTitle,
            onDismiss = { activeReplyThreadUid = null }
        )
    }
}

@Composable
fun SuspendedAccountScreen(
    viewModel: XfloxViewModel,
    onSignOut: () -> Unit
) {
    var showSupportChat by remember { mutableStateOf(false) }

    CosmicBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(modifier = Modifier.widthIn(max = 460.dp)) {
                Column(
                    modifier = Modifier.padding(26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(NeonDanger.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Block,
                            contentDescription = "Account Suspended",
                            tint = NeonDanger,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    GradientHeaderTitle(text = "Suspended")
                    Text(
                        text = "Your Xflox Account is Suspended",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = NeonDanger,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Access to Reels, Discover, and social chats is currently locked. Tap below to message Xflox Admin Support or submit a screenshot appeal.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )

                    Button(
                        onClick = { showSupportChat = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("suspended_contact_support_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .background(XfloxPrimaryButtonGradient, RoundedCornerShape(16.dp)),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Contact Help & Support", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("suspended_sign_out_button"),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, GlassBorderLight)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = TextSecondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign Out", color = TextSecondary)
                    }
                }
            }
        }
    }

    if (showSupportChat) {
        LiveSupportChatDialog(
            viewModel = viewModel,
            threadUid = viewModel.currentUserId,
            titleOverride = "Account Suspension Appeal",
            onDismiss = { showSupportChat = false }
        )
    }
}
