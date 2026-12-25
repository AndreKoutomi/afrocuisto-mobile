package com.afrocuisto.app.ui.tips

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afrocuisto.app.ui.components.AfroSpatialEasing
import com.afrocuisto.app.ui.components.animationsEnabled
import com.afrocuisto.app.ui.components.rememberAfroHaptics
import com.afrocuisto.app.ui.i18n.LocalAppLanguage
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.theme.AfroBurgundy
import com.afrocuisto.app.ui.theme.afroReadableAccent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/** Time for the page to settle and be looked at before anything points at it. */
private const val ARRIVAL_DELAY_MS = 1100L

/** A tip left on screen this long was read, even if it was not acknowledged. */
private const val READ_AFTER_MS = 4000L

private val BubbleMaxWidth = 316.dp
private val BubbleShape = RoundedCornerShape(24.dp)

/** Room kept around the bubble for its arrow and its shadow, which a fade would otherwise cut. */
private val BubbleRoom = 12.dp

/** Navigation bar of the app, over which a bubble is better not laid. */
private val AppBarHeight = 72.dp
private val RecipeTopBarHeight = 64.dp

/**
 * Draws the current tip above the pages: a small bubble and a ring around what it points at. No veil,
 * nothing blocked: the page stays usable, and the tip leaves as soon as the user moves on.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppTipsHost(
    state: AppTipsState,
    surface: TipSurface?,
    paused: Boolean,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val statusBar = WindowInsets.statusBars.getTop(density)
    val navigationBar = WindowInsets.navigationBars.getBottom(density)
    SideEffect {
        state.baseSurface = surface
        state.coveredTop = if (state.surface == TipSurface.RECIPE) {
            statusBar + with(density) { RecipeTopBarHeight.roundToPx() }
        } else {
            0
        }
    }

    // A sheet, a dialog or a permission question takes the focus of the window.
    val isPaused = paused || WindowInsets.isImeVisible || !LocalWindowInfo.current.isWindowFocused
    val currentSurface = state.surface

    var current by remember { mutableStateOf<AppTip?>(null) }
    // Outlive the tip, so that it fades out where it was.
    var lastTip by remember { mutableStateOf<AppTip?>(null) }
    var lastBounds by remember { mutableStateOf(Rect.Zero) }

    LaunchedEffect(state, currentSurface, isPaused) {
        current = null
        if (isPaused || currentSurface == null) return@LaunchedEffect
        delay(ARRIVAL_DELAY_MS)
        snapshotFlow { chooseTip(currentSurface, current, state::isReady) }.collectLatest { tip ->
            if (tip == null || tip != current) current = null
            if (tip == null) return@collectLatest
            // A breath between two tips, and the previous one has faded out.
            delay(450L)
            lastTip = tip
            // Wait until the page no longer moves.
            var before = state.measureAgain(tip)
            do {
                delay(260L)
                val now = state.measureAgain(tip)
                val isStill = now != null && now == before
                before = now
            } while (!isStill)
            if (!state.isReady(tip)) return@collectLatest
            state.boundsOf(tip)?.let { lastBounds = it }
            current = tip
        }
    }

    LaunchedEffect(current) {
        val tip = current ?: return@LaunchedEffect
        val shownAt = System.nanoTime()
        try {
            snapshotFlow { state.boundsOf(tip) }.collect { if (it != null) lastBounds = it }
        } finally {
            if ((System.nanoTime() - shownAt) / 1_000_000L >= READ_AFTER_MS) state.markSeen(tip)
        }
    }

    val tip = lastTip ?: return
    val animate = animationsEnabled()
    var placement by remember { mutableStateOf(TipPlacement(0, 0, below = true, arrowX = 0f)) }

    Box(modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = current != null,
            enter = fadeIn(tween(260)),
            exit = fadeOut(tween(140)),
            modifier = Modifier.fillMaxSize()
        ) {
            TipRing(tip = tip, bounds = { lastBounds }, animate = animate)
        }

        AnimatedVisibility(
            visible = current != null,
            enter = fadeIn(tween(220)) + if (animate) {
                scaleIn(tween(300, easing = AfroSpatialEasing), initialScale = 0.94f)
            } else {
                fadeIn(tween(220))
            },
            exit = fadeOut(tween(140)),
            modifier = Modifier.layout { measurable, constraints ->
                val room = BubbleRoom.roundToPx()
                val margin = 16.dp.roundToPx() - room
                val maxWidth = minOf(BubbleMaxWidth.roundToPx() + room * 2, constraints.maxWidth - margin * 2).coerceAtLeast(0)
                val bubble = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0, maxWidth = maxWidth))
                layout(constraints.maxWidth, constraints.maxHeight) {
                    if (bubble.width == 0) return@layout
                    val spot = lastBounds
                    val next = placeTip(
                        anchorLeft = spot.left,
                        anchorTop = spot.top,
                        anchorRight = spot.right,
                        anchorBottom = spot.bottom,
                        bubbleWidth = bubble.width,
                        bubbleHeight = bubble.height,
                        hostWidth = constraints.maxWidth,
                        topLimit = statusBar,
                        bottomLimit = constraints.maxHeight - navigationBar - AppBarHeight.roundToPx(),
                        margin = margin,
                        gap = 16.dp.roundToPx() - room,
                        arrowInset = 30.dp.roundToPx() + room
                    )
                    if (placement != next) placement = next
                    bubble.place(next.x, next.y)
                }
            }
        ) {
            TipBubble(
                tip = tip,
                placement = { placement },
                onUnderstood = { state.markSeen(tip) },
                onTurnOff = state::turnOff
            )
        }
    }
}

/** Three soft waves to catch the eye, then a still outline. */
@Composable
private fun TipRing(tip: AppTip, bounds: () -> Rect, animate: Boolean) {
    val color = afroReadableAccent()
    val wave = remember(tip) { Animatable(1f) }
    LaunchedEffect(tip) {
        if (!animate) return@LaunchedEffect
        repeat(3) {
            wave.snapTo(0f)
            wave.animateTo(1f, tween(1300, easing = AfroSpatialEasing))
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        val spot = bounds()
        if (spot.isEmpty) return@Canvas
        fun ring(distance: Float, alpha: Float) {
            val edge = 2.dp.toPx()
            val left = (spot.left - distance).coerceAtLeast(edge)
            val top = (spot.top - distance).coerceAtLeast(edge)
            val right = (spot.right + distance).coerceAtMost(size.width - edge)
            val bottom = (spot.bottom + distance).coerceAtMost(size.height - edge)
            val box = Size(right - left, bottom - top)
            val radius = minOf(tip.cornerDp.dp.toPx() + distance, box.minDimension / 2f)
            drawRoundRect(
                color = color,
                topLeft = Offset(left, top),
                size = box,
                cornerRadius = CornerRadius(radius),
                alpha = alpha,
                style = Stroke(2.dp.toPx())
            )
        }
        ring(4.dp.toPx(), 0.75f)
        val p = wave.value
        if (p < 1f) ring(4.dp.toPx() + 12.dp.toPx() * p, 0.45f * (1f - p))
    }
}

@Composable
private fun TipBubble(
    tip: AppTip,
    placement: () -> TipPlacement,
    onUnderstood: () -> Unit,
    onTurnOff: () -> Unit
) {
    val language = LocalAppLanguage.current
    val haptics = rememberAfroHaptics()
    val container = AfroBurgundy
    val arrow = remember { Path() }
    Column(
        modifier = Modifier
            .drawWithContent {
                drawContent()
                val spot = placement()
                val room = BubbleRoom.toPx()
                val half = 9.dp.toPx()
                val tall = 8.dp.toPx()
                // One pixel inside the bubble, so that no seam shows.
                val base = if (spot.below) room + 1f else size.height - room - 1f
                val tipY = if (spot.below) room - tall else size.height - room + tall
                arrow.rewind()
                arrow.moveTo(spot.arrowX - half, base)
                arrow.lineTo(spot.arrowX, tipY)
                arrow.lineTo(spot.arrowX + half, base)
                arrow.close()
                drawPath(arrow, container)
            }
            .padding(BubbleRoom)
            .shadow(6.dp, BubbleShape)
            .background(container, BubbleShape)
            .padding(start = 18.dp, end = 10.dp, top = 15.dp, bottom = 5.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(end = 8.dp)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = tip.title.forLanguage(language),
                color = Color.White,
                fontSize = 15.5.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = tip.body.forLanguage(language),
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 13.5.sp,
                lineHeight = 19.sp
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button) {
                        haptics.selectionTick()
                        onTurnOff()
                    }
                    .padding(end = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = tr("Masquer les astuces", "Hide tips", "Ocultar consejos"),
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) {
                        haptics.selectionTick()
                        onUnderstood()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tr("Compris", "Got it", "Entendido"),
                    color = AfroBurgundy,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(Color.White, CircleShape)
                        .widthIn(min = 76.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}
