package com.afrocuisto.app.ui.screens.home

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import com.afrocuisto.app.R
import com.afrocuisto.app.data.model.Recipe
import com.afrocuisto.app.data.model.compactPrepTime
import com.afrocuisto.app.ui.components.AfroHapticKind
import com.afrocuisto.app.ui.components.afroSpringClickable
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.theme.afroReadableAccent
import com.afrocuisto.app.ui.theme.isAfroDarkTheme
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal val HomeGutter = 20.dp
private val RatingAmber = Color(0xFFF2A33A)

/** One hairline for every card of the page: neutral, so it sits on the warm background. */
@Composable
internal fun homeHairline(): Color =
    if (isAfroDarkTheme()) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.06f)

// ---------------------------------------------------------------------------------------------
// Ambient light
// ---------------------------------------------------------------------------------------------

/**
 * Light cast on the top of the page by the dish in the carousel. Colours are read from the photos
 * once; the blend follows the finger and is only read while drawing.
 */
@Stable
internal class HomeAmbient {
    private val tones = mutableStateMapOf<String, Color>()

    /** Position in the carousel: recipe under the finger, the one it moves to, and how far. */
    var source by mutableStateOf<() -> Triple<String, String, Float>?>({ null })

    fun color(): Color {
        val (from, to, k) = source() ?: return Color.Transparent
        val a = tones[from] ?: Color.Transparent
        return androidx.compose.ui.graphics.lerp(a, tones[to] ?: a, k)
    }

    suspend fun load(context: Context, recipes: List<Recipe>) {
        recipes.forEach { recipe ->
            if (recipe.image.isBlank() || recipe.id in tones) return@forEach
            val request = ImageRequest.Builder(context)
                .data(recipe.image)
                .size(48)
                .allowHardware(false)
                .memoryCacheKey("tone_${recipe.id}")
                .build()
            val drawable = context.imageLoader.execute(request).drawable ?: return@forEach
            tones[recipe.id] = withContext(Dispatchers.Default) { dominantTone(drawable.toBitmap(24, 24)) }
        }
    }
}

/** Average colour weighted by saturation, so white plates and dark bowls do not grey it out. */
private fun dominantTone(source: Bitmap): Color {
    val pixels = IntArray(source.width * source.height)
    source.getPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
    val hsv = FloatArray(3)
    var r = 0f; var g = 0f; var b = 0f; var total = 0.0001f
    pixels.forEach { p ->
        android.graphics.Color.colorToHSV(p, hsv)
        val w = hsv[1] * hsv[1] * hsv[2]
        r += android.graphics.Color.red(p) * w
        g += android.graphics.Color.green(p) * w
        b += android.graphics.Color.blue(p) * w
        total += w
    }
    android.graphics.Color.RGBToHSV((r / total).toInt(), (g / total).toInt(), (b / total).toInt(), hsv)
    hsv[1] = hsv[1].coerceIn(0.30f, 0.78f)
    hsv[2] = hsv[2].coerceIn(0.72f, 0.92f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

internal fun Modifier.homeAmbientLight(ambient: HomeAmbient, isDark: Boolean): Modifier = drawBehind {
    val tone = ambient.color()
    if (tone.alpha == 0f) return@drawBehind
    val peak = tone.alpha * if (isDark) 0.34f else 0.40f
    drawRect(
        Brush.verticalGradient(
            0f to tone.copy(alpha = 0f),
            0.22f to tone.copy(alpha = peak * 0.45f),
            0.52f to tone.copy(alpha = peak),
            0.80f to tone.copy(alpha = peak * 0.40f),
            1f to tone.copy(alpha = 0f)
        )
    )
}

// ---------------------------------------------------------------------------------------------
// Motion
// ---------------------------------------------------------------------------------------------

private val RevealEasing = CubicBezierEasing(0.2f, 0.7f, 0.3f, 1f)

/**
 * Blocks rise and settle as they enter from the bottom of the screen, tied to the finger rather
 * than to a timer. Only layer properties change: nothing is recomposed nor laid out again.
 */
internal fun Modifier.homeReveal(scroll: ScrollState): Modifier = composed {
    val top = remember { floatArrayOf(0f) }
    this
        .onPlaced { top[0] = it.positionInParent().y }
        .graphicsLayer {
            val viewport = scroll.viewportSize
            if (viewport == 0) return@graphicsLayer
            val run = 150.dp.toPx()
            val entered = (scroll.value + viewport - top[0]) / run
            // The last blocks can never travel the full distance: the end of the page completes them.
            val end = 1f - (scroll.maxValue - scroll.value) / run
            val p = RevealEasing.transform(maxOf(entered, end).coerceIn(0f, 1f))
            alpha = 0.25f + 0.75f * p
            translationY = (1f - p) * 34.dp.toPx()
            val s = 0.955f + 0.045f * p
            scaleX = s
            scaleY = s
        }
}

// ---------------------------------------------------------------------------------------------
// Titles
// ---------------------------------------------------------------------------------------------

@Composable
internal fun HomeGreeting(
    userName: String,
    modifier: Modifier = Modifier,
    customTitle: String = "",
    showDate: Boolean = true
) {
    val now = remember { LocalDateTime.now() }
    val locale = Locale.forLanguageTag(tr("fr", "en", "es"))
    val pattern = tr("EEEE d MMMM", "EEEE, MMMM d", "EEEE d 'de' MMMM")
    val date = remember(locale, pattern) {
        now.format(DateTimeFormatter.ofPattern(pattern, locale)).replaceFirstChar { it.titlecase(locale) }
    }
    val evening = now.hour >= 18 || now.hour < 5
    val hello = if (evening) tr("Bonsoir", "Good evening", "Buenas noches") else tr("Bonjour", "Hello", "Hola")
    val firstName = userName.trim().substringBefore(' ').replaceFirstChar { it.uppercase() }

    Column(modifier.fillMaxWidth().padding(horizontal = HomeGutter)) {
        if (showDate) {
            Text(
                text = date,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        val title = if (customTitle.isNotBlank()) {
            customTitle.replace("{prenom}", firstName).replace(Regex("\\s+([,.!?])"), "$1").trim()
        } else if (firstName.isEmpty()) hello else "$hello $firstName"
        Text(
            text = title,
            fontSize = 32.sp,
            lineHeight = 38.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.8).sp,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun HomeSectionHeader(title: String, onSeeAll: (() -> Unit)?, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = HomeGutter),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 21.sp,
            lineHeight = 27.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (onSeeAll != null) {
            Row(
                modifier = Modifier
                    .afroSpringClickable(pressedScale = 0.92f, haptic = AfroHapticKind.NONE, onClick = onSeeAll)
                    .padding(start = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = tr("Tout voir", "See all", "Ver todo"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = afroReadableAccent()
                )
                Icon(
                    painterResource(R.drawable.ic_solar_alt_arrow_right_linear), null,
                    tint = afroReadableAccent(), modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

/** "25 min  ★ 4,8": the two facts that decide, in one quiet line. */
@Composable
internal fun HomeRecipeFacts(recipe: Recipe, color: Color, modifier: Modifier = Modifier, extra: String? = null) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painterResource(R.drawable.ic_solar_stopwatch_linear), null,
            tint = color, modifier = Modifier.size(14.dp)
        )
        Text(
            text = recipe.compactPrepTime("15 min"),
            fontSize = 13.sp, fontWeight = FontWeight.Medium, color = color, maxLines = 1,
            modifier = Modifier.padding(start = 4.dp, end = 12.dp)
        )
        Icon(
            painterResource(R.drawable.ic_solar_star_linear), null,
            tint = RatingAmber, modifier = Modifier.size(14.dp)
        )
        Text(
            text = String.format(Locale.FRANCE, "%.1f", recipe.rating),
            fontSize = 13.sp, fontWeight = FontWeight.Medium, color = color, maxLines = 1,
            modifier = Modifier.padding(start = 4.dp)
        )
        if (!extra.isNullOrBlank()) {
            Text(
                text = extra,
                fontSize = 13.sp, fontWeight = FontWeight.Medium, color = color,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 12.dp).weight(1f, fill = false)
            )
        }
    }
}

/** A selection of the usual recipe cards, two per row on a phone. */
@Composable
internal fun HomeRecipeSelection(
    recipes: List<Recipe>,
    favoriteIds: Set<String>,
    columns: Int,
    scroll: ScrollState,
    onToggleFavorite: (String) -> Unit,
    onRecipeClick: (String) -> Unit
) {
    // Three wider cards rather than a last row with holes in it.
    val perRow = if (columns == 4 && recipes.size % 4 != 0 && recipes.size % 3 == 0) 3 else columns
    recipes.chunked(perRow).forEach { row ->
        Row(
            modifier = Modifier.homeReveal(scroll).fillMaxWidth().padding(horizontal = HomeGutter),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            row.forEach { recipe ->
                Box(Modifier.weight(1f)) {
                    SunRecipeCard(
                        recipe = recipe,
                        isFavorite = recipe.id in favoriteIds,
                        onToggleFavorite = { onToggleFavorite(recipe.id) },
                        onClick = { onRecipeClick(recipe.id) }
                    )
                }
            }
            repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
        }
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
internal fun rememberHomeAmbient(recipes: List<Recipe>): HomeAmbient {
    val context = LocalContext.current
    val ambient = remember { HomeAmbient() }
    LaunchedEffect(recipes) { ambient.load(context, recipes) }
    return ambient
}
