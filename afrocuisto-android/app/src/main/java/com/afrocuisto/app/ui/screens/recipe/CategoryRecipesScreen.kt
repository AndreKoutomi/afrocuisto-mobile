package com.afrocuisto.app.ui.screens.recipe

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afrocuisto.app.R
import com.afrocuisto.app.data.repository.RecipeRepository
import com.afrocuisto.app.ui.components.edgeToEdge
import com.afrocuisto.app.ui.components.AfroHapticKind
import com.afrocuisto.app.ui.components.AfroPullToRefreshBox
import com.afrocuisto.app.ui.components.EditorialSearchButton
import com.afrocuisto.app.ui.components.EditorialSearchReveal
import com.afrocuisto.app.ui.components.RecipeImageOrSkeleton
import com.afrocuisto.app.ui.components.adaptiveGridColumns
import com.afrocuisto.app.ui.components.afroSpringClickable
import com.afrocuisto.app.ui.components.afroStaggeredEntrance
import com.afrocuisto.app.ui.components.rememberAfroWindowWidthClass
import com.afrocuisto.app.ui.components.rememberSmoothFlingBehavior
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.screens.home.HOME_CATEGORIES
import com.afrocuisto.app.ui.screens.home.HomeChoiceChip
import com.afrocuisto.app.ui.screens.home.HomeGutter
import com.afrocuisto.app.ui.screens.home.SMART_COLLECTIONS
import com.afrocuisto.app.ui.screens.home.SunRecipeCard
import com.afrocuisto.app.ui.screens.home.categoryMatchesRecipe
import com.afrocuisto.app.ui.screens.home.findCategorySpec
import com.afrocuisto.app.ui.screens.home.homeHairline
import com.afrocuisto.app.ui.screens.home.recipesIllustrating
import com.afrocuisto.app.ui.theme.isAfroDarkTheme

/** Category or collection, laid out like the home page: large title in the light of the category. */
@Composable
fun CategoryRecipesScreen(
    categoryId: String,
    onBack: () -> Unit,
    onNavigateToRecipeDetail: (String) -> Unit,
    repository: RecipeRepository = remember { RecipeRepository() }
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = isAfroDarkTheme()
    val recipes by repository.recipes.collectAsState(initial = emptyList())
    val favoriteIds by repository.favoriteIds.collectAsState(initial = emptySet())
    val category = remember(categoryId) { findCategorySpec(categoryId) ?: HOME_CATEGORIES.first() }

    var query by remember { mutableStateOf("") }
    var searchOpen by remember { mutableStateOf(false) }
    var filterId by remember(categoryId) { mutableStateOf<String?>(null) }

    val all = remember(recipes, category.id) { recipes.filter { categoryMatchesRecipe(category.id, it) } }
    // Only the filters that really narrow this list down.
    val filters = remember(all, category.id) {
        SMART_COLLECTIONS.filter { c -> c.id != category.id && all.count(c.matches) in 1 until all.size }
    }
    val shown = remember(all, query, filterId) {
        val q = query.trim()
        val filter = filters.firstOrNull { it.id == filterId }
        all.filter { recipe ->
            (filter == null || filter.matches(recipe)) && (
                q.isBlank() || recipe.name.contains(q, ignoreCase = true) ||
                    recipe.region.contains(q, ignoreCase = true) ||
                    recipe.ingredients.any { it.name.contains(q, ignoreCase = true) }
                )
        }
    }
    val cover = remember(all, category.id) {
        recipesIllustrating(category.id, all).firstOrNull { it.image.isNotBlank() }
    }

    val gridState = rememberLazyGridState()
    val titleHidden by remember {
        derivedStateOf { gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 190 }
    }
    val barTitle = animateFloatAsState(if (titleHidden) 1f else 0f, tween(200), label = "categoryBarTitle")
    val hairline = homeHairline()
    val tint = category.gradientStart

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .drawBehind {
                // The light of the category stays at the top and fades as the list scrolls under it.
                val away = if (gridState.firstVisibleItemIndex > 0) 1f
                else (gridState.firstVisibleItemScrollOffset / 420f).coerceIn(0f, 1f)
                val height = 330.dp.toPx()
                val peak = (if (isDark) 0.30f else 0.20f) * (1f - away)
                if (peak > 0f) {
                    drawRect(
                        Brush.verticalGradient(
                            0f to tint.copy(alpha = 0f), 0.35f to tint.copy(alpha = peak),
                            1f to tint.copy(alpha = 0f), endY = height
                        ),
                        size = size.copy(height = height)
                    )
                }
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawLine(
                        hairline.copy(alpha = hairline.alpha * barTitle.value),
                        Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()
                    )
                }
                .padding(horizontal = HomeGutter, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .afroSpringClickable(pressedScale = 0.88f, haptic = AfroHapticKind.NONE, onClick = onBack)
                    .clip(CircleShape)
                    .background(scheme.surface)
                    .border(1.dp, hairline, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_solar_alt_arrow_left_linear),
                    contentDescription = tr("Retour", "Back", "Volver"),
                    tint = scheme.onSurface,
                    modifier = Modifier.size(21.dp)
                )
            }
            Text(
                text = category.label,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onBackground,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp)
                    .graphicsLayer {
                        alpha = barTitle.value
                        translationY = (1f - barTitle.value) * 8.dp.toPx()
                    }
            )
            EditorialSearchButton(
                open = searchOpen,
                onToggle = { searchOpen = !searchOpen; if (!searchOpen) query = "" },
                container = scheme.surface,
                modifier = Modifier.border(1.dp, hairline, CircleShape)
            )
        }

        EditorialSearchReveal(
            open = searchOpen,
            value = query,
            onValueChange = { query = it },
            onClose = { searchOpen = false },
            placeholder = tr("Rechercher dans ", "Search in ", "Buscar en ") + category.label,
            topSpacing = 2.dp,
            bottomSpacing = 10.dp,
            modifier = Modifier.padding(horizontal = HomeGutter)
        )

        AfroPullToRefreshBox(
            onRefresh = { repository.refreshFromSupabase() },
            modifier = Modifier.fillMaxWidth().weight(1f)
        ) {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(adaptiveGridColumns(rememberAfroWindowWidthClass())),
                contentPadding = PaddingValues(
                    start = HomeGutter, end = HomeGutter,
                    bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                flingBehavior = rememberSmoothFlingBehavior(),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "title", span = { GridItemSpan(maxLineSpan) }, contentType = "title") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f).padding(end = 16.dp)) {
                            Text(
                                text = "${all.size} " + if (all.size > 1) tr("recettes", "recipes", "recetas")
                                else tr("recette", "recipe", "receta"),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurfaceVariant
                            )
                            Text(
                                text = category.label,
                                fontSize = 32.sp,
                                lineHeight = 38.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.8).sp,
                                color = scheme.onBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = category.subtitle,
                                fontSize = 14.sp,
                                lineHeight = 19.sp,
                                color = scheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (cover != null) {
                            RecipeImageOrSkeleton(
                                model = cover.image,
                                contentDescription = null,
                                iconSize = 28.dp,
                                modifier = Modifier
                                    .size(104.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, hairline, CircleShape)
                            )
                        }
                    }
                }

                if (filters.isNotEmpty()) {
                    item(key = "filters", span = { GridItemSpan(maxLineSpan) }, contentType = "filters") {
                        Row(
                            modifier = Modifier
                                .edgeToEdge(HomeGutter)
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = HomeGutter),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HomeChoiceChip(tr("Tout", "All", "Todo"), filterId == null, { filterId = null })
                            filters.forEach { filter ->
                                HomeChoiceChip(
                                    label = filter.label,
                                    selected = filterId == filter.id,
                                    onClick = { filterId = if (filterId == filter.id) null else filter.id }
                                )
                            }
                        }
                    }
                }

                if (shown.isEmpty()) {
                    item(key = "empty", span = { GridItemSpan(maxLineSpan) }, contentType = "empty") {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 56.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                painterResource(category.iconRes), null,
                                tint = scheme.onSurfaceVariant, modifier = Modifier.size(38.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = tr("Aucun plat trouvé", "No dish found", "Ningún plato"),
                                fontSize = 17.sp, fontWeight = FontWeight.Bold, color = scheme.onBackground
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (all.isEmpty()) tr(
                                    "Cette catégorie sera bientôt enrichie.",
                                    "New dishes are coming soon.", "Pronto habrá nuevos platos."
                                ) else tr(
                                    "Essayez un autre mot ou retirez le filtre.",
                                    "Try another word or remove the filter.", "Prueba otra palabra o quita el filtro."
                                ),
                                fontSize = 14.sp, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                itemsIndexed(shown, key = { _, r -> r.id }, contentType = { _, _ -> "recipe" }) { index, recipe ->
                    Box(
                        Modifier
                            .animateItem(
                                fadeInSpec = tween(220),
                                placementSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
                                fadeOutSpec = tween(140)
                            )
                            .afroStaggeredEntrance(index = index, triggerKey = category.id)
                    ) {
                        SunRecipeCard(
                            recipe = recipe,
                            isFavorite = recipe.id in favoriteIds,
                            onToggleFavorite = { repository.toggleFavorite(recipe.id) },
                            onClick = { onNavigateToRecipeDetail(recipe.id) }
                        )
                    }
                }
            }
        }
    }
}
