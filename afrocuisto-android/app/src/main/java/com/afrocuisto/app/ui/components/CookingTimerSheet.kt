package com.afrocuisto.app.ui.components

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afrocuisto.app.ui.theme.TextMutedLight
import com.afrocuisto.app.ui.theme.AfroCrimsonContainer
import com.afrocuisto.app.ui.theme.AfroCrimsonSoft
import com.afrocuisto.app.ui.theme.AfroCrimson
import com.afrocuisto.app.ui.theme.AfroBurgundy
import com.afrocuisto.app.R
import com.afrocuisto.app.service.CookingTimerService
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.theme.ExpressivePillShape
import com.afrocuisto.app.ui.theme.NexaFontFamily
import com.afrocuisto.app.ui.theme.afroScrim
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

/** Background of the timer and of the voice guide: the Kokot burgundy, brighter in dark mode. */
internal val TimerStage: Color get() = AfroBurgundy
// The gauge goes from the red of the palette to its lightest tint, readable on burgundy.
private val GaugeStart = Color(0xFFC21A01)
private val GaugeMiddle = AfroCrimsonSoft
private val GaugeTip = AfroCrimsonContainer
private val GaugePaused = TextMutedLight

private const val MIN_SECONDS = 10
private const val MAX_SECONDS = 240 * 60

/** Short duration for step names: « 45 sec », « 20 min », « 1 h 15 ». */
fun formatTimerDuration(seconds: Int): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return when {
        h > 0 -> if (m > 0) String.format(Locale.US, "%d h %02d", h, m) else "$h h"
        m > 0 -> if (s > 0) String.format(Locale.US, "%d min %02d", m, s) else "$m min"
        else -> "$s sec"
    }
}

/** Dial position of a duration: one full turn is one hour. */
fun timerDialFraction(seconds: Int): Float {
    if (seconds <= 0) return 0f
    val inHour = seconds % 3600
    return if (inHour == 0) 1f else inHour / 3600f
}

private fun clockText(seconds: Int): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%02d:%02d", m, s)
    }
}

/**
 * Luminous gauge: a gradient arc with a soft glow, a light that travels along it and a glowing tip.
 * Everything animated is read while drawing only, so nothing recomposes on each frame.
 */
@Composable
fun TimerGauge(
    fraction: () -> Float,
    isLive: Boolean,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 14.dp,
    showTicks: Boolean = false,
    isMuted: Boolean = false
) {
    val muted = animateFloatAsState(
        targetValue = if (isMuted) 1f else 0f,
        animationSpec = tween(420),
        label = "gaugeMuted"
    )
    val still = remember { mutableFloatStateOf(0f) }
    val flow: State<Float>
    val breath: State<Float>
    if (isLive) {
        val transition = rememberInfiniteTransition(label = "gaugeLight")
        flow = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(3_400, easing = FastOutSlowInEasing)),
            label = "gaugeFlow"
        )
        breath = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(1_700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "gaugeBreath"
        )
    } else {
        flow = still
        breath = still
    }

    Canvas(modifier) {
        val stroke = strokeWidth.toPx()
        // Leaves room for the glow around the arc.
        val inset = stroke * 1.35f
        val diameter = size.minDimension - inset * 2f
        if (diameter <= 0f) return@Canvas
        val radius = diameter / 2f
        val topLeft = Offset(center.x - radius, center.y - radius)
        val arcSize = Size(diameter, diameter)
        val value = fraction().coerceIn(0f, 1f)
        val sweep = 360f * value
        val pulse = breath.value
        val mute = muted.value
        val from = lerp(GaugeStart, GaugePaused, mute)
        val middle = lerp(GaugeMiddle, GaugePaused, mute)
        val tip = lerp(GaugeTip, Color(0xFFD8CED1), mute)

        if (showTicks) {
            val outer = radius - stroke * 1.25f
            for (i in 0 until 60) {
                val major = i % 5 == 0
                val angle = (i / 60f) * 2f * PI.toFloat() - PI.toFloat() / 2f
                val inner = outer - (if (major) 9.dp else 5.dp).toPx()
                val direction = Offset(cos(angle), sin(angle))
                drawLine(
                    color = if (i / 60f <= value && value > 0f) {
                        tip.copy(alpha = if (major) 0.95f else 0.55f)
                    } else {
                        Color.White.copy(alpha = if (major) 0.40f else 0.22f)
                    },
                    start = center + direction * inner,
                    end = center + direction * outer,
                    strokeWidth = (if (major) 2.dp else 1.25.dp).toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        drawCircle(
            color = Color.White.copy(alpha = 0.16f),
            radius = radius,
            style = Stroke(stroke)
        )
        if (sweep <= 0.2f) return@Canvas

        // The gradient starts one round cap before twelve o'clock, else its last colour shows on that cap.
        val cap = Math.toDegrees((stroke / 2f / radius).toDouble()).toFloat() + 0.5f
        rotate(-90f - cap) {
            val end = ((cap + sweep) / 360f).coerceAtMost(1f)
            val gradient = Brush.sweepGradient(
                0f to from,
                end * 0.55f to middle,
                end to tip,
                center = center
            )
            val halo = (0.10f + 0.07f * pulse) * (1f - 0.7f * mute)
            drawArc(
                brush = gradient, startAngle = cap, sweepAngle = sweep, useCenter = false,
                topLeft = topLeft, size = arcSize, alpha = halo,
                style = Stroke(stroke * 2.5f, cap = StrokeCap.Round)
            )
            drawArc(
                brush = gradient, startAngle = cap, sweepAngle = sweep, useCenter = false,
                topLeft = topLeft, size = arcSize, alpha = halo * 1.6f,
                style = Stroke(stroke * 1.7f, cap = StrokeCap.Round)
            )
            drawArc(
                brush = gradient, startAngle = cap, sweepAngle = sweep, useCenter = false,
                topLeft = topLeft, size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )

            // Light travelling towards the tip, fading in and out at both ends.
            if (isLive && sweep > 12f) {
                val progress = flow.value
                val strength = sin(progress * PI.toFloat()) * 0.75f
                val tail = (sweep * 0.30f).coerceAtMost(58f)
                val head = sweep * progress
                val slices = 14
                val slice = tail / slices
                for (i in 0 until slices) {
                    val start = head - tail + slice * i
                    if (start < 0f) continue
                    val ramp = (i + 1f) / slices
                    drawArc(
                        color = Color.White.copy(alpha = strength * ramp * ramp),
                        startAngle = cap + start, sweepAngle = slice + 0.15f, useCenter = false,
                        topLeft = topLeft, size = arcSize,
                        style = Stroke(stroke * 0.42f, cap = StrokeCap.Butt)
                    )
                }
            }
        }

        val tipAngle = (sweep - 90f) * PI.toFloat() / 180f
        val tipCenter = center + Offset(cos(tipAngle), sin(tipAngle)) * radius
        val glowRadius = stroke * (1.25f + 0.10f * pulse)
        drawCircle(
            brush = Brush.radialGradient(
                0f to tip.copy(alpha = 0.75f * (1f - 0.6f * mute)),
                1f to Color.Transparent,
                center = tipCenter,
                radius = glowRadius
            ),
            radius = glowRadius,
            center = tipCenter
        )
        drawCircle(color = Color.White, radius = stroke * 0.34f, center = tipCenter)
    }
}

/**
 * Value of the gauge: glides linearly between two seconds of the countdown, and eases on larger
 * moves (start of the timer, extra minute, preset).
 */
@Composable
fun rememberGaugeFraction(target: Float, totalSeconds: Int, isRunning: Boolean, isDragging: Boolean = false): () -> Float {
    val value = remember { Animatable(target) }
    LaunchedEffect(target, isRunning) {
        val distance = abs(target - value.value)
        val oneSecond = if (totalSeconds > 0) 1.6f / totalSeconds else 0f
        when {
            // Going past a full turn: the arc must not sweep all the way back.
            isDragging && distance > 0.5f -> value.snapTo(target)
            isDragging -> value.animateTo(target, spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMedium))
            isRunning && distance <= maxOf(0.04f, oneSecond) ->
                value.animateTo(target, tween(1_000, easing = LinearEasing))
            else -> value.animateTo(target, tween(900, easing = FastOutSlowInEasing))
        }
    }
    return remember { { value.value } }
}

/** Countdown whose digits roll one by one. */
@Composable
private fun RollingClock(text: String, fontSize: TextUnit, color: Color, modifier: Modifier = Modifier) {
    val style = TextStyle(
        fontFamily = NexaFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = fontSize,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    )
    Row(
        modifier = modifier.clearAndSetSemantics { contentDescription = text },
        verticalAlignment = Alignment.CenterVertically
    ) {
        text.forEachIndexed { index, char ->
            // Counted from the right, so that seconds keep their place when an hour appears.
            androidx.compose.runtime.key(text.length - index) {
                if (char == ':') {
                    Text(":", style = style, color = color.copy(alpha = 0.55f), maxLines = 1)
                } else {
                    AnimatedContent(
                        targetState = char,
                        transitionSpec = {
                            (slideInVertically(tween(260)) { it / 3 } + fadeIn(tween(220)))
                                .togetherWith(slideOutVertically(tween(220)) { -it / 3 } + fadeOut(tween(140)))
                                .using(SizeTransform(clip = false))
                        },
                        label = "timerDigit"
                    ) { digit ->
                        Text(digit.toString(), style = style, color = color, maxLines = 1)
                    }
                }
            }
        }
    }
}

/**
 * Full timer: set the time by turning the dial, start, then follow the luminous gauge.
 *
 * @param startInSetup opens on the dial even if another timer is running (it will be replaced).
 * @param onStart null when the sheet only follows a running timer.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CookingTimerSheet(
    title: String,
    initialSeconds: Int,
    onDismiss: (Int) -> Unit,
    startInSetup: Boolean = false,
    onStart: ((Int) -> Unit)? = null
) {
    val context = LocalContext.current
    val haptics = rememberAfroHaptics()
    val timerState by CookingTimerService.timerState.collectAsState()
    var seconds by remember { mutableIntStateOf(initialSeconds.coerceIn(MIN_SECONDS, MAX_SECONDS)) }
    var setupAsked by remember { mutableStateOf(startInSetup) }
    var isDragging by remember { mutableStateOf(false) }
    val isSetup = onStart != null && (setupAsked || !timerState.isActive)
    val isCompleted = !isSetup && timerState.isCompleted
    val isRunning = !isSetup && timerState.isRunning
    val isPaused = !isSetup && !isRunning && !isCompleted

    // Nothing left to follow: the timer was stopped from here or from the notification.
    LaunchedEffect(timerState.isActive) {
        if (!timerState.isActive && onStart == null) onDismiss(seconds)
    }

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(5_000L)
        }
    }

    val setSeconds: (Int) -> Unit = { next ->
        val safe = next.coerceIn(MIN_SECONDS, MAX_SECONDS)
        if (safe != seconds) {
            seconds = safe
            haptics.selectionTick()
        }
    }

    AfroSheet(
        onDismissRequest = { onDismiss(seconds) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = TimerStage,
        contentColor = Color.White,
        scrimColor = afroScrim(),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(ExpressivePillShape)
                    .background(Color.White.copy(alpha = 0.28f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 4.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isSetup) title else timerState.recipeName.ifBlank { title },
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = when {
                    isSetup -> tr(
                        "Tourne le cadran pour régler la durée",
                        "Turn the dial to set the time",
                        "Gira el dial para ajustar el tiempo"
                    )
                    else -> timerState.stepTitle
                },
                color = Color.White.copy(alpha = 0.66f),
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
            )

            val gauge = rememberGaugeFraction(
                target = when {
                    isSetup -> timerDialFraction(seconds)
                    isCompleted -> 1f
                    else -> timerState.progressFraction
                },
                totalSeconds = if (isSetup) 0 else timerState.totalSeconds,
                isRunning = isRunning,
                isDragging = isDragging
            )
            val currentSeconds by rememberUpdatedState(seconds)
            val applySeconds by rememberUpdatedState(setSeconds)

            Box(
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .fillMaxWidth(0.92f)
                    .aspectRatio(1f)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                0f to AfroCrimson.copy(alpha = 0.85f),
                                1f to Color.Transparent,
                                center = center,
                                radius = size.minDimension * 0.58f
                            ),
                            radius = size.minDimension * 0.58f
                        )
                    }
                    .then(
                        if (!isSetup) Modifier else Modifier.pointerInput(Unit) {
                            fun angleOf(position: Offset): Float {
                                val x = position.x - size.width / 2f
                                val y = position.y - size.height / 2f
                                val degrees = Math.toDegrees(atan2(y, x).toDouble()).toFloat() + 90f
                                return (degrees + 360f) % 360f
                            }
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                val half = size.width / 2f
                                val reach = (down.position - Offset(half, half)).getDistance() / half
                                // The middle stays free, so the sheet can still be pulled down from there.
                                if (reach < 0.55f || reach > 1.12f) return@awaitEachGesture
                                down.consume()
                                val startAngle = angleOf(down.position)
                                var lastAngle = startAngle
                                var minutes = currentSeconds / 60f
                                var travelled = 0f
                                try {
                                    drag(down.id) { change ->
                                        val angle = angleOf(change.position)
                                        var delta = angle - lastAngle
                                        if (delta > 180f) delta -= 360f
                                        if (delta < -180f) delta += 360f
                                        lastAngle = angle
                                        travelled += abs(delta)
                                        change.consume()
                                        if (travelled > 2f) {
                                            isDragging = true
                                            minutes = (minutes + delta / 6f).coerceIn(1f, 240f)
                                            applySeconds(minutes.roundToInt().coerceAtLeast(1) * 60)
                                        }
                                    }
                                    if (travelled <= 2f) {
                                        // Simple tap on the ring: go straight to that minute of the current hour.
                                        val hour = (currentSeconds - 1).coerceAtLeast(0) / 3600
                                        val minute = (startAngle / 6f).roundToInt().let { if (it == 0) 60 else it }
                                        applySeconds(hour * 3600 + minute * 60)
                                    }
                                } finally {
                                    isDragging = false
                                }
                            }
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                TimerGauge(
                    fraction = gauge,
                    isLive = isRunning || isCompleted,
                    isMuted = isPaused,
                    showTicks = true,
                    modifier = Modifier.fillMaxSize()
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (isCompleted) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_solar_check_linear),
                            contentDescription = null,
                            tint = GaugeTip,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = tr("C'est prêt !", "It's ready!", "¡Está listo!"),
                            color = Color.White,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    } else {
                        val shown = if (isSetup) seconds else timerState.remainingSeconds
                        val clockAlpha = animateFloatAsState(
                            targetValue = if (isPaused) 0.6f else 1f,
                            animationSpec = tween(420),
                            label = "clockAlpha"
                        )
                        RollingClock(
                            text = clockText(shown),
                            fontSize = if (shown >= 3600) 40.sp else 54.sp,
                            color = Color.White,
                            modifier = Modifier.graphicsLayer { alpha = clockAlpha.value }
                        )
                        val end = if (isRunning) timerState.targetEndWallMillis else now + shown * 1000L
                        val endText = DateFormat.getTimeFormat(context).format(Date(end))
                        Text(
                            text = if (isPaused) {
                                tr("En pause", "Paused", "En pausa")
                            } else {
                                tr("Fin à $endText", "Ends at $endText", "Termina a las $endText")
                            },
                            color = Color.White.copy(alpha = 0.70f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            if (isSetup) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TimerRoundButton(
                        description = tr("Réduire la durée", "Decrease duration", "Reducir la duración"),
                        color = Color.White.copy(alpha = 0.12f),
                        enabled = seconds > MIN_SECONDS,
                        onClick = { setSeconds(if (seconds <= 60) seconds - 10 else maxOf(60, seconds - 60)) }
                    ) {
                        Icon(Icons.Default.Remove, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(ExpressivePillShape)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(5, 10, 15, 20, 30, 45, 60, 90).forEach { minutes ->
                            val selected = seconds == minutes * 60
                            Box(
                                modifier = Modifier
                                    .afroSpringClickable(haptic = AfroHapticKind.NONE) { setSeconds(minutes * 60) }
                                    .clip(ExpressivePillShape)
                                    .background(if (selected) Color.White else Color.White.copy(alpha = 0.10f))
                                    .heightIn(min = 48.dp)
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = formatTimerDuration(minutes * 60),
                                    color = if (selected) TimerStage else Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    TimerRoundButton(
                        description = tr("Augmenter la durée", "Increase duration", "Aumentar la duración"),
                        color = Color.White.copy(alpha = 0.12f),
                        enabled = seconds < MAX_SECONDS,
                        onClick = { setSeconds(if (seconds < 60) seconds + 10 else seconds + 60) }
                    ) {
                        Icon(Icons.Default.Add, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }

                Spacer(Modifier.height(20.dp))

                SheetPill(
                    text = tr("Lancer le chrono", "Start timer", "Iniciar el temporizador"),
                    iconRes = R.drawable.ic_solar_play_bold,
                    onClick = {
                        setupAsked = false
                        onStart?.invoke(seconds)
                    }
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 88.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally)
                ) {
                    TimerRoundButton(
                        description = tr("Ajouter une minute", "Add one minute", "Añadir un minuto"),
                        color = Color.White.copy(alpha = 0.12f),
                        size = 60.dp,
                        onClick = { CookingTimerService.addSeconds(context, 60) }
                    ) {
                        Text("+1", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                    TimerRoundButton(
                        description = when {
                            isCompleted -> tr("Terminer", "Done", "Terminar")
                            isRunning -> tr("Mettre en pause", "Pause", "Pausar")
                            else -> tr("Reprendre", "Resume", "Reanudar")
                        },
                        color = Color.White,
                        size = 80.dp,
                        onClick = {
                            when {
                                isCompleted -> {
                                    onDismiss(seconds)
                                    CookingTimerService.stop(context)
                                }
                                isRunning -> CookingTimerService.pause(context)
                                else -> CookingTimerService.resume(context)
                            }
                        }
                    ) {
                        Icon(
                            painter = painterResource(
                                id = when {
                                    isCompleted -> R.drawable.ic_solar_check_linear
                                    isRunning -> R.drawable.ic_solar_pause_bold
                                    else -> R.drawable.ic_solar_play_bold
                                }
                            ),
                            contentDescription = null,
                            tint = TimerStage,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    if (isCompleted) {
                        // Keeps the main button centred.
                        Spacer(Modifier.width(60.dp))
                    } else {
                        TimerRoundButton(
                            description = tr("Arrêter le minuteur", "Stop timer", "Detener el temporizador"),
                            color = Color.White.copy(alpha = 0.12f),
                            size = 60.dp,
                            onClick = { CookingTimerService.stop(context) }
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_solar_close_linear),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetPill(text: String, iconRes: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .afroSpringClickable(pressedScale = 0.97f, onClick = onClick)
            .clip(ExpressivePillShape)
            .background(Color.White)
            .heightIn(min = 58.dp)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = TimerStage,
            modifier = Modifier.size(20.dp)
        )
        Text(text, color = TimerStage, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
