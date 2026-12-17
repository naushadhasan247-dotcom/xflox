package com.arshfaris.xflox.ui.screens

import android.view.SurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arshfaris.xflox.model.CallSession
import com.arshfaris.xflox.rtc.AgoraCallManager
import com.arshfaris.xflox.ui.components.CosmicBackdrop
import com.arshfaris.xflox.ui.components.GlassCard
import com.arshfaris.xflox.ui.components.UserAvatar
import com.arshfaris.xflox.ui.theme.GlassBorderLight
import com.arshfaris.xflox.ui.theme.GlassSurface
import com.arshfaris.xflox.ui.theme.NeonCyan
import com.arshfaris.xflox.ui.theme.NeonDanger
import com.arshfaris.xflox.ui.theme.NeonMagenta
import com.arshfaris.xflox.ui.theme.NeonMint
import com.arshfaris.xflox.ui.theme.NeonOrange
import com.arshfaris.xflox.ui.theme.NeonViolet
import com.arshfaris.xflox.ui.theme.TextPrimary
import com.arshfaris.xflox.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
fun AgoraCallOverlay(
    call: CallSession,
    myUid: String,
    callManager: AgoraCallManager,
    onEndCall: () -> Unit
) {
    BackHandler { onEndCall() }

    val rtcState by callManager.state.collectAsStateWithLifecycle()
    val peerName = if (call.callerUid == myUid) call.calleeName else call.callerName
    val peerPhoto = if (call.callerUid == myUid) call.calleePhotoUrl else call.callerPhotoUrl

    var elapsedSeconds by remember(call.callId) { mutableLongStateOf(0L) }
    LaunchedEffect(call.callId) {
        while (isActive) {
            delay(1000L)
            elapsedSeconds += 1L
        }
    }
    val formattedTimer = remember(elapsedSeconds) {
        val m = elapsedSeconds / 60L
        val s = elapsedSeconds % 60L
        String.format("%02d:%02d", m, s)
    }

    val pulseTransition = rememberInfiniteTransition(label = "callAuraPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    CosmicBackdrop {
        Box(modifier = Modifier.fillMaxSize()) {
            // Remote video canvas when remote user joins a live video call
            val remoteUid = rtcState.remoteUid
            if (call.videoCall && rtcState.isEngineReady && remoteUid != null) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        SurfaceView(ctx).also { view ->
                            callManager.attachRemoteView(view, remoteUid)
                        }
                    }
                )
            } else {
                // Dark-Neon Pulsing Cosmic Stage
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(172.dp)
                                .scale(pulseScale)
                                .alpha(pulseAlpha)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            if (call.videoCall) NeonMagenta else NeonCyan,
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .size(138.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 2.dp,
                                    brush = Brush.linearGradient(listOf(NeonCyan, NeonMagenta, NeonOrange)),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            UserAvatar(photoUrl = peerPhoto, displayName = peerName, size = 116.dp)
                        }
                    }

                    Text(
                        text = peerName,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (call.videoCall) "Agora Video Call • ${rtcState.statusNote}"
                        else "Agora Voice Call • ${rtcState.statusNote}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = NeonCyan,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Top Glass Status Header Pill
            GlassCard(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                cornerRadius = 18.dp,
                borderBrush = Brush.horizontalGradient(
                    listOf(NeonCyan.copy(alpha = 0.55f), NeonMagenta.copy(alpha = 0.55f))
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = NeonMint,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (call.videoCall) "AGORA HD VIDEO" else "AGORA VOICE",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonCyan
                    )
                    Text(
                        text = "• $formattedTimer",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }

            // Floating Local PiP Preview for Video Calls
            if (call.videoCall && !rtcState.isCameraOff) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 14.dp, end = 16.dp)
                        .size(width = 114.dp, height = 162.dp)
                        .shadow(
                            elevation = 16.dp,
                            shape = RoundedCornerShape(20.dp),
                            ambientColor = NeonCyan,
                            spotColor = NeonMagenta
                        )
                        .clip(RoundedCornerShape(20.dp))
                        .background(GlassSurface.copy(alpha = 0.92f))
                        .border(
                            width = 1.5.dp,
                            brush = Brush.linearGradient(listOf(NeonCyan, NeonMagenta)),
                            shape = RoundedCornerShape(20.dp)
                        )
                ) {
                    if (rtcState.isEngineReady) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                SurfaceView(ctx).also { view ->
                                    callManager.attachLocalView(view)
                                }
                            }
                        )
                    } else {
                        // Camera feed surface activates once local video channel connects
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(NeonViolet.copy(alpha = 0.35f), GlassSurface)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Videocam,
                                    contentDescription = "Local camera preview",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(30.dp)
                                )
                                Text(
                                    text = if (rtcState.isFrontCamera) "YOU • FRONT" else "YOU • REAR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Floating Glassmorphism Call Control Dock
            GlassCard(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 20.dp)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .shadow(
                        elevation = 20.dp,
                        shape = RoundedCornerShape(26.dp),
                        ambientColor = NeonMagenta,
                        spotColor = NeonCyan
                    ),
                cornerRadius = 26.dp,
                borderBrush = Brush.horizontalGradient(
                    listOf(NeonCyan.copy(alpha = 0.5f), NeonMagenta.copy(alpha = 0.6f), NeonOrange.copy(alpha = 0.5f))
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CallControlOrb(
                        icon = if (rtcState.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        contentDescription = if (rtcState.isMuted) "Unmute microphone" else "Mute microphone",
                        isActiveHighlight = rtcState.isMuted,
                        highlightColor = NeonDanger,
                        onClick = { callManager.toggleMute() },
                        testTag = "call_mute_button"
                    )

                    CallControlOrb(
                        icon = if (rtcState.isSpeakerOn) Icons.AutoMirrored.Rounded.VolumeUp
                        else Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = if (rtcState.isSpeakerOn) "Speaker on" else "Speaker off",
                        isActiveHighlight = rtcState.isSpeakerOn,
                        highlightColor = NeonCyan,
                        onClick = { callManager.toggleSpeaker() },
                        testTag = "call_speaker_button"
                    )

                    if (call.videoCall) {
                        CallControlOrb(
                            icon = if (rtcState.isCameraOff) Icons.Rounded.VideocamOff else Icons.Rounded.Videocam,
                            contentDescription = if (rtcState.isCameraOff) "Turn camera on" else "Turn camera off",
                            isActiveHighlight = rtcState.isCameraOff,
                            highlightColor = NeonDanger,
                            onClick = { callManager.toggleCamera() },
                            testTag = "call_camera_button"
                        )

                        CallControlOrb(
                            icon = Icons.Rounded.Cameraswitch,
                            contentDescription = "Flip camera",
                            isActiveHighlight = false,
                            highlightColor = NeonMagenta,
                            onClick = { callManager.switchCamera() },
                            testTag = "call_switch_camera_button"
                        )
                    }

                    IconButton(
                        onClick = onEndCall,
                        modifier = Modifier.testTag("call_end_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .shadow(
                                    elevation = 12.dp,
                                    shape = CircleShape,
                                    ambientColor = NeonDanger,
                                    spotColor = NeonDanger
                                )
                                .clip(CircleShape)
                                .background(NeonDanger),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CallEnd,
                                contentDescription = "End Call",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CallControlOrb(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    isActiveHighlight: Boolean,
    highlightColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(
                    if (isActiveHighlight) highlightColor.copy(alpha = 0.24f)
                    else Color.White.copy(alpha = 0.1f)
                )
                .border(
                    width = 1.dp,
                    color = if (isActiveHighlight) highlightColor.copy(alpha = 0.8f) else GlassBorderLight,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (isActiveHighlight) highlightColor else Color.White,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
fun IncomingCallBanner(
    call: CallSession,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("incoming_call_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UserAvatar(
                photoUrl = call.callerPhotoUrl,
                displayName = call.callerName,
                size = 46.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = call.callerName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (call.videoCall) "Incoming Agora Video Call" else "Incoming Agora Voice Call",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NeonCyan
                )
            }

            IconButton(
                onClick = onDecline,
                modifier = Modifier.testTag("incoming_call_decline")
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(NeonDanger),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.CallEnd, contentDescription = "Decline", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }

            IconButton(
                onClick = onAccept,
                modifier = Modifier.testTag("incoming_call_accept")
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(NeonMint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = "Accept", tint = Color.Black, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
