package com.afrocuisto.app.ui.components

import android.graphics.BlendMode as AndroidBlendMode
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** One strength of blur, appearing between two heights (0 is the top of the photo, 1 the bottom). */
internal class BlurStep(val radius: Dp, val from: Float, val to: Float)

/**
 * Each step is about twice as strong as the one before and starts while that one is still
 * appearing: the eye sees a single blur that grows, never a sharp photo behind a blurred one.
 */
internal val ProgressiveBlurSteps = listOf(
    BlurStep(2.5.dp, 0.40f, 0.51f),
    BlurStep(6.dp, 0.46f, 0.59f),
    BlurStep(13.dp, 0.53f, 0.69f),
    BlurStep(28.dp, 0.62f, 0.84f)
)

/** Smooth at both ends: the start and the end of a fade leave no visible line. */
internal fun easedFade(from: Float, to: Float, color: Color, stops: Int = 8): Array<Pair<Float, Color>> =
    Array(stops + 1) {
        val t = it / stops.toFloat()
        (from + (to - from) * t) to color.copy(alpha = color.alpha * t * t * (3f - 2f * t))
    }

/** The colour of the dish, deep enough for white text. Replaces black, which turns white photos grey. */
internal fun deepTone(tone: Color): Color {
    var color = tone.copy(alpha = 1f)
    while (color.luminance() > 0.018f) color = Color(color.red * 0.92f, color.green * 0.92f, color.blue * 0.92f)
    return color
}

/** Draws [photo] again exactly over the sharp one, more and more blurred toward the bottom. */
@Composable
fun ProgressiveBlur(modifier: Modifier = Modifier, photo: @Composable () -> Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val effect = remember {
            runCatching { ProgressiveBlurEffect() }
                .onFailure { Log.e("ProgressiveBlur", "AGSL compile error", it) }
                .getOrNull()
        }
        if (effect != null) {
            Box(
                modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        clip = true
                        if (size.height > 0f) renderEffect = effect.of(size.height, density).asComposeRenderEffect()
                    }
            ) { photo() }
            return
        }
    }
    // Before Android 13, one layer per step, without the lightest one to spare older phones.
    ProgressiveBlurSteps.drop(1).forEach { step ->
        Box(
            modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(colorStops = easedFade(step.from, step.to, Color.Black)),
                        blendMode = BlendMode.DstIn
                    )
                }
                .blur(step.radius)
        ) { photo() }
    }
}

/** All the steps in one pass over a single photo. Rebuilt only when the size changes, never while swiping. */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class ProgressiveBlurEffect {
    private val fade = RuntimeShader(FADE_AGSL)
    private var key: Pair<Float, Float>? = null
    private var effect: RenderEffect? = null

    fun of(height: Float, density: Float): RenderEffect {
        val wanted = height to density
        effect?.let { if (key == wanted) return it }
        val made = ProgressiveBlurSteps.map { step ->
            val radius = step.radius.value * density
            fade.setFloatUniform("uFrom", step.from * height)
            fade.setFloatUniform("uTo", step.to * height)
            RenderEffect.createChainEffect(
                RenderEffect.createRuntimeShaderEffect(fade, "content"),
                RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP)
            )
        }.reduce { below, above -> RenderEffect.createBlendModeEffect(below, above, AndroidBlendMode.SRC_OVER) }
        key = wanted
        effect = made
        return made
    }
}

private const val FADE_AGSL = """
uniform shader content;
uniform float uFrom;
uniform float uTo;

half4 main(float2 p) {
    float a = smoothstep(uFrom, uTo, p.y);
    return a <= 0.0 ? half4(0.0) : content.eval(p) * a;
}
"""
