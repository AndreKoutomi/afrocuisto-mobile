package com.afrocuisto.app.ui.screens.splash

import android.app.Activity
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.afrocuisto.app.ui.theme.GoogleSansFlexFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.delay

/**
 * Kokot splash : le logo se construit lui-même, sans aucun effet autour.
 *
 * Timeline (ms) :
 * - 0–800      un trait part du socle et dessine la marmite des deux côtés jusqu'au bord
 * - 420–1150   la marmite se remplit, surface ondulante qui se calme en arrivant au bord
 * - 900–1300   le couvercle tombe à plat et ferme la marmite, qui encaisse le poids
 * - 1620–2500  il se rouvre sur sa charnière gauche jusqu'à sa position dans le logo
 * - 1740–2300  la louche plonge dans l'ouverture : blanche au-dessus du bord, découpée dedans
 * - 2150–2900  le logo monte et « Kokot » se révèle
 * - 2800+      loader 3 points en vague jusqu'à la fermeture
 *
 * Tout est dessiné depuis les tracés de Logo.svg. Le contour de la marmite y contient déjà la
 * louche ; il est recoupé en deux formes (corps plein et louche) pour les animer séparément.
 */
@Composable
fun SplashScreen(
    onIntroFinished: () -> Unit = {},
    onFinished: () -> Unit
) {
    val view = LocalView.current
    val context = LocalContext.current

    SideEffect {
        val window = (view.context as? Activity)?.window
        val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }
        insetsController?.isAppearanceLightStatusBars = false
        insetsController?.isAppearanceLightNavigationBars = false
    }

    val reduceMotion = remember {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    }

    // Le fond bordeaux est déjà celui du splash système : l'animation démarre directement sur
    // l'horizon (l'ancienne ouverture crème → disque est supprimée), sans écran clair.
    val clock = remember { Animatable(if (reduceMotion) INTRO_MS else START_MS) }

    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            // Les toutes premières images d'un démarrage à froid sont saccadées (JIT, première
            // composition) : on attend qu'elles se stabilisent pour ne pas « avaler » le début.
            awaitSmoothFrames(needed = 3, frameMs = 25L, maxMs = 450L)
            clock.animateTo(
                targetValue = INTRO_MS,
                animationSpec = tween(durationMillis = (INTRO_MS - START_MS).toInt(), easing = LinearEasing)
            )
        }
        // L'intro est finie : on monte la home derrière le splash. Le loader reste visible
        // jusqu'à ce que sa première composition (lourde) soit passée et que les images
        // redeviennent fluides, puis on laisse le splash se fermer en fondu.
        onIntroFinished()
        delay(LOADER_MIN_MS)
        awaitSmoothFrames()
        onFinished()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "splashDotsTransition")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splashDotsWavePhase"
    )

    val logo = remember { LogoShapes() }
    val doodles = remember { DOODLE_PATHS.map { PathParser().parsePathString(it).toPath() } }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(KokotBordeaux)
    ) {
        // 1. Motif d'ingrédients sur le fond bordeaux, qui apparaît en fondu.
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = seg(clock.value, START_MS, START_MS + 600f, EaseOutSoft) }
        ) {
            drawDoodlePattern(doodles)
        }

        // 2. Logo : calque plein écran, car les pièces arrivent de l'extérieur du logo. Le calque
        // hors écran permet de découper la louche dans la marmite (BlendMode.Clear).
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .clearAndSetSemantics { }
        ) {
            drawLogo(clock.value, logo)
        }

        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = WORDMARK_OFFSET)
                .clipToBounds()
                .semantics(mergeDescendants = true) { contentDescription = "Kokot" }
        ) {
            "Kokot".forEachIndexed { index, letter ->
                Text(
                    text = letter.toString(),
                    color = Color.White,
                    fontFamily = GoogleSansFlexFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 54.sp,
                    letterSpacing = (-1.2).sp,
                    modifier = Modifier
                        .clearAndSetSemantics { }
                        .graphicsLayer {
                            val start = WORDMARK_MS + index * 45f
                            val p = seg(clock.value, start, start + 620f, EaseOutHeavy)
                            translationY = (1f - p) * size.height * 1.05f
                        }
                )
            }
        }

        // 3. Loader 3 points en vague (même mouvement que l'ancien splash).
        val dotSize = 9.dp
        val dotSpacing = 9.dp
        val amplitude = 7.dp
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = (maxHeight * 0.11f).coerceIn(56.dp, 110.dp))
                .width(dotSize * 3 + dotSpacing * 2)
                .height(dotSize + amplitude * 2)
                .graphicsLayer {
                    val loaderIn = seg(clock.value, 2800f, 3200f, EaseOutSoft)
                    alpha = loaderIn
                    translationY = (1f - loaderIn) * 10.dp.toPx()
                }
                .semantics { contentDescription = "Chargement" }
        ) {
            val radius = dotSize.toPx() / 2f
            val spacingPx = dotSpacing.toPx()
            val amplitudePx = amplitude.toPx()
            for (index in 0..2) {
                val yOffset = if (reduceMotion) 0f
                else -sin((wavePhase - index * 0.95f).toDouble()).toFloat() * amplitudePx
                drawCircle(
                    color = Color.White,
                    radius = radius,
                    center = Offset(radius + index * (radius * 2f + spacingPx), size.height / 2f + yOffset)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Dessin
// ---------------------------------------------------------------------------------------------

/** Les pièces du logo, en unités du viewBox. */
private class LogoShapes {
    val body = parse(BODY_PATH)
    val ladle = parse(LADLE_PATH)
    val lid = parse(LID_PATH)
    val trace = Path()
    val wave = Path()

    private val outline = PathMeasure().apply { setPath(body, false) }
    private val length = outline.length
    private val base: Float = (0..400).map { it * length / 400f }.minBy { d ->
        val o = outline.getPosition(d)
        hypot(o.x - BODY_CENTER_X, o.y - BASE_Y)
    }

    /** Contour dessiné à [p] (0..1), qui grandit des deux côtés depuis le milieu du socle. */
    fun traceTo(p: Float): Path {
        trace.reset()
        val half = length / 2f * p
        addSpan(base, base + half)
        addSpan(base - half, base)
        return trace
    }

    private fun addSpan(from: Float, to: Float) {
        when {
            from < 0f -> {
                outline.getSegment(from + length, length, trace, true)
                outline.getSegment(0f, to, trace, true)
            }
            to > length -> {
                outline.getSegment(from, length, trace, true)
                outline.getSegment(0f, to - length, trace, true)
            }
            else -> outline.getSegment(from, to, trace, true)
        }
    }

    private fun parse(data: String) = PathParser().parsePathString(data).toPath()
}

private fun DrawScope.drawLogo(t: Float, logo: LogoShapes) {
    val unit = LOGO_WIDTH.toPx() / VB_W
    val rise = seg(t, 2100f, 2800f, EaseInOutHeavy)
    val centerY = size.height / 2f + lerp(POT_ALONE_OFFSET.toPx(), LOGO_OFFSET.toPx(), rise)
    // Léger recul continu : donne de la profondeur sans ajouter d'élément.
    val zoom = lerp(1.14f, 1f, seg(t, 0f, 2500f, EaseInOutHeavy))

    // Le poids : la marmite s'écrase à l'impact du couvercle, puis oscille quand la louche la touche.
    val hit = damped(t - LID_LAND_MS, hertz = 4.2f, damping = 0.30f)
    val squash = 0.075f * hit
    val sway = 1.7f * dampedSwing(t - LADLE_HIT_MS, hertz = 2.3f, damping = 0.26f)

    withTransform({
        translate(size.width / 2f, centerY)
        scale(unit * zoom, unit * zoom, pivot = Offset.Zero)
        translate(-VB_CENTER_X, -VB_CENTER_Y)
        rotate(sway, pivot = Offset(BODY_CENTER_X, BASE_Y))
        scale(1f + squash * 0.55f, 1f - squash, pivot = Offset(BODY_CENTER_X, BASE_Y))
    }) {
        drawBody(t, logo)
        drawLadle(t, logo)
        drawLid(t, logo)
    }
}

private fun DrawScope.drawBody(t: Float, logo: LogoShapes) {
    val level = seg(t, 420f, 1150f, EaseInOutSoft)
    if (level >= 1f) {
        drawPath(logo.body, Color.White)
    } else if (level > 0f) {
        val surface = lerp(BASE_Y + 4f, RIM_Y - 1f, level)
        val swell = 3.4f * sin(PI.toFloat() * level.coerceIn(0f, 1f))
        logo.wave.apply {
            reset()
            moveTo(20f, 116f)
            var x = 20f
            while (x <= 114f) {
                lineTo(x, surface + swell * sin(x * 0.125f - t * 0.0085f) + swell * 0.35f * sin(x * 0.27f + t * 0.006f))
                x += 1.5f
            }
            lineTo(114f, 116f)
            close()
        }
        clipPath(logo.body) { drawPath(logo.wave, Color.White) }
    }

    // Le trait s'efface une fois la marmite pleine.
    val traceAlpha = seg(t, 0f, 160f, LinearEasing) * (1f - seg(t, 950f, 1200f, LinearEasing))
    if (traceAlpha > 0f) {
        drawPath(
            path = logo.traceTo(seg(t, 0f, 800f, EaseInOutHeavy)),
            color = Color.White.copy(alpha = traceAlpha),
            style = Stroke(width = 1.3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

private fun DrawScope.drawLadle(t: Float, logo: LogoShapes) {
    if (t < LADLE_MS) return
    val away = 62f * (1f - seg(t, LADLE_MS, LADLE_MS + 600f, EaseOutHeavy))
    val alpha = seg(t, LADLE_MS, LADLE_MS + 80f, LinearEasing)
    val neck = 5.6f * (away / 16f).coerceIn(0f, 1f)
    val dx = away * LADLE_AXIS_X
    val dy = away * LADLE_AXIS_Y
    // Dans la marmite, la louche est un vide…
    clipPath(logo.body) {
        translate(dx, dy) { drawLadleShape(logo, neck, Color.Black, 1f, BlendMode.Clear) }
    }
    // … au-dessus du bord, elle est pleine.
    clipRect(left = -200f, top = -200f, right = 300f, bottom = RIM_Y) {
        translate(dx, dy) { drawLadleShape(logo, neck, Color.White, alpha, BlendMode.SrcOver) }
    }
}

/**
 * Dans le logo, le cuilleron et le manche ne se touchent qu'en un point, au bord de la marmite.
 * En mouvement ce point est visible : [neck] les relie, et s'annule à la pose finale.
 */
private fun DrawScope.drawLadleShape(logo: LogoShapes, neck: Float, color: Color, alpha: Float, mode: BlendMode) {
    drawPath(logo.ladle, color, alpha = alpha, blendMode = mode)
    if (neck > 0f) {
        drawLine(
            color = color,
            start = Offset(80.5f, 74.5f),
            end = Offset(97f, 61f),
            strokeWidth = neck,
            cap = StrokeCap.Round,
            alpha = alpha,
            blendMode = mode
        )
    }
}

private fun DrawScope.drawLid(t: Float, logo: LogoShapes) {
    if (t < LID_MS) return
    val fall = ((t - LID_MS) / (LID_LAND_MS - LID_MS)).coerceIn(0f, 1f)
    val landed = t - LID_LAND_MS
    // Chute accélérée comme par la gravité, puis un petit rebond amorti.
    val bounce = if (landed in 0f..240f) 2.6f * sin(PI.toFloat() * landed / 240f) else 0f
    val height = 92f * (1f - fall * fall) + bounce
    // closed : 1 = posé à plat sur la marmite, 0 = pose du logo (dépasse un peu 0 en s'ouvrant).
    val closed = damped(t - LID_OPEN_MS, hertz = 1.9f, damping = 0.46f, before = 1f)
    val stretch = 0.10f * fall * (1f - seg(t, LID_LAND_MS, LID_LAND_MS + 60f, LinearEasing))
    withTransform({
        translate(LID_CLOSED_DX * closed, -height)
        rotate(LID_CLOSED_DEG * closed, pivot = LidHinge)
        scale(1f - stretch * 0.4f, 1f + stretch, pivot = LidHinge)
    }) {
        drawPath(logo.lid, Color.White, alpha = seg(t, LID_MS, LID_MS + 100f, LinearEasing))
    }
}

/** Motif de doodles d'ingrédients, tuile de 160 dp, incliné à -14°, très discret. */
private fun DrawScope.drawDoodlePattern(doodles: List<Path>) {
    val tile = 160f
    val unit = density
    val stroke = Stroke(width = 1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val color = Color.White.copy(alpha = PATTERN_ALPHA)
    val wDp = size.width / unit
    val hDp = size.height / unit
    val reach = hypot(wDp, hDp)
    withTransform({
        scale(unit, unit, pivot = Offset.Zero)
        rotate(-14f, pivot = Offset(wDp / 2f, hDp / 2f))
    }) {
        var y = (hDp - reach) / 2f - tile
        while (y < (hDp + reach) / 2f) {
            var x = (wDp - reach) / 2f - tile
            while (x < (wDp + reach) / 2f) {
                translate(x, y) {
                    doodles.forEach { drawPath(it, color, style = stroke) }
                    DOODLE_RINGS.forEach { (cx, cy, r) ->
                        drawCircle(color, radius = r, center = Offset(cx, cy), style = stroke)
                    }
                }
                x += tile
            }
            y += tile
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Utilitaires & constantes
// ---------------------------------------------------------------------------------------------

/**
 * Waits until [SMOOTH_FRAMES_NEEDED] consecutive frames arrive under [SMOOTH_FRAME_MS], meaning the
 * home screen mounted behind the splash has finished its first heavy composition. Gives up after
 * [SMOOTH_WAIT_MAX_MS] so the splash can never get stuck.
 */
private suspend fun awaitSmoothFrames(
    needed: Int = SMOOTH_FRAMES_NEEDED,
    frameMs: Long = SMOOTH_FRAME_MS,
    maxMs: Long = SMOOTH_WAIT_MAX_MS
) {
    val deadline = System.nanoTime() + maxMs * 1_000_000L
    var last = withFrameNanos { it }
    var smooth = 0
    while (smooth < needed && System.nanoTime() < deadline) {
        val now = withFrameNanos { it }
        smooth = if ((now - last) / 1_000_000L < frameMs) smooth + 1 else 0
        last = now
    }
}

private fun lerp(a: Float, b: Float, p: Float) = a + (b - a) * p

/** Ressort amorti qui part de 1 et se pose à 0 ; [before] est sa valeur avant le départ. */
private fun damped(ms: Float, hertz: Float, damping: Float, before: Float = 0f): Float {
    if (ms < 0f) return before
    val w = 2f * PI.toFloat() * hertz
    val wd = w * sqrt(1f - damping * damping)
    val s = ms / 1000f
    return exp(-damping * w * s) * (cos(wd * s) + damping * w / wd * sin(wd * s))
}

/** Balancement amorti qui part de 0, comme après un choc. */
private fun dampedSwing(ms: Float, hertz: Float, damping: Float): Float {
    if (ms < 0f) return 0f
    val w = 2f * PI.toFloat() * hertz
    val s = ms / 1000f
    return exp(-damping * w * s) * sin(w * sqrt(1f - damping * damping) * s)
}

private fun seg(t: Float, start: Float, end: Float, easing: Easing): Float =
    easing.transform(((t - start) / (end - start)).coerceIn(0f, 1f))

/** Longue décélération : les pièces ont du poids et se posent sans rebond. */
private val EaseOutHeavy = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
private val EaseInOutHeavy = CubicBezierEasing(0.65f, 0f, 0.15f, 1f)
private val EaseInOutSoft = CubicBezierEasing(0.5f, 0f, 0.3f, 1f)
private val EaseOutSoft = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

private const val INTRO_MS = 3200f
private const val START_MS = 0f
private const val LOADER_MIN_MS = 400L
private const val SMOOTH_FRAME_MS = 40L
private const val SMOOTH_FRAMES_NEEDED = 8
private const val SMOOTH_WAIT_MAX_MS = 6000L
private const val PATTERN_ALPHA = 0.07f

private const val LID_MS = 900f
private const val LID_LAND_MS = 1300f
private const val LID_OPEN_MS = 1620f
private const val LADLE_MS = 1740f
private const val LADLE_HIT_MS = 1900f
private const val WORDMARK_MS = 2200f

private val LOGO_WIDTH = 170.dp
private val POT_ALONE_OFFSET = (-56).dp // la marmite seule est au centre de l'écran
private val LOGO_OFFSET = (-77).dp
private val WORDMARK_OFFSET = 72.dp

private val KokotBordeaux = Color(0xFF6C0002)

// Repères dans le viewBox du logo (x 26..116, y 6..111)
private const val VB_W = 90f
private const val VB_CENTER_X = 71f
private const val VB_CENTER_Y = 58.5f
private const val BODY_CENTER_X = 66.5f
private const val BASE_Y = 108.3f
private const val RIM_Y = 68.83f
private const val LADLE_AXIS_X = 0.76f
private const val LADLE_AXIS_Y = -0.65f
private const val LID_CLOSED_DEG = 19.8f
private const val LID_CLOSED_DX = 4.5f
private val LidHinge = Offset(31.5f, 63.5f)

private const val BODY_PATH = "M91.798 68.822 C94.46 68.839 97.122 68.824 99.784 68.827 C100.215 68.828 100.647 68.827 101.079 68.827 C101.897 68.827 102.55 68.819 103.208 69.383 C103.962 70.029 104.07 71.108 104.208 72.028 C104.525 74.128 104.693 76.237 104.645 78.362 C104.453 86.863 100.927 95.18 94.94 101.217 C94.256 101.906 93.56 102.585 92.813 103.206 C90.622 105.025 87.891 107.094 85.131 107.893 C83.263 108.433 81.282 108.28 79.36 108.281 C76.313 108.281 73.266 108.277 70.219 108.28 C65.692 108.285 61.166 108.291 56.64 108.28 C55.256 108.276 53.872 108.283 52.488 108.281 C51.734 108.279 50.977 108.296 50.222 108.265 C49.174 108.221 48.119 108.014 47.133 107.656 C44.934 106.859 42.55 105.155 40.747 103.672 C33.921 98.058 29.499 90.016 28.549 81.216 C28.238 78.341 28.307 75.46 28.694 72.596 C28.844 71.482 28.961 70.034 29.905 69.287 C30.187 69.064 30.517 68.925 30.869 68.857 C31.183 68.797 31.52 68.829 31.838 68.827 C32.522 68.823 33.206 68.827 33.89 68.827 C37.158 68.827 40.426 68.826 43.694 68.827 C52.359 68.83 61.025 68.825 69.69 68.827 C72.299 68.827 74.908 68.828 77.517 68.827 C79.066 68.827 80.616 68.808 82.164 68.834 Z M34.03 74.324 L34.03 74.324 C33.756 77.043 33.92 79.843 34.458 82.52 C34.648 83.465 34.851 84.41 35.126 85.334 C36.645 90.443 39.621 95.096 43.657 98.581 C44.834 99.598 46.087 100.586 47.444 101.354 C47.457 101.204 47.125 100.875 47.022 100.741 C46.6 100.193 46.176 99.648 45.77 99.087 C44.352 97.122 43.131 95.037 42.142 92.825 C40.32 88.753 39.405 84.246 39.31 79.794 C39.272 77.997 39.388 76.207 39.582 74.422 L34.03 74.324 Z"
private const val LADLE_PATH = "M82.164 68.834 C80.424 71.205 78.815 73.231 76.085 74.521 C74.406 75.314 72.566 75.555 70.798 76.069 C68.436 76.756 66.097 77.86 64.222 79.478 C61.753 81.61 59.686 84.367 59.001 87.614 C58.641 89.317 58.733 91.225 59.816 92.66 C61.002 94.232 63.077 94.876 64.97 94.957 C68.664 95.115 72.312 93.65 75.156 91.35 C77.621 89.357 79.346 86.641 80.237 83.613 C80.645 82.222 80.844 80.786 81.137 79.37 C81.325 78.46 81.58 77.552 81.9 76.68 C82.801 74.229 84.174 72 85.662 69.868 C87.035 67.9 88.549 66.014 90.146 64.221 C93.712 60.22 97.579 56.41 101.89 53.21 C103.307 52.158 104.733 51.115 106.299 50.293 C107.524 49.65 108.908 49.032 110.324 49.108 C112.211 49.209 113.762 50.728 113.295 52.689 C112.783 54.84 110.353 56.014 108.563 56.949 C107.843 57.324 107.136 57.724 106.42 58.106 C105.25 58.729 104.111 59.413 102.982 60.106 C100.574 61.583 98.225 63.178 96.037 64.971 C94.559 66.183 93.161 67.482 91.798 68.822 Z"
private const val LID_PATH = "M49.609 35.981 C51.183 34.598 54.395 33.316 56.502 33.44 C58.588 33.564 60.048 34.711 60.008 36.907 C59.993 37.784 59.729 38.649 59.462 39.476 C60.947 39.107 62.423 38.711 63.919 38.386 C68.802 37.326 73.928 36.722 78.911 37.394 C80.391 37.594 81.826 37.917 83.27 38.287 C85.122 38.762 87.383 39.712 88.973 40.772 C89.781 41.311 90.455 42.278 89.961 43.263 C89.833 43.518 89.645 43.744 89.411 43.909 C88.966 44.222 88.402 44.381 87.892 44.553 C87.327 44.743 86.766 44.952 86.207 45.158 C82.708 46.45 79.185 47.732 75.66 48.952 C74.557 49.334 73.467 49.751 72.368 50.143 C69.673 51.104 66.983 52.079 64.29 53.044 C57.762 55.381 51.241 57.74 44.715 60.083 C41.622 61.194 38.535 62.324 35.437 63.42 C34.504 63.75 33.572 64.084 32.639 64.417 C32.124 64.601 31.575 64.869 31.025 64.918 C30.143 64.996 29.316 64.432 29.19 63.532 C29.136 63.146 29.204 62.757 29.286 62.38 C29.798 60.026 31.03 57.873 32.45 55.955 C33.831 54.091 35.472 52.438 37.215 50.915 C41.361 47.293 46.2 44.608 51.19 42.339 C50.394 41.863 49.631 41.383 49.009 40.684 C47.613 39.114 48.159 37.255 49.609 35.981 Z M50.923 45.71 L50.923 45.71 C50.54 45.754 49.75 46.206 49.38 46.396 C48.299 46.949 47.24 47.528 46.213 48.178 C42.716 50.394 39.46 53.127 37.044 56.514 C36.34 57.502 35.682 58.513 35.164 59.613 C35.973 59.386 36.756 59.066 37.549 58.789 C39.067 58.26 40.578 57.712 42.09 57.169 C43.151 54.045 44.881 51.364 47.186 49.009 C47.958 48.221 48.774 47.441 49.644 46.762 C49.876 46.581 50.833 45.902 50.923 45.71 Z"

private val DOODLE_PATHS = listOf(
    "M22 25 l6 3 l6 -3 M28 28 v-6",
    "M80 16 q10 -2 18 6 q8 10 4 22 q-4 -10 -12 -16 q-6 -4 -10 -12 z M80 16 q-4 -4 -2 -8",
    "M126 56 q2 -20 22 -24 q-2 20 -22 24 z M126 56 l14 -16",
    "M40 82 q12 12 10 22 q-2 8 -10 8 q-8 0 -10 -8 q-2 -10 10 -22 z M36 112 l-2 4 M40 112 v5 M44 112 l2 4 M40 82 v-5",
    "M92 98 q14 -12 28 0 q-14 12 -28 0 z M120 98 l10 -7 v14 z",
    "M78 124 q10 8 10 16 q0 6 -10 6 q-10 0 -10 -6 q0 -8 10 -16 z M78 128 v16",
    "M124 140 q12 -18 24 0 z M132 140 v8 q4 3 8 0 v-8",
    "M10 152 l18 -18 q4 2 4 6 z M28 134 l3 -6 M30 136 l6 -2"
)

private val DOODLE_RINGS = listOf(
    Triple(28f, 34f, 10f),
    Triple(99f, 96f, 1.2f),
    Triple(60f, 58f, 2f),
    Triple(67f, 64f, 2f),
    Triple(57f, 66f, 2f),
    Triple(150f, 96f, 1.4f),
    Triple(8f, 72f, 1.4f),
    Triple(112f, 146f, 1.4f),
    Triple(54f, 10f, 1.4f)
)
