package com.afrocuisto.app.ui.screens.kids

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afrocuisto.app.data.kids.KidsAdvice
import com.afrocuisto.app.data.kids.KidsMoment
import com.afrocuisto.app.data.kids.kidsAdvice
import com.afrocuisto.app.data.model.Recipe
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.theme.isAfroDarkTheme
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** The colours of a recipe opened from the children's page: those of the island it comes from. */
internal class KidsTones(val page: Color, val card: Color, val line: Color, val ink: Color, val text: Color, val quiet: Color)

internal fun kidsTones(moment: KidsMoment, isDark: Boolean): KidsTones {
    if (isDark) {
        val (page, card, line) = when (moment) {
            KidsMoment.MEAL -> Triple(Color(0xFF0E2430), Color(0xFF173442), Color(0xFF28505F))
            KidsMoment.SNACK -> Triple(Color(0xFF1B1A3A), Color(0xFF29284F), Color(0xFF413F73))
            KidsMoment.DRINK -> Triple(Color(0xFF2E1428), Color(0xFF431F39), Color(0xFF653355))
        }
        return KidsTones(page, card, line, Color(0xFFFFF6E3), Color(0xFFE2D9E6), Color(0xFFBFB4C8))
    }
    return when (moment) {
        KidsMoment.MEAL -> KidsTones(Color(0xFFE3F8F3), Color.White, Color(0xFFB5E6DF), Color(0xFF07444F), Color(0xFF2F5F66), Color(0xFF4F777C))
        KidsMoment.SNACK -> KidsTones(Color(0xFFF1EDFF), Color.White, Color(0xFFD8CFFB), Color(0xFF2C2A6B), Color(0xFF4D4A80), Color(0xFF6B6897))
        KidsMoment.DRINK -> KidsTones(Color(0xFFFFEEF1), Color.White, Color(0xFFFFCDD8), Color(0xFF6B0F2B), Color(0xFF7E3B4E), Color(0xFF93596A))
    }
}

/** A sheet whose top edge is a cloud. */
internal object CloudTopShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val puff = with(density) { 58.dp.toPx() }
        val count = (size.width / puff).roundToInt().coerceAtLeast(3)
        val width = size.width / count
        val height = width * 0.34f
        val path = Path().apply {
            moveTo(0f, height)
            repeat(count) { i -> arcTo(Rect(i * width, 0f, (i + 1) * width, height * 2), 180f, 180f, false) }
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        return Outline.Generic(path)
    }
}

/** Kokot looks over the sheet that comes right after it. Takes no room. */
@Composable
internal fun KokotPeeking() {
    val kokot = remember { KokotState() }
    val clock = rememberKidsClock()
    LaunchedEffect(Unit) {
        kokot.look = Offset(-0.5f, 0.5f)
        delay(500)
        kokot.hop(0.2f)
        kokot.look = Offset(-0.7f, -0.5f)
    }
    Kokot(
        kokot,
        clock,
        Modifier
            .layout { measurable, constraints ->
                val side = 104.dp.roundToPx()
                val placeable = measurable.measure(Constraints.fixed(side, side))
                val lift = (kokot.jump.value * side).roundToInt()
                layout(constraints.maxWidth, 0) {
                    placeable.place(constraints.maxWidth - side - 22.dp.roundToPx(), -28.dp.roundToPx() - (side * 0.72f).roundToInt() - lift)
                }
            }
    )
}

/** For whom the dish is, and what to change in it for a child. Nothing shows when there is nothing to say. */
@Composable
internal fun KidsAdviceCard(recipe: Recipe, modifier: Modifier = Modifier) {
    val advice = remember(recipe) { kidsAdvice(recipe) }
    val age = recipe.kidsMinAge
    if (advice.isEmpty() && recipe.kidsNote == null && age == null) return
    val isDark = isAfroDarkTheme()
    val ink = if (isDark) Color(0xFFFFE9B0) else Color(0xFF5A3200)
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(if (isDark) Color(0xFF4A3A1C) else Color(0xFFFFE08A))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(Modifier.size(34.dp)) { drawStar(center, size.minDimension * 0.36f, if (isDark) Color(0xFFFFC22E) else Color.White, -10f) }
        Column(Modifier.padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = when (age) {
                    null -> tr("Pour un enfant", "For a child", "Para un niño")
                    1 -> tr("Pour un enfant, dès 1 an", "For a child, from age 1", "Para un niño, desde 1 año")
                    else -> tr("Pour un enfant, dès $age ans", "For a child, from age $age", "Para un niño, desde $age años")
                },
                color = ink, fontSize = 15.sp, fontWeight = FontWeight.Black
            )
            recipe.kidsNote?.let { Text(it, color = ink, fontSize = 13.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium) }
            advice.forEach { item ->
                Text(
                    text = when (item) {
                        KidsAdvice.CHILI -> tr(
                            "Laissez le piment de côté, ou servez l'enfant avant d'en mettre.",
                            "Leave the chili out, or serve the child before adding it.",
                            "No pongas picante, o sirve al niño antes de añadirlo."
                        )
                        KidsAdvice.WHOLE_NUTS -> tr(
                            "Écrasez les fruits à coque : entiers, un petit peut s'étouffer.",
                            "Crush the nuts: a small child can choke on whole ones.",
                            "Tritura los frutos secos: enteros, un pequeño puede atragantarse."
                        )
                        KidsAdvice.HONEY -> tr(
                            "Pas de miel avant un an : prenez du sucre.",
                            "No honey before the age of one: use sugar.",
                            "Nada de miel antes del año: usa azúcar."
                        )
                    },
                    color = ink, fontSize = 13.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
