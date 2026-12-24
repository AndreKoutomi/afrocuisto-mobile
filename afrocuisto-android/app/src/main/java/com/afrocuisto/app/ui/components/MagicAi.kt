package com.afrocuisto.app.ui.components

import com.afrocuisto.app.ui.theme.md_theme_dark_onSurfaceVariant
import com.afrocuisto.app.ui.theme.md_theme_dark_onSurface
import com.afrocuisto.app.ui.theme.md_theme_dark_outline
import com.afrocuisto.app.ui.theme.md_theme_dark_surfaceContainerHighest
import com.afrocuisto.app.ui.theme.md_theme_dark_surface
import com.afrocuisto.app.ui.theme.md_theme_dark_background
import android.graphics.BlurMaskFilter
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afrocuisto.app.R
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.theme.isAfroDarkTheme
import kotlin.math.PI
import kotlin.math.sin

/** The assistant gradient: one hue family shared by the button, the page and the Live mode. */
val MagicBlue = Color(0xFF4285F4)
val MagicViolet = Color(0xFF9B72CB)
val MagicRose = Color(0xFFD96570)
val MagicGradient = listOf(MagicBlue, MagicViolet, MagicRose)

/** Neutral, borderless surfaces used by every "Frigo Magique" screen. */
@Immutable
data class MagicPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val composer: Color,
    val text: Color,
    val muted: Color,
    val outline: Color,
    val tonal: Color,
    val onTonal: Color
)

private val MagicLight = MagicPalette(
    isDark = false,
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFF0F4F9),
    surfaceHigh = Color(0xFFE9EEF6),
    composer = Color(0xFFFFFFFF),
    text = Color(0xFF1F1F1F),
    muted = Color(0xFF5F6368),
    outline = Color(0xFFDDE3EA),
    tonal = Color(0xFFD3E3FD),
    onTonal = Color(0xFF041E49)
)

private val MagicDark = MagicPalette(
    isDark = true,
    background = md_theme_dark_background,
    surface = md_theme_dark_surface,
    surfaceHigh = md_theme_dark_surfaceContainerHighest,
    composer = md_theme_dark_surface,
    text = md_theme_dark_onSurface,
    muted = md_theme_dark_onSurfaceVariant,
    outline = md_theme_dark_outline,
    tonal = Color(0xFF004A77),
    onTonal = Color(0xFFC2E7FF)
)

@Composable
fun magicPalette(): MagicPalette = if (isAfroDarkTheme()) MagicDark else MagicLight

/** Paints [brush] over whatever the node draws, keeping only its shape. */
fun Modifier.gradientTint(brush: (Size) -> Brush): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(brush = brush(size), blendMode = BlendMode.SrcIn)
    }

/**
 * Kokot's snowflake in the assistant gradient. While [active] it turns continuously;
 * at rest it makes a slow half turn every few seconds.
 */
@Composable
fun MagicSnowflake(
    size: Dp,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    contentDescription: String? = null
) {
    val transition = rememberInfiniteTransition(label = "magicSnowflake")
    val rotation = if (active) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
            label = "magicSnowflakeSpin"
        )
    } else {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 180f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 5200
                    0f at 0 using CubicBezierEasing(0.2f, 0f, 0f, 1f)
                    180f at 1100
                    180f at 5200
                },
                repeatMode = RepeatMode.Restart
            ),
            label = "magicSnowflakeRest"
        )
    }
    // The gradient stays still while the shape turns under it.
    Box(
        modifier = modifier
            .size(size)
            .gradientTint { Brush.linearGradient(MagicGradient, Offset.Zero, Offset(it.width, it.height)) }
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_snowflake_animated),
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = rotation.value }
        )
    }
}

/** Plain pill resting on a soft moving halo. Reports its bounds so the page can grow out of it. */
@Composable
fun MagicFridgeButton(
    onClick: (Rect?) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = magicPalette()
    val portal = LocalMagicPortal.current
    // Plain holder: positions change on every scrolled pixel and must not recompose the button.
    val spots = remember { arrayOf(Rect.Zero, Rect.Zero, Rect.Zero) }
    var isOnScreen by remember { mutableStateOf(false) }
    PrepareMagicPortal(portal, isOnScreen) { spots[0] }
    val phase = rememberInfiniteTransition(label = "magicHalo").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Restart),
        label = "magicHaloPhase"
    )
    val haloPaint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG) }
    val haloColors = remember {
        intArrayOf(MagicBlue.toArgb(), MagicViolet.toArgb(), MagicRose.toArgb(), MagicBlue.toArgb())
    }

    Row(
        modifier = modifier
            .height(56.dp)
            .onGloballyPositioned {
                spots[0] = it.boundsInRoot()
                isOnScreen = spots[0].height > 0f
            }
            // Once the page has taken over, the pill itself is what is flying above.
            .graphicsLayer { alpha = if (portal.anchor != null && portal.progress.value > 0f) 0f else 1f }
            .afroSpringClickable(pressedScale = 0.96f, haptic = AfroHapticKind.NONE) {
                portal.anchor = MagicPortalAnchor(pill = spots[0], icon = spots[1], label = spots[2])
                onClick(spots[0])
            }
            .drawBehind {
                if (portal.progress.value > 0f) return@drawBehind
                val p = phase.value
                val breath = 0.5f + 0.5f * sin(p * 2f * PI.toFloat())
                val shift = p * size.width * 2f
                haloPaint.shader = android.graphics.LinearGradient(
                    shift, 0f, shift + size.width * 2f, 0f,
                    haloColors, null, android.graphics.Shader.TileMode.REPEAT
                )
                haloPaint.maskFilter = BlurMaskFilter(14.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                haloPaint.alpha = (255 * ((if (palette.isDark) 0.50f else 0.42f) + 0.10f * breath)).toInt()
                val inset = 5.dp.toPx()
                drawIntoCanvas {
                    it.nativeCanvas.drawRoundRect(
                        inset, inset + 3.dp.toPx(), size.width - inset, size.height + 1.dp.toPx(),
                        size.height / 2f, size.height / 2f, haloPaint
                    )
                }
            }
            .clip(CircleShape)
            .background(palette.composer)
            .border(1.dp, if (palette.isDark) palette.outline else Color(0xFFEDF0F5), CircleShape)
            .fillMaxHeight()
            .padding(start = 22.dp, end = 26.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MagicSnowflake(size = 24.dp, modifier = Modifier.onGloballyPositioned { spots[1] = it.boundsInRoot() })
        AutoFitButtonText(
            text = tr("Frigo Magique", "Magic Fridge", "Nevera Mágica"),
            modifier = Modifier.onGloballyPositioned { spots[2] = it.boundsInRoot() },
            color = palette.text,
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
