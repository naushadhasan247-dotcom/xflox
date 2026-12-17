package com.arshfaris.xflox.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.arshfaris.xflox.ads.MultiNetworkBannerAd
import com.arshfaris.xflox.model.CameraFilterPreset
import com.arshfaris.xflox.model.FeedPost
import com.arshfaris.xflox.model.FollowStatus
import com.arshfaris.xflox.model.StoryItem
import com.arshfaris.xflox.model.UserProfile
import com.arshfaris.xflox.ui.components.FollowActionButton
import com.arshfaris.xflox.ui.components.GlassCard
import com.arshfaris.xflox.ui.components.GradientHeaderTitle
import com.arshfaris.xflox.ui.components.TopNeonSymbolButton
import com.arshfaris.xflox.ui.components.TopProfileCrownButton
import com.arshfaris.xflox.ui.components.UserAvatar
import com.arshfaris.xflox.ui.components.XfloxVectorSymbol
import com.arshfaris.xflox.ui.theme.GlassBorderLight
import com.arshfaris.xflox.ui.theme.GlassSurface
import com.arshfaris.xflox.ui.theme.NeonCyan
import com.arshfaris.xflox.ui.theme.NeonGold
import com.arshfaris.xflox.ui.theme.NeonMagenta
import com.arshfaris.xflox.ui.theme.NeonMint
import com.arshfaris.xflox.ui.theme.NeonOrange
import com.arshfaris.xflox.ui.theme.TextPrimary
import com.arshfaris.xflox.ui.theme.TextSecondary
import com.arshfaris.xflox.ui.viewmodel.XfloxViewModel

@Composable
fun HomeScreen(
    viewModel: XfloxViewModel,
    onOpenChat: (String) -> Unit,
    onOpenChatTab: () -> Unit,
    onOpenReels: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val currentUser by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val allUsers by viewModel.users.collectAsStateWithLifecycle()
    val followers by viewModel.followers.collectAsStateWithLifecycle()
    val following by viewModel.following.collectAsStateWithLifecycle()
    val stories by viewModel.stories.collectAsStateWithLifecycle()
    val feedPosts by viewModel.feedPosts.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val selectedAdNetwork by viewModel.selectedAdNetwork.collectAsStateWithLifecycle()

    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showStoryCreator by remember { mutableStateOf(false) }
    var viewingStory by remember { mutableStateOf<StoryItem?>(null) }

    val otherUsers = remember(allUsers, currentUser.uid, searchQuery, prefs.mutedUids, prefs.hiddenWords) {
        allUsers
            .filter { it.uid != currentUser.uid && it.uid !in prefs.mutedUids && !it.isSuspended }
            .filter { user ->
                prefs.hiddenWords.none { w ->
                    user.bio.contains(w, ignoreCase = true) || user.displayName.contains(w, ignoreCase = true)
                }
            }
            .filter {
                searchQuery.isBlank() ||
                    it.displayName.contains(searchQuery, ignoreCase = true) ||
                    it.handle.contains(searchQuery, ignoreCase = true) ||
                    it.shortCode.contains(searchQuery, ignoreCase = true)
            }
    }

    val visibleStories = remember(stories, prefs.mutedUids) {
        stories.filter { it.authorUid !in prefs.mutedUids }
    }

    val visiblePosts = remember(feedPosts, prefs.mutedUids, prefs.hiddenWords, searchQuery) {
        feedPosts
            .filter { it.authorUid !in prefs.mutedUids }
            .filter { post ->
                prefs.hiddenWords.none { w ->
                    post.caption.contains(w, ignoreCase = true) || post.authorName.contains(w, ignoreCase = true)
                }
            }
            .filter { post ->
                searchQuery.isBlank() ||
                    post.caption.contains(searchQuery, ignoreCase = true) ||
                    post.authorName.contains(searchQuery, ignoreCase = true) ||
                    post.authorHandle.contains(searchQuery, ignoreCase = true)
            }
    }

    val mutualCount = remember(followers, following) {
        followers.intersect(following).size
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
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 12.dp,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        GradientHeaderTitle(text = "Discover")
                        Text(
                            text = "Connect, Stories & mutual chats",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = {
                                showSearchBar = !showSearchBar
                                if (!showSearchBar) searchQuery = ""
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(GlassSurface.copy(alpha = 0.84f))
                                .border(1.dp, NeonCyan.copy(alpha = 0.55f), CircleShape)
                                .testTag("top_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search creators",
                                tint = NeonCyan
                            )
                        }
                        TopNeonSymbolButton(
                            symbol = XfloxVectorSymbol.VORTEX_LENS_REELS,
                            contentDescription = "Open Reels",
                            accentColor = NeonMagenta,
                            onClick = onOpenReels,
                            testTag = "top_reels_button"
                        )
                        TopNeonSymbolButton(
                            symbol = XfloxVectorSymbol.QUANTUM_WAVE_CHAT,
                            contentDescription = "Open Chats",
                            accentColor = NeonCyan,
                            onClick = onOpenChatTab,
                            testTag = "top_chat_button"
                        )
                        TopProfileCrownButton(
                            onClick = onOpenProfile,
                            testTag = "top_profile_button"
                        )
                    }
                }
            }

            item {
                AnimatedVisibility(visible = showSearchBar) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("discover_search_input"),
                        placeholder = {
                            Text(
                                "Search by @username, name, or XF-ID",
                                color = TextSecondary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search users",
                                tint = NeonCyan
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonMagenta,
                            unfocusedBorderColor = GlassBorderLight,
                            focusedContainerColor = GlassSurface.copy(alpha = 0.72f),
                            unfocusedContainerColor = GlassSurface.copy(alpha = 0.55f),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                }
            }

            item {
                StoryStripRow(
                    currentUser = currentUser,
                    stories = visibleStories,
                    onCreateStory = { showStoryCreator = true },
                    onOpenStory = { story -> viewingStory = story }
                )
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatBadge(
                            label = "FOLLOWERS",
                            value = followers.size.toString(),
                            accent = NeonOrange
                        )
                        StatBadge(
                            label = "FOLLOWING",
                            value = following.size.toString(),
                            accent = NeonMagenta
                        )
                        StatBadge(
                            label = "MUTUALS",
                            value = mutualCount.toString(),
                            accent = NeonCyan
                        )
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "SPONSORED",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonGold,
                            modifier = Modifier.padding(bottom = 6.dp, start = 4.dp)
                        )
                        MultiNetworkBannerAd(network = selectedAdNetwork)
                    }
                }
            }

            if (visiblePosts.isNotEmpty()) {
                items(visiblePosts, key = { "post_${it.id}" }) { post ->
                    FeedPostCard(
                        post = post,
                        isLiked = currentUser.uid in post.likes,
                        showLikeCount = prefs.showLikeShareCounts,
                        onToggleLike = { viewModel.toggleLikeFeedPost(post) },
                        onOpenChat = {
                            if (post.authorUid.isNotBlank() && post.authorUid != currentUser.uid) {
                                onOpenChat(post.authorUid)
                            }
                        }
                    )
                }
            }

            if (otherUsers.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Waiting for creators to join",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Share Xflox (${currentUser.shortCode}) with friends so they sign in and appear here for instant Follow Back & mutual chats.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(otherUsers, key = { it.uid }) { user ->
                    val status = when {
                        user.uid in following && user.uid in followers -> FollowStatus.MUTUAL
                        user.uid in following -> FollowStatus.FOLLOWING
                        user.uid in followers -> FollowStatus.FOLLOW_BACK
                        else -> FollowStatus.NONE
                    }
                    UserConnectionCard(
                        user = user,
                        followStatus = status,
                        onFollowToggle = { viewModel.toggleFollow(user.uid) },
                        onOpenChat = { onOpenChat(user.uid) }
                    )
                }
            }
        }
    }

    if (showStoryCreator) {
        StoryCreatorDialog(
            viewModel = viewModel,
            onDismiss = { showStoryCreator = false }
        )
    }

    val activeStory = viewingStory
    if (activeStory != null) {
        StoryViewerDialog(
            story = activeStory,
            onDismiss = { viewingStory = null }
        )
    }
}

@Composable
private fun StatBadge(
    label: String,
    value: String,
    accent: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = accent
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary
        )
    }
}

@Composable
private fun UserConnectionCard(
    user: UserProfile,
    followStatus: FollowStatus,
    onFollowToggle: () -> Unit,
    onOpenChat: () -> Unit
) {
    val isMutual = followStatus == FollowStatus.MUTUAL

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable { onOpenChat() }
            .testTag("user_card_${user.uid}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UserAvatar(
                photoUrl = user.photoUrl,
                displayName = user.displayName,
                size = 50.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${user.handle.ifBlank { user.shortCode }} • ${user.shortCode}",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (followStatus == FollowStatus.FOLLOW_BACK) {
                    Text(
                        text = "Follows you",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NeonOrange
                    )
                }
            }

            IconButton(
                onClick = onOpenChat,
                modifier = Modifier.testTag("chat_shortcut_${user.uid}")
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isMutual) NeonMint.copy(alpha = 0.16f)
                            else Color.White.copy(alpha = 0.08f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isMutual) Icons.Rounded.ChatBubble else Icons.Rounded.Lock,
                        contentDescription = if (isMutual) "Open chat" else "Locked chat",
                        tint = if (isMutual) NeonMint else TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            FollowActionButton(
                status = followStatus,
                onClick = onFollowToggle,
                testTag = "follow_button_${user.uid}"
            )
        }
    }
}

@Composable
private fun FeedPostCard(
    post: FeedPost,
    isLiked: Boolean,
    showLikeCount: Boolean,
    onToggleLike: () -> Unit,
    onOpenChat: () -> Unit
) {
    val preset = CameraFilterPreset.fromName(post.filterName)
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("feed_post_${post.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenChat),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                UserAvatar(
                    photoUrl = post.authorPhotoUrl,
                    displayName = post.authorName,
                    size = 40.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = post.authorName.ifBlank { post.authorHandle },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    if (post.authorHandle.isNotBlank()) {
                        Text(
                            text = post.authorHandle,
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )
                    }
                }
                if (preset != CameraFilterPreset.ORIGINAL) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(preset.glowAccent.copy(alpha = 0.16f))
                            .border(1.dp, preset.glowAccent.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = preset.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = preset.glowAccent
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.4f))
            ) {
                AsyncImage(
                    model = post.mediaUrl,
                    contentDescription = post.caption.ifBlank { "Feed post by ${post.authorName}" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (post.isVideo && preset.overlayAlpha > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(preset.overlayTint.copy(alpha = preset.overlayAlpha))
                    )
                }
                if (post.isVideo) {
                    Icon(
                        imageVector = Icons.Rounded.PlayCircleOutline,
                        contentDescription = "Video post",
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier
                            .size(44.dp)
                            .align(Alignment.Center)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (post.caption.isNotBlank()) {
                    Text(
                        text = post.caption,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleLike,
                        modifier = Modifier.testTag("feed_like_${post.id}")
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Like post",
                            tint = if (isLiked) NeonMagenta else TextSecondary
                        )
                    }
                    if (showLikeCount) {
                        Text(
                            text = post.likes.size.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    }
                }
            }
        }
    }
}
