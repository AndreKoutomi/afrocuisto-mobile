package com.afrocuisto.app.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.afrocuisto.app.ui.i18n.tr
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Where the pill and its two pieces stand on screen when it is tapped. */
data class MagicPortalAnchor(val pill: Rect, val icon: Rect, val label: Rect)

/**
 * Shared by the "Frigo Magique" pill and the page that grows out of it. [progress] is one linear
 * clock (0 = pill, 1 = page) and is only read while drawing, so nothing recomposes in motion.
 */
@Stable
class MagicPortalState {
    val progress = Animatable(0f)
    var anchor by mutableStateOf<MagicPortalAnchor?>(null)

    /** The page is already composed, unseen: see [PrepareMagicPortal]. */
    var isPrepared by mutableStateOf(false)
    var isOpen by mutableStateOf(false)

    val isActive: Boolean get() = isOpen || progress.value > 0f

    /** The wave has started to uncover the page: its own entrance can begin. */
    val isUnveiling: Boolean get() = flow(progress.value) >= 0.38f

    suspend fun open() {
        progress.animateTo(1f, tween((OPEN_MS * (1f - progress.value)).toInt().coerceAtLeast(1), easing = Linear))
    }

    suspend fun close() {
        // The trembling belongs to the opening only: closing stops where the pill is whole again.
        if (progress.value > CHARGE) progress.animateTo(CHARGE, tween(CLOSE_MS, easing = CloseClock))
        progress.snapTo(0f)
    }

    /** A purr under the finger while the pill trembles, then one firm beat when it bursts open. */
    suspend fun tremble(haptics: AfroHapticsController) {
        if (progress.value > 0f) return
        repeat(CHARGE_TICKS) {
            haptics.selectionTick()
            delay((OPEN_MS * CHARGE / CHARGE_TICKS).toLong())
        }
        if (isOpen) haptics.heavyAction()
    }

    /** The page surface fills the screen: nothing behind it can be seen any more. */
    val coversScreen: Boolean get() = flow(progress.value) >= COVERED

    /** How far the home screen has stepped back behind the page. */
    fun depth(): Float = seg(flow(progress.value), 0f, 0.7f, Glide)
}

val LocalMagicPortal = staticCompositionLocalOf { MagicPortalState() }

/**
 * Composes the page ahead of time, once the pill is on screen and at rest: nothing is left to build
 * when it is tapped. Resting matters, as building the page would otherwise disturb a scroll.
 */
@Composable
internal fun PrepareMagicPortal(portal: MagicPortalState, isOnScreen: Boolean, position: () -> Rect) {
    val resting = isOnScreen && !portal.isOpen && !portal.isPrepared
    LaunchedEffect(resting) {
        if (!resting) return@LaunchedEffect
        var last = Rect.Zero
        while (portal.progress.value > 0f || position() != last) {
            last = position()
            delay(PREPARE_REST_MS)
        }
        portal.isPrepared = true
    }
    DisposableEffect(portal) { onDispose { if (!portal.isOpen) portal.isPrepared = false } }
}

// ---------------------------------------------------------------------------------------------
// Choreography
// ---------------------------------------------------------------------------------------------

private const val OPEN_MS = 1000

/** Share of the opening during which the pill trembles and fills with light before it bursts. */
private const val CHARGE = 0.22f
private const val CHARGE_TICKS = 5
private const val CLOSE_MS = 440
/** Every edge has arrived and the corners are square (see [PortalFrame.update]). */
private const val COVERED = 0.79f
private const val PREPARE_REST_MS = 350L

private val Linear = Easing { it }
private val Glide = CubicBezierEasing(0.32f, 0f, 0.08f, 1f)
private val Soft = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
private val Spread = CubicBezierEasing(0.35f, 0.1f, 0.4f, 1f)

/** The end of the opening is a long settle; closing skips through it to answer at once. */
private val CloseClock = CubicBezierEasing(0.12f, 0.48f, 0.55f, 1f)

private fun seg(p: Float, from: Float, to: Float, easing: Easing = Linear): Float =
    easing.transform(((p - from) / (to - from)).coerceIn(0f, 1f))

/** The clock of the page pouring out of the pill, which starts once the pill is charged. */
private fun flow(p: Float): Float = ((p - CHARGE) / (1f - CHARGE)).coerceIn(0f, 1f)

/**
 * Trembling of the pill, in dp: two unrelated frequencies so it never looks like a plain
 * left-right swing. It swells while the pill charges and dies out as the page leaves it.
 */
private fun trembleOffset(p: Float): Offset {
    val swell = seg(p, 0f, CHARGE, Soft) * (1f - seg(p, CHARGE, CHARGE + 0.16f, Soft))
    if (swell <= 0f) return Offset.Zero
    val t = p * OPEN_MS / 1000f * 2f * PI.toFloat()
    return Offset(
        x = swell * (2.6f * sin(23f * t) + 0.9f * sin(37f * t + 1f)),
        y = swell * (1.3f * sin(29f * t + 0.6f) + 0.5f * sin(41f * t))
    )
}

/** Everything drawn for one value of the clock. Reused, so a frame allocates almost nothing. */
private class PortalFrame {
    var left = 0f; var top = 0f; var right = 0f; var bottom = 0f
    var radius = 0f
    var bulge = 0f
    var glow = 0f
    var rim = 0f
    var scrim = 0f
    var mist = 0f
    var origin = Offset.Zero
    var wave = 0f
    var waveWidth = 1f
    var waveAlpha = 0f
    var phase = 0f
    var ripple = 0f

    fun update(clock: Float, opening: Boolean, size: Size, density: Float, anchor: MagicPortalAnchor?) {
        val p = flow(clock)
        val charge = if (opening) seg(clock, 0f, CHARGE, Soft) else 0f
        val shake = if (opening) trembleOffset(clock) * density else Offset.Zero
        val still = anchor?.pill ?: Rect(
            Offset(size.width / 2f - 105f * density, size.height * 0.8f),
            Size(210f * density, 56f * density)
        )
        // Under pressure, the pill swells a little while it shakes.
        val pill = still.inflate(4f * density * charge).translate(shake)
        origin = anchor?.icon?.center ?: still.center

        // The top edge leads, the sides follow, the bottom goes last: the page is poured upwards.
        val rise = seg(p, 0.03f, 0.70f, Glide)
        val spread = seg(p, 0.05f, 0.62f, Glide)
        left = lerp(pill.left, 0f, spread)
        right = lerp(pill.right, size.width, spread)
        top = lerp(pill.top, 0f, rise)
        bottom = lerp(pill.bottom, size.height, seg(p, 0.12f, 0.66f, Glide))
        val corner = lerp(lerp(pill.height / 2f, 44f * density, spread), 0f, seg(p, 0.62f, 0.78f, Soft))
        radius = min(corner, min(right - left, bottom - top) / 2f)
        bulge = 44f * density * sin(PI.toFloat() * rise)

        // The edge itself quivers like a drop, more and more, then calms down as it settles.
        ripple = if (opening) {
            density * (1.6f * charge + 5.5f * seg(p, 0f, 0.22f, Soft)) * (1f - seg(p, 0.30f, 0.72f, Soft))
        } else 0f

        // The light beats with the trembling before it bursts out.
        val beat = 1f - 0.18f * charge * (1f - seg(p, 0f, 0.1f)) * (0.5f + 0.5f * sin(clock * OPEN_MS / 1000f * 72f))
        glow = max(0.85f * charge * beat, seg(p, 0f, 0.14f, Soft)) * (1f - seg(p, 0.50f, 0.80f, Soft))
        rim = max(0.7f * charge * beat, seg(p, 0f, 0.10f, Soft)) * (1f - seg(p, 0.55f, 0.88f, Soft))
        mist = 0.94f * seg(p, 0.20f, 0.46f, Soft)
        scrim = 0.22f * seg(p, 0f, 0.5f, Soft)

        val reach = max(
            max(hypot(origin.x, origin.y), hypot(size.width - origin.x, origin.y)),
            max(hypot(origin.x, size.height - origin.y), hypot(size.width - origin.x, size.height - origin.y))
        )
        waveWidth = size.width * 0.30f
        wave = lerp(-waveWidth * 0.4f, reach + waveWidth, seg(p, 0.12f, 1f, Spread))
        waveAlpha = max(0f, seg(p, 0.02f, 0.16f, Soft) * (1f - seg(p, 0.72f, 1f, Soft)))
        phase = 0.55f * clock
    }
}

// ---------------------------------------------------------------------------------------------
// Overlay
// ---------------------------------------------------------------------------------------------

/**
 * The pill opens into the page: its surface is poured over the screen inside a halo of light, a
 * wave leaves the snowflake and uncovers the page behind it, and the pill's label flies to become
 * the page title. Shape, halo and wave are one shader pass, with no blur and no extra layer.
 */
@Composable
fun MagicPortalOverlay(
    portal: MagicPortalState,
    modifier: Modifier = Modifier,
    maxContentWidth: Dp = Dp.Unspecified,
    content: @Composable () -> Unit
) {
    val palette = magicPalette()
    val frame = remember { PortalFrame() }
    val clip = remember { Path() }

    Box(modifier.fillMaxSize()) {
        PortalLight(portal, frame, palette)

        Box(
            Modifier
                .fillMaxSize()
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    // Prepared but not opened: kept beside the screen, so it is already recorded for
                    // drawing, yet neither visible nor touchable.
                    layout(placeable.width, placeable.height) {
                        placeable.place(if (portal.isActive) 0 else placeable.width * 2, 0)
                    }
                }
                .graphicsLayer {
                    compositingStrategy =
                        if (portal.progress.value < 1f) CompositingStrategy.Offscreen else CompositingStrategy.Auto
                }
                .drawWithContent {
                    val p = portal.progress.value
                    if (p >= 1f) {
                        drawContent()
                        return@drawWithContent
                    }
                    frame.update(p, portal.isOpen, size, density, portal.anchor)
                    val inset = frame.ripple
                    clip.rewind()
                    clip.addRoundRect(
                        // Kept inside the quivering edge, so the page never sticks out of its light.
                        RoundRect(
                            frame.left + inset, frame.top + inset, frame.right - inset, frame.bottom - inset,
                            CornerRadius(max(frame.radius - inset, 0f))
                        )
                    )
                    clipPath(clip) { this@drawWithContent.drawContent() }
                    // The page exists only behind the wave.
                    val outer = max(frame.wave, 1f)
                    val inner = ((frame.wave - frame.waveWidth * 0.9f) / outer).coerceIn(0f, 0.999f)
                    drawRect(
                        brush = Brush.radialGradient(
                            0f to if (inner > 0f) Color.Black else Color.Transparent,
                            inner to if (inner > 0f) Color.Black else Color.Transparent,
                            1f to Color.Transparent,
                            center = frame.origin,
                            radius = outer
                        ),
                        blendMode = BlendMode.DstIn
                    )
                }
        ) { content() }

        portal.anchor?.let { PortalTravellers(portal, it, palette, maxContentWidth) }
    }
}

/** The pill's own snowflake and label, carried from the button into the page. */
@Composable
private fun PortalTravellers(
    portal: MagicPortalState,
    anchor: MagicPortalAnchor,
    palette: MagicPalette,
    maxContentWidth: Dp
) {
    val density = LocalDensity.current
    val statusBar = WindowInsets.statusBars
    val measurer = rememberTextMeasurer(cacheSize = 1)
    val base = LocalTextStyle.current
    val title: TextLayoutResult = measurer.measure(
        text = tr("Frigo Magique", "Magic Fridge", "Nevera Mágica"),
        style = base.merge(TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Medium, color = palette.text)),
        maxLines = 1,
        softWrap = false
    )
    val iconSize = with(density) { anchor.icon.width.toDp() }

    Canvas(Modifier.fillMaxSize()) {
        val clock = portal.progress.value
        val p = flow(clock)
        if (clock <= 0f || p >= 1f) return@Canvas
        val shake = if (portal.isOpen) trembleOffset(clock) * density.density else Offset.Zero
        val gutter = if (maxContentWidth == Dp.Unspecified) 0f
        else ((size.width - maxContentWidth.toPx()) / 2f).coerceAtLeast(0f)
        val endX = gutter + MagicTitleStart.toPx()
        val endY = statusBar.getTop(this) + (MagicTopBarHeight.toPx() - title.size.height) / 2f
        val k = lerp(anchor.label.width / title.size.width, 1f, seg(p, 0.06f, 0.56f, Glide))
        val startY = anchor.label.center.y - title.size.height * (anchor.label.width / title.size.width) / 2f
        withTransform({
            translate(
                lerp(anchor.label.left, endX, seg(p, 0.08f, 0.60f, Glide)) + shake.x,
                lerp(startY, endY, seg(p, 0.04f, 0.58f, Glide)) + shake.y
            )
            scale(k, k, pivot = Offset.Zero)
        }) { drawText(title) }
    }

    // The snowflake spins up and dissolves into the wave it releases.
    MagicSnowflake(
        size = iconSize,
        modifier = Modifier.graphicsLayer {
            val clock = portal.progress.value
            val p = flow(clock)
            val charge = if (portal.isOpen) seg(clock, 0f, CHARGE, Soft) else 0f
            val shake = if (portal.isOpen) trembleOffset(clock) * this.density else Offset.Zero
            val burst = seg(p, 0f, 0.42f, Soft)
            translationX = anchor.icon.left + shake.x
            translationY = anchor.icon.top - 26.dp.toPx() * burst + shake.y
            rotationZ = 60f * charge + 200f * burst
            scaleX = 1f + 0.18f * charge + 1.5f * burst
            scaleY = scaleX
            alpha = if (clock <= 0f) 0f else 1f - seg(p, 0.12f, 0.40f, Soft)
        }
    )
}

internal val MagicTopBarHeight = 60.dp
internal val MagicTitleStart = 60.dp

// ---------------------------------------------------------------------------------------------
// Light
// ---------------------------------------------------------------------------------------------

@Composable
private fun PortalLight(portal: MagicPortalState, frame: PortalFrame, palette: MagicPalette) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember {
            runCatching { RuntimeShader(PORTAL_AGSL) }
                .onFailure { Log.e("MagicPortal", "AGSL compile error", it) }
                .getOrNull()
        }
        if (shader != null) {
            PortalLightShader(shader, portal, frame, palette)
            return
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        val p = portal.progress.value
        if (p <= 0f || p >= 1f) return@Canvas
        frame.update(p, portal.isOpen, size, density, portal.anchor)
        drawPortalFallback(frame, palette)
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun PortalLightShader(
    shader: RuntimeShader,
    portal: MagicPortalState,
    frame: PortalFrame,
    palette: MagicPalette
) {
    val brush = remember(shader) { ShaderBrush(shader) }
    Canvas(Modifier.fillMaxSize()) {
        val p = portal.progress.value
        if (p >= 1f) return@Canvas // The page is opaque and covers everything.
        frame.update(p, portal.isOpen, size, density, portal.anchor)
        val fill = palette.background
        shader.setFloatUniform("uSize", size.width, size.height)
        shader.setFloatUniform("uDensity", density)
        shader.setFloatUniform("uRect", frame.left, frame.top, frame.right, frame.bottom)
        shader.setFloatUniform("uRadius", frame.radius)
        shader.setFloatUniform("uBulge", frame.bulge)
        shader.setFloatUniform("uRipple", frame.ripple, p * OPEN_MS / 1000f)
        shader.setFloatUniform("uGlow", frame.glow)
        shader.setFloatUniform("uRim", frame.rim)
        shader.setFloatUniform("uScrim", frame.scrim)
        shader.setFloatUniform("uMist", frame.mist)
        shader.setFloatUniform("uOrigin", frame.origin.x, frame.origin.y)
        shader.setFloatUniform("uWave", frame.wave, frame.waveWidth, frame.waveAlpha)
        shader.setFloatUniform("uPhase", frame.phase)
        shader.setFloatUniform("uFill", fill.red, fill.green, fill.blue)
        shader.setFloatUniform("uDark", if (palette.isDark) 1f else 0f)
        // While only prepared, one transparent pixel is enough to have the GPU program ready.
        if (p <= 0f) drawRect(brush, size = Size(1f, 1f), alpha = 0.01f) else drawRect(brush)
    }
}

/** Android 12 and older: same choreography, with gradients instead of the shader. */
private fun DrawScope.drawPortalFallback(f: PortalFrame, palette: MagicPalette) {
    drawRect(Color.Black, alpha = f.scrim)
    val gradient = Brush.linearGradient(MagicGradient, Offset(f.left, f.bottom), Offset(f.right, f.top))
    if (f.glow > 0f) {
        for (i in 7 downTo 1) {
            val grow = i * 5.dp.toPx()
            drawRoundRect(
                brush = gradient,
                topLeft = Offset(f.left - grow, f.top - grow),
                size = Size(f.right - f.left + 2 * grow, f.bottom - f.top + 2 * grow),
                cornerRadius = CornerRadius(f.radius + grow),
                alpha = 0.09f * f.glow
            )
        }
    }
    val topLeft = Offset(f.left, f.top)
    val body = Size(f.right - f.left, f.bottom - f.top)
    drawRoundRect(palette.background, topLeft, body, CornerRadius(f.radius))
    if (f.waveAlpha > 0f && f.wave > 1f) {
        drawRoundRect(
            brush = Brush.radialGradient(
                0f to Color.Transparent,
                0.55f to MagicBlue.copy(alpha = 0.10f),
                0.78f to MagicViolet.copy(alpha = 0.38f),
                0.90f to MagicRose.copy(alpha = 0.26f),
                1f to Color.Transparent,
                center = f.origin, radius = f.wave + f.waveWidth
            ),
            topLeft = topLeft, size = body, cornerRadius = CornerRadius(f.radius), alpha = f.waveAlpha
        )
    }
}

private const val PORTAL_AGSL = """
uniform float2 uSize;
uniform float uDensity;
uniform float4 uRect;
uniform float uRadius;
uniform float uBulge;
uniform float2 uRipple;
uniform float uGlow;
uniform float uRim;
uniform float uScrim;
uniform float uMist;
uniform float2 uOrigin;
uniform float3 uWave;
uniform float uPhase;
uniform float3 uFill;
uniform float uDark;

float3 hue(float t) {
    t = fract(t) * 3.0;
    float3 blue = float3(0.259, 0.522, 0.957);
    float3 violet = float3(0.608, 0.447, 0.796);
    float3 rose = float3(0.851, 0.396, 0.439);
    float3 c = mix(blue, violet, smoothstep(0.0, 1.0, t));
    c = mix(c, rose, smoothstep(1.0, 2.0, t));
    return mix(c, blue, smoothstep(2.0, 3.0, t));
}

half4 main(float2 p) {
    float2 c = (uRect.xy + uRect.zw) * 0.5;
    float2 h = (uRect.zw - uRect.xy) * 0.5;

    // Surface tension: the rising edge is domed, then flattens as it settles.
    float2 q = p - c;
    float nx = clamp(q.x / h.x, -1.0, 1.0);
    float up = smoothstep(0.0, 1.0, clamp(-q.y / h.y, 0.0, 1.0));
    q.y += uBulge * (1.0 - nx * nx) * up;

    float2 d = abs(q) - h + uRadius;
    float sd = length(max(d, 0.0)) + min(max(d.x, d.y), 0.0) - uRadius;
    // Living edge: three crossing ripples run along it. No effect away from the edge.
    float2 g = q / uDensity;
    float r = sin(g.x * 0.055 + uRipple.y * 34.0) * sin(g.y * 0.047 - uRipple.y * 27.0 + 0.8)
            + 0.5 * sin((g.x - g.y) * 0.083 + uRipple.y * 46.0);
    sd += uRipple.x * r * 0.66;

    float inside = clamp(0.5 - sd, 0.0, 1.0);

    float3 light = hue(0.55 * p.x / uSize.x - 0.30 * p.y / uSize.y + uPhase + 0.25);

    // Halo: a bright thread on the edge, a body, and a wide air around it.
    float o = max(sd, 0.0) / uDensity;
    float halo = (0.50 * exp(-o / 3.5) + 0.42 * exp(-o / 16.0) + 0.24 * exp(-o / 58.0)) * uGlow;
    halo = clamp(halo, 0.0, 1.0);
    float3 haloColor = mix(light, float3(1.0), 0.35 * exp(-o / 3.0) * uGlow);

    // Inside: light gathered on the rim, and the wave leaving the snowflake.
    float i = max(-sd, 0.0) / uDensity;
    float rim = (0.55 * exp(-i / 2.5) + 0.30 * exp(-i / 30.0)) * uRim;
    float w = (length(p - uOrigin) - uWave.x) / uWave.y;
    float band = w > 0.0 ? exp(-w * w * 5.0) : exp(-w * w * 1.1);
    float lit = clamp(rim + band * uWave.z * mix(0.62, 0.78, uDark), 0.0, 1.0);
    float3 body = mix(uFill, light, lit);
    // A thin crest of white light rides the front of the wave.
    body += (1.0 - body) * 0.45 * exp(-w * w * 60.0) * uWave.z;

    // Around the page, the light thickens into a mist that hides what is left of the home screen.
    float veil = max(uScrim, uMist);
    float outA = halo + veil * (1.0 - halo);
    float3 outRgb = haloColor * halo + mix(light, float3(1.0 - uDark), 0.35) * uMist * (1.0 - halo);
    float a = mix(outA, 1.0, inside);
    float3 rgb = mix(outRgb, body, inside);

    // Dither, so the wide gradients never show bands.
    float n = fract(sin(dot(p, float2(12.9898, 78.233))) * 43758.5453) - 0.5;
    rgb = clamp(rgb + n / 200.0 * a, 0.0, a);
    return half4(half3(rgb), half(a));
}
"""
