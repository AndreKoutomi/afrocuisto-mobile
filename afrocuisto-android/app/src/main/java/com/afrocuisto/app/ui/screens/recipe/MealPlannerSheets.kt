@file:OptIn(ExperimentalMaterial3Api::class)

package com.afrocuisto.app.ui.screens.recipe

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.afrocuisto.app.data.repository.MAX_PLANNED_SERVINGS
import com.afrocuisto.app.data.repository.MealPlan
import com.afrocuisto.app.data.repository.PlannedMealEntry
import com.afrocuisto.app.data.shopping.productsToBuy
import com.afrocuisto.app.ui.components.AfroSheet
import com.afrocuisto.app.ui.components.AutoFitButtonText
import com.afrocuisto.app.ui.components.EditorialSearchButton
import com.afrocuisto.app.ui.components.EditorialSearchReveal
import com.afrocuisto.app.ui.components.RecipeImageOrSkeleton
import com.afrocuisto.app.ui.components.afroSpringClickable
import com.afrocuisto.app.ui.i18n.LocalAppLanguage
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.i18n.translateCategory
import com.afrocuisto.app.ui.screens.home.buildAllCategories
import com.afrocuisto.app.ui.screens.home.categoryMatchesRecipe
import com.afrocuisto.app.ui.theme.AfroBurgundy
import com.afrocuisto.app.ui.theme.afroScrim
import com.afrocuisto.app.ui.theme.nexaTitleEmphasis
import java.time.LocalDate
import java.time.format.TextStyle
import kotlinx.coroutines.launch

private const val FILTER_ALL = "__all__"
private const val FILTER_FAVORITES = "__favorites__"

@Composable
private fun PlannerSheet(
    colors: PlannerColors,
    onDismiss: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    content: @Composable ColumnScope.() -> Unit
) {
    AfroSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = colors.card,
        contentColor = colors.title,
        scrimColor = afroScrim()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 14.dp),
            content = content
        )
    }
}

@Composable
private fun SheetTitle(title: String, subtitle: String, colors: PlannerColors, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            text = title,
            fontSize = 19.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            color = colors.title,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.nexaTitleEmphasis()
        )
        Text(text = subtitle, fontSize = 13.sp, lineHeight = 18.sp, color = colors.muted)
    }
}

@Composable
private fun PlannerChip(label: String, active: Boolean, colors: PlannerColors, onClick: () -> Unit) {
    val background by animateColorAsState(if (active) AfroBurgundy else colors.subtle, tween(180), label = "plannerChipBg")
    Surface(shape = CircleShape, color = background, modifier = Modifier.afroSpringClickable(onClick = onClick)) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) Color.White else colors.title,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun SlotChips(selected: MealSlot, colors: PlannerColors, onSelect: (MealSlot) -> Unit) {
    val lang = LocalAppLanguage.current
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(MealSlot.entries) { slot ->
            PlannerChip(slot.label(lang), slot == selected, colors) { onSelect(slot) }
        }
    }
}

@Composable
private fun PrimarySheetButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = AfroBurgundy, contentColor = Color.White),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .height(52.dp)
    ) {
        AutoFitButtonText(text = text, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1)
    }
}

// region Add dishes

@Composable
internal fun AddMealSheet(
    recipes: List<Recipe>,
    favoriteIds: Set<String>,
    dayLabel: String,
    dayMeals: List<PlannedMealEntry>,
    initialSlot: MealSlot,
    colors: PlannerColors,
    onDismiss: () -> Unit,
    onToggle: (Recipe, MealSlot) -> Unit
) {
    val lang = LocalAppLanguage.current
    var slot by remember { mutableStateOf(initialSlot) }
    var query by remember { mutableStateOf("") }
    var searchOpen by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf(FILTER_ALL) }

    val plannedIds = remember(dayMeals, slot) {
        dayMeals.filter { MealSlot.of(it.mealSlot) == slot }.map { it.recipeId }.toSet()
    }
    val hasFavorites = remember(recipes, favoriteIds) { recipes.any { it.id in favoriteIds } }
    val categories = remember(recipes) {
        buildAllCategories(recipes, emptyList()).filter { cat -> recipes.any { categoryMatchesRecipe(cat.id, it) } }
    }
    val shown = remember(recipes, query, filter, favoriteIds) {
        val q = query.trim()
        recipes.filter { recipe ->
            val inFilter = when (filter) {
                FILTER_ALL -> true
                FILTER_FAVORITES -> recipe.id in favoriteIds
                else -> categoryMatchesRecipe(filter, recipe)
            }
            inFilter && (
                q.isBlank() ||
                    recipe.name.contains(q, ignoreCase = true) ||
                    recipe.category.contains(q, ignoreCase = true) ||
                    recipe.region.contains(q, ignoreCase = true) ||
                    recipe.ingredients.any { it.name.contains(q, ignoreCase = true) }
                )
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }

    PlannerSheet(colors, onDismiss, sheetState) {
        Column(
            modifier = Modifier.heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.8f).dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 20.dp)) {
                SheetTitle(
                    title = tr("Que cuisinez-vous ?", "What are you cooking?", "¿Qué vas a cocinar?"),
                    subtitle = dayLabel,
                    colors = colors,
                    modifier = Modifier.weight(1f)
                )
                EditorialSearchButton(
                    open = searchOpen,
                    onToggle = {
                        searchOpen = !searchOpen
                        if (!searchOpen) query = ""
                    }
                )
            }

            Box(Modifier.padding(horizontal = 20.dp)) {
                EditorialSearchReveal(
                    open = searchOpen,
                    onClose = { searchOpen = false },
                    topSpacing = 0.dp,
                    value = query,
                    onValueChange = { query = it },
                    placeholder = tr("Plat, pays ou ingrédient…", "Dish, country or ingredient…", "Plato, país o ingrediente…")
                )
            }

            SlotChips(slot, colors) { slot = it }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item { FilterTab(tr("Tout", "All", "Todo"), filter == FILTER_ALL, colors) { filter = FILTER_ALL } }
                if (hasFavorites) {
                    item {
                        FilterTab(tr("Favoris", "Favorites", "Favoritos"), filter == FILTER_FAVORITES, colors) {
                            filter = FILTER_FAVORITES
                        }
                    }
                }
                items(categories, key = { it.id }) { cat ->
                    FilterTab(translateCategory(cat.label, lang), filter == cat.id, colors) { filter = cat.id }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (shown.isEmpty()) {
                    item {
                        Text(
                            text = tr(
                                "Aucun plat ne correspond. Essayez un autre mot ou une autre catégorie.",
                                "No dish matches. Try another word or category.",
                                "Ningún plato coincide. Prueba otra palabra o categoría."
                            ),
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = colors.muted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp, horizontal = 20.dp)
                        )
                    }
                }
                items(shown, key = { it.id }) { recipe ->
                    DishRow(
                        recipe = recipe,
                        detail = listOf(recipe.category, recipe.compactPrepTime()).filter { it.isNotBlank() }.joinToString(" · "),
                        checked = recipe.id in plannedIds,
                        colors = colors,
                        onClick = { onToggle(recipe, slot) }
                    )
                }
            }

            PrimarySheetButton(
                text = when (dayMeals.size) {
                    0 -> tr("Terminer", "Done", "Listo")
                    1 -> tr("Terminer · 1 plat ce jour", "Done · 1 dish that day", "Listo · 1 plato ese día")
                    else -> tr(
                        "Terminer · ${dayMeals.size} plats ce jour",
                        "Done · ${dayMeals.size} dishes that day",
                        "Listo · ${dayMeals.size} platos ese día"
                    )
                },
                onClick = close
            )
        }
    }
}

@Composable
private fun FilterTab(label: String, active: Boolean, colors: PlannerColors, onClick: () -> Unit) {
    Text(
        text = label,
        fontSize = 14.sp,
        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
        color = if (active) colors.accent else colors.muted,
        maxLines = 1,
        modifier = Modifier
            .afroSpringClickable(onClick = onClick)
            .padding(vertical = 8.dp)
    )
}

/** A dish that can be ticked. */
@Composable
private fun DishRow(recipe: Recipe, detail: String, checked: Boolean, colors: PlannerColors, onClick: () -> Unit) {
    val mark by animateColorAsState(if (checked) AfroBurgundy else Color.Transparent, tween(160), label = "dishMark")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .afroSpringClickable(pressedScale = 0.98f, onClick = onClick)
            .padding(vertical = 7.dp)
    ) {
        RecipeImageOrSkeleton(
            model = recipe.image,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            iconSize = 20.dp,
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(15.dp))
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = recipe.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = colors.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(text = detail, fontSize = 13.sp, color = colors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Surface(
            shape = CircleShape,
            color = mark,
            border = if (checked) null else BorderStroke(1.5.dp, colors.border),
            modifier = Modifier.size(28.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(if (checked) R.drawable.ic_solar_check_linear else R.drawable.ic_solar_add_linear),
                    contentDescription = if (checked) {
                        tr("Choisi, toucher pour retirer", "Chosen, tap to remove", "Elegido, toca para quitar")
                    } else {
                        tr("Choisir", "Choose", "Elegir")
                    },
                    tint = if (checked) Color.White else colors.accent,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

// endregion

// region One planned meal

private enum class DayPickFor { MOVE, COPY }

@Composable
internal fun MealActionsSheet(
    recipe: Recipe?,
    entry: PlannedMealEntry,
    servings: Int,
    currentDay: LocalDate,
    today: LocalDate,
    plan: MealPlan,
    colors: PlannerColors,
    onDismiss: () -> Unit,
    onServings: (Int) -> Unit,
    onSlot: (MealSlot) -> Unit,
    onMove: (LocalDate) -> Unit,
    onCopy: (LocalDate) -> Unit,
    onRemove: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val slot = MealSlot.of(entry.mealSlot)
    var picking by remember { mutableStateOf<DayPickFor?>(null) }

    PlannerSheet(colors, onDismiss) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            RecipeImageOrSkeleton(
                model = recipe?.image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                iconSize = 22.dp,
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(17.dp))
            )
            SheetTitle(
                title = recipe?.name ?: tr("Recette indisponible", "Recipe unavailable", "Receta no disponible"),
                subtitle = currentDay.fullLabel(lang),
                colors = colors,
                modifier = Modifier.weight(1f)
            )
        }

        AnimatedContent(
            targetState = picking,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },
            label = "mealActions",
            modifier = Modifier.padding(top = 18.dp)
        ) { mode ->
            if (mode == null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SlotChips(slot, colors, onSlot)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 6.dp)
                    ) {
                        Text(
                            text = tr("Nombre de personnes", "Number of people", "Número de personas"),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.title,
                            modifier = Modifier.weight(1f)
                        )
                        RoundIconButton(
                            iconRes = R.drawable.ic_solar_minus_linear,
                            label = tr("Une personne de moins", "One person less", "Una persona menos"),
                            colors = colors,
                            size = 40.dp,
                            enabled = servings > 1,
                            onClick = { onServings(servings - 1) }
                        )
                        Text(
                            text = "$servings",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.title,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(46.dp)
                        )
                        RoundIconButton(
                            iconRes = R.drawable.ic_solar_add_linear,
                            label = tr("Une personne de plus", "One more person", "Una persona más"),
                            colors = colors,
                            size = 40.dp,
                            enabled = servings < MAX_PLANNED_SERVINGS,
                            onClick = { onServings(servings + 1) }
                        )
                    }
                    ActionRow(tr("Déplacer à un autre jour", "Move to another day", "Mover a otro día"), colors.title) {
                        picking = DayPickFor.MOVE
                    }
                    ActionRow(tr("Copier sur un autre jour", "Copy to another day", "Copiar a otro día"), colors.title) {
                        picking = DayPickFor.COPY
                    }
                    ActionRow(tr("Retirer du planning", "Remove from planner", "Quitar del planificador"), colors.accent, onRemove)
                }
            } else {
                DayPicker(
                    title = if (mode == DayPickFor.MOVE) {
                        tr("Déplacer à quel jour ?", "Move to which day?", "¿A qué día moverlo?")
                    } else {
                        tr("Copier sur quel jour ?", "Copy to which day?", "¿A qué día copiarlo?")
                    },
                    source = currentDay,
                    today = today,
                    plan = plan,
                    colors = colors,
                    onPick = if (mode == DayPickFor.MOVE) onMove else onCopy
                )
            }
        }
    }
}

@Composable
private fun ActionRow(label: String, color: Color, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .fillMaxWidth()
            .afroSpringClickable(pressedScale = 0.98f, onClick = onClick)
            .padding(horizontal = 20.dp)
            .height(50.dp)
    ) {
        Text(text = label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = color)
    }
}

/** The four weeks from today, or from the source day's week when it is later. */
@Composable
private fun DayPicker(
    title: String,
    source: LocalDate,
    today: LocalDate,
    plan: MealPlan,
    colors: PlannerColors,
    onPick: (LocalDate) -> Unit
) {
    val lang = LocalAppLanguage.current
    val locale = lang.locale()
    val days = remember(source, today) {
        val first = if (source > today.plusDays(20)) source.minusDays(6) else today
        (0L until 28L).map(first::plusDays).filter { it != source }
    }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(bottom = 8.dp)) {
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = colors.title,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(days, key = { it.toEpochDay() }) { day ->
                val count = plan[day.toString()]?.size ?: 0
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.subtle,
                    modifier = Modifier.afroSpringClickable { onPick(day) }
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(72.dp)
                            .padding(vertical = 12.dp)
                    ) {
                        Text(
                            text = if (day == today) tr("Auj.", "Today", "Hoy")
                            else day.dayOfWeek.getDisplayName(TextStyle.SHORT, locale).removeSuffix(".").capitalized(locale),
                            fontSize = 12.sp,
                            color = colors.muted
                        )
                        Text("${day.dayOfMonth}", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.title)
                        Text(
                            text = if (count == 0) tr("Libre", "Free", "Libre")
                            else if (count == 1) tr("1 plat", "1 dish", "1 plato")
                            else tr("$count plats", "$count dishes", "$count platos"),
                            fontSize = 12.sp,
                            color = if (count == 0) colors.muted else colors.accent
                        )
                    }
                }
            }
        }
    }
}

// endregion

@Composable
internal fun CopyDaySheet(
    source: LocalDate,
    today: LocalDate,
    count: Int,
    plan: MealPlan,
    colors: PlannerColors,
    onDismiss: () -> Unit,
    onPick: (LocalDate) -> Unit
) {
    PlannerSheet(colors, onDismiss) {
        SheetTitle(
            title = tr("Copier la journée", "Copy the day", "Copiar el día"),
            subtitle = source.fullLabel(LocalAppLanguage.current) + " · " +
                if (count == 1) tr("1 plat", "1 dish", "1 plato") else tr("$count plats", "$count dishes", "$count platos"),
            colors = colors,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 18.dp)
        )
        DayPicker(
            title = tr("Sur quel jour ?", "To which day?", "¿A qué día?"),
            source = source,
            today = today,
            plan = plan,
            colors = colors,
            onPick = onPick
        )
    }
}

@Composable
internal fun WeekShoppingSheet(
    dishes: List<Pair<Recipe, Int>>,
    colors: PlannerColors,
    onDismiss: () -> Unit,
    onConfirm: (List<Pair<Recipe, Int>>) -> Unit
) {
    var left by remember { mutableStateOf(emptySet<String>()) }
    val chosen = dishes.filter { (recipe, _) -> recipe.id !in left }
    val count = productsToBuy(chosen.map { it.first })

    PlannerSheet(colors, onDismiss) {
        Column(
            modifier = Modifier.heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.75f).dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetTitle(
                title = tr("Courses de la semaine", "Shopping for the week", "Compras de la semana"),
                subtitle = tr(
                    "Les quantités suivent le nombre de personnes prévu.",
                    "Quantities follow the planned number of people.",
                    "Las cantidades siguen el número de personas previsto."
                ),
                colors = colors,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            LazyColumn(
                modifier = Modifier.weight(1f, fill = false),
                contentPadding = PaddingValues(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(dishes, key = { it.first.id }) { (recipe, servings) ->
                    val ingredients = productsToBuy(listOf(recipe))
                    DishRow(
                        recipe = recipe,
                        detail = tr(
                            "$servings pers. · $ingredients ingrédients",
                            "Serves $servings · $ingredients ingredients",
                            "$servings pers. · $ingredients ingredientes"
                        ),
                        checked = recipe.id !in left,
                        colors = colors,
                        onClick = { left = if (recipe.id in left) left - recipe.id else left + recipe.id }
                    )
                }
            }
            PrimarySheetButton(
                text = tr(
                    "Ajouter $count ingrédients au marché",
                    "Add $count ingredients to my list",
                    "Añadir $count ingredientes a mi lista"
                ),
                enabled = chosen.isNotEmpty(),
                onClick = { onConfirm(chosen) }
            )
        }
    }
}
