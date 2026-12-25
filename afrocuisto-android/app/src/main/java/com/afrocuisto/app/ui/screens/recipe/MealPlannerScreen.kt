package com.afrocuisto.app.ui.screens.recipe

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.afrocuisto.app.R
import com.afrocuisto.app.data.model.Recipe
import com.afrocuisto.app.data.model.compactPrepTime
import com.afrocuisto.app.data.repository.AppLanguage
import com.afrocuisto.app.data.repository.MealPlan
import com.afrocuisto.app.data.repository.MealPlanRepository
import com.afrocuisto.app.data.repository.PlannedMealEntry
import com.afrocuisto.app.data.repository.RecipeRepository
import com.afrocuisto.app.data.repository.ShoppingRepository
import com.afrocuisto.app.data.repository.mondayOf
import com.afrocuisto.app.data.repository.servingsToShop
import com.afrocuisto.app.data.shopping.ingredientExactQuantity
import com.afrocuisto.app.data.shopping.ingredientsToBuy
import com.afrocuisto.app.data.shopping.productsToBuy
import com.afrocuisto.app.ui.components.AfroNoticeBar
import com.afrocuisto.app.ui.components.RecipeImageOrSkeleton
import com.afrocuisto.app.ui.components.afroSpringClickable
import com.afrocuisto.app.ui.components.rememberAfroHaptics
import com.afrocuisto.app.ui.components.rememberIsWideLayout
import com.afrocuisto.app.ui.components.rememberSmoothFlingBehavior
import com.afrocuisto.app.ui.i18n.LocalAppLanguage
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.i18n.trLang
import com.afrocuisto.app.ui.theme.AfroBurgundy
import com.afrocuisto.app.ui.theme.afroReadableAccent
import com.afrocuisto.app.ui.theme.isAfroDarkTheme
import com.afrocuisto.app.ui.theme.nexaTitleEmphasis
import com.afrocuisto.app.ui.tips.AppTip
import com.afrocuisto.app.ui.tips.tipAnchor
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.delay

/** [key] is what is stored with each planned meal, whatever the language of the app: never translate it. */
internal enum class MealSlot(
    val key: String,
    private val en: String,
    private val es: String,
    @DrawableRes val iconRes: Int
) {
    BREAKFAST("Petit-déjeuner", "Breakfast", "Desayuno", R.drawable.ic_solar_cat_cup_hot_outline),
    LUNCH("Déjeuner", "Lunch", "Almuerzo", R.drawable.ic_solar_cat_fork_knife_outline),
    DINNER("Dîner", "Dinner", "Cena", R.drawable.ic_solar_moon_linear),
    SNACK("Collation", "Snack", "Merienda", R.drawable.ic_solar_cat_leaf_outline);

    fun label(lang: AppLanguage): String = trLang(lang, key, en, es)

    companion object {
        fun of(key: String): MealSlot = entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: LUNCH
    }
}

internal data class PlannerColors(
    val canvas: Color,
    val card: Color,
    val subtle: Color,
    val border: Color,
    val title: Color,
    val muted: Color,
    val accent: Color
)

@Composable
internal fun rememberPlannerColors(): PlannerColors {
    val scheme = MaterialTheme.colorScheme
    val accent = afroReadableAccent()
    val isDark = isAfroDarkTheme()
    return remember(scheme, accent, isDark) {
        if (isDark) PlannerColors(
            scheme.background, scheme.surface, scheme.surfaceVariant, scheme.outline,
            scheme.onBackground, scheme.onSurfaceVariant, accent
        ) else PlannerColors(
            Color(0xFFF8F9FA), Color.White, Color(0xFFF1F5F9), Color(0xFFE2E8F0),
            Color(0xFF1E1E2D), Color(0xFF64748B), accent
        )
    }
}

internal fun AppLanguage.locale(): Locale = when (this) {
    AppLanguage.FR -> Locale.FRENCH
    AppLanguage.EN -> Locale.ENGLISH
    AppLanguage.ES -> Locale("es")
}

internal fun String.capitalized(locale: Locale): String =
    replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }

internal fun LocalDate.fullLabel(lang: AppLanguage): String = format(
    DateTimeFormatter.ofPattern(trLang(lang, "EEEE d MMMM", "EEEE, MMMM d", "EEEE d 'de' MMMM"), lang.locale())
).capitalized(lang.locale())

private fun dishCount(count: Int, lang: AppLanguage): String =
    if (count == 1) trLang(lang, "1 plat", "1 dish", "1 plato")
    else trLang(lang, "$count plats", "$count dishes", "$count platos")

/** Short message at the bottom of the page, with one action at most. */
private data class PlannerNotice(
    val text: String,
    val undoTo: MealPlan? = null,
    val opensMarket: Boolean = false
)

private data class OpenedEntry(val day: String, val entryId: String)

@Composable
fun MealPlannerScreen(
    onBack: () -> Unit,
    onNavigateToRecipeDetail: (String) -> Unit,
    onNavigateToMarket: () -> Unit = {},
    defaultServings: Int = 4,
    repository: RecipeRepository = remember { RecipeRepository() },
    shoppingRepository: ShoppingRepository = remember { ShoppingRepository() }
) {
    val colors = rememberPlannerColors()
    val lang = LocalAppLanguage.current
    val haptics = rememberAfroHaptics()
    val wide = rememberIsWideLayout()

    val recipes by repository.recipes.collectAsState(initial = emptyList())
    val recipesById = remember(recipes) { recipes.associateBy { it.id } }
    val favoriteIds by repository.favoriteIds.collectAsState(initial = emptySet())
    val plan by MealPlanRepository.mealsByDate.collectAsState()

    var today by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            today = LocalDate.now()
        }
    }

    var selectedEpoch by rememberSaveable { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    // The month on show may differ from the selected day while browsing.
    var shownEpoch by rememberSaveable { mutableLongStateOf(selectedEpoch) }
    var monthOpen by rememberSaveable { mutableStateOf(false) }
    val showMonth = monthOpen || wide
    val selectedDate = LocalDate.ofEpochDay(selectedEpoch)
    val shownDate = LocalDate.ofEpochDay(shownEpoch)
    val selectedKey = selectedDate.toString()
    val dayMeals = plan[selectedKey].orEmpty()

    var addingTo by remember { mutableStateOf<MealSlot?>(null) }
    var openedEntry by remember { mutableStateOf<OpenedEntry?>(null) }
    var copyingDay by remember { mutableStateOf(false) }
    var shoppingOpen by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<PlannerNotice?>(null) }
    LaunchedEffect(notice) {
        if (notice != null) {
            delay(5_500L)
            notice = null
        }
    }

    fun select(date: LocalDate) {
        selectedEpoch = date.toEpochDay()
        shownEpoch = selectedEpoch
    }

    fun browse(direction: Int) {
        haptics.selectionTick()
        if (showMonth) {
            shownEpoch = shownDate.withDayOfMonth(1).plusMonths(direction.toLong()).toEpochDay()
        } else {
            select(selectedDate.plusWeeks(direction.toLong()))
        }
    }

    /** Runs a change that can be taken back, and says so. */
    fun changeWithUndo(text: String, refused: String? = null, change: () -> Boolean) {
        val before = plan
        if (change()) {
            haptics.actionSuccess()
            notice = PlannerNotice(text, undoTo = before)
        } else if (refused != null) {
            notice = PlannerNotice(refused)
        }
    }

    val toShop = remember(plan, selectedEpoch, today, defaultServings, recipesById) {
        plan.servingsToShop(selectedDate, today, defaultServings)
            .mapNotNull { (id, servings) -> recipesById[id]?.let { it to servings } }
            .filter { (recipe, _) -> recipe.ingredients.isNotEmpty() }
    }

    val calendar: @Composable () -> Unit = {
        PlannerCalendar(
            shownDate = shownDate,
            selectedDate = selectedDate,
            today = today,
            showMonth = showMonth,
            canToggle = !wide,
            plan = plan,
            recipesById = recipesById,
            colors = colors,
            onToggle = {
                haptics.selectionTick()
                shownEpoch = selectedEpoch
                monthOpen = !monthOpen
            },
            onBrowse = ::browse,
            onSelect = {
                haptics.selectionTick()
                select(it)
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            PlannerTopBar(
                colors = colors,
                showToday = selectedDate != today || YearMonth.from(shownDate) != YearMonth.from(today),
                onBack = onBack,
                onToday = { select(today) }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                // Landscape tablet: the calendar stays in sight next to the meals of the day.
                if (wide) {
                    Box(
                        modifier = Modifier
                            .weight(0.5f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(start = 20.dp, bottom = 24.dp)
                    ) { calendar() }
                }
                LazyColumn(
                    modifier = Modifier
                        .weight(if (wide) 0.5f else 1f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    flingBehavior = rememberSmoothFlingBehavior()
                ) {
                    if (!wide) item(key = "calendar") { calendar() }

                    item(key = "day_header") {
                        DayHeader(
                            date = selectedDate,
                            today = today,
                            count = dayMeals.size,
                            colors = colors,
                            onCopyDay = { copyingDay = true },
                            onClearDay = {
                                changeWithUndo(trLang(lang, "Journée vidée", "Day cleared", "Día vaciado")) {
                                    MealPlanRepository.clearDay(selectedKey)
                                }
                            }
                        )
                    }

                    val plannedSlots = dayMeals.map { MealSlot.of(it.mealSlot) }.toSet()
                    val slotWithTip = MealSlot.entries.firstOrNull { it !in plannedSlots } ?: MealSlot.entries.first()
                    val mealWithTip = MealSlot.entries.firstNotNullOfOrNull { slot ->
                        dayMeals.firstOrNull { MealSlot.of(it.mealSlot) == slot }
                    }
                    MealSlot.entries.forEach { slot ->
                        val meals = dayMeals.filter { MealSlot.of(it.mealSlot) == slot }
                        item(key = "slot_${slot.name}") {
                            SlotRow(
                                slot = slot,
                                isEmpty = meals.isEmpty(),
                                colors = colors,
                                modifier = Modifier
                                    .animateItem()
                                    .then(if (slot == slotWithTip) Modifier.tipAnchor(AppTip.PLANNER_ADD) else Modifier),
                                onAdd = {
                                    haptics.selectionTick()
                                    addingTo = slot
                                }
                            )
                        }
                        items(meals, key = { it.id }) { entry ->
                            val recipe = recipesById[entry.recipeId]
                            val servings = entry.servings ?: defaultServings
                            PlannedMealCard(
                                recipe = recipe,
                                loading = recipes.isEmpty(),
                                servings = servings,
                                showsTip = entry.id == mealWithTip?.id,
                                modifier = Modifier.animateItem(),
                                onOpen = {
                                    if (recipe != null) {
                                        MealPlanRepository.rememberOpenedMeal(recipe.id, servings)
                                        onNavigateToRecipeDetail(recipe.id)
                                    }
                                },
                                onMore = { openedEntry = OpenedEntry(selectedKey, entry.id) }
                            )
                        }
                    }

                    if (toShop.isNotEmpty()) {
                        item(key = "shopping") {
                            ShoppingRow(
                                dishes = toShop.size,
                                ingredients = productsToBuy(toShop.map { it.first }),
                                isCurrentWeek = mondayOf(selectedDate) == mondayOf(today),
                                colors = colors,
                                modifier = Modifier
                                    .animateItem()
                                    .padding(top = 8.dp)
                                    .tipAnchor(AppTip.PLANNER_SHOPPING),
                                onClick = { shoppingOpen = true }
                            )
                        }
                    }
                }
            }
        }

        var lastNotice by remember { mutableStateOf<PlannerNotice?>(null) }
        LaunchedEffect(notice) { if (notice != null) lastNotice = notice }
        AnimatedVisibility(
            visible = notice != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            (notice ?: lastNotice)?.let { shown ->
                AfroNoticeBar(
                    text = shown.text,
                    action = when {
                        shown.opensMarket -> tr("Voir", "View", "Ver")
                        shown.undoTo != null -> tr("Annuler", "Undo", "Deshacer")
                        else -> null
                    },
                    onAction = {
                        haptics.selectionTick()
                        notice = null
                        shown.undoTo?.let(MealPlanRepository::restore)
                        if (shown.opensMarket) onNavigateToMarket()
                    }
                )
            }
        }
    }

    addingTo?.let { initialSlot ->
        AddMealSheet(
            recipes = recipes,
            favoriteIds = favoriteIds,
            dayLabel = selectedDate.fullLabel(lang),
            dayMeals = dayMeals,
            initialSlot = initialSlot,
            colors = colors,
            onDismiss = { addingTo = null },
            onToggle = { recipe, slot ->
                notice = null
                val planned = dayMeals.firstOrNull { it.recipeId == recipe.id && MealSlot.of(it.mealSlot) == slot }
                if (planned != null) {
                    MealPlanRepository.removeMeal(selectedKey, planned.id)
                    haptics.selectionTick()
                } else {
                    MealPlanRepository.addMeal(selectedKey, recipe.id, slot.key)
                    haptics.actionSuccess()
                }
            }
        )
    }

    openedEntry?.let { opened ->
        val entry = plan[opened.day]?.firstOrNull { it.id == opened.entryId }
        if (entry == null) {
            LaunchedEffect(opened) { openedEntry = null }
        } else {
            val alreadyThere = trLang(
                lang,
                "Ce plat y est déjà prévu",
                "This dish is already planned there",
                "Este plato ya está previsto ahí"
            )
            MealActionsSheet(
                recipe = recipesById[entry.recipeId],
                entry = entry,
                servings = entry.servings ?: defaultServings,
                currentDay = LocalDate.parse(opened.day),
                today = today,
                plan = plan,
                colors = colors,
                onDismiss = { openedEntry = null },
                onServings = {
                    notice = null
                    MealPlanRepository.updateServings(opened.day, entry.id, it)
                },
                onSlot = { slot ->
                    notice = null
                    haptics.selectionTick()
                    MealPlanRepository.updateMealSlot(opened.day, entry.id, slot.key)
                },
                onMove = { day ->
                    openedEntry = null
                    changeWithUndo(
                        trLang(lang, "Déplacé au", "Moved to", "Movido al") + " " + day.fullLabel(lang).lowercase(lang.locale()),
                        alreadyThere
                    ) { MealPlanRepository.moveMeal(opened.day, entry.id, day.toString()) }
                },
                onCopy = { day ->
                    openedEntry = null
                    changeWithUndo(
                        trLang(lang, "Copié au", "Copied to", "Copiado al") + " " + day.fullLabel(lang).lowercase(lang.locale()),
                        alreadyThere
                    ) { MealPlanRepository.copyMeals(listOf(entry), day.toString()) }
                },
                onRemove = {
                    openedEntry = null
                    changeWithUndo(trLang(lang, "Plat retiré", "Dish removed", "Plato quitado")) {
                        MealPlanRepository.removeMeal(opened.day, entry.id)
                    }
                }
            )
        }
    }

    if (copyingDay) {
        CopyDaySheet(
            source = selectedDate,
            today = today,
            count = dayMeals.size,
            plan = plan,
            colors = colors,
            onDismiss = { copyingDay = false },
            onPick = { day ->
                copyingDay = false
                changeWithUndo(
                    trLang(lang, "Journée copiée au", "Day copied to", "Día copiado al") + " " +
                        day.fullLabel(lang).lowercase(lang.locale()),
                    trLang(
                        lang,
                        "Ces plats y sont déjà prévus",
                        "These dishes are already planned there",
                        "Estos platos ya están previstos ahí"
                    )
                ) { MealPlanRepository.copyMeals(dayMeals, day.toString()) }
            }
        )
    }

    if (shoppingOpen) {
        WeekShoppingSheet(
            dishes = toShop,
            colors = colors,
            onDismiss = { shoppingOpen = false },
            onConfirm = { chosen ->
                shoppingOpen = false
                val added = productsToBuy(chosen.map { it.first })
                chosen.forEach { (recipe, servings) ->
                    shoppingRepository.addRecipeIngredients(
                        recipeName = recipe.name,
                        entries = ingredientsToBuy(recipe.ingredients).map { it to ingredientExactQuantity(it, servings) }
                    )
                }
                haptics.actionSuccess()
                notice = PlannerNotice(
                    trLang(
                        lang,
                        "$added ingrédients dans votre marché",
                        "$added ingredients in your list",
                        "$added ingredientes en tu lista"
                    ),
                    opensMarket = true
                )
            }
        )
    }
}

@Composable
private fun PlannerTopBar(colors: PlannerColors, showToday: Boolean, onBack: () -> Unit, onToday: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        RoundIconButton(
            iconRes = R.drawable.ic_solar_arrow_left_linear,
            label = tr("Retour", "Back", "Volver"),
            colors = colors,
            size = 40.dp,
            onClick = onBack
        )
        Text(
            text = tr("Planning des repas", "Meal Planner", "Planificador"),
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            color = colors.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .nexaTitleEmphasis()
        )
        AnimatedVisibility(
            visible = showToday,
            enter = scaleIn(spring(dampingRatio = 0.7f)) + fadeIn(),
            exit = scaleOut() + fadeOut()
        ) {
            Surface(
                shape = CircleShape,
                color = AfroBurgundy.copy(alpha = 0.10f),
                modifier = Modifier.afroSpringClickable(onClick = onToday)
            ) {
                Text(
                    text = tr("Aujourd'hui", "Today", "Hoy"),
                    color = colors.accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                )
            }
        }
    }
}

@Composable
internal fun RoundIconButton(
    @DrawableRes iconRes: Int,
    label: String,
    colors: PlannerColors,
    size: Dp = 36.dp,
    container: Color = colors.card,
    content: Color = colors.title,
    bordered: Boolean = true,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = container,
        border = if (bordered) BorderStroke(1.dp, colors.border) else null,
        modifier = Modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.4f)
            .afroSpringClickable(enabled = enabled, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Icon(painterResource(iconRes), contentDescription = label, tint = content, modifier = Modifier.size(size * 0.48f))
        }
    }
}

// region Calendar

/** One period of the calendar: a week, or the weeks of a month. */
private data class CalendarPeriod(val firstDay: LocalDate, val weeks: Int, val month: YearMonth?)

private fun calendarPeriod(shown: LocalDate, showMonth: Boolean): CalendarPeriod {
    if (!showMonth) return CalendarPeriod(mondayOf(shown), 1, null)
    val month = YearMonth.from(shown)
    val first = mondayOf(month.atDay(1))
    val last = mondayOf(month.atEndOfMonth())
    return CalendarPeriod(first, ((last.toEpochDay() - first.toEpochDay()) / 7).toInt() + 1, month)
}

@Composable
private fun PlannerCalendar(
    shownDate: LocalDate,
    selectedDate: LocalDate,
    today: LocalDate,
    showMonth: Boolean,
    canToggle: Boolean,
    plan: MealPlan,
    recipesById: Map<String, Recipe>,
    colors: PlannerColors,
    onToggle: () -> Unit,
    onBrowse: (Int) -> Unit,
    onSelect: (LocalDate) -> Unit
) {
    val lang = LocalAppLanguage.current
    val locale = lang.locale()
    val period = remember(shownDate, showMonth) { calendarPeriod(shownDate, showMonth) }
    val title = remember(shownDate, lang) {
        shownDate.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)).capitalized(locale)
    }
    val currentBrowse by rememberUpdatedState(onBrowse)
    val chevron by animateFloatAsState(if (showMonth) 180f else 0f, label = "calendarChevron")

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .pointerInput(Unit) {
                    var dragged = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { dragged = 0f },
                        onDragEnd = {
                            val threshold = 48.dp.toPx()
                            if (dragged > threshold) currentBrowse(-1) else if (dragged < -threshold) currentBrowse(1)
                        }
                    ) { change, amount ->
                        change.consume()
                        dragged += amount
                    }
                }
                .padding(horizontal = 10.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .then(if (canToggle) Modifier.afroSpringClickable(pressedScale = 0.97f, onClick = onToggle) else Modifier)
                ) {
                    Text(title, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = colors.title)
                    if (canToggle) {
                        Icon(
                            painter = painterResource(R.drawable.ic_solar_alt_arrow_down_linear),
                            contentDescription = if (showMonth) {
                                tr("Afficher la semaine", "Show the week", "Ver la semana")
                            } else {
                                tr("Afficher le mois", "Show the month", "Ver el mes")
                            },
                            tint = colors.muted,
                            modifier = Modifier
                                .size(16.dp)
                                .rotate(chevron)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RoundIconButton(
                        iconRes = R.drawable.ic_solar_alt_arrow_left_linear,
                        label = tr("Précédent", "Previous", "Anterior"),
                        colors = colors,
                        container = colors.subtle,
                        bordered = false,
                        onClick = { onBrowse(-1) }
                    )
                    RoundIconButton(
                        iconRes = R.drawable.ic_solar_alt_arrow_right_linear,
                        label = tr("Suivant", "Next", "Siguiente"),
                        colors = colors,
                        container = colors.subtle,
                        bordered = false,
                        onClick = { onBrowse(1) }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(Modifier.fillMaxWidth()) {
                for (offset in 0L..6L) {
                    val day = period.firstDay.plusDays(offset).dayOfWeek
                    Text(
                        text = day.getDisplayName(TextStyle.SHORT, locale).removeSuffix(".").capitalized(locale),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            AnimatedContent(
                targetState = period,
                transitionSpec = {
                    if ((initialState.month == null) != (targetState.month == null)) {
                        fadeIn(tween(220)) togetherWith fadeOut(tween(120))
                    } else {
                        val dir = if (targetState.firstDay >= initialState.firstDay) 1 else -1
                        (slideInHorizontally(tween(260)) { it * dir / 3 } + fadeIn(tween(260))) togetherWith
                            (slideOutHorizontally(tween(180)) { -it * dir / 3 } + fadeOut(tween(160)))
                    }.using(SizeTransform(clip = false) { _, _ -> spring(stiffness = Spring.StiffnessMediumLow) })
                },
                label = "plannerCalendar"
            ) { shown ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (week in 0 until shown.weeks) {
                        Row(Modifier.fillMaxWidth()) {
                            for (offset in 0..6) {
                                val date = shown.firstDay.plusDays(week * 7L + offset)
                                val meals = plan[date.toString()].orEmpty()
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    CalendarDay(
                                        date = date,
                                        isSelected = date == selectedDate,
                                        isToday = date == today,
                                        faded = shown.month != null && YearMonth.from(date) != shown.month,
                                        count = meals.size,
                                        dishes = meals.mapNotNull { recipesById[it.recipeId] }.distinctBy { it.id },
                                        colors = colors,
                                        onClick = { onSelect(date) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDay(
    date: LocalDate,
    isSelected: Boolean,
    isToday: Boolean,
    faded: Boolean,
    count: Int,
    dishes: List<Recipe>,
    colors: PlannerColors,
    onClick: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val background by animateColorAsState(
        if (isSelected) AfroBurgundy else if (isToday) colors.subtle else Color.Transparent,
        tween(200),
        label = "calendarDayBg"
    )
    val textColor by animateColorAsState(
        if (isSelected) Color.White else if (isToday) colors.accent else colors.title,
        tween(200),
        label = "calendarDayText"
    )
    val description = date.fullLabel(lang) + if (count > 0) ", ${dishCount(count, lang)}" else ""

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .padding(horizontal = 2.dp)
            .widthIn(max = 56.dp)
            .fillMaxWidth()
            .height(62.dp)
            .alpha(if (faded && !isSelected) 0.4f else 1f)
            .semantics {
                contentDescription = description
                selected = isSelected
            }
            .afroSpringClickable(pressedScale = 0.9f, onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(background)
        ) {
            Text(
                text = "${date.dayOfMonth}",
                fontSize = 15.sp,
                lineHeight = 18.sp,
                fontWeight = if (isSelected || isToday) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = textColor
            )
        }
        // The dishes of the day, two at most: enough to recognise the day at a glance.
        Box(Modifier.height(24.dp), contentAlignment = Alignment.Center) {
            Row(horizontalArrangement = Arrangement.spacedBy((-9).dp)) {
                dishes.take(2).forEachIndexed { index, recipe ->
                    RecipeImageOrSkeleton(
                        model = recipe.image,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        iconSize = 10.dp,
                        modifier = Modifier
                            .zIndex((2 - index).toFloat())
                            .size(24.dp)
                            .background(colors.card, CircleShape)
                            .padding(1.dp)
                            .clip(CircleShape)
                    )
                }
            }
        }
    }
}

// endregion

@Composable
private fun DayHeader(
    date: LocalDate,
    today: LocalDate,
    count: Int,
    colors: PlannerColors,
    onCopyDay: () -> Unit,
    onClearDay: () -> Unit
) {
    val lang = LocalAppLanguage.current
    var direction by remember { mutableIntStateOf(1) }
    var menuOpen by remember { mutableStateOf(false) }
    val relative = when (date.toEpochDay() - today.toEpochDay()) {
        0L -> tr("Aujourd'hui", "Today", "Hoy")
        1L -> tr("Demain", "Tomorrow", "Mañana")
        -1L -> tr("Hier", "Yesterday", "Ayer")
        else -> null
    }
    val summary = listOfNotNull(
        relative,
        if (count == 0) tr("Rien de prévu", "Nothing planned", "Nada previsto") else dishCount(count, lang)
    ).joinToString(" · ")

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 2.dp)
            .heightIn(min = 46.dp)
    ) {
        AnimatedContent(
            targetState = date,
            transitionSpec = {
                direction = if (targetState >= initialState) 1 else -1
                (slideInHorizontally(tween(220)) { it * direction / 8 } + fadeIn(tween(220))) togetherWith fadeOut(tween(120))
            },
            label = "plannerDay",
            modifier = Modifier.weight(1f)
        ) { shown ->
            Column {
                Text(
                    text = shown.fullLabel(lang),
                    fontSize = 19.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.title
                )
                Text(text = summary, fontSize = 13.sp, lineHeight = 18.sp, color = colors.muted)
            }
        }
        if (count > 0) {
            Box {
                RoundIconButton(
                    iconRes = R.drawable.ic_solar_menu_dots_linear,
                    label = tr("Options de la journée", "Day options", "Opciones del día"),
                    colors = colors,
                    size = 40.dp,
                    onClick = { menuOpen = true }
                )
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = colors.card
                ) {
                    DropdownMenuItem(
                        text = { Text(tr("Copier sur un autre jour", "Copy to another day", "Copiar a otro día"), color = colors.title) },
                        onClick = {
                            menuOpen = false
                            onCopyDay()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(tr("Vider la journée", "Clear the day", "Vaciar el día"), color = colors.accent) },
                        onClick = {
                            menuOpen = false
                            onClearDay()
                        }
                    )
                }
            }
        }
    }
}

/** A meal of the day. Empty, it is a line to tap; with dishes, it becomes their heading. */
@Composable
private fun SlotRow(
    slot: MealSlot,
    isEmpty: Boolean,
    colors: PlannerColors,
    modifier: Modifier = Modifier,
    onAdd: () -> Unit
) {
    val label = slot.label(LocalAppLanguage.current)
    val shape = RoundedCornerShape(20.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .afroSpringClickable(pressedScale = 0.98f, onClick = onAdd)
            .then(
                if (isEmpty) {
                    Modifier
                        .clip(shape)
                        .background(colors.card)
                        .border(1.dp, colors.border, shape)
                        .padding(horizontal = 14.dp)
                        .height(58.dp)
                } else {
                    Modifier
                        .padding(start = 4.dp, end = 14.dp, top = 6.dp)
                        .height(36.dp)
                }
            )
    ) {
        Icon(painterResource(slot.iconRes), contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = colors.title,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = tr("Ajouter", "Add", "Añadir"),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = colors.accent
        )
    }
}

@Composable
private fun PlannedMealCard(
    recipe: Recipe?,
    loading: Boolean,
    servings: Int,
    showsTip: Boolean,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit,
    onMore: () -> Unit
) {
    val background = rememberDominantDishColor(recipe?.image.orEmpty(), Color(0xFF3A2A22))
    val people = tr("$servings pers.", "Serves $servings", "$servings pers.")
    val name = recipe?.name ?: if (loading) "" else tr("Recette indisponible", "Recipe unavailable", "Receta no disponible")

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = background,
        modifier = modifier
            .fillMaxWidth()
            .afroSpringClickable(pressedScale = 0.97f, enabled = recipe != null, onClick = onOpen)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(10.dp)
        ) {
            RecipeImageOrSkeleton(
                model = recipe?.image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                iconSize = 24.dp,
                modifier = Modifier
                    .size(82.dp)
                    .clip(RoundedCornerShape(17.dp))
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = name,
                    fontSize = 16.5.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(recipe?.compactPrepTime(), people).joinToString(" · "),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 1
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .then(if (showsTip) Modifier.tipAnchor(AppTip.PLANNER_DISH) else Modifier)
                    .afroSpringClickable(onClick = onMore)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_solar_menu_dots_linear),
                    contentDescription = tr("Modifier ce repas", "Edit this meal", "Editar esta comida"),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun ShoppingRow(
    dishes: Int,
    ingredients: Int,
    isCurrentWeek: Boolean,
    colors: PlannerColors,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val lang = LocalAppLanguage.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = AfroBurgundy,
        modifier = modifier
            .fillMaxWidth()
            .afroSpringClickable(pressedScale = 0.98f, onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Icon(painterResource(R.drawable.ic_solar_bag_linear), contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (isCurrentWeek) {
                        tr("Courses de la semaine", "This week's shopping", "Compras de la semana")
                    } else {
                        tr("Courses de cette semaine-là", "Shopping for that week", "Compras de esa semana")
                    },
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    text = dishCount(dishes, lang) + " · " + tr("$ingredients ingrédients", "$ingredients ingredients", "$ingredients ingredientes"),
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
            Icon(
                painterResource(R.drawable.ic_solar_alt_arrow_right_linear),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
