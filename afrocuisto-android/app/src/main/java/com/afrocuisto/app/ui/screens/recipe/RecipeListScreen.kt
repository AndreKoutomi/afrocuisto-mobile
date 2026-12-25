package com.afrocuisto.app.ui.screens.recipe

import com.afrocuisto.app.ui.tips.AppTip
import com.afrocuisto.app.ui.tips.tipAnchor
import com.afrocuisto.app.ui.components.EditorialSearchButton
import com.afrocuisto.app.ui.components.EditorialSearchReveal
import com.afrocuisto.app.ui.theme.LikeRed
import androidx.compose.ui.graphics.luminance
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed as lazyRowItemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afrocuisto.app.R
import com.afrocuisto.app.data.repository.RecipeRepository
import com.afrocuisto.app.ui.components.AfroPullToRefreshBox
import com.afrocuisto.app.ui.components.EditorialPageHeader
import com.afrocuisto.app.ui.components.adaptiveGridColumns
import com.afrocuisto.app.ui.components.afroStaggeredEntrance
import com.afrocuisto.app.ui.components.rememberAfroHaptics
import com.afrocuisto.app.ui.components.rememberAfroWindowWidthClass
import com.afrocuisto.app.ui.components.rememberSmoothFlingBehavior
import com.afrocuisto.app.ui.i18n.LocalAppLanguage
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.i18n.translateCategory
import com.afrocuisto.app.ui.screens.home.DishCategorySpec
import com.afrocuisto.app.ui.screens.home.SunRecipeCard
import com.afrocuisto.app.ui.screens.home.buildAllCategories
import com.afrocuisto.app.ui.screens.home.categoryMatchesRecipe
import com.afrocuisto.app.ui.theme.AfroBurgundy
import com.afrocuisto.app.ui.theme.AfroOrange
import com.afrocuisto.app.ui.theme.isAfroDarkTheme

private const val ALL_CATEGORIES_ID = "__all__"

@Composable
fun RecipeListScreen(
    onNavigateToRecipeDetail: (String) -> Unit,
    onOpenMealPlanner: () -> Unit = {},
    repository: RecipeRepository = remember { RecipeRepository() }
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = isAfroDarkTheme()
    val haptics = rememberAfroHaptics()
    val recipes by repository.recipes.collectAsState(initial = emptyList())
    val homeSections by repository.homeSections.collectAsState(initial = emptyList())
    val favoriteIds by repository.favoriteIds.collectAsState(initial = emptySet())

    val categories = remember(recipes, homeSections) {
        val all = buildAllCategories(recipes, homeSections)
        if (recipes.isEmpty()) all else all.filter { cat ->
            recipes.any { recipe -> categoryMatchesRecipe(cat.id, recipe) }
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    var searchOpen by remember { mutableStateOf(false) }
    var selectedCategoryId by remember { mutableStateOf(ALL_CATEGORIES_ID) }

    val filteredRecipes = remember(recipes, searchQuery, selectedCategoryId) {
        recipes.filter { recipe ->
            val q = searchQuery.trim()
            val matchesQuery = q.isBlank() ||
                recipe.name.contains(q, ignoreCase = true) ||
                recipe.region.contains(q, ignoreCase = true) ||
                recipe.category.contains(q, ignoreCase = true) ||
                recipe.ingredients.any { it.name.contains(q, ignoreCase = true) }

            val matchesCategory = selectedCategoryId == ALL_CATEGORIES_ID ||
                categoryMatchesRecipe(selectedCategoryId, recipe)

            matchesQuery && matchesCategory
        }
    }

    val canvasBg = if (isDark) colorScheme.background else Color(0xFFF8F9FA)
    val titleColor = if (isDark) colorScheme.onBackground else Color(0xFF1E1E2D)
    val placeholderColor = if (isDark) colorScheme.onSurfaceVariant else Color(0xFF94A3B8)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg)
    ) {
        EditorialPageHeader(
            title = tr("Toutes les recettes", "All Recipes", "Todas las recetas"),
            trailingAction = {
                EditorialSearchButton(open = searchOpen, onToggle = { searchOpen = !searchOpen; if (!searchOpen) searchQuery = "" })
                Spacer(Modifier.width(8.dp))
                Surface(
                    onClick = {
                        haptics.navigationTap()
                        onOpenMealPlanner()
                    },
                    shape = CircleShape,
                    color = AfroBurgundy,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier.size(42.dp).tipAnchor(AppTip.RECIPES_PLANNER)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_solar_calendar_linear),
                            contentDescription = tr("Planning des repas", "Meal Planner", "Planificador"),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        ) {
            EditorialSearchReveal(
                open = searchOpen,
                value = searchQuery,
                onValueChange = { searchQuery = it },
                onClose = { searchOpen = false },
                placeholder = tr("Plat, pays ou ingrédient...", "Dish, country or ingredient...", "Plato, país o ingrediente...")
            )
        }

        RecipeCategoryFilterBar(
            categories = categories,
            selectedCategoryId = selectedCategoryId,
            isDark = isDark,
            onSelectCategory = { catId ->
                if (catId != selectedCategoryId) {
                    haptics.selectionTick()
                    selectedCategoryId = catId
                }
            }
        )

        AfroPullToRefreshBox(
            onRefresh = { repository.refreshFromSupabase() },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
        if (filteredRecipes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 120.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = tr("Aucune recette trouvée", "No recipes found", "No se encontraron recetas"),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = tr("Essayez un autre plat, pays ou ingrédient", "Try another dish, country or ingredient", "Prueba otro plato, país o ingrediente"),
                        fontSize = 13.sp,
                        color = placeholderColor
                    )
                }
            }
        } else {
            val gridColumns = adaptiveGridColumns(rememberAfroWindowWidthClass())
            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                flingBehavior = rememberSmoothFlingBehavior(),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(
                    items = filteredRecipes,
                    key = { _, recipe -> recipe.id },
                    contentType = { _, _ -> "recipe_card" }
                ) { index, recipe ->
                    Box(
                        modifier = Modifier
                            .animateItem(
                                fadeInSpec = tween(220),
                                placementSpec = spring(
                                    dampingRatio = 0.78f,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                fadeOutSpec = tween(160)
                            )
                            .afroStaggeredEntrance(index = index, triggerKey = selectedCategoryId)
                    ) {
                        SunRecipeCard(
                            recipe = recipe,
                            isFavorite = favoriteIds.contains(recipe.id),
                            onToggleFavorite = { repository.toggleFavorite(recipe.id) },
                            onClick = { onNavigateToRecipeDetail(recipe.id) }
                        )
                    }
                }
            }
        }
        }
    }
}

private data class CategoryFilterPillItem(
    val id: String,
    val label: String,
    @DrawableRes val iconRes: Int,
    val accentColor: Color
)

@Composable
private fun RecipeCategoryFilterBar(
    categories: List<DishCategorySpec>,
    selectedCategoryId: String,
    isDark: Boolean,
    onSelectCategory: (String) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val lang = LocalAppLanguage.current
    val allLabel = tr("Tout", "All", "Todo")
    val pills = remember(categories, allLabel, isDark, lang) {
        buildList {
            add(
                CategoryFilterPillItem(
                    id = ALL_CATEGORIES_ID,
                    label = allLabel,
                    iconRes = R.drawable.ic_solar_recipes_linear,
                    accentColor = if (isDark) colorScheme.onSurfaceVariant else Color(0xFF64748B)
                )
            )
            categories.forEach { cat ->
                add(
                    CategoryFilterPillItem(
                        id = cat.id,
                        label = translateCategory(cat.label, lang),
                        iconRes = cat.iconRes,
                        accentColor = if (isDark) cat.gradientStart else cat.gradientEnd
                    )
                )
            }
        }
    }

    val listState = rememberLazyListState()
    val selectedIndex = pills.indexOfFirst { it.id == selectedCategoryId }.coerceAtLeast(0)
    LaunchedEffect(selectedIndex) {
        listState.animateScrollToItem(index = (selectedIndex - 1).coerceAtLeast(0))
    }

    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
    ) {
        lazyRowItemsIndexed(
            items = pills,
            key = { _, item -> item.id }
        ) { _, item ->
            CategoryFilterPill(
                item = item,
                selected = item.id == selectedCategoryId,
                isDark = isDark,
                onClick = { onSelectCategory(item.id) }
            )
        }
    }
}

@Composable
private fun CategoryFilterPill(
    item: CategoryFilterPillItem,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "categoryPillScale"
    )

    val containerColor by animateColorAsState(
        targetValue = when {
            selected -> AfroOrange
            isDark -> colorScheme.surface
            else -> Color.White
        },
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "categoryPillBg"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            selected -> Color.White
            isDark -> colorScheme.onSurface
            else -> Color(0xFF334155)
        },
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "categoryPillText"
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            selected -> Color.White
            isDark && item.accentColor.luminance() < 0.18f -> LikeRed
            else -> item.accentColor
        },
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "categoryPillIcon"
    )
    val borderStroke = if (selected) {
        null
    } else {
        BorderStroke(
            width = 1.dp,
            color = if (isDark) colorScheme.outline.copy(alpha = 0.45f) else Color(0xFFE2E8F0)
        )
    }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = borderStroke,
        shadowElevation = if (selected) 3.dp else 0.dp,
        modifier = Modifier
            .height(38.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                painter = painterResource(id = item.iconRes),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = item.label,
                color = contentColor,
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
