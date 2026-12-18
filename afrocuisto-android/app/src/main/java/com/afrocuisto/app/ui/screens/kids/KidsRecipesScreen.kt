package com.afrocuisto.app.ui.screens.kids

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afrocuisto.app.R
import com.afrocuisto.app.data.model.Recipe
import com.afrocuisto.app.data.model.compactPrepTime
import com.afrocuisto.app.data.repository.RecipeRepository
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.components.AfroHapticKind
import com.afrocuisto.app.ui.components.ProductLikeButton
import com.afrocuisto.app.ui.components.RecipeImageOrSkeleton
import com.afrocuisto.app.ui.components.afroSpringClickable
import com.afrocuisto.app.ui.components.afroStaggeredEntrance
import com.afrocuisto.app.ui.components.rememberSmoothFlingBehavior
import com.afrocuisto.app.ui.theme.isAfroDarkTheme

private val KidsYellowPrimary = Color(0xFFFFC93C)
private val KidsYellowBgLight = Color(0xFFFFF8E1)
private val KidsYellowBgDark = Color(0xFF1C1708)
private val KidsInkLight = Color(0xFF3B2F00)
private val KidsInkDark = Color(0xFFFFF4CC)
private val KidsCardLight = Color(0xFFFFFFFF)
private val KidsCardDark = Color(0xFF2A220C)
private val KidsBorderLight = Color(0xFFFDE68A)
private val KidsBorderDark = Color(0xFF5A450A)
private val KidsChipSoftLight = Color(0xFFFEF3C7)
private val KidsChipSoftDark = Color(0xFF3E300B)

@Composable
fun KidsRecipesScreen(
    onBack: () -> Unit,
    onNavigateToRecipeDetail: (String) -> Unit,
    repository: RecipeRepository = remember { RecipeRepository() }
) {
    val isDark = isAfroDarkTheme()
    val isTablet = LocalConfiguration.current.screenWidthDp >= 600
    val columns = if (isTablet) 3 else 2

    val kidsRecipes by repository.kidsRecipes.collectAsState(initial = emptyList())
    val favoriteIds by repository.favoriteIds.collectAsState(initial = emptySet())

    val bgColor = if (isDark) KidsYellowBgDark else KidsYellowBgLight
    val inkColor = if (isDark) KidsInkDark else KidsInkLight
    val mutedInk = inkColor.copy(alpha = 0.72f)
    val cardBg = if (isDark) KidsCardDark else KidsCardLight
    val borderColor = if (isDark) KidsBorderDark else KidsBorderLight
    val chipSoftBg = if (isDark) KidsChipSoftDark else KidsChipSoftLight

    val allLabel = tr("Tous", "All", "Todos")
    var selectedCategory by remember { mutableStateOf(allLabel) }

    val categories = remember(kidsRecipes, allLabel) {
        val dynamicCats = kidsRecipes
            .map { it.category.substringBefore(" (").trim() }
            .filter { it.isNotBlank() }
            .distinct()
        listOf(allLabel) + dynamicCats
    }

    val filteredRecipes = remember(kidsRecipes, selectedCategory, allLabel) {
        if (selectedCategory == allLabel) {
            kidsRecipes
        } else {
            kidsRecipes.filter { it.category.substringBefore(" (").trim().equals(selectedCategory, ignoreCase = true) }
        }
    }

    val kidsFavoritesCount = remember(kidsRecipes, favoriteIds) {
        kidsRecipes.count { favoriteIds.contains(it.id) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            flingBehavior = rememberSmoothFlingBehavior()
        ) {
            // 1. Top Navigation Bar
            item(span = { GridItemSpan(maxLineSpan) }, key = "kids_top_bar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .size(42.dp)
                            .afroSpringClickable(pressedScale = 0.90f, haptic = AfroHapticKind.SELECTION) {
                                onBack()
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_solar_arrow_left_linear),
                                contentDescription = tr("Retour", "Back", "Volver"),
                                tint = inkColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (kidsFavoritesCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = cardBg,
                            border = BorderStroke(1.dp, borderColor)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_solar_heart_liked),
                                    contentDescription = null,
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "$kidsFavoritesCount",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = inkColor
                                )
                            }
                        }
                    }
                }
            }

            // 2. Hero Header Card
            item(span = { GridItemSpan(maxLineSpan) }, key = "kids_hero_card") {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = KidsYellowPrimary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = KidsInkLight.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = tr(
                                    "${kidsRecipes.size} recette${if (kidsRecipes.size > 1) "s" else ""}",
                                    "${kidsRecipes.size} recipe${if (kidsRecipes.size != 1) "s" else ""}",
                                    "${kidsRecipes.size} receta${if (kidsRecipes.size != 1) "s" else ""}"
                                ),
                                color = KidsInkLight,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                            )
                        }

                        Text(
                            text = tr("Coin des Petits Chefs", "Little Chefs Corner", "Rincón de Pequeños Chefs"),
                            color = KidsInkLight,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 30.sp
                        )

                        Text(
                            text = tr(
                                "Des recettes simples, colorées et sans danger à préparer en famille.",
                                "Simple, colorful, and safe recipes to cook together as a family.",
                                "Recetas sencillas, coloridas y seguras para preparar en familia."
                            ),
                            color = KidsInkLight.copy(alpha = 0.85f),
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // 3. Family Safety Tip Card
            item(span = { GridItemSpan(maxLineSpan) }, key = "kids_safety_tip") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cardBg,
                    border = BorderStroke(1.5.dp, borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(KidsYellowPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_solar_shield_check_linear),
                                contentDescription = null,
                                tint = KidsInkLight,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(
                                    "Toujours cuisiner avec un adulte",
                                    "Always cook with an adult",
                                    "Cocina siempre con un adulto"
                                ),
                                color = inkColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tr(
                                    "Couteaux, feu et four : on demande de l’aide.",
                                    "Knives, heat, and oven: always ask for help.",
                                    "Cuchillos, fuego y horno: pide ayuda."
                                ),
                                color = mutedInk,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                }
            }

            // 4. Category Filter Chips (edge-to-edge feel via negative horizontal break or full-span LazyRow)
            if (categories.size > 1) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "kids_categories") {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        flingBehavior = rememberSmoothFlingBehavior()
                    ) {
                        items(categories, key = { it }) { cat ->
                            val selected = cat == selectedCategory
                            Surface(
                                shape = CircleShape,
                                color = if (selected) KidsYellowPrimary else cardBg,
                                border = BorderStroke(
                                    1.5.dp,
                                    if (selected) KidsYellowPrimary else borderColor
                                ),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { selectedCategory = cat }
                            ) {
                                Text(
                                    text = cat,
                                    color = if (selected) KidsInkLight else inkColor,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 5. Empty State OR Kids Recipe Grid Cards
            if (filteredRecipes.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "kids_empty") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = cardBg,
                        border = BorderStroke(1.5.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(KidsYellowPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_solar_cat_cup_hot_outline),
                                    contentDescription = null,
                                    tint = KidsInkLight,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                text = tr(
                                    "Bientôt des recettes pour les petits chefs",
                                    "Kids recipes coming soon",
                                    "Pronto habrá recetas para los pequeños chefs"
                                ),
                                color = inkColor,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )
                            if (kidsRecipes.isEmpty()) {
                                Text(
                                    text = tr(
                                        "Activez « Recette dédiée aux enfants » dans l’admin pour les afficher ici.",
                                        "Enable « Kids recipe » in the admin panel to show recipes here.",
                                        "Activa « Receta para niños » en el panel admin para mostrarlas aquí."
                                    ),
                                    color = mutedInk,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(filteredRecipes, key = { _, item -> item.id }) { index, recipe ->
                    KidsRecipeCard(
                        recipe = recipe,
                        index = index,
                        isFavorite = favoriteIds.contains(recipe.id),
                        cardBg = cardBg,
                        borderColor = borderColor,
                        inkColor = inkColor,
                        chipSoftBg = chipSoftBg,
                        onToggleFavorite = { repository.toggleFavorite(recipe.id) },
                        onClick = { onNavigateToRecipeDetail(recipe.id) }
                    )
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }, key = "kids_bottom_spacer") {
                Spacer(modifier = Modifier.navigationBarsPadding())
            }
        }
    }
}

@Composable
private fun KidsRecipeCard(
    recipe: Recipe,
    index: Int,
    isFavorite: Boolean,
    cardBg: Color,
    borderColor: Color,
    inkColor: Color,
    chipSoftBg: Color,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cardBg,
        border = BorderStroke(2.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .afroStaggeredEntrance(index = index)
            .afroSpringClickable(
                pressedScale = 0.96f,
                haptic = AfroHapticKind.SELECTION
            ) { onClick() }
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(18.dp))
            ) {
                RecipeImageOrSkeleton(
                    model = recipe.image,
                    contentDescription = recipe.name,
                    contentScale = ContentScale.Crop,
                    iconSize = 28.dp,
                    modifier = Modifier.fillMaxSize()
                )
                ProductLikeButton(
                    isLiked = isFavorite,
                    onClick = onToggleFavorite,
                    buttonSize = 30.dp,
                    iconSize = 16.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = recipe.name,
                color = inkColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 19.sp,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = KidsYellowPrimary
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_solar_stopwatch_linear),
                            contentDescription = null,
                            tint = KidsInkLight,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = recipe.compactPrepTime("15 min"),
                            color = KidsInkLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                if (recipe.difficulty.isNotBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = chipSoftBg,
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Text(
                            text = recipe.difficulty,
                            color = inkColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}
