package com.afrocuisto.app.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Matrix
import android.graphics.SweepGradient
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.afrocuisto.app.R
import com.afrocuisto.app.ui.theme.AccentGold
import com.afrocuisto.app.ui.theme.AfroOrange
import com.afrocuisto.app.ui.theme.PrimaryOrange
import com.afrocuisto.app.ui.theme.PrimaryOrangeLight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Material 3 Expressive Glowing Border & Ambient Light Effect.
 * Creates an expressive pulsing warm glow around cards or hero containers.
 */
@Composable
fun GlowEffect(
    modifier: Modifier = Modifier,
    blurRadius: Dp = 18.dp,
    borderRadius: Dp = 28.dp,
    glowColors: List<Color> = listOf(
        PrimaryOrange,
        AccentGold,
        PrimaryOrangeLight
    ),
    content: @Composable () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "glowTransition")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )

    Box(modifier = modifier) {
        // Glowing background blurred box
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(3.dp)
                .blur(blurRadius)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = glowColors.map { it.copy(alpha = alpha) }
                    ),
                    shape = RoundedCornerShape(borderRadius)
                )
        )

        // Foreground content
        content()
    }
}

private data class AuroraPlumeSpec(
    val color: Color,
    val baseX: Float,
    val baseY: Float,
    val ampX: Float,
    val ampY: Float,
    val freqX: Float,
    val freqY: Float,
    val phaseOffset: Float,
    val radiusFactor: Float,
    val alphaMultiplier: Float
)

private val AppleAiRingColors = intArrayOf(
    Color(0xFF4F46E5).toArgb(), // Electric Indigo
    Color(0xFFA855F7).toArgb(), // Vivid Purple
    Color(0xFFFF2E93).toArgb(), // Apple AI Magenta
    Color(0xFF6B0103).toArgb(), // AfroCuisto Burgundy
    Color(0xFFFF9F0A).toArgb(), // Warm Amber
    Color(0xFF38BDF8).toArgb(), // Luminous Cyan
    Color(0xFF4F46E5).toArgb()  // Loop closure
)

private val AppleAiPlumes = listOf(
    AuroraPlumeSpec(
        color = Color(0xFF4F46E5),
        baseX = 0.16f,
        baseY = 0.96f,
        ampX = 0.10f,
        ampY = 0.08f,
        freqX = 1f,
        freqY = 2f,
        phaseOffset = 0.0f,
        radiusFactor = 0.56f,
        alphaMultiplier = 1.0f
    ),
    AuroraPlumeSpec(
        color = Color(0xFFFF2E93),
        baseX = 0.48f,
        baseY = 0.98f,
        ampX = 0.15f,
        ampY = 0.07f,
        freqX = 1f,
        freqY = 1f,
        phaseOffset = 1.1f,
        radiusFactor = 0.60f,
        alphaMultiplier = 1.05f
    ),
    AuroraPlumeSpec(
        color = Color(0xFFA30006),
        baseX = 0.84f,
        baseY = 0.92f,
        ampX = 0.11f,
        ampY = 0.10f,
        freqX = 1f,
        freqY = 2f,
        phaseOffset = 2.4f,
        radiusFactor = 0.54f,
        alphaMultiplier = 0.95f
    ),
    AuroraPlumeSpec(
        color = Color(0xFF38BDF8),
        baseX = 0.34f,
        baseY = 1.02f,
        ampX = 0.16f,
        ampY = 0.06f,
        freqX = 2f,
        freqY = 1f,
        phaseOffset = 3.7f,
        radiusFactor = 0.48f,
        alphaMultiplier = 0.85f
    ),
    AuroraPlumeSpec(
        color = Color(0xFFA855F7),
        baseX = 0.94f,
        baseY = 0.34f,
        ampX = 0.05f,
        ampY = 0.16f,
        freqX = 1f,
        freqY = 1f,
        phaseOffset = 4.6f,
        radiusFactor = 0.44f,
        alphaMultiplier = 0.65f
    )
)

/**
 * Apple Intelligence-inspired dynamic animated AI Glow card container:
 * - Seamless rotating multi-spectrum outer ambient halo (no clip clipping)
 * - Undulating internal mesh-like aurora waves concentrated smoothly along the bottom edge
 * - Crisp rotating iridescent rim border + subtle specular glass highlight
 */
@Composable
fun AppleAiGlowCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    containerColor: Color = Color.White,
    isDark: Boolean = false,
    showInternalAurora: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "appleAiGlow")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "appleAiPhase"
    )

    val rotationDeg = (phase / (2f * PI.toFloat())) * 360f
    val pulse = 0.5f + 0.5f * sin(phase * 2f)
    val basePlumeAlpha = if (isDark) 0.28f else 0.10f
    val haloAlpha = if (isDark) (0.50f + 0.18f * pulse) else (0.38f + 0.16f * pulse)

    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = if (isPressed) Spring.DampingRatioNoBouncy else 0.58f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "aiGlowCardPressScale"
    )
    val shaderMatrix = remember { Matrix() }
    val haloPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE
        }
    }
    val rimPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE
        }
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .drawBehind {
                val radiusPx = cornerRadius.toPx()
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f

                shaderMatrix.reset()
                shaderMatrix.setRotate(rotationDeg, cx, cy)
                val sweepShader = SweepGradient(cx, cy, AppleAiRingColors, null).apply {
                    setLocalMatrix(shaderMatrix)
                }

                // Soft outer ambient Apple Intelligence aura radiating around the card
                drawIntoCanvas { canvas ->
                    haloPaint.strokeWidth = 10.dp.toPx()
                    haloPaint.shader = sweepShader
                    haloPaint.alpha = (haloAlpha * 255).toInt().coerceIn(0, 255)
                    haloPaint.maskFilter = BlurMaskFilter(14.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                    canvas.nativeCanvas.drawRoundRect(
                        0f,
                        1.5.dp.toPx(),
                        size.width,
                        size.height + 1.5.dp.toPx(),
                        radiusPx,
                        radiusPx,
                        haloPaint
                    )
                }

                // Subtle bottom ambient bloom mirroring the card's bottom aurora wave
                val bottomBloomOffset = 0.08f * sin(phase)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFF2E93).copy(alpha = 0.18f + 0.06f * pulse),
                            AfroOrange.copy(alpha = 0.09f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * (0.5f + bottomBloomOffset), size.height * 0.92f),
                        radius = size.width * 0.45f
                    ),
                    radius = size.width * 0.45f,
                    center = Offset(size.width * (0.5f + bottomBloomOffset), size.height * 0.92f)
                )
            }
            .clip(shape)
            .background(containerColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        // Internal undulating Apple AI aurora mesh layer + glowing iridescent edge border
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val radiusPx = cornerRadius.toPx()

            if (showInternalAurora) {
                // Animated flowing aurora light plumes along bottom & edge
                AppleAiPlumes.forEach { plume ->
                    val cx = w * (plume.baseX + plume.ampX * cos(phase * plume.freqX + plume.phaseOffset))
                    val cy = h * (plume.baseY + plume.ampY * sin(phase * plume.freqY + plume.phaseOffset))
                    val r = w * plume.radiusFactor * (0.94f + 0.08f * sin(phase + plume.phaseOffset))
                    val peakAlpha = (basePlumeAlpha * plume.alphaMultiplier * (0.86f + 0.14f * pulse))
                        .coerceIn(0f, 0.55f)

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                plume.color.copy(alpha = peakAlpha),
                                plume.color.copy(alpha = peakAlpha * 0.42f),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = r
                        ),
                        radius = r,
                        center = Offset(cx, cy)
                    )
                }

                // Soft luminous bottom-edge sheen matching the glowing base in Apple AI cards
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.68f to Color.Transparent,
                            0.90f to Color(0xFFFF2E93).copy(alpha = if (isDark) 0.14f else 0.07f),
                            1.0f to Color(0xFF6366F1).copy(alpha = if (isDark) 0.22f else 0.11f)
                        )
                    )
                )
            }

            // Crisp animated rotating Apple AI gradient rim border
            shaderMatrix.reset()
            shaderMatrix.setRotate(rotationDeg, w * 0.5f, h * 0.5f)
            val borderShader = SweepGradient(w * 0.5f, h * 0.5f, AppleAiRingColors, null).apply {
                setLocalMatrix(shaderMatrix)
            }

            drawIntoCanvas { canvas ->
                val strokePx = 0.75.dp.toPx()
                val halfStroke = strokePx * 0.5f
                rimPaint.strokeWidth = strokePx
                rimPaint.shader = borderShader
                rimPaint.alpha = (165 + 45 * pulse).toInt().coerceIn(0, 255)
                canvas.nativeCanvas.drawRoundRect(
                    halfStroke,
                    halfStroke,
                    w - halfStroke,
                    h - halfStroke,
                    radiusPx - halfStroke,
                    radiusPx - halfStroke,
                    rimPaint
                )
            }

            // Subtle hairline inner glass highlight
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.14f else 0.55f),
                        Color.Transparent
                    )
                ),
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = 0.5.dp.toPx())
            )
        }

        content()
    }
}

private val AiModeBorderColors = intArrayOf(
    Color(0xFF4285F4).toArgb(), // Luminous Blue (left / top-left)
    Color(0xFFEA4335).toArgb(), // Coral Red (top-right)
    Color(0xFFFBBC05).toArgb(), // Amber Gold (right arc)
    Color(0xFF34A853).toArgb(), // Emerald Green (bottom-right)
    Color(0xFF1A2234).toArgb(), // Soft dark fade (bottom center)
    Color(0xFF3B82F6).toArgb(), // Blue return (bottom-left)
    Color(0xFF4285F4).toArgb()  // Loop closure
)

private val AiModeBorderStops = floatArrayOf(
    0.00f,
    0.16f,
    0.26f,
    0.38f,
    0.58f,
    0.82f,
    1.00f
)

/**
 * Full-pill AI Mode container with animated luminous spectrum glow strictly on the borders.
 */
@Composable
fun AiModeBorderGlowPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color(0xFF0C0F18),
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "aiModePillPress"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "aiModeBorderGlow")
    val rotationDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aiModeBorderRot"
    )

    val haloPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE
        }
    }
    val innerCorePaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.FILL
            color = containerColor.toArgb()
        }
    }
    val borderPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE
        }
    }
    val shaderMatrix = remember { Matrix() }

    val pillShape = RoundedCornerShape(percent = 50)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(pillShape)
            .background(containerColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas
            val radiusPx = h * 0.5f

            shaderMatrix.reset()
            shaderMatrix.setRotate(rotationDeg - 135f, w * 0.5f, h * 0.5f)
            val shader = SweepGradient(w * 0.5f, h * 0.5f, AiModeBorderColors, AiModeBorderStops).apply {
                setLocalMatrix(shaderMatrix)
            }

            drawIntoCanvas { canvas ->
                // 1. Soft inner-border luminous halo along the perimeter
                val haloStrokePx = 9.dp.toPx()
                val haloInset = haloStrokePx * 0.35f
                haloPaint.strokeWidth = haloStrokePx
                haloPaint.shader = shader
                haloPaint.alpha = 165
                haloPaint.maskFilter = BlurMaskFilter(7.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                canvas.nativeCanvas.drawRoundRect(
                    haloInset,
                    haloInset,
                    w - haloInset,
                    h - haloInset,
                    (radiusPx - haloInset).coerceAtLeast(1f),
                    (radiusPx - haloInset).coerceAtLeast(1f),
                    haloPaint
                )

                // 2. Solid dark inner core mask with soft edge so glow stays strictly on the borders
                val coreInset = 5.5.dp.toPx()
                innerCorePaint.maskFilter = BlurMaskFilter(4.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                canvas.nativeCanvas.drawRoundRect(
                    coreInset,
                    coreInset,
                    w - coreInset,
                    h - coreInset,
                    (radiusPx - coreInset).coerceAtLeast(1f),
                    (radiusPx - coreInset).coerceAtLeast(1f),
                    innerCorePaint
                )

                // 3. Crisp luminous border stroke
                val borderStrokePx = 1.65.dp.toPx()
                val borderInset = borderStrokePx * 0.5f
                borderPaint.strokeWidth = borderStrokePx
                borderPaint.shader = shader
                borderPaint.alpha = 245
                canvas.nativeCanvas.drawRoundRect(
                    borderInset,
                    borderInset,
                    w - borderInset,
                    h - borderInset,
                    (radiusPx - borderInset).coerceAtLeast(1f),
                    (radiusPx - borderInset).coerceAtLeast(1f),
                    borderPaint
                )
            }
        }

        content()
    }
}

/**
 * Slow, velvet-smooth 120 FPS Bounce Liquid Blur Open container transform.
 * Draws the expanding obsidian capsule & spectral border energy in native Canvas (zero clip-path
 * tessellation on child tree), while emerging the AI destination purely via GPU alpha/scale/translate.
 */
@Composable
fun AiModeLiquidPortalOverlay(
    progressProvider: () -> Float,
    anchorRect: Rect?,
    pillLabel: String = "Frigo Magique",
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val fillPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.FILL
            color = Color(0xFF090C14).toArgb()
        }
    }
    val haloPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE
        }
    }
    val rimPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE
        }
    }
    val blurMask = remember(density) {
        BlurMaskFilter(with(density) { 14.dp.toPx() }, BlurMaskFilter.Blur.NORMAL)
    }
    val shaderMatrix = remember { Matrix() }
    val liquidEase = remember { CubicBezierEasing(0.20f, 0.96f, 0.30f, 1.0f) }
    val widthEase = remember { CubicBezierEasing(0.24f, 1.0f, 0.34f, 1.0f) }

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Background dim scrim (pure GPU alpha)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = 0.56f * progressProvider().coerceIn(0f, 1f)
                }
                .background(Color(0xFF04060B))
        )

        // 2. Native Canvas expanding Obsidian Capsule + Liquid Spectral Border Glow (<0.2ms/frame)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val rawP = progressProvider()
            val p = rawP.coerceIn(0f, 1f)
            if (p <= 0.002f) return@Canvas

            val fullW = size.width
            val fullH = size.height
            val defaultW = minOf(fullW * 0.56f, 228.dp.toPx())
            val defaultH = 58.dp.toPx()
            val startW = anchorRect?.takeIf { it.width > 0f && it.height > 0f }?.width ?: defaultW
            val startH = anchorRect?.takeIf { it.width > 0f && it.height > 0f }?.height ?: defaultH
            val startLeft = anchorRect?.takeIf { it.width > 0f && it.height > 0f }?.left
                ?: ((fullW - defaultW) * 0.5f)
            val startTop = anchorRect?.takeIf { it.width > 0f && it.height > 0f }?.top
                ?: (fullH * 0.74f)

            val wT = widthEase.transform((p * 1.04f).coerceIn(0f, 1f))
            val hT = liquidEase.transform(p)
            val curW = lerp(startW, fullW, wT).coerceIn(1f, fullW)
            val curH = lerp(startH, fullH, hT).coerceIn(1f, fullH)
            val curLeft = lerp(startLeft, 0f, wT)
            val curTop = lerp(startTop, 0f, hT)
            val curR = lerp(startH * 0.5f, 0f, (p * 1.12f).coerceIn(0f, 1f))
                .coerceAtMost(minOf(curW, curH) * 0.5f)

            drawIntoCanvas { canvas ->
                // Dark obsidian portal fill expanding from pill rect to fullscreen
                canvas.nativeCanvas.drawRoundRect(
                    curLeft,
                    curTop,
                    curLeft + curW,
                    curTop + curH,
                    curR,
                    curR,
                    fillPaint
                )

                val rimAlpha = (1f - ((p - 0.65f) / 0.32f)).coerceIn(0f, 1f)
                if (rimAlpha > 0.01f) {
                    val cx = curLeft + curW * 0.5f
                    val cy = curTop + curH * 0.5f
                    shaderMatrix.reset()
                    shaderMatrix.setRotate(-135f + p * 200f, cx, cy)
                    val shader = SweepGradient(cx, cy, AiModeBorderColors, AiModeBorderStops).apply {
                        setLocalMatrix(shaderMatrix)
                    }

                    val glowPx = (14f - 6f * p).dp.toPx()
                    val gInset = glowPx * 0.35f
                    haloPaint.strokeWidth = glowPx
                    haloPaint.shader = shader
                    haloPaint.alpha = (210f * rimAlpha).roundToInt().coerceIn(0, 255)
                    haloPaint.maskFilter = blurMask
                    canvas.nativeCanvas.drawRoundRect(
                        curLeft + gInset,
                        curTop + gInset,
                        curLeft + curW - gInset,
                        curTop + curH - gInset,
                        (curR - gInset).coerceAtLeast(0f),
                        (curR - gInset).coerceAtLeast(0f),
                        haloPaint
                    )

                    val bPx = 1.9.dp.toPx()
                    val bInset = bPx * 0.5f
                    rimPaint.strokeWidth = bPx
                    rimPaint.shader = shader
                    rimPaint.alpha = (245f * rimAlpha).roundToInt().coerceIn(0, 255)
                    canvas.nativeCanvas.drawRoundRect(
                        curLeft + bInset,
                        curTop + bInset,
                        curLeft + curW - bInset,
                        curTop + curH - bInset,
                        (curR - bInset).coerceAtLeast(0f),
                        (curR - bInset).coerceAtLeast(0f),
                        rimPaint
                    )
                }
            }
        }

        // 3. Emerging Pill Label drifting softly out of anchor during early expansion
        val fallbackTopOffset = 480.dp
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .graphicsLayer {
                    val p = progressProvider().coerceIn(0f, 1f)
                    val labelFade = (1f - (p / 0.34f)).coerceIn(0f, 1f)
                    alpha = labelFade
                    val anchorCenterY = anchorRect?.takeIf { it.height > 0f }?.center?.y
                        ?: fallbackTopOffset.toPx()
                    val curY = lerp(anchorCenterY - size.height * 0.5f, size.height * 0.12f, p)
                    translationY = curY
                    val s = 1f + p * 0.16f
                    scaleX = s
                    scaleY = s
                }
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_snowflake_animated),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = pillLabel,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.3).sp
            )
        }

        // 4. Redesigned AI Chef Screen emerging purely via GPU alpha, buoyant scale & soft rise
        //    (Zero clip-path tessellation on child tree = locked 120 FPS)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val rawP = progressProvider()
                    val p = rawP.coerceIn(0f, 1f)
                    val overshoot = (rawP - 1f).coerceAtLeast(0f)
                    val reveal = ((p - 0.32f) / 0.62f).coerceIn(0f, 1f)
                    val smoothReveal = FastOutSlowInEasing.transform(reveal)
                    alpha = smoothReveal
                    val s = 0.92f + 0.08f * smoothReveal + overshoot * 0.18f
                    scaleX = s
                    scaleY = s
                    translationY = (1f - smoothReveal) * 32.dp.toPx()
                }
        ) {
            content()
        }
    }
}
