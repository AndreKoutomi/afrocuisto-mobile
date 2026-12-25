package com.afrocuisto.app.ui.screens.kids

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Draws in a space where [size] pixels are 100 units and the origin is [center]. */
internal inline fun DrawScope.inUnits(
    center: Offset,
    size: Float,
    rotation: Float = 0f,
    crossinline block: DrawScope.() -> Unit
) = withTransform({
    translate(center.x, center.y)
    rotate(rotation, Offset.Zero)
    scale(size / 100f, size / 100f, Offset.Zero)
}) { block() }

internal fun DrawScope.box(color: Color, x: Float, y: Float, w: Float, h: Float, r: Float = 0f) =
    drawRoundRect(color, Offset(x, y), Size(w, h), CornerRadius(r, r))

internal fun DrawScope.oval(color: Color, cx: Float, cy: Float, rx: Float, ry: Float) =
    drawOval(color, Offset(cx - rx, cy - ry), Size(rx * 2, ry * 2))

internal fun DrawScope.disc(color: Color, x: Float, y: Float, r: Float) = drawCircle(color, r, Offset(x, y))

internal enum class KidsFood { WATERMELON, LIME, GARI, COCONUT, ICE, YOGURT, EGG, CHOCOLATE }

internal fun DrawScope.drawFood(food: KidsFood, center: Offset, size: Float, rotation: Float = 0f) =
    inUnits(center, size, rotation) {
        when (food) {
            KidsFood.WATERMELON -> watermelon()
            KidsFood.LIME -> lime()
            KidsFood.GARI -> bowl(Color(0xFFF6D98B), Color(0xFFFFEDB8), Color(0xFF2A9D8F))
            KidsFood.COCONUT -> coconut()
            KidsFood.ICE -> ice()
            KidsFood.YOGURT -> yogurt()
            KidsFood.EGG -> egg()
            KidsFood.CHOCOLATE -> chocolate()
        }
    }

private fun DrawScope.watermelon() {
    fun half(color: Color, r: Float) =
        drawArc(color, 0f, 180f, true, Offset(-r, -20f - r), Size(2 * r, 2 * r))
    half(Color(0xFF1F8A4C), 48f)
    half(Color(0xFFD9F5C9), 42f)
    half(Color(0xFFFF4D67), 38f)
    listOf(-20f to -10f, 0f to -12f, 20f to -10f, -10f to 3f, 10f to 3f).forEach { (x, y) ->
        oval(Color(0xFF3A1420), x, y, 2.4f, 3.8f)
    }
}

private fun DrawScope.lime() {
    disc(Color(0xFF4FA83D), 0f, 0f, 42f)
    disc(Color(0xFFF1FBD5), 0f, 0f, 36f)
    repeat(8) { i ->
        drawArc(Color(0xFFA5D94B), i * 45f + 4f, 37f, true, Offset(-32f, -32f), Size(64f, 64f))
    }
    disc(Color(0xFFF1FBD5), 0f, 0f, 5f)
}

private fun leaf(length: Float, width: Float) = Path().apply {
    moveTo(0f, 0f)
    quadraticTo(-width, -length * .5f, 0f, -length)
    quadraticTo(width, -length * .5f, 0f, 0f)
}

private fun DrawScope.bowl(heap: Color, light: Color, dish: Color) {
    oval(heap, 0f, -2f, 38f, 30f)
    oval(light, -8f, -14f, 20f, 11f)
    drawArc(dish, 0f, 180f, true, Offset(-46f, -42f), Size(92f, 84f))
    repeat(5) { i ->
        val x = -24f + i * 12f
        drawPath(Path().apply { moveTo(x - 5f, 12f); lineTo(x, 20f); lineTo(x + 5f, 12f); close() }, Color(0xCCFFF3DC))
    }
}

private fun DrawScope.coconut() {
    disc(Color(0xFF6B3F22), 0f, 0f, 45f)
    disc(Color(0xFFFFFDF6), 0f, 0f, 37f)
    oval(Color(0xFFE6E9DC), 0f, 4f, 25f, 23f)
    oval(Color(0xFFF3F6EB), -5f, 0f, 16f, 14f)
}

private fun DrawScope.ice() {
    listOf(Triple(-16f, 14f, -8f), Triple(16f, -14f, 12f)).forEach { (x, y, angle) ->
        inUnits(Offset(x, y), 100f, angle) {
            box(Color(0xFF9ADCF3), -24f, -24f, 48f, 48f, 11f)
            box(Color(0xFFDFF6FE), -18f, -18f, 36f, 36f, 8f)
            box(Color.White, -13f, -13f, 9f, 18f, 4.5f)
        }
    }
}

private fun DrawScope.yogurt() {
    val pot = Path().apply { moveTo(-32f, -22f); lineTo(32f, -22f); lineTo(23f, 46f); lineTo(-23f, 46f); close() }
    drawPath(pot, Color.White)
    drawPath(Path().apply { moveTo(-29.5f, -4f); lineTo(29.5f, -4f); lineTo(25.5f, 26f); lineTo(-25.5f, 26f); close() }, Color(0xFFFF8FB1))
    disc(Color.White, 0f, 11f, 9f)
    oval(Color(0xFFFFF6E6), 0f, -24f, 30f, 15f)
    oval(Color.White, 0f, -34f, 16f, 11f)
    box(Color(0xFFE7DDF0), -36f, -26f, 72f, 9f, 4.5f)
}

private fun DrawScope.egg() {
    val shell = Path().apply {
        moveTo(0f, -46f)
        cubicTo(22f, -46f, 36f, -12f, 36f, 10f)
        cubicTo(36f, 33f, 20f, 46f, 0f, 46f)
        cubicTo(-20f, 46f, -36f, 33f, -36f, 10f)
        cubicTo(-36f, -12f, -22f, -46f, 0f, -46f)
    }
    drawPath(shell, Color(0xFFFFE9CF))
    oval(Color(0xFFFFF8EE), -13f, -14f, 9f, 15f)
}

private fun DrawScope.chocolate() = inUnits(Offset.Zero, 100f, 10f) {
    box(Color(0xFF4A2214), -33f, -44f, 66f, 88f, 8f)
    repeat(3) { row ->
        repeat(2) { col ->
            box(Color(0xFF6E3620), -28f + col * 29f, -39f + row * 27f, 27f, 24f, 5f)
            box(Color(0xFF8A4A2D), -24f + col * 29f, -35f + row * 27f, 12f, 5f, 2.5f)
        }
    }
}

internal fun DrawScope.drawStar(center: Offset, radius: Float, color: Color, rotation: Float = 0f) {
    val star = Path()
    repeat(10) { i ->
        val r = if (i % 2 == 0) radius else radius * .5f
        val a = (-90f + rotation + i * 36f) * PI.toFloat() / 180f
        val x = center.x + cos(a) * r
        val y = center.y + sin(a) * r
        if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
    }
    star.close()
    drawPath(star, color)
    drawPath(star, color, style = Stroke(radius * .28f, join = StrokeJoin.Round))
}
