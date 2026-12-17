package com.arshfaris.xflox.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arshfaris.xflox.ui.theme.GlassBorderLight
import com.arshfaris.xflox.ui.theme.GlassSurface
import com.arshfaris.xflox.ui.theme.NeonCyan
import com.arshfaris.xflox.ui.theme.NeonGold
import com.arshfaris.xflox.ui.theme.NeonMagenta
import com.arshfaris.xflox.ui.theme.NeonOrange
import com.arshfaris.xflox.ui.theme.NeonViolet

enum class XfloxVectorSymbol {
    X_PRISM_HOME,
    VORTEX_LENS_REELS,
    STAR_CORE_CREATE,
    QUANTUM_WAVE_CHAT,
    CYBER_CROWN_PROFILE
}

@Composable
fun XfloxCustomVectorIcon(
    symbol: XfloxVectorSymbol,
    isActive: Boolean,
    tint: Color,
    accentTint: Color = NeonCyan,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp
) {
    val semanticsModifier = if (contentDescription != null) {
        modifier.semantics {
            this.contentDescription = contentDescription
            this.role = Role.Image
        }
    } else {
        modifier
    }

    Canvas(modifier = semanticsModifier.size(size)) {
        val unit = this.size.minDimension / 24f
        when (symbol) {
            XfloxVectorSymbol.X_PRISM_HOME -> drawXPrismHome(unit, isActive, tint, accentTint)
            XfloxVectorSymbol.VORTEX_LENS_REELS -> drawVortexLensReels(unit, isActive, tint, accentTint)
            XfloxVectorSymbol.STAR_CORE_CREATE -> drawStarCoreCreate(unit, isActive, tint, accentTint)
            XfloxVectorSymbol.QUANTUM_WAVE_CHAT -> drawQuantumWaveChat(unit, isActive, tint, accentTint)
            XfloxVectorSymbol.CYBER_CROWN_PROFILE -> drawCyberCrownProfile(unit, isActive, tint, accentTint)
        }
    }
}

/**
 * Top-right Profile/Settings shortcut visible on Home, Reels, Create, and Chat
 * while the bottom curved dock is auto-hidden.
 */
@Composable
fun TopProfileCrownButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "top_profile_button"
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    ambientColor = Color(0xFFFF007F),
                    spotColor = Color(0xFF00F5FF)
                )
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF2B1C4C).copy(alpha = 0.94f),
                            GlassSurface.copy(alpha = 0.94f),
                            Color(0xFF142138).copy(alpha = 0.94f)
                        )
                    )
                )
                .border(
                    width = 1.4.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color(0xFFFF6B00),
                            Color(0xFFFF007F),
                            Color(0xFF00F5FF)
                        )
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            XfloxCustomVectorIcon(
                symbol = XfloxVectorSymbol.CYBER_CROWN_PROFILE,
                isActive = true,
                tint = Color.White,
                accentTint = Color(0xFF00F5FF),
                contentDescription = "Open Profile & Settings",
                size = 21.dp
            )
        }
    }
}

@Composable
fun TopNeonSymbolButton(
    symbol: XfloxVectorSymbol,
    contentDescription: String,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = accentColor,
                    spotColor = Color(0xFF00F5FF)
                )
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF24193E).copy(alpha = 0.90f),
                            GlassSurface.copy(alpha = 0.88f)
                        )
                    )
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.45f),
                            accentColor.copy(alpha = 0.85f)
                        )
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            XfloxCustomVectorIcon(
                symbol = symbol,
                isActive = true,
                tint = Color.White,
                accentTint = accentColor,
                contentDescription = contentDescription,
                size = 21.dp
            )
        }
    }
}

@Composable
fun Cyber3DNeonBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp
) {
    val badgeShape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 10.dp,
                shape = badgeShape,
                ambientColor = accent,
                spotColor = Color(0xFF00F5FF)
            )
            .clip(badgeShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.34f),
                        Color(0xFF1B1534).copy(alpha = 0.94f),
                        Color(0xFF100C22).copy(alpha = 0.96f)
                    )
                )
            )
            .border(
                width = 1.15.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.60f),
                        accent.copy(alpha = 0.88f),
                        Color(0xFF00F5FF).copy(alpha = 0.45f)
                    )
                ),
                shape = badgeShape
            ),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.material3.Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.54f)
        )
    }
}

// 1. 3D X-Prism (Home)
private fun DrawScope.drawXPrismHome(
    u: Float,
    isActive: Boolean,
    tint: Color,
    accentTint: Color
) {
    val hexPath = Path().apply {
        moveTo(12f * u, 2f * u)
        lineTo(20.6f * u, 7f * u)
        lineTo(20.6f * u, 17f * u)
        lineTo(12f * u, 22f * u)
        lineTo(3.4f * u, 17f * u)
        lineTo(3.4f * u, 7f * u)
        close()
    }

    if (isActive) {
        val leftFacet = Path().apply {
            moveTo(12f * u, 2f * u)
            lineTo(3.4f * u, 7f * u)
            lineTo(3.4f * u, 17f * u)
            lineTo(12f * u, 12f * u)
            close()
        }
        drawPath(leftFacet, color = accentTint.copy(alpha = 0.24f))
    }

    drawPath(
        path = hexPath,
        color = tint,
        style = Stroke(width = 1.75f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Sculpted 3D X-core ribs inside prism
    drawLine(
        color = tint,
        start = Offset(6.5f * u, 7.4f * u),
        end = Offset(17.5f * u, 16.6f * u),
        strokeWidth = 2.0f * u,
        cap = StrokeCap.Round
    )
    drawLine(
        color = if (isActive) accentTint else tint,
        start = Offset(17.5f * u, 7.4f * u),
        end = Offset(6.5f * u, 16.6f * u),
        strokeWidth = 2.0f * u,
        cap = StrokeCap.Round
    )
    drawCircle(
        color = if (isActive) Color.White else tint,
        radius = 1.6f * u,
        center = Offset(12f * u, 12f * u)
    )
}

// 2. Dual-Ring Vortex Lens (Reels)
private fun DrawScope.drawVortexLensReels(
    u: Float,
    isActive: Boolean,
    tint: Color,
    accentTint: Color
) {
    val outerStroke = Stroke(width = 1.8f * u, cap = StrokeCap.Round)
    drawArc(
        color = tint,
        startAngle = -35f,
        sweepAngle = 145f,
        useCenter = false,
        topLeft = Offset(2.2f * u, 2.2f * u),
        size = Size(19.6f * u, 19.6f * u),
        style = outerStroke
    )
    drawArc(
        color = tint,
        startAngle = 145f,
        sweepAngle = 145f,
        useCenter = false,
        topLeft = Offset(2.2f * u, 2.2f * u),
        size = Size(19.6f * u, 19.6f * u),
        style = outerStroke
    )

    // Counter-rotating inner orbital ring
    drawArc(
        color = if (isActive) accentTint else tint.copy(alpha = 0.85f),
        startAngle = 35f,
        sweepAngle = 120f,
        useCenter = false,
        topLeft = Offset(5.3f * u, 5.3f * u),
        size = Size(13.4f * u, 13.4f * u),
        style = Stroke(width = 1.45f * u, cap = StrokeCap.Round)
    )
    drawArc(
        color = if (isActive) accentTint else tint.copy(alpha = 0.85f),
        startAngle = 215f,
        sweepAngle = 120f,
        useCenter = false,
        topLeft = Offset(5.3f * u, 5.3f * u),
        size = Size(13.4f * u, 13.4f * u),
        style = Stroke(width = 1.45f * u, cap = StrokeCap.Round)
    )

    // Kinetic prism play aperture
    val playPath = Path().apply {
        moveTo(10.1f * u, 8.8f * u)
        lineTo(15.6f * u, 12f * u)
        lineTo(10.1f * u, 15.2f * u)
        close()
    }
    if (isActive) {
        drawPath(playPath, color = Color.White)
    } else {
        drawPath(
            playPath,
            color = tint,
            style = Stroke(width = 1.5f * u, join = StrokeJoin.Round)
        )
    }
}

// 3. Holographic Star-Core + (Create)
private fun DrawScope.drawStarCoreCreate(
    u: Float,
    isActive: Boolean,
    tint: Color,
    accentTint: Color
) {
    // 4-point holographic hyper-star diamond frame
    val starFrame = Path().apply {
        moveTo(12f * u, 2f * u)
        quadraticTo(13.5f * u, 10.5f * u, 22f * u, 12f * u)
        quadraticTo(13.5f * u, 13.5f * u, 12f * u, 22f * u)
        quadraticTo(10.5f * u, 13.5f * u, 2f * u, 12f * u)
        quadraticTo(10.5f * u, 10.5f * u, 12f * u, 2f * u)
        close()
    }
    drawPath(
        path = starFrame,
        color = if (isActive) accentTint.copy(alpha = 0.28f) else tint.copy(alpha = 0.14f)
    )
    drawPath(
        path = starFrame,
        color = if (isActive) accentTint else tint.copy(alpha = 0.8f),
        style = Stroke(width = 1.4f * u, join = StrokeJoin.Round)
    )

    // Bold center cyber plus
    drawLine(
        color = tint,
        start = Offset(12f * u, 6.2f * u),
        end = Offset(12f * u, 17.8f * u),
        strokeWidth = 2.2f * u,
        cap = StrokeCap.Round
    )
    drawLine(
        color = tint,
        start = Offset(6.2f * u, 12f * u),
        end = Offset(17.8f * u, 12f * u),
        strokeWidth = 2.2f * u,
        cap = StrokeCap.Round
    )

    // Micro orbital sparks at corners
    val sparkColor = if (isActive) Color.White else tint.copy(alpha = 0.7f)
    drawCircle(sparkColor, radius = 1.0f * u, center = Offset(5.4f * u, 5.4f * u))
    drawCircle(sparkColor, radius = 1.0f * u, center = Offset(18.6f * u, 18.6f * u))
}

// 4. Quantum Twin-Wave (Chat)
private fun DrawScope.drawQuantumWaveChat(
    u: Float,
    isActive: Boolean,
    tint: Color,
    accentTint: Color
) {
    // Upper futuristic chamfered signal shell
    val primaryBubble = Path().apply {
        moveTo(5.5f * u, 4.2f * u)
        lineTo(17.5f * u, 4.2f * u)
        lineTo(20.6f * u, 7.3f * u)
        lineTo(20.6f * u, 13.8f * u)
        lineTo(17.5f * u, 16.8f * u)
        lineTo(9.4f * u, 16.8f * u)
        lineTo(5.0f * u, 20.4f * u)
        lineTo(5.0f * u, 15.6f * u)
        lineTo(3.4f * u, 13.8f * u)
        lineTo(3.4f * u, 6.8f * u)
        close()
    }
    if (isActive) {
        drawPath(primaryBubble, color = accentTint.copy(alpha = 0.22f))
    }
    drawPath(
        path = primaryBubble,
        color = tint,
        style = Stroke(width = 1.75f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Twin quantum wave pulse inside
    val wave = Path().apply {
        moveTo(6.8f * u, 10.6f * u)
        cubicTo(
            8.6f * u, 7.4f * u,
            10.2f * u, 13.8f * u,
            12.0f * u, 10.6f * u
        )
        cubicTo(
            13.8f * u, 7.4f * u,
            15.4f * u, 13.8f * u,
            17.2f * u, 10.6f * u
        )
    }
    drawPath(
        path = wave,
        color = if (isActive) accentTint else tint,
        style = Stroke(width = 1.8f * u, cap = StrokeCap.Round)
    )
}

// 5. Cyber Crown Aura (Profile/Settings)
private fun DrawScope.drawCyberCrownProfile(
    u: Float,
    isActive: Boolean,
    tint: Color,
    accentTint: Color
) {
    val crown = Path().apply {
        moveTo(4.2f * u, 14.8f * u)
        lineTo(3.2f * u, 7.2f * u)
        lineTo(8.3f * u, 10.8f * u)
        lineTo(12f * u, 4.2f * u)
        lineTo(15.7f * u, 10.8f * u)
        lineTo(20.8f * u, 7.2f * u)
        lineTo(19.8f * u, 14.8f * u)
        close()
    }
    if (isActive) {
        drawPath(crown, color = accentTint.copy(alpha = 0.25f))
    }
    drawPath(
        path = crown,
        color = tint,
        style = Stroke(width = 1.75f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Crown spire energy nodes
    val nodeColor = if (isActive) accentTint else tint
    drawCircle(nodeColor, radius = 1.25f * u, center = Offset(12f * u, 4.0f * u))
    drawCircle(tint, radius = 1.0f * u, center = Offset(3.2f * u, 7.0f * u))
    drawCircle(tint, radius = 1.0f * u, center = Offset(20.8f * u, 7.0f * u))

    // Lower cyber aura horizon arc
    drawArc(
        color = if (isActive) accentTint else tint.copy(alpha = 0.85f),
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(4.5f * u, 13.8f * u),
        size = Size(15f * u, 6.8f * u),
        style = Stroke(width = 1.7f * u, cap = StrokeCap.Round)
    )
}
