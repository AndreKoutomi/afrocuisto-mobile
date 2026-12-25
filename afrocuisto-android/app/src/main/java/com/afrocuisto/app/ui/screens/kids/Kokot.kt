package com.afrocuisto.app.ui.screens.kids

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.afrocuisto.app.ui.components.animationsEnabled
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.sin

/** Seconds since the page opened. Read it while drawing only. It stands still when the phone has animations off. */
@Composable
internal fun rememberKidsClock(): State<Float> {
    val moves = animationsEnabled()
    val seconds = remember { mutableFloatStateOf(0.6f) }
    LaunchedEffect(moves) {
        if (!moves) return@LaunchedEffect
        val start = withFrameNanos { it }
        while (true) withFrameNanos { seconds.floatValue = 0.6f + (it - start) / 1_000_000_000f }
    }
    return seconds
}

/** Kokot, the living pot: the friend found on the children's pages. */
@Stable
internal class KokotState {
    val lid = Animatable(0f)
    /** Height above the ground, in units of its own width. */
    val jump = Animatable(0f)
    val squash = Animatable(0f)
    /** Where the eyes go, from -1 to 1 on each axis. */
    var look by mutableStateOf(Offset.Zero)

    suspend fun open(amount: Float = 1f) { lid.animateTo(amount, spring(0.5f, Spring.StiffnessMediumLow)) }
    suspend fun close() { lid.animateTo(0f, spring(0.55f, Spring.StiffnessMedium)) }

    suspend fun hop(height: Float = 0.28f) {
        squash.animateTo(0.12f, tween(90))
        coroutineScope {
            launch { squash.animateTo(-0.1f, tween(120)) }
            jump.animateTo(height, tween(190))
            jump.animateTo(0f, tween(170))
        }
        land()
    }

    suspend fun land() {
        squash.snapTo(0.15f)
        squash.animateTo(0f, spring(0.35f, Spring.StiffnessMedium))
    }
}

private val Body = Color(0xFF9E1B22)
private val BodyDark = Color(0xFF6B0103)
private val BodyLight = Color(0xFFC93A3F)
private val Cream = Color(0xFFFFE9C2)
private val Ink = Color(0xFF2A0D10)

@Composable
internal fun Kokot(state: KokotState, clock: State<Float>, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val t = clock.value
        inUnits(Offset(0f, 0f), size.width) { kokot(state, t) }
    }
}

private fun DrawScope.kokot(state: KokotState, t: Float) {
    val open = state.lid.value
    val breath = sin(t * 2.4f) * 0.7f

    // Legs
    listOf(37f, 63f).forEach { x ->
        box(BodyDark, x - 4.5f, 82f, 9f, 14f, 4f)
        oval(BodyDark, x + (if (x < 50) -2f else 2f), 95f, 8.5f, 4.2f)
    }
    // Arms: the handles of the pot, waving a little
    val wave = sin(t * 3f) * 2f
    drawArc(BodyDark, 80f, 200f, false, Offset(6f, 46f + wave), Size(20f, 20f), style = Stroke(6.5f, cap = StrokeCap.Round))
    drawArc(BodyDark, -100f, 200f, false, Offset(74f, 46f - wave), Size(20f, 20f), style = Stroke(6.5f, cap = StrokeCap.Round))

    // Inside
    oval(Ink, 50f, 39f, 34f, 8f)
    if (open > 0.05f) oval(Color(0x33FFFFFF), 40f, 39.5f, 9f, 1.6f)

    // Body
    val body = Path().apply {
        moveTo(16f, 39f)
        cubicTo(11f, 62f, 12f - breath * .5f, 90f, 34f, 90f)
        lineTo(66f, 90f)
        cubicTo(88f + breath * .5f, 90f, 89f, 62f, 84f, 39f)
        cubicTo(80f, 49f, 20f, 49f, 16f, 39f)
        close()
    }
    drawPath(body, Body)
    drawArc(BodyLight, 150f, 55f, false, Offset(17.5f, 38f), Size(50f, 46f), style = Stroke(4f, cap = StrokeCap.Round))
    // A string of beads
    drawArc(BodyDark, 28f, 124f, false, Offset(14f, 38f), Size(72f, 46f), style = Stroke(7f))
    repeat(7) { i ->
        val away = (i - 3) / 3f
        disc(if (i % 2 == 0) Cream else Color(0xFFFFB81C), 50f + away * 23f, 83.8f - away * away * 5f, if (i % 2 == 0) 1.9f else 1.3f)
    }

    face(state, t)

    // Lid
    inUnits(Offset(50f + open * 21f, 39f - open * 19f + breath * .3f), 100f, open * 27f) {
        val dome = Path().apply {
            moveTo(-36f, 0f)
            cubicTo(-31f, -19f, 31f, -19f, 36f, 0f)
            cubicTo(30f, 8f, -30f, 8f, -36f, 0f)
            close()
        }
        drawPath(dome, BodyDark)
        drawPath(Path().apply { moveTo(-32f, -2f); cubicTo(-26f, -16f, 26f, -16f, 32f, -2f); cubicTo(24f, 4f, -24f, 4f, -32f, -2f); close() }, Body)
        oval(BodyLight, -13f, -8f, 9f, 2.2f)
        box(Cream, -3f, -18f, 6f, 6f, 2f)
        disc(Cream, 0f, -20f, 5.4f)
    }
}

private fun DrawScope.face(state: KokotState, t: Float) {
    val isBlinking = t % 4.3f < 0.13f
    val look = state.look
    listOf(37f, 63f).forEach { x ->
        if (isBlinking) {
            drawArc(Cream, 20f, 140f, false, Offset(x - 7f, 50f), Size(14f, 10f), style = Stroke(3f, cap = StrokeCap.Round))
        } else {
            disc(Color.White, x, 58f, 8.6f)
            disc(Ink, x + look.x * 3.2f, 58f + look.y * 3.2f, 5f)
            disc(Color.White, x + look.x * 3.2f - 1.7f, 56f + look.y * 3.2f, 1.7f)
        }
    }
    oval(Color(0x66FF9AA0), 26f, 69f, 5f, 3.2f)
    oval(Color(0x66FF9AA0), 74f, 69f, 5f, 3.2f)
    drawArc(Ink, 0f, 180f, true, Offset(41f, 60.5f), Size(18f, 17f))
    drawArc(Color(0xFFFF8088), 35f, 110f, false, Offset(45.5f, 66f), Size(9f, 8.5f), style = Stroke(3.4f, cap = StrokeCap.Round))
}
