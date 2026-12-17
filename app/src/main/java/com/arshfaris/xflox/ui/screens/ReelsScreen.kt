package com.arshfaris.xflox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.arshfaris.xflox.model.CameraFilterPreset
import com.arshfaris.xflox.model.FollowStatus
import com.arshfaris.xflox.model.ReelItem
import com.arshfaris.xflox.ui.components.FollowActionButton
import com.arshfaris.xflox.ui.components.GlassCard
import com.arshfaris.xflox.ui.components.TopProfileCrownButton
import com.arshfaris.xflox.ui.components.UserAvatar
import com.arshfaris.xflox.ui.theme.CosmicBgTop
import com.arshfaris.xflox.ui.theme.NeonMagenta
import com.arshfaris.xflox.ui.theme.TextPrimary
import com.arshfaris.xflox.ui.theme.TextSecondary
import com.arshfaris.xflox.ui.theme.XfloxPrimaryButtonGradient
import com.arshfaris.xflox.ui.viewmodel.XfloxViewModel

@Composable
fun ReelsScreen(
    viewModel: XfloxViewModel,
    onBackHome: () -> Unit,
    onOpenCreate: () -> Unit,
    onOpenProfile: () -> Unit
) {
    BackHandler { onBackHome() }

    val allReels by viewModel.reels.collectAsStateWithLifecycle()
    val followers by viewModel.followers.collectAsStateWithLifecycle()
    val following by viewModel.following.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    val reels = remember(allReels, prefs.mutedUids, prefs.hiddenWords) {
        allReels
            .filter { it.authorUid !in prefs.mutedUids }
            .filter { reel ->
                prefs.hiddenWords.none { w ->
                    reel.caption.contains(w, ignoreCase = true) || reel.authorName.contains(w, ignoreCase = true)
                }
            }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicBgTop)
    ) {
        if (reels.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = NeonMagenta,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "No Reels Published Yet",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "Upload your first vertical video to Supabase Storage and stream it here with zero-lag Media3 ExoPlayer.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = onOpenCreate,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("reels_upload_cta"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .background(XfloxPrimaryButtonGradient, RoundedCornerShape(16.dp))
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White)
                                Text("Upload Reel", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        } else {
            val pagerState = rememberPagerState(pageCount = { reels.size })
            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val reel = reels[page]
                val isCurrentPage = pagerState.currentPage == page
                val followStatus = when {
                    reel.authorUid in following && reel.authorUid in followers -> FollowStatus.MUTUAL
                    reel.authorUid in following -> FollowStatus.FOLLOWING
                    reel.authorUid in followers -> FollowStatus.FOLLOW_BACK
                    else -> FollowStatus.NONE
                }
                ReelVideoPage(
                    reel = reel,
                    isActive = isCurrentPage,
                    isOwnReel = reel.authorUid == viewModel.currentUserId,
                    isLiked = viewModel.currentUserId in reel.likes,
                    showLikeCount = prefs.showLikeShareCounts,
                    dataSaverEnabled = prefs.dataSaverEnabled,
                    followStatus = followStatus,
                    onToggleLike = { viewModel.toggleLikeReel(reel) },
                    onToggleFollow = { viewModel.toggleFollow(reel.authorUid) }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onBackHome,
                modifier = Modifier.testTag("reels_back_button"),
                shape = RoundedCornerShape(24.dp),
                color = Color.Black.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Home",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Reels",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onOpenCreate,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .testTag("reels_create_shortcut")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Create Reel",
                        tint = Color.White
                    )
                }

                TopProfileCrownButton(
                    onClick = onOpenProfile,
                    testTag = "top_profile_button"
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun ReelVideoPage(
    reel: ReelItem,
    isActive: Boolean,
    isOwnReel: Boolean,
    isLiked: Boolean,
    showLikeCount: Boolean,
    dataSaverEnabled: Boolean,
    followStatus: FollowStatus,
    onToggleLike: () -> Unit,
    onToggleFollow: () -> Unit
) {
    val context = LocalContext.current
    var isPausedByTap by remember(reel.id) { mutableStateOf(false) }

    val trackSelector = remember(context) { DefaultTrackSelector(context) }

    LaunchedEffect(dataSaverEnabled) {
        val params = trackSelector.buildUponParameters().apply {
            if (dataSaverEnabled) {
                setMaxVideoSizeSd()
                setMaxVideoBitrate(750_000)
            } else {
                clearVideoSizeConstraints()
                setMaxVideoBitrate(Int.MAX_VALUE)
            }
        }.build()
        trackSelector.parameters = params
    }

    val exoPlayer = remember(reel.videoUrl) {
        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_ONE
                setMediaItem(MediaItem.fromUri(reel.videoUrl))
                prepare()
            }
    }

    LaunchedEffect(isActive, isPausedByTap) {
        exoPlayer.playWhenReady = isActive && !isPausedByTap
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            exoPlayer.release()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                isPausedByTap = !isPausedByTap
            }
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                }
            }
        )

        val reelFilter = CameraFilterPreset.fromName(reel.filterName)
        if (reelFilter.overlayAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(reelFilter.overlayTint.copy(alpha = reelFilter.overlayAlpha))
            )
        }

        if (isPausedByTap) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Pause,
                    contentDescription = "Paused",
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                    )
                )
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        UserAvatar(
                            photoUrl = reel.authorPhotoUrl,
                            displayName = reel.authorName,
                            size = 42.dp
                        )
                        Text(
                            text = reel.authorName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        if (!isOwnReel) {
                            FollowActionButton(
                                status = followStatus,
                                onClick = onToggleFollow,
                                testTag = "reel_follow_${reel.authorUid}"
                            )
                        }
                    }

                    if (reelFilter != CameraFilterPreset.ORIGINAL) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.Black.copy(alpha = 0.5f))
                                .border(1.dp, reelFilter.glowAccent.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = reelFilter.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = reelFilter.glowAccent
                            )
                        }
                    }

                    if (reel.caption.isNotBlank()) {
                        Text(
                            text = reel.caption,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = onToggleLike,
                        modifier = Modifier.testTag("reel_like_${reel.id}")
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Like reel",
                            tint = if (isLiked) NeonMagenta else Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    if (showLikeCount) {
                        Text(
                            text = reel.likes.size.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
