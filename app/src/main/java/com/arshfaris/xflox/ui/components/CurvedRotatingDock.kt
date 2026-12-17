package com.arshfaris.xflox.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arshfaris.xflox.ui.theme.CosmicBgTop
import com.arshfaris.xflox.ui.theme.NeonCyan
import com.arshfaris.xflox.ui.theme.NeonGold
import com.arshfaris.xflox.ui.theme.NeonMagenta
import com.arshfaris.xflox.ui.theme.NeonOrange
import com.arshfaris.xflox.ui.theme.NeonViolet
import com.arshfaris.xflox.ui.theme.TextPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class DockTab(
    val route: String,
    val label: String,
    val symbol: XfloxVectorSymbol
) {
    HOME("home", "Home", XfloxVectorSymbol.X_PRISM_HOME),
    REELS("reels", "Reels", XfloxVectorSymbol.VORTEX_LENS_REELS),
    CREATE("create", "Create", XfloxVectorSymbol.STAR_CORE_CREATE),
    CHAT("chat_list", "Chat", XfloxVectorSymbol.QUANTUM_WAVE_CHAT),
    PROFILE("profile", "Profile", XfloxVectorSymbol.CYBER_CROWN_PROFILE)
}

@Composable
fun CurvedRotatingDock(
    visible: Boolean,
    selectedTab: DockTab,
    onSelectTab: (DockTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = DockTab.entries
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)

    // Continuous circular shortest-path wheel rotation state
    var targetContinuousIndex by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    val currentWrapped = ((targetContinuousIndex.roundToInt() % tabs.size) + tabs.size) % tabs.size
    if (currentWrapped != selectedIndex) {
        var delta = selectedIndex - currentWrapped
        if (delta > tabs.size / 2) delta -= tabs.size
        if (delta < -tabs.size / 2) delta += tabs.size
        targetContinuousIndex += delta
    }

    val animatedAngleIndex by animateFloatAsState(
        targetValue = targetContinuousIndex,
        animationSpec = spring(
            dampingRatio = 0.74f,
            stiffness = Spring.StiffnessLow
        ),
        label = "dockWheelRotation"
    )

    var dragAccumulated by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
            initialOffsetY = { it }
        ) + fadeIn(),
        exit = slideOutVertically(
            animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium),
            targetOffsetY = { it }
        ) + fadeOut(),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(152.dp)
                .pointerInput(selectedIndex) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccumulated = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            dragAccumulated += dragAmount
                            val stepThreshold = with(density) { 56.dp.toPx() }
                            if (dragAccumulated > stepThreshold) {
                                dragAccumulated = 0f
                                val prev = (selectedIndex - 1 + tabs.size) % tabs.size
                                onSelectTab(tabs[prev])
                            } else if (dragAccumulated < -stepThreshold) {
                                dragAccumulated = 0f
                                val next = (selectedIndex + 1) % tabs.size
                                onSelectTab(tabs[next])
                            }
                        }
                    )
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            // Multi-layered 3D frosted glass dome + #FF6B00 / #FF007F / #00F5FF neon glow trails
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
            ) {
                val centerX = size.width / 2f
                val domeRadius = (size.width * 0.56f).coerceAtLeast(180.dp.toPx())
                val arcCenterY = size.height + domeRadius * 0.28f

                // Outer neon ambient bloom trail
                val outerR = domeRadius * 0.91f
                drawArc(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFFFF6B00).copy(alpha = 0.30f),
                            Color(0xFFFF007F).copy(alpha = 0.42f),
                            Color(0xFF00F5FF).copy(alpha = 0.36f),
                            Color.Transparent
                        )
                    ),
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(centerX - outerR, arcCenterY - outerR),
                    size = Size(outerR * 2f, outerR * 2f),
                    style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                )

                // Deep 3D frosted cosmic dome layer
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF281B49).copy(alpha = 0.94f),
                            Color(0xFF15102A).copy(alpha = 0.95f),
                            CosmicBgTop.copy(alpha = 0.98f)
                        ),
                        center = Offset(centerX, size.height * 0.38f),
                        radius = domeRadius
                    ),
                    radius = domeRadius * 0.92f,
                    center = Offset(centerX, arcCenterY)
                )

                // Top specular glass sheen arc
                val specR = domeRadius * 0.915f
                drawArc(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.38f),
                            Color.White.copy(alpha = 0.65f),
                            Color.White.copy(alpha = 0.38f),
                            Color.Transparent
                        )
                    ),
                    startAngle = 208f,
                    sweepAngle = 124f,
                    useCenter = false,
                    topLeft = Offset(centerX - specR, arcCenterY - specR),
                    size = Size(specR * 2f, specR * 2f),
                    style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
                )

                // Crisp primary cyber-neon orbit trail (#FF6B00 -> #FF007F -> #00F5FF)
                drawArc(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFFFF6B00).copy(alpha = 0.88f),
                            Color(0xFFFF007F),
                            Color(0xFF00F5FF).copy(alpha = 0.92f),
                            Color.Transparent
                        )
                    ),
                    startAngle = 202f,
                    sweepAngle = 136f,
                    useCenter = false,
                    topLeft = Offset(centerX - outerR, arcCenterY - outerR),
                    size = Size(outerR * 2f, outerR * 2f),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )

                // Inner secondary cyber-violet refraction trail
                val innerR = domeRadius * 0.83f
                drawArc(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF00F5FF).copy(alpha = 0.45f),
                            NeonViolet.copy(alpha = 0.62f),
                            Color(0xFFFF007F).copy(alpha = 0.45f),
                            Color.Transparent
                        )
                    ),
                    startAngle = 208f,
                    sweepAngle = 124f,
                    useCenter = false,
                    topLeft = Offset(centerX - innerR, arcCenterY - innerR),
                    size = Size(innerR * 2f, innerR * 2f),
                    style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
                )

                // Layered holographic halo under the focal center slot
                val focalCenter = Offset(centerX, 38.dp.toPx())
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFF007F).copy(alpha = 0.34f),
                            Color(0xFF00F5FF).copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = focalCenter,
                        radius = 48.dp.toPx()
                    ),
                    radius = 48.dp.toPx(),
                    center = focalCenter
                )
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFFFF6B00),
                            Color(0xFFFF007F),
                            Color(0xFF00F5FF),
                            Color(0xFFFF6B00)
                        ),
                        center = focalCenter
                    ),
                    radius = 35.dp.toPx(),
                    center = focalCenter,
                    style = Stroke(
                        width = 1.8.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(11f, 8f), 0f)
                    )
                )
            }

            // Position the 5 wheel items along the semi-circular arc
            val arcRadiusX = with(density) { 148.dp.toPx() }
            val arcRadiusY = with(density) { 96.dp.toPx() }
            val topCenterY = with(density) { 38.dp.toPx() }

            tabs.forEachIndexed { index, tab ->
                var delta = index - animatedAngleIndex
                while (delta > tabs.size / 2f) delta -= tabs.size
                while (delta < -tabs.size / 2f) delta += tabs.size

                // Map [-2, +2] across [-72 deg, +72 deg]
                val thetaRad = (delta / 2.2f) * (PI / 2.0) * 0.96
                val xPx = sin(thetaRad).toFloat() * arcRadiusX
                val yPx = topCenterY + (1f - cos(thetaRad).toFloat()) * arcRadiusY

                val isSelected = index == selectedIndex
                val boxSizePx = with(density) { 54.dp.toPx() }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset {
                            IntOffset(
                                x = xPx.roundToInt(),
                                y = (yPx - boxSizePx / 2f).roundToInt()
                            )
                        }
                        .size(54.dp)
                        .testTag("dock_tab_${tab.route}")
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            onSelectTab(tab)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .shadow(
                                    elevation = 20.dp,
                                    shape = RoundedCornerShape(17.dp),
                                    ambientColor = Color(0xFFFF007F),
                                    spotColor = Color(0xFF00F5FF)
                                )
                                .clip(RoundedCornerShape(17.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFFFF6B00),
                                            Color(0xFFFF007F),
                                            Color(0xFF8B5CF6),
                                            Color(0xFF00F5FF)
                                        )
                                    )
                                )
                                .border(
                                    width = 1.6.dp,
                                    brush = Brush.verticalGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.88f),
                                            Color(0xFF00F5FF).copy(alpha = 0.65f)
                                        )
                                    ),
                                    shape = RoundedCornerShape(17.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            XfloxCustomVectorIcon(
                                symbol = tab.symbol,
                                isActive = true,
                                tint = Color.White,
                                accentTint = Color(0xFF00F5FF),
                                contentDescription = tab.label,
                                size = 27.dp
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(45.dp)
                                .shadow(
                                    elevation = 6.dp,
                                    shape = CircleShape,
                                    ambientColor = Color(0xFF00F5FF).copy(alpha = 0.35f),
                                    spotColor = Color(0xFFFF007F).copy(alpha = 0.35f)
                                )
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color(0xFF231A3F).copy(alpha = 0.94f),
                                            Color(0xFF130E24).copy(alpha = 0.94f)
                                        )
                                    )
                                )
                                .border(
                                    width = 1.15.dp,
                                    brush = Brush.linearGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.42f),
                                            Color(0xFF00F5FF).copy(alpha = 0.35f),
                                            Color(0xFFFF007F).copy(alpha = 0.25f)
                                        )
                                    ),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            XfloxCustomVectorIcon(
                                symbol = tab.symbol,
                                isActive = false,
                                tint = TextPrimary.copy(alpha = 0.92f),
                                accentTint = Color(0xFF00F5FF),
                                contentDescription = tab.label,
                                size = 22.dp
                            )
                        }
                    }
                }
            }

            // Active destination label with frosted neon pill under the focal pedestal
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF1E1538).copy(alpha = 0.85f))
                        .border(
                            width = 1.dp,
                            brush = Brush.horizontalGradient(
                                listOf(Color(0xFFFF6B00), Color(0xFFFF007F), Color(0xFF00F5FF))
                            ),
                            shape = RoundedCornerShape(999.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = selectedTab.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        ),
                        color = Color.White
                    )
                }
            }
        }
    }
}
