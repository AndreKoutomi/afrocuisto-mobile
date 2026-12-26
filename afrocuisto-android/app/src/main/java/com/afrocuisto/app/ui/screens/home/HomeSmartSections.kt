package com.afrocuisto.app.ui.screens.home

import androidx.compose.foundation.layout.widthIn
import com.afrocuisto.app.ui.components.rememberIsWideLayout
import com.afrocuisto.app.ui.components.rememberIsTablet
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afrocuisto.app.R
import com.afrocuisto.app.data.model.Recipe
import com.afrocuisto.app.data.repository.HomeSection
import com.afrocuisto.app.ui.components.AfroHapticKind
import com.afrocuisto.app.ui.components.ProductLikeButton
import com.afrocuisto.app.ui.components.RecipeImageOrSkeleton
import com.afrocuisto.app.ui.components.afroSpringClickable
import com.afrocuisto.app.ui.components.rememberSmoothFlingBehavior
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.theme.AfroBurgundy
import com.afrocuisto.app.ui.theme.isAfroDarkTheme
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Locale

// Section types and configuration written by the admin (see src/lib/smartSections.ts in the CMS).
internal const val SECTION_CATEGORY_CIRCLES = "category_circles"
internal const val SECTION_SMART_COLLECTIONS = "smart_collections"
internal const val SECTION_TIME_PICKER = "time_picker"
internal const val SECTION_TOP_RANKED = "top_ranked"

/** Written once by the admin when it takes over the page: the recommended layout is then ignored. */
private const val SECTION_LAYOUT_MARKER = "home_layout"
private const val SMART_CONFIG_PREFIX = "__section_config__:"

private val SMART_SECTION_TYPES = setOf(
    SECTION_CATEGORY_CIRCLES, SECTION_SMART_COLLECTIONS, SECTION_TIME_PICKER, SECTION_TOP_RANKED, SECTION_LAYOUT_MARKER
)

@Serializable
internal data class SmartSectionConfig(
    val showTitle: Boolean = true,
    /** Category or collection ids, in display order. Empty: all of them. */
    val entries: List<String> = emptyList(),
    val durations: List<Int> = listOf(15, 30, 60),
    val count: Int = 5
)

private val smartJson = Json { ignoreUnknownKeys = true; coerceInputValues = true }

internal fun HomeSection.smartConfig(): SmartSectionConfig {
    val raw = itemIds.firstOrNull { it.startsWith(SMART_CONFIG_PREFIX) } ?: return SmartSectionConfig()
    return runCatching { smartJson.decodeFromString<SmartSectionConfig>(raw.removePrefix(SMART_CONFIG_PREFIX)) }
        .getOrDefault(SmartSectionConfig())
}

/** Recipes picked by hand in the admin, or null when the section fills itself. */
internal fun HomeSection.pickedRecipes(byId: Map<String, Recipe>): List<Recipe>? =
    itemIds.mapNotNull { byId[it] }.ifEmpty { null }

/**
 * Until the admin has arranged the new sections, the page places them itself: shortcuts first, the
 * time picker after the first selection, the ranking last.
 */
internal fun withRecommendedSections(sections: List<HomeSection>): List<HomeSection> {
    if (sections.any { it.sectionType in SMART_SECTION_TYPES }) {
        return sections.filter { it.sectionType != SECTION_LAYOUT_MARKER }
    }
    if (sections.isEmpty()) return sections
    fun auto(type: String) = HomeSection(id = "auto_$type", title = "", sectionType = type)
    val selection = sections.indexOfFirst { it.sectionType == "popular_grid" || it.sectionType == "recipes" }
    val split = if (selection < 0) sections.size else selection + 1
    return listOf(auto(SECTION_CATEGORY_CIRCLES), auto(SECTION_SMART_COLLECTIONS)) +
        sections.take(split) + auto(SECTION_TIME_PICKER) + sections.drop(split) + auto(SECTION_TOP_RANKED)
}

// ---------------------------------------------------------------------------------------------
// Collections: recipes gathered by what the cook feels like, not by kind of dish
// ---------------------------------------------------------------------------------------------

internal class SmartCollection(
    val id: String,
    val label: String,
    val subtitle: String,
    @DrawableRes val iconRes: Int,
    val matches: (Recipe) -> Boolean
)

/** "1h30" -> 90, "24h" -> 1440, "20 min" -> 20. */
internal fun minutesOf(text: String): Int? {
    val hours = Regex("(\\d+)\\s*h").find(text.lowercase(Locale.FRENCH))
    if (hours != null) {
        val rest = Regex("h\\s*(\\d+)").find(text.lowercase(Locale.FRENCH))?.groupValues?.get(1)?.toIntOrNull() ?: 0
        return hours.groupValues[1].toInt() * 60 + rest
    }
    return Regex("\\d+").find(text)?.value?.toIntOrNull()
}

internal val SMART_COLLECTIONS = listOf(
    SmartCollection("smart_quick", "Vite prêt", "Vingt minutes de préparation, pas plus", R.drawable.ic_solar_stopwatch_linear) {
        (minutesOf(it.prepTime) ?: Int.MAX_VALUE) <= 20
    },
    SmartCollection("smart_easy", "Sans stress", "Des recettes faciles, réussies du premier coup", R.drawable.ic_solar_check_circle_linear) {
        it.difficulty.contains("facile", ignoreCase = true)
    },
    SmartCollection("smart_few", "Peu d'ingrédients", "Sept ingrédients au maximum", R.drawable.ic_solar_bag_linear) {
        it.ingredients.size in 1..7
    },
    SmartCollection("smart_top", "Les mieux notés", "Les plats préférés de la communauté", R.drawable.ic_solar_star_linear) {
        it.ratingCount > 0 && it.rating >= 4.5
    },
    SmartCollection("smart_slow", "Longs mijotés", "Des plats qui prennent leur temps", R.drawable.ic_solar_cat_ladle_outline) {
        (minutesOf(it.cookTime) ?: 0) >= 45
    },
    SmartCollection("smart_video", "En vidéo", "À suivre geste par geste", R.drawable.ic_solar_videocamera_record_linear) {
        !it.videoUrl.isNullOrBlank()
    }
)

internal fun findSmartCollection(id: String): SmartCollection? = SMART_COLLECTIONS.firstOrNull { it.id == id }

private fun <T> pick(all: List<T>, order: List<String>, id: (T) -> String): List<T> =
    if (order.isEmpty()) all else order.mapNotNull { wanted -> all.firstOrNull { id(it) == wanted } }

/** One photo per entry, avoiding the same dish twice in a row of shortcuts. */
private fun <T> withPhoto(entries: List<T>, matches: (T) -> List<Recipe>): List<Triple<T, Recipe, Int>> {
    val used = mutableSetOf<String>()
    return entries.mapNotNull { entry ->
        val found = matches(entry)
        val dish = found.firstOrNull { it.image.isNotBlank() && it.id !in used }
            ?: found.firstOrNull { it.image.isNotBlank() } ?: return@mapNotNull null
        used += dish.id
        Triple(entry, dish, found.size)
    }
}

// ---------------------------------------------------------------------------------------------
// Sections
// ---------------------------------------------------------------------------------------------

/** Each category is shown by one of its own dishes. */
@Composable
internal fun HomeCategoryCircles(
    title: String,
    config: SmartSectionConfig,
    recipes: List<Recipe>,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val entries = remember(recipes, config) {
        withPhoto(pick(buildAllCategories(recipes), config.entries) { it.id }) { category ->
            recipesIllustrating(category.id, recipes)
        }
    }
    if (entries.isEmpty()) return

    val isTablet = rememberIsTablet()
    Column(modifier.fillMaxWidth()) {
        if (config.showTitle && title.isNotBlank()) {
            HomeSectionHeader(title = title, onSeeAll = null)
            Spacer(Modifier.height(14.dp))
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = HomeGutter),
            horizontalArrangement = Arrangement.spacedBy(if (isTablet) 18.dp else 16.dp),
            flingBehavior = rememberSmoothFlingBehavior()
        ) {
            items(entries, key = { it.first.id }, contentType = { "category" }) { (category, dish, _) ->
                Column(
                    modifier = Modifier
                        .width(if (isTablet) 104.dp else 76.dp)
                        .afroSpringClickable(pressedScale = 0.92f, haptic = AfroHapticKind.NONE) { onOpen(category.id) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    RecipeImageOrSkeleton(
                        model = dish.image,
                        contentDescription = null,
                        iconSize = 22.dp,
                        modifier = Modifier
                            .size(if (isTablet) 96.dp else 74.dp)
                            .clip(CircleShape)
                            .border(1.dp, homeHairline(), CircleShape)
                    )
                    Text(
                        text = category.label,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }
    }
}

/** Two columns of shortcuts: a photo, what it is, how many recipes are behind it. */
@Composable
internal fun HomeSmartCollections(
    title: String,
    config: SmartSectionConfig,
    recipes: List<Recipe>,
    columns: Int,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val entries = remember(recipes, config) {
        withPhoto(pick(SMART_COLLECTIONS, config.entries) { it.id }) { c -> recipes.filter(c.matches) }
    }
    if (entries.isEmpty()) return
    val scheme = MaterialTheme.colorScheme

    Column(modifier.fillMaxWidth()) {
        if (config.showTitle) {
            HomeSectionHeader(
                title = title.ifBlank { tr("De quoi avez-vous envie ?", "What do you feel like?", "¿Qué te apetece?") },
                onSeeAll = null
            )
            Spacer(Modifier.height(12.dp))
        }
        Column(
            modifier = Modifier.padding(horizontal = HomeGutter),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Three wider cards rather than a last row with holes in it.
            val perRow = if (columns == 4 && entries.size % 4 != 0 && entries.size % 3 == 0) 3 else columns
            entries.chunked(perRow).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { (collection, dish, count) ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = scheme.surface,
                            border = BorderStroke(1.dp, homeHairline()),
                            modifier = Modifier
                                .weight(1f)
                                .afroSpringClickable(pressedScale = 0.96f, haptic = AfroHapticKind.NONE) { onOpen(collection.id) }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(66.dp)) {
                                RecipeImageOrSkeleton(
                                    model = dish.image,
                                    contentDescription = null,
                                    iconSize = 18.dp,
                                    modifier = Modifier
                                        .padding(start = 7.dp)
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                                Column(Modifier.padding(start = 10.dp, end = 8.dp)) {
                                    Text(
                                        text = collection.label,
                                        fontSize = 14.sp,
                                        lineHeight = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$count " + if (count > 1) tr("recettes", "recipes", "recetas")
                                        else tr("recette", "recipe", "receta"),
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        color = scheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** A row of the usual recipe cards. */
@Composable
internal fun HomeRecipeRow(
    recipes: List<Recipe>,
    favoriteIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onRecipeClick: (String) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = HomeGutter),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        flingBehavior = rememberSmoothFlingBehavior()
    ) {
        items(recipes, key = { it.id }, contentType = { "recipe" }) { recipe ->
            Box(Modifier.width(if (rememberIsTablet()) 208.dp else 184.dp)) {
                SunRecipeCard(
                    recipe = recipe,
                    isFavorite = recipe.id in favoriteIds,
                    onToggleFavorite = { onToggleFavorite(recipe.id) },
                    onClick = { onRecipeClick(recipe.id) }
                )
            }
        }
    }
}

/** "How long do you have?": one tap on a duration, and the dishes that fit in it. */
@Composable
internal fun HomeTimePicker(
    title: String,
    config: SmartSectionConfig,
    recipes: List<Recipe>,
    favoriteIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onRecipeClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val slots = remember(recipes, config) {
        val timed = recipes.mapNotNull { r -> minutesOf(r.prepTime)?.let { it to r } }.sortedByDescending { it.first }
        var shown = 0
        config.durations.filter { it > 0 }.distinct().sorted().mapNotNull { limit ->
            val fits = timed.filter { it.first <= limit }.map { it.second }
            // A longer duration that brings nothing new would be a button without effect.
            if (fits.size > shown) (limit to fits.take(10)).also { shown = fits.size } else null
        }
    }
    if (slots.isEmpty()) return
    val isTablet = rememberIsTablet()
    var chosen by rememberSaveable { mutableStateOf(0) }
    val current = slots.firstOrNull { it.first == chosen } ?: slots[slots.size / 2]

    Column(modifier.fillMaxWidth()) {
        if (config.showTitle) {
            HomeSectionHeader(
                title = title.ifBlank { tr("Combien de temps avez-vous ?", "How long do you have?", "¿Cuánto tiempo tienes?") },
                onSeeAll = null
            )
            Spacer(Modifier.height(12.dp))
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = HomeGutter),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Stretched over a tablet, three short choices would look like empty bars.
            slots.forEach { (limit, _) ->
                HomeChoiceChip(
                    label = if (limit % 60 == 0) "${limit / 60} h" else if (limit > 60) "${limit / 60} h ${limit % 60}" else "$limit min",
                    selected = limit == current.first,
                    onClick = { chosen = limit },
                    modifier = if (isTablet) Modifier.widthIn(min = 120.dp) else Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        AnimatedContent(
            targetState = current.first,
            transitionSpec = {
                val side = if (targetState > initialState) 1 else -1
                (fadeIn(tween(260, delayMillis = 60)) + slideInHorizontally(tween(320)) { side * it / 10 }) togetherWith
                    fadeOut(tween(120))
            },
            label = "timePicker"
        ) { limit ->
            slots.firstOrNull { it.first == limit }?.let {
                HomeRecipeRow(it.second, favoriteIds, onToggleFavorite, onRecipeClick)
            }
        }
    }
}

@Composable
internal fun HomeChoiceChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val isDark = isAfroDarkTheme()
    val fill by animateColorAsState(
        when {
            !selected -> scheme.surface
            isDark -> Color.White
            else -> AfroBurgundy
        }, tween(200), label = "chipFill"
    )
    val ink by animateColorAsState(
        when {
            !selected -> scheme.onSurface
            isDark -> Color(0xFF16131A)
            else -> Color.White
        }, tween(200), label = "chipInk"
    )
    Box(
        modifier = modifier
            .height(42.dp)
            .afroSpringClickable(pressedScale = 0.94f, haptic = AfroHapticKind.SELECTION, onClick = onClick)
            .clip(CircleShape)
            .background(fill)
            .border(1.dp, if (selected) Color.Transparent else homeHairline(), CircleShape)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = ink, maxLines = 1)
    }
}

/** Ranking: hand-picked order from the admin, or the best rated dishes. */
@Composable
internal fun HomeTopRanked(
    title: String,
    config: SmartSectionConfig,
    picked: List<Recipe>?,
    recipes: List<Recipe>,
    favoriteIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onRecipeClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ranked = remember(picked, recipes, config) {
        (picked ?: recipes.sortedByDescending { it.rating }).take(config.count.coerceIn(3, 10))
    }
    if (ranked.isEmpty()) return
    val scheme = MaterialTheme.colorScheme

    Column(modifier.fillMaxWidth()) {
        if (config.showTitle) {
            HomeSectionHeader(
                title = title.ifBlank { "Top ${ranked.size} " + tr("du moment", "right now", "del momento") },
                onSeeAll = null
            )
            Spacer(Modifier.height(12.dp))
        }
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = scheme.surface,
            border = BorderStroke(1.dp, homeHairline()),
            modifier = Modifier.fillMaxWidth().padding(horizontal = HomeGutter)
        ) {
            val rankedColumn: @Composable (List<IndexedValue<Recipe>>, Modifier) -> Unit = { entries, columnModifier ->
            Column(columnModifier.padding(vertical = 6.dp)) {
                entries.forEachIndexed { position, (index, recipe) ->
                    if (position > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 122.dp, end = 16.dp),
                            thickness = 1.dp, color = homeHairline()
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .afroSpringClickable(pressedScale = 0.98f, haptic = AfroHapticKind.NONE) { onRecipeClick(recipe.id) }
                            .padding(start = 8.dp, end = 14.dp, top = 9.dp, bottom = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${index + 1}",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.8).sp,
                            textAlign = TextAlign.Center,
                            color = scheme.onSurface.copy(alpha = if (index < 3) 1f else 0.42f),
                            maxLines = 1,
                            modifier = Modifier.width(38.dp)
                        )
                        RecipeImageOrSkeleton(
                            model = recipe.image,
                            contentDescription = null,
                            iconSize = 20.dp,
                            modifier = Modifier.size(62.dp).clip(RoundedCornerShape(16.dp))
                        )
                        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                            Text(
                                text = recipe.name,
                                fontSize = 15.sp,
                                lineHeight = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(5.dp))
                            HomeRecipeFacts(recipe = recipe, color = scheme.onSurfaceVariant)
                        }
                        ProductLikeButton(
                            isLiked = recipe.id in favoriteIds,
                            onClick = { onToggleFavorite(recipe.id) },
                            buttonSize = 32.dp,
                            iconSize = 18.dp
                        )
                    }
                }
            }
            }
            val entries = ranked.withIndex().toList()
            if (rememberIsWideLayout()) {
                val half = (entries.size + 1) / 2
                Row(Modifier.fillMaxWidth()) {
                    rankedColumn(entries.take(half), Modifier.weight(1f))
                    rankedColumn(entries.drop(half), Modifier.weight(1f))
                }
            } else {
                rankedColumn(entries, Modifier)
            }
        }
    }
}
