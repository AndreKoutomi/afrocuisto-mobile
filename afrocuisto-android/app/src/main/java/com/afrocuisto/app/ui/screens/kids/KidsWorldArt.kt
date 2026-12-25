package com.afrocuisto.app.ui.screens.kids

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Where each filter of the page takes the reader, and what floats around there. */
internal enum class KidsWorld(val foods: List<KidsFood>) {
    SAVANNA(listOf(KidsFood.COCONUT, KidsFood.LIME)),
    BEACH(listOf(KidsFood.EGG, KidsFood.GARI)),
    CAKE(listOf(KidsFood.CHOCOLATE, KidsFood.YOGURT)),
    WATERMELON(listOf(KidsFood.LIME, KidsFood.ICE))
}

internal data class KidsSky(val top: Color, val bottom: Color, val cloud: Color, val ink: Color, val isDark: Boolean)

private val NightInk = Color(0xFFFFF6E3)

/** At night (dark theme) the same islands float under the stars. */
internal fun skyOf(world: KidsWorld, isNight: Boolean): KidsSky {
    val day = when (world) {
        KidsWorld.WATERMELON -> KidsSky(Color(0xFFFFA6BC), Color(0xFFFFE6D0), Color(0xCCFFFFFF), Color(0xFF6B0F2B), false)
        KidsWorld.CAKE -> KidsSky(Color(0xFFA9C8FF), Color(0xFFF7E3FF), Color(0xD9FFFFFF), Color(0xFF2C2A6B), false)
        KidsWorld.BEACH -> KidsSky(Color(0xFF5FD0DC), Color(0xFFE2F8DF), Color(0xCCFFFFFF), Color(0xFF07444F), false)
        KidsWorld.SAVANNA -> KidsSky(Color(0xFFFFD25E), Color(0xFFFFF1C4), Color(0xB3FFFFFF), Color(0xFF5A3200), false)
    }
    if (!isNight) return day
    return KidsSky(
        lerp(day.top, Color(0xFF0D0E2B), 0.84f), lerp(day.bottom, Color(0xFF1C1B4A), 0.74f), Color(0x24FFFFFF), NightInk, true
    )
}

internal fun mix(a: KidsSky, b: KidsSky, part: Float) = KidsSky(
    lerp(a.top, b.top, part), lerp(a.bottom, b.bottom, part), lerp(a.cloud, b.cloud, part),
    lerp(a.ink, b.ink, part), if (part < 0.5f) a.isDark else b.isDark
)

/** The sky, its stars and its clouds. [position] is the page, with its fraction: clouds slide slower than islands. */
internal fun DrawScope.drawSky(sky: KidsSky, position: Float, t: Float) {
    drawRect(Brush.verticalGradient(listOf(sky.top, sky.bottom)))
    if (sky.isDark) {
        repeat(34) { i ->
            val x = wrap(i * 0.618f - position * 0.08f, 1f) * size.width
            val y = (i * 0.137f % 0.62f) * size.height
            val glow = 0.35f + 0.65f * abs(sin(t * 0.9f + i))
            drawCircle(Color.White.copy(alpha = 0.75f * glow), size.minDimension * (0.002f + (i % 3) * 0.0014f), Offset(x, y))
        }
    }
    repeat(7) { i ->
        val depth = 0.22f + (i % 3) * 0.16f
        val span = size.width * 1.7f
        val x = wrap(i * 0.41f * size.width - position * depth * size.width + t * (5f + i) * size.width / 900f, span) - size.width * 0.35f
        val y = size.height * (0.07f + (i * 0.29f) % 0.9f)
        drawCloud(Offset(x, y), size.minDimension * (0.16f + depth * 0.34f), sky.cloud.copy(alpha = sky.cloud.alpha * (0.4f + depth)))
    }
}

private fun wrap(value: Float, span: Float): Float = ((value % span) + span) % span

/** One path, so that the puffs of a see-through cloud do not show where they overlap. */
private val CloudShape: Path by lazy {
    listOf(Triple(-26f, 4f, 15f), Triple(-6f, -8f, 21f), Triple(18f, -2f, 17f), Triple(34f, 8f, 11f), Triple(0f, 8f, 16f))
        .map { (x, y, r) -> Path().apply { addOval(Rect(Offset(x, y), r)) } }
        .reduce { cloud, puff -> Path.combine(PathOperation.Union, cloud, puff) }
}

private fun DrawScope.drawCloud(center: Offset, width: Float, color: Color) =
    inUnits(center, width) { drawPath(CloudShape, color) }

/** An island made of food. [ground] is where Kokot stands. */
internal fun DrawScope.drawIsland(world: KidsWorld, ground: Offset, width: Float, t: Float) = inUnits(ground, width) {
    when (world) {
        KidsWorld.WATERMELON -> watermelonIsland(t)
        KidsWorld.BEACH -> beachIsland(t)
        KidsWorld.CAKE -> cakeIsland(t)
        KidsWorld.SAVANNA -> savannaIsland(t)
    }
}

private fun hull(depth: Float) = Path().apply {
    moveTo(-46f, 0f)
    cubicTo(-46f, depth * .75f, -24f, depth, 0f, depth)
    cubicTo(24f, depth, 46f, depth * .75f, 46f, 0f)
    close()
}

private fun DrawScope.watermelonIsland(t: Float) {
    // Slices on sticks, swaying like trees
    listOf(Triple(-35f, 25f, 0f), Triple(35f, 33f, 1.4f)).forEach { (x, height, phase) ->
        inUnits(Offset(x, 1f), 100f, sin(t * 1.3f + phase) * 3f) {
            box(Color(0xFFE6B877), -1.3f, -height, 2.6f, height, 1.3f)
            drawFood(KidsFood.WATERMELON, Offset(0f, -height - 2f), 21f, 180f)
        }
    }
    val under = hull(48f)
    drawPath(under, Color(0xFF2E9E57))
    clipPath(under) {
        repeat(7) { i ->
            val x = -42f + i * 14f
            val stripe = Path().apply {
                moveTo(x - 2.5f, 0f); cubicTo(x * .95f + 3f, 16f, x * .75f - 3f, 28f, x * .3f, 48f)
                cubicTo(x * .85f + 5f, 28f, x + 7f, 16f, x + 3.5f, 0f); close()
            }
            drawPath(stripe, Color(0xFF17703B))
        }
    }
    oval(Color(0xFFBDEBA3), 0f, 0f, 46f, 9f)
    oval(Color(0xFFF2FBE4), 0f, -.4f, 43.5f, 8f)
    oval(Color(0xFFFF4D67), 0f, -.8f, 41f, 7f)
    listOf(-32f to -1f, -22f to 3f, 21f to 3.4f, 31f to -1f, -26f to -3.4f, 26f to -3.4f).forEach { (x, y) ->
        oval(Color(0xFF3A1420), x, y, 1.5f, .8f)
    }
}

private fun DrawScope.beachIsland(t: Float) {
    // Palm tree
    inUnits(Offset(-33f, 0f), 74f, sin(t * .9f) * 2f) {
        drawPath(
            Path().apply { moveTo(-2.6f, 1f); quadraticTo(-7f, -22f, 3f, -42f); lineTo(6f, -41f); quadraticTo(-1f, -22f, 3f, 1f); close() },
            Color(0xFF9A6A3A)
        )
        listOf(-150f, -115f, -65f, -25f, 15f, 170f).forEachIndexed { i, angle ->
            inUnits(Offset(4.5f, -42f), 100f, angle + sin(t * 1.6f + i) * 4f) {
                drawPath(
                    Path().apply { moveTo(0f, 0f); quadraticTo(10f, -8f, 22f, 2f); quadraticTo(10f, -1f, 0f, 3f); close() },
                    if (i % 2 == 0) Color(0xFF2B9A5B) else Color(0xFF47B874)
                )
            }
        }
        disc(Color(0xFF6B3F22), 2f, -39f, 2.8f)
        disc(Color(0xFF7D4B2A), 7f, -38.5f, 2.8f)
    }
    // Parasol
    inUnits(Offset(35f, 0f), 100f, 8f) {
        box(Color(0xFFFFF6E3), -.8f, -27f, 1.6f, 28f, .8f)
        drawArc(Color(0xFFE8453C), 180f, 180f, true, Offset(-14f, -36f), Size(28f, 22f))
        drawArc(Color(0xFFFFF6E3), 180f, 180f, true, Offset(-6f, -36f), Size(12f, 22f))
    }
    val under = hull(44f)
    drawPath(under, Color(0xFF9A5A2B))
    clipPath(under) {
        box(Color(0xFF7C431D), -50f, 15f, 100f, 2.2f)
        box(Color(0xFF7C431D), -50f, 29f, 100f, 2.2f)
        repeat(12) { i ->
            val x = -44f + i * 8f
            drawPath(Path().apply { moveTo(x - 3.6f, 19.5f); lineTo(x, 26.5f); lineTo(x + 3.6f, 19.5f); close() }, Color(0xFFFFE1A8))
        }
    }
    oval(Color(0xFFC98A4B), 0f, 0f, 46f, 9f)
    oval(Color(0xFFFFE5A3), 0f, -.8f, 43f, 7.6f)
    oval(Color(0xFFFFF1C9), -20f, -2.6f, 13f, 2.2f)
    drawStar(Offset(24f, 3f), 2f, Color(0xFFFF8A6B), 12f)
}

private fun DrawScope.cakeIsland(t: Float) {
    // Candles
    listOf(-37f to 15f, -31f to 21f, 33f to 19f).forEachIndexed { i, (x, height) ->
        box(if (i == 1) Color(0xFF6FC3F0) else Color(0xFFFF8FB1), x - 1.7f, -height, 3.4f, height, 1.2f)
        box(Color.White, x - 1.7f, -height * .6f, 3.4f, 2f)
        val flicker = 1f + sin(t * 9f + i * 2f) * .12f
        oval(Color(0xFFFFC93C), x, -height - 4f, 2.3f, 3.9f * flicker)
        oval(Color(0xFFFFF3C4), x, -height - 3f, 1.1f, 2f * flicker)
    }
    // A cherry
    drawArc(Color(0xFF3F8F4F), 190f, 80f, false, Offset(39f, -15f), Size(12f, 14f), style = Stroke(1f, cap = StrokeCap.Round))
    disc(Color(0xFFE3203F), 40f, -4f, 4.4f)
    disc(Color(0x99FFFFFF), 38.5f, -5.6f, 1.1f)

    val under = hull(46f)
    drawPath(under, Color(0xFFF6C566))
    clipPath(under) {
        box(Color(0xFFFFF4DE), -50f, 17f, 100f, 5f)
        box(Color(0xFFFF9DB8), -50f, 20.5f, 100f, 3f)
        listOf(-30f to 13f, -12f to 30f, 8f to 34f, 26f to 28f, 18f to 13.5f, -22f to 33f).forEach { (x, y) ->
            oval(Color(0xFFE0A440), x, y, 2f, 1.3f)
        }
    }
    // Icing running down
    val icing = Path().apply {
        moveTo(-46f, 0f)
        listOf(-46f to 12f, -33f to 9f, -21f to 15f, -8f to 10f, 5f to 16f, 18f to 9.5f, 31f to 13f).forEach { (x, y) ->
            cubicTo(x, y + 3f, x + 9f, y + 3f, x + 9f, y - 3f)
            quadraticTo(x + 11f, y - 5.5f, x + 13f, y - 3f)
        }
        lineTo(46f, 0f)
        close()
    }
    clipPath(under) { drawPath(icing, Color.White) }
    oval(Color.White, 0f, 0f, 46f, 9f)
    oval(Color(0xFFFFF0F5), 0f, -.8f, 42f, 7f)
    listOf(-27f to 3f, -20f to -3f, 22f to 3.6f, 28f to -1.5f, 17f to -4f, -34f to -.5f).forEachIndexed { i, (x, y) ->
        val color = listOf(Color(0xFFFF6F91), Color(0xFF6FC3F0), Color(0xFFFFC93C))[i % 3]
        inUnits(Offset(x, y), 100f, i * 47f) { box(color, -1.8f, -.6f, 3.6f, 1.2f, .6f) }
    }
}

private fun DrawScope.savannaIsland(t: Float) {
    // Acacia
    inUnits(Offset(-33f, 0f), 100f, sin(t * .8f) * 1.5f) {
        drawPath(Path().apply { moveTo(-2.4f, 1f); lineTo(-1f, -26f); lineTo(-10f, -36f); lineTo(-7f, -37f); lineTo(1f, -29f); lineTo(9f, -38f); lineTo(12f, -37f); lineTo(3f, -25f); lineTo(3f, 1f); close() }, Color(0xFF7A4A2A))
        oval(Color(0xFF3F8F4F), 0f, -39f, 20f, 6f)
        oval(Color(0xFF5AAE62), -3f, -42f, 14f, 4.4f)
    }
    val under = hull(44f)
    drawPath(under, Color(0xFFB5652F))
    clipPath(under) {
        box(Color(0xFFCB7D43), -50f, 13f, 100f, 6f)
        box(Color(0xFF9A5224), -50f, 27f, 100f, 5f)
    }
    oval(Color(0xFF3F9A55), 0f, 0f, 46f, 9f)
    oval(Color(0xFF66BE6C), 0f, -.8f, 43f, 7.4f)
    listOf(27f, 31.5f, 36f).forEachIndexed { i, x ->
        inUnits(Offset(x, 0f), 100f, (i - 1) * 14f + sin(t * 2f + i) * 5f) {
            drawPath(Path().apply { moveTo(-1.2f, 1f); lineTo(0f, -13f); lineTo(1.2f, 1f); close() }, Color(0xFFE8B23C))
        }
    }
}

/** A white cloud, for the photo of a dish. */
internal fun DrawScope.drawPuff(center: Offset, radius: Float, color: Color) {
    repeat(9) { i ->
        val angle = i * 2f * PI.toFloat() / 9f
        drawCircle(color, radius * 0.40f, center + Offset(cos(angle), sin(angle)) * (radius * 0.78f))
    }
    drawCircle(color, radius * 0.95f, center)
}
