package com.arshfaris.xflox.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.arshfaris.xflox.model.FollowStatus
import com.arshfaris.xflox.ui.theme.CosmicBgBottom
import com.arshfaris.xflox.ui.theme.CosmicBgMid
import com.arshfaris.xflox.ui.theme.CosmicBgTop
import com.arshfaris.xflox.ui.theme.GlassBorderAccent
import com.arshfaris.xflox.ui.theme.GlassBorderLight
import com.arshfaris.xflox.ui.theme.GlassSurface
import com.arshfaris.xflox.ui.theme.NeonCyan
import com.arshfaris.xflox.ui.theme.NeonMagenta
import com.arshfaris.xflox.ui.theme.NeonMint
import com.arshfaris.xflox.ui.theme.NeonOrange
import com.arshfaris.xflox.ui.theme.NeonViolet
import com.arshfaris.xflox.ui.theme.TextPrimary
import com.arshfaris.xflox.ui.theme.XfloxHeroGradient
import com.arshfaris.xflox.ui.theme.XfloxPrimaryButtonGradient

@Composable
fun CosmicBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(CosmicBgTop, CosmicBgMid, CosmicBgBottom)
                )
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(NeonViolet.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.14f),
                        radius = size.width * 0.72f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(NeonMagenta.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.45f),
                        radius = size.width * 0.65f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(NeonOrange.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.92f),
                        radius = size.width * 0.75f
                    )
                )
            },
        content = content
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    borderBrush: Brush = Brush.linearGradient(listOf(GlassBorderLight, GlassBorderAccent)),
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .border(width = 1.dp, brush = borderBrush, shape = RoundedCornerShape(cornerRadius)),
        shape = RoundedCornerShape(cornerRadius),
        color = GlassSurface.copy(alpha = 0.78f),
        tonalElevation = 2.dp
    ) {
        Box(content = content)
    }
}

@Composable
fun GradientHeaderTitle(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = MaterialTheme.typography.displaySmall.copy(
            brush = XfloxHeroGradient
        ),
        modifier = modifier
    )
}

@Composable
fun UserAvatar(
    photoUrl: String,
    displayName: String,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "X"
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(listOf(NeonOrange, NeonMagenta, NeonViolet))
            )
            .border(1.5.dp, Color.White.copy(alpha = 0.25f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (photoUrl.isNotBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = "$displayName avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initial,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
    }
}

@Composable
fun FollowActionButton(
    status: FollowStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "follow_action_button"
) {
    when (status) {
        FollowStatus.NONE, FollowStatus.FOLLOW_BACK -> {
            val label = if (status == FollowStatus.FOLLOW_BACK) "Follow Back" else "Follow"
            Button(
                onClick = onClick,
                modifier = modifier
                    .heightIn(min = 48.dp)
                    .testTag(testTag),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues(0.dp)
            ) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .background(XfloxPrimaryButtonGradient, RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }
        }

        FollowStatus.FOLLOWING -> {
            Button(
                onClick = onClick,
                modifier = modifier
                    .heightIn(min = 48.dp)
                    .testTag(testTag),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White.copy(alpha = 0.08f),
                    contentColor = TextPrimary
                ),
                border = BorderStroke(1.dp, GlassBorderLight),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(text = "Following", style = MaterialTheme.typography.labelLarge)
            }
        }

        FollowStatus.MUTUAL -> {
            Button(
                onClick = onClick,
                modifier = modifier
                    .heightIn(min = 48.dp)
                    .testTag(testTag),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonMint.copy(alpha = 0.14f),
                    contentColor = NeonCyan
                ),
                border = BorderStroke(1.dp, NeonMint.copy(alpha = 0.45f)),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(text = "Mutual", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun CyberGlassPillToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    accentStart: Color = Color(0xFFFF007F),
    accentEnd: Color = Color(0xFF00F5FF),
    testTag: String? = null
) {
    val thumbProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "cyberToggleThumb"
    )

    val glowAlpha by animateFloatAsState(
        targetValue = if (checked) 1f else 0.25f,
        animationSpec = tween(220),
        label = "cyberToggleGlow"
    )

    val trackBrush = if (checked) {
        Brush.horizontalGradient(
            listOf(
                accentStart.copy(alpha = 0.85f),
                Color(0xFF7C3AED).copy(alpha = 0.88f),
                accentEnd.copy(alpha = 0.90f)
            )
        )
    } else {
        Brush.horizontalGradient(
            listOf(
                Color(0xFF1A1530).copy(alpha = 0.92f),
                Color(0xFF110D22).copy(alpha = 0.92f)
            )
        )
    }

    val borderBrush = if (checked) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.72f),
                accentEnd.copy(alpha = 0.85f),
                accentStart.copy(alpha = 0.80f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.26f),
                Color.White.copy(alpha = 0.10f)
            )
        )
    }

    val density = LocalDensity.current
    val thumbTravelPx = with(density) { 26.dp.toPx() }

    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .minimumInteractiveComponentSize()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange
            ),
        contentAlignment = Alignment.Center
    ) {
        // Outer neon aura when active
        Box(
            modifier = Modifier
                .size(width = 58.dp, height = 32.dp)
                .then(
                    if (checked) {
                        Modifier.shadow(
                            elevation = 14.dp,
                            shape = RoundedCornerShape(999.dp),
                            ambientColor = accentStart,
                            spotColor = accentEnd
                        )
                    } else {
                        Modifier
                    }
                )
                .clip(RoundedCornerShape(999.dp))
                .background(trackBrush)
                .border(width = 1.2.dp, brush = borderBrush, shape = RoundedCornerShape(999.dp))
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            // Subtle inner energy core line
            Box(
                modifier = Modifier
                    .padding(horizontal = 5.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                accentStart.copy(alpha = if (checked) 0.48f else 0.10f),
                                accentEnd.copy(alpha = glowAlpha * 0.55f)
                            )
                        )
                    )
            )

            // Floating 3D glass thumb orb
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (thumbProgress * thumbTravelPx).toInt(),
                            y = 0
                        )
                    }
                    .size(24.dp)
                    .shadow(
                        elevation = if (checked) 10.dp else 3.dp,
                        shape = CircleShape,
                        ambientColor = accentEnd,
                        spotColor = accentStart
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = if (checked) {
                                listOf(Color.White, accentEnd.copy(alpha = 0.88f), accentStart.copy(alpha = 0.7f))
                            } else {
                                listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8))
                            }
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = if (checked) 0.85f else 0.42f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            if (checked) accentStart.copy(alpha = 0.9f)
                            else Color(0xFF334155)
                        )
                )
            }
        }
    }
}

