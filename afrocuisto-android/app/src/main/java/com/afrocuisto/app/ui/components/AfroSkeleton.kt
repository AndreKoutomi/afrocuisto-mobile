package com.afrocuisto.app.ui.components

import com.afrocuisto.app.ui.theme.md_theme_dark_outline
import com.afrocuisto.app.ui.theme.md_theme_dark_surfaceVariant
import com.afrocuisto.app.ui.theme.md_theme_dark_surface
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.afrocuisto.app.ui.theme.isAfroDarkTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

// ---------------------------------------------------------------------------------------------
// Skeleton palette
// ---------------------------------------------------------------------------------------------

data class AfroSkeletonColors(
    val bone: Color,
    val card: Color,
    val cardBorder: Color,
    val highlight: Color
)

private val LocalSkeletonColors = staticCompositionLocalOf {
    AfroSkeletonColors(
        bone = Color(0xFFEFE8E6),
        card = Color.White,
        cardBorder = Color(0xFFF1E9EA),
        highlight = Color.White.copy(alpha = 0.75f)
    )
}

@Composable
private fun rememberSkeletonColors(): AfroSkeletonColors {
    val dark = isAfroDarkTheme()
    return remember(dark) {
        if (dark) {
            AfroSkeletonColors(
                bone = md_theme_dark_surfaceVariant,
                card = md_theme_dark_surface,
                cardBorder = md_theme_dark_outline,
                highlight = Color.White.copy(alpha = 0.07f)
            )
        } else {
            AfroSkeletonColors(
                bone = Color(0xFFEFE8E6),
                card = Color.White,
                cardBorder = Color(0xFFF1E9EA),
                highlight = Color.White.copy(alpha = 0.75f)
            )
        }
    }
}

@Composable
internal fun animationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
}

// ---------------------------------------------------------------------------------------------
// Skeleton building blocks
// ---------------------------------------------------------------------------------------------

/**
 * Root of a page skeleton. A single diagonal light sweep runs over every bone of the page at
 * once (one animation, drawn only on the bones thanks to SrcAtop blending), so the whole
 * placeholder breathes as one surface instead of dozens of independent shimmers.
 */
@Composable
fun AfroSkeletonPage(
    modifier: Modifier = Modifier,
    bone: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val base = rememberSkeletonColors()
    val colors = if (bone != null) base.copy(bone = bone) else base
    val animate = animationsEnabled()
    val sweep = if (animate) {
        val transition = rememberInfiniteTransition(label = "skeletonSweep")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, delayMillis = 220, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "skeletonSweepProgress"
        )
    } else {
        null
    }

    // Opaque page background (outside the shimmer layer) so a pushed page never shows the
    // previous screen through it while it slides in.
    val pageBackground = MaterialTheme.colorScheme.background
    CompositionLocalProvider(LocalSkeletonColors provides colors) {
        Box(Modifier.fillMaxSize().background(pageBackground)) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .clipToBounds()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    val p = sweep?.value ?: return@drawWithContent
                    val band = size.width * 0.55f
                    val x = -band + (size.width + band * 2f) * p
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, colors.highlight, Color.Transparent),
                            start = Offset(x - band, 0f),
                            end = Offset(x + band, band * 0.6f)
                        ),
                        blendMode = BlendMode.SrcAtop
                    )
                },
            content = content
        )
        }
    }
}

/** A single placeholder block. */
@Composable
fun Bone(
    modifier: Modifier = Modifier,
    width: Dp? = null,
    height: Dp = 14.dp,
    shape: Shape = RoundedCornerShape(8.dp)
) {
    val colors = LocalSkeletonColors.current
    var m = modifier
    if (width != null) m = m.width(width)
    Box(m.height(height).background(colors.bone, shape))
}

@Composable
fun BoneCircle(size: Dp, modifier: Modifier = Modifier) {
    val colors = LocalSkeletonColors.current
    Box(modifier.size(size).background(colors.bone, CircleShape))
}

/** A card surface (white in light mode) hosting bones, mirroring the app's real cards. */
@Composable
fun SkeletonCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    content: @Composable BoxScope.() -> Unit = {}
) {
    val colors = LocalSkeletonColors.current
    Box(
        modifier = modifier
            .background(colors.card, shape)
            .border(1.dp, colors.cardBorder, shape),
        content = content
    )
}

// ---------------------------------------------------------------------------------------------
// Deferred reveal: skeleton during the navigation transition, real page right after
// ---------------------------------------------------------------------------------------------

/**
 * Shows [skeleton] while the page slides in, and composes the heavy [content] only once the
 * transition has settled (navigation entry RESUMED, or [readyWhen] true for overlays). The real
 * page then fades in over the skeleton. Composing a heavy screen *during* the slide is what
 * makes transitions stutter; this keeps every frame of the slide light.
 *
 * Once revealed, the state is saved with the back stack entry, so coming back to a page shows
 * it directly without replaying the skeleton.
 */
@Composable
fun AfroDeferredScreen(
    skeleton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    revealKey: Any? = Unit,
    readyWhen: (() -> Boolean)? = null,
    content: @Composable () -> Unit
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var revealed by rememberSaveable(revealKey) { mutableStateOf(false) }
    val wasRevealedOnEntry = remember(revealKey) { revealed }
    val animate = animationsEnabled()
    val reveal = remember(revealKey) { Animatable(if (revealed) 1f else 0f) }

    LaunchedEffect(revealKey) {
        if (revealed) return@LaunchedEffect
        // Let the skeleton paint first, then wait for the transition to settle.
        awaitFrame()
        withTimeoutOrNull(900) {
            if (readyWhen != null) {
                snapshotFlow { readyWhen() }.first { it }
            } else {
                lifecycle.currentStateFlow.first { it.isAtLeast(Lifecycle.State.RESUMED) }
            }
        }
        revealed = true
        // One frame for the real page to compose and lay out before fading it in.
        awaitFrame()
        if (animate) {
            reveal.animateTo(1f, tween(durationMillis = 260, easing = AfroSpatialEasing))
        } else {
            reveal.snapTo(1f)
        }
    }

    Box(modifier.fillMaxSize()) {
        if (revealed) {
            Box(
                Modifier
                    .fillMaxSize()
                    .then(
                        if (wasRevealedOnEntry) {
                            Modifier
                        } else {
                            Modifier.graphicsLayer {
                                val p = reveal.value
                                alpha = p
                                translationY = (1f - p) * 10.dp.toPx()
                            }
                        }
                    )
            ) {
                content()
            }
        }
        if (!wasRevealedOnEntry && reveal.value < 1f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 1f - reveal.value }
            ) {
                skeleton()
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Global press feedback: ripple + soft, size-aware spring compression
// ---------------------------------------------------------------------------------------------

/**
 * Indication used by every `clickable` that relies on the theme's default indication. It keeps
 * the Material ripple and adds a gentle compression of the pressed element, sized to the element
 * (about 8 dp on its largest side, at most 5 %), so a full-width row barely moves while a small
 * button visibly reacts. It only scales the drawing, never the layout: nothing around it reflows.
 */
class AfroPressIndication(
    private val ripple: IndicationNodeFactory,
    private val enabled: Boolean = true
) : IndicationNodeFactory {

    override fun create(interactionSource: InteractionSource): DelegatableNode =
        AfroPressNode(interactionSource, ripple.create(interactionSource), enabled)

    override fun equals(other: Any?): Boolean =
        other is AfroPressIndication && other.ripple == ripple && other.enabled == enabled

    override fun hashCode(): Int = 31 * ripple.hashCode() + enabled.hashCode()
}

private class AfroPressNode(
    private val interactionSource: InteractionSource,
    rippleNode: DelegatableNode,
    private val enabled: Boolean
) : DelegatingNode(), DrawModifierNode {

    private val progress = Animatable(0f)
    private var job: Job? = null

    init {
        delegate(rippleNode)
    }

    override fun onAttach() {
        if (!enabled) return
        coroutineScope.launch {
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> animateTo(1f, pressed = true)
                    is PressInteraction.Release,
                    is PressInteraction.Cancel -> animateTo(0f, pressed = false)
                }
            }
        }
    }

    private fun animateTo(target: Float, pressed: Boolean) {
        job?.cancel()
        job = coroutineScope.launch {
            progress.animateTo(
                targetValue = target,
                animationSpec = if (pressed) {
                    tween(durationMillis = 110, easing = LinearEasing)
                } else {
                    spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
                }
            ) { invalidateDraw() }
        }
    }

    override fun ContentDrawScope.draw() {
        val p = progress.value
        if (p == 0f || size.minDimension <= 0f) {
            drawContent()
            return
        }
        val maxSide = size.maxDimension
        val shrink = (8.dp.toPx() / maxSide).coerceAtMost(0.05f)
        val s = 1f - shrink * p
        scale(s) { this@draw.drawContent() }
    }
}
