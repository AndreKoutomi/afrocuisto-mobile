package com.afrocuisto.app.ui.screens.kids

import android.app.Activity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import coil.compose.AsyncImage
import com.afrocuisto.app.R
import com.afrocuisto.app.data.kids.KidsMoment
import com.afrocuisto.app.data.kids.kidsMomentOf
import com.afrocuisto.app.data.model.Recipe
import com.afrocuisto.app.data.model.compactPrepTime
import com.afrocuisto.app.data.repository.RecipeRepository
import com.afrocuisto.app.ui.components.AfroHapticKind
import com.afrocuisto.app.ui.components.AutoFitButtonText
import com.afrocuisto.app.ui.components.ProductLikeButton
import com.afrocuisto.app.ui.components.afroSpringClickable
import com.afrocuisto.app.ui.components.edgeToEdge
import com.afrocuisto.app.ui.components.rememberAfroHaptics
import com.afrocuisto.app.ui.components.rememberSmoothFlingBehavior
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.theme.isAfroDarkTheme
import com.afrocuisto.app.ui.tips.AppTip
import com.afrocuisto.app.ui.tips.tipAnchor
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin

private val Gutter = 20.dp
private val HeaderHeight = 64.dp
private val Brand = Color(0xFF6B0103)

/** The dishes are shot on a pale grey: a little more light and they melt into the cloud. */
private val WhiterPhoto = ColorFilter.colorMatrix(ColorMatrix().apply { setToScale(1.07f, 1.07f, 1.07f, 1f) })

private class KidsFilter(val moment: KidsMoment?, val world: KidsWorld, val food: KidsFood)

private val Filters = listOf(
    KidsFilter(null, KidsWorld.SAVANNA, KidsFood.COCONUT),
    KidsFilter(KidsMoment.MEAL, KidsWorld.BEACH, KidsFood.GARI),
    KidsFilter(KidsMoment.SNACK, KidsWorld.CAKE, KidsFood.CHOCOLATE),
    KidsFilter(KidsMoment.DRINK, KidsWorld.WATERMELON, KidsFood.WATERMELON)
)

/**
 * What a grown-up can cook for a child. The recipes, their steps and their page are those of the whole app;
 * only the setting changes: each filter is an island made of food, and Kokot, a living pot, jumps from one to the next.
 */
@Composable
fun KidsRecipesScreen(
    onBack: () -> Unit,
    onNavigateToRecipeDetail: (String) -> Unit,
    repository: RecipeRepository = remember { RecipeRepository() }
) {
    val isNight = isAfroDarkTheme()
    val haptics = rememberAfroHaptics()
    val dishes by repository.kidsRecipes.collectAsState(initial = emptyList())
    val favoriteIds by repository.favoriteIds.collectAsState(initial = emptySet())

    var selected by rememberSaveable { mutableStateOf(0) }
    val shown = remember(dishes, selected) {
        val moment = Filters[selected].moment
        if (moment == null) dishes else dishes.filter { kidsMomentOf(it) == moment }
    }

    val clock = rememberKidsClock()
    val kokot = remember { KokotState() }
    /** The island in the middle, with its fraction while Kokot travels. */
    val position = remember { Animatable(selected.toFloat()) }
    val skies = remember(isNight) { Filters.map { skyOf(it.world, isNight) } }
    val ink = skies[selected].ink
    val grid = rememberLazyGridState()
    KidsStatusBar(isSkyDark = isNight)

    LaunchedEffect(selected) {
        kokot.look = Offset(0.1f, -0.7f)
        if (position.value != selected.toFloat()) {
            position.animateTo(selected.toFloat(), tween(520 + 160 * abs(selected - position.value).toInt(), easing = FastOutSlowInEasing))
        }
        kokot.land()
        kokot.look = Offset(0f, 0.6f)
    }

    // Clipped: the next islands are drawn past the edges, and would show over the home page on the way out.
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds().background(skies[selected].bottom)) {
        val columns = if (maxWidth >= 900.dp) 4 else if (maxWidth >= 600.dp) 3 else 2
        val island = min(maxWidth * 0.72f, 360.dp)
        val kokotSide = island * 0.42f
        val ground = 52.dp + kokotSide

        Canvas(Modifier.fillMaxSize()) {
            drawSky(skyAt(skies, position.value), position.value, clock.value)
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            state = grid,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = Gutter, end = Gutter,
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + HeaderHeight,
                bottom = 28.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            ),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            flingBehavior = rememberSmoothFlingBehavior()
        ) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "kids_scene") {
                val scope = rememberCoroutineScope()
                Box(Modifier.edgeToEdge(Gutter).fillMaxWidth().height(ground + island * 0.36f)) {
                    Canvas(Modifier.fillMaxSize()) {
                        val t = clock.value
                        val wide = island.toPx()
                        Filters.forEachIndexed { index, filter ->
                            val shift = index - position.value
                            if (abs(shift) > 1.4f) return@forEachIndexed
                            val x = size.width * (0.5f + shift * 1.05f)
                            val y = ground.toPx() + sin(t * 1.1f + index) * 3.dp.toPx()
                            drawIsland(filter.world, Offset(x, y), wide, t)
                            filter.world.foods.forEachIndexed { i, food ->
                                val side = if (i == 0) -1f else 1f
                                val at = Offset(x + side * wide * 0.60f, y - wide * (if (i == 0) 0.10f else 0.34f) + sin(t * 1.4f + i * 1.9f) * 5.dp.toPx())
                                drawFood(food, at, wide * 0.15f, side * 9f + sin(t + i) * 6f)
                            }
                        }
                    }
                    Text(
                        text = tr("À cuisiner pour les régaler", "To cook for their delight", "Para cocinar y darles gusto"),
                        color = ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                        modifier = Modifier.align(Alignment.TopCenter).padding(horizontal = Gutter)
                    )
                    Kokot(
                        kokot, clock,
                        Modifier
                            .align(Alignment.TopCenter)
                            .size(kokotSide)
                            .graphicsLayer {
                                val part = position.value - floor(position.value)
                                val leap = sin(part * PI.toFloat())
                                transformOrigin = TransformOrigin(0.5f, 0.97f)
                                translationY = ground.toPx() - size.height * 0.95f -
                                    (kokot.jump.value + leap * 0.5f) * size.width + sin(clock.value * 1.1f + selected) * 3.dp.toPx()
                                rotationZ = sin(part * 2f * PI.toFloat()) * 9f
                                scaleX = 1f + kokot.squash.value * 0.8f
                                scaleY = 1f - kokot.squash.value + leap * 0.08f
                            }
                            .pointerInput(Unit) {
                                detectTapGestures {
                                    haptics.cardPress()
                                    scope.launch {
                                        launch { kokot.open(0.8f); kokot.close() }
                                        kokot.hop()
                                    }
                                }
                            }
                    )
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }, key = "kids_filters") {
                LazyRow(
                    modifier = Modifier.edgeToEdge(Gutter).tipAnchor(AppTip.KIDS_MOMENTS),
                    contentPadding = PaddingValues(horizontal = Gutter),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    itemsIndexed(Filters) { index, filter ->
                        FilterChip(filter, isSelected = index == selected) { selected = index }
                    }
                }
            }

            if (shown.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "kids_empty") {
                    Text(
                        text = if (dishes.isEmpty()) tr("Les plats arrivent...", "The dishes are coming...", "Los platos están llegando...")
                        else tr("Rien ici pour le moment", "Nothing here for now", "Nada por aquí de momento"),
                        color = ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 40.dp)
                    )
                }
            }
            itemsIndexed(shown, key = { _, dish -> dish.id }) { index, dish ->
                DishCard(
                    dish = dish,
                    index = index,
                    isNight = isNight,
                    isFavorite = dish.id in favoriteIds,
                    onToggleFavorite = { repository.toggleFavorite(dish.id) },
                    onClick = { onNavigateToRecipeDetail(dish.id) },
                    modifier = Modifier.animateItem()
                )
            }
        }

        // Stays while the dishes scroll: they fade into the sky behind it.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val scrolled = if (grid.firstVisibleItemIndex > 0) 1f
                    else (grid.firstVisibleItemScrollOffset / 32.dp.toPx()).coerceIn(0f, 1f)
                    if (scrolled == 0f) return@drawBehind
                    val sky = skyAt(skies, position.value).top
                    val fade = 20.dp.toPx()
                    drawRect(sky, alpha = scrolled)
                    drawRect(
                        Brush.verticalGradient(listOf(sky, sky.copy(alpha = 0f)), startY = size.height, endY = size.height + fade),
                        topLeft = Offset(0f, size.height), size = Size(size.width, fade), alpha = scrolled
                    )
                }
                .statusBarsPadding()
                .height(HeaderHeight)
                .padding(horizontal = Gutter)
        ) {
            Surface(
                shape = CircleShape,
                color = Brand,
                modifier = Modifier
                    .size(48.dp)
                    .afroSpringClickable(pressedScale = 0.88f, haptic = AfroHapticKind.SELECTION) { onBack() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painterResource(R.drawable.ic_solar_arrow_left_linear), tr("Retour", "Back", "Volver"),
                        tint = Color.White, modifier = Modifier.size(23.dp)
                    )
                }
            }
            AutoFitButtonText(
                text = tr("Pour nos bouts de chou", "For our little ones", "Para nuestros peques"),
                color = ink, fontSize = 25.sp, fontWeight = FontWeight.Black,
                modifier = Modifier.weight(1f).padding(start = 14.dp)
            )
        }
    }
}

/** The sky at a [position] between two islands. */
private fun skyAt(skies: List<KidsSky>, position: Float): KidsSky {
    val left = floor(position).toInt().coerceIn(skies.indices)
    return mix(skies[left], skies[(left + 1).coerceAtMost(skies.lastIndex)], position - left)
}

@Composable
private fun FilterChip(filter: KidsFilter, isSelected: Boolean, onClick: () -> Unit) {
    val label = when (filter.moment) {
        null -> tr("Tout", "All", "Todo")
        KidsMoment.MEAL -> tr("Repas", "Meals", "Comidas")
        KidsMoment.SNACK -> tr("Goûters", "Snacks", "Meriendas")
        KidsMoment.DRINK -> tr("Boissons", "Drinks", "Bebidas")
    }
    Surface(
        shape = CircleShape,
        color = if (isSelected) Brand else Color.White,
        modifier = Modifier
            .semantics { role = Role.Tab; selected = isSelected }
            .afroSpringClickable(pressedScale = 0.93f, haptic = AfroHapticKind.SELECTION) { onClick() }
    ) {
        Row(
            Modifier.padding(start = 9.dp, end = 18.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Canvas(Modifier.size(34.dp)) {
                if (isSelected) drawCircle(Color.White.copy(alpha = 0.18f))
                drawFood(filter.food, center, size.minDimension * 0.76f)
            }
            Spacer(Modifier.width(8.dp))
            Text(label, color = if (isSelected) Color.White else Brand, fontSize = 16.sp, fontWeight = FontWeight.Black, maxLines = 1)
        }
    }
}

private val CardTints = listOf(Color(0xFFFFB3C4), Color(0xFF9EDFE0), Color(0xFFFFD873), Color(0xFFC6B8FA), Color(0xFFB4E3A4))

@Composable
private fun DishCard(
    dish: Recipe,
    index: Int,
    isNight: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // The colour belongs to the dish: it does not change with the filter.
    val tint = CardTints[Math.floorMod(dish.id.hashCode(), CardTints.size)]
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = if (isNight) Color(0xFF2A2850) else Color.White,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { rotationZ = if (index % 2 == 0) -1.1f else 1.1f }
            .afroSpringClickable(pressedScale = 0.95f, haptic = AfroHapticKind.CARD_PRESS) { onClick() }
    ) {
        Column(Modifier.padding(8.dp)) {
            Box(Modifier.fillMaxWidth().aspectRatio(1.06f).clip(RoundedCornerShape(26.dp)).background(tint)) {
                Canvas(Modifier.fillMaxSize()) { drawPuff(center, size.minDimension * 0.41f, Color.White) }
                AsyncImage(
                    model = dish.image,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    colorFilter = WhiterPhoto,
                    modifier = Modifier.align(Alignment.Center).fillMaxSize(0.77f).aspectRatio(1f).clip(CircleShape)
                )
                ProductLikeButton(
                    isLiked = isFavorite,
                    onClick = onToggleFavorite,
                    buttonSize = 34.dp,
                    iconSize = 18.dp,
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                )
            }
            Column(Modifier.padding(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 8.dp)) {
                Text(
                    text = dish.name,
                    color = if (isNight) Color(0xFFFFF6E3) else Color(0xFF3A0A10),
                    fontSize = 16.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.Black,
                    style = LocalTextStyle.current.copy(lineBreak = LineBreak.Heading),
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        Modifier.clip(CircleShape).background(tint.copy(alpha = if (isNight) 0.9f else 0.5f)).padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(painterResource(R.drawable.ic_solar_stopwatch_linear), null, tint = Color(0xFF3A0A10), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(dish.compactPrepTime(), color = Color(0xFF3A0A10), fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    dish.kidsMinAge?.let { age ->
                        Text(
                            text = tr("$age ans +", "Age $age+", "$age años +").let { if (age == 1) tr("1 an +", "Age 1+", "1 año +") else it },
                            color = if (isNight) Color(0xFFFFF6E3) else Color(0xFF3A0A10),
                            fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

/** The page runs under the status bar, whose icons follow the sky and not the theme. */
@Composable
private fun KidsStatusBar(isSkyDark: Boolean) {
    val view = LocalView.current
    val isDarkTheme = isAfroDarkTheme()
    val controller = remember(view) {
        (view.context as? Activity)?.window?.let { WindowCompat.getInsetsController(it, view) }
    }
    SideEffect { controller?.isAppearanceLightStatusBars = !isSkyDark }
    DisposableEffect(controller, isDarkTheme) {
        onDispose { controller?.isAppearanceLightStatusBars = !isDarkTheme }
    }
}
