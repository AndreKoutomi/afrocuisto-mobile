package com.afrocuisto.app.ui.screens.recipe

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import com.afrocuisto.app.ui.components.rememberIsWideLayout
import com.afrocuisto.app.ui.components.AfroSheet
import com.afrocuisto.app.ui.theme.afroScrim
import com.afrocuisto.app.ui.components.EditorialSearchButton
import com.afrocuisto.app.ui.components.EditorialSearchReveal
import com.afrocuisto.app.ui.theme.afroReadableAccent

import com.afrocuisto.app.ui.components.AutoFitButtonText

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.afrocuisto.app.R
import com.afrocuisto.app.data.model.Recipe
import com.afrocuisto.app.data.repository.MealPlanRepository
import com.afrocuisto.app.data.repository.PlannedMealEntry
import com.afrocuisto.app.data.repository.RecipeRepository
import com.afrocuisto.app.ui.components.AfroHapticKind
import com.afrocuisto.app.ui.components.RecipeImageOrSkeleton
import com.afrocuisto.app.ui.components.afroSpringClickable
import com.afrocuisto.app.ui.components.rememberAfroHaptics
import com.afrocuisto.app.ui.components.rememberSmoothFlingBehavior
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.theme.AfroBurgundy
import com.afrocuisto.app.ui.theme.AfroCrimson
import com.afrocuisto.app.ui.theme.AfroOrange
import com.afrocuisto.app.ui.theme.isAfroDarkTheme
import com.afrocuisto.app.ui.theme.nexaTitleEmphasis
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private data class MealSlotSpec(
    val label: String,
    @DrawableRes val iconRes: Int
)

private val MEAL_SLOT_SPECS = listOf(
    MealSlotSpec("Petit-déjeuner", R.drawable.ic_solar_cat_cup_hot_outline),
    MealSlotSpec("Déjeuner", R.drawable.ic_solar_cat_fork_knife_outline),
    MealSlotSpec("Dîner", R.drawable.ic_solar_moon_linear),
    MealSlotSpec("Collation", R.drawable.ic_solar_cat_leaf_outline)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MealPlannerScreen(
    onBack: () -> Unit,
    onNavigateToRecipeDetail: (String) -> Unit,
    repository: RecipeRepository = remember { RecipeRepository() }
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = isAfroDarkTheme()
    val haptics = rememberAfroHaptics()

    val recipes by repository.recipes.collectAsState(initial = emptyList())
    val recipesById = remember(recipes) { recipes.associateBy { it.id } }
    val mealsByDate by MealPlanRepository.mealsByDate.collectAsState()

    val today = remember { LocalDate.now() }
    var selectedDate by remember { mutableStateOf(today) }
    var currentMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var monthNavDirection by remember { mutableIntStateOf(1) }
    var showAddRecipeSheet by remember { mutableStateOf(false) }
    var pendingDeleteEntry by remember { mutableStateOf<Pair<PlannedMealEntry, Recipe?>?>(null) }
    var showClearDayConfirm by remember { mutableStateOf(false) }
    var showInfoPopover by remember { mutableStateOf(false) }

    val selectedDateKey = remember(selectedDate) { selectedDate.toString() }
    val selectedDayMeals = mealsByDate[selectedDateKey].orEmpty()
    val plannedRecipeIdsForDay = remember(selectedDayMeals) {
        selectedDayMeals.map { it.recipeId }.toSet()
    }

    val canvasBg = if (isDark) colorScheme.background else Color(0xFFF8F9FA)
    val cardBg = if (isDark) colorScheme.surface else Color.White
    val subtleBg = if (isDark) colorScheme.surfaceVariant else Color(0xFFF1F5F9)
    val borderColor = if (isDark) colorScheme.outline else Color(0xFFE2E8F0)
    val titleColor = if (isDark) colorScheme.onBackground else Color(0xFF1E1E2D)
    val mutedColor = if (isDark) colorScheme.onSurfaceVariant else Color(0xFF64748B)

    val monthTitle = remember(currentMonth) {
        val monthName = currentMonth.month.getDisplayName(TextStyle.FULL, Locale.FRENCH)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.FRENCH) else it.toString() }
        "$monthName ${currentMonth.year}"
    }

    val selectedDayTitle = remember(selectedDate) {
        val formatter = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH)
        selectedDate.format(formatter)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.FRENCH) else it.toString() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = cardBg,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .size(40.dp)
                        .afroSpringClickable(haptic = AfroHapticKind.SELECTION) { onBack() }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_solar_arrow_left_linear),
                            contentDescription = tr("Retour", "Back", "Volver"),
                            tint = titleColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column {
                    Text(
                        text = tr("Planning des repas", "Meal Planner", "Planificador"),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = titleColor,
                        modifier = Modifier.nexaTitleEmphasis()
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedVisibility(
                    visible = selectedDate != today || currentMonth != YearMonth.from(today),
                    enter = scaleIn(spring(dampingRatio = 0.7f)) + fadeIn(),
                    exit = scaleOut() + fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AfroOrange.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, AfroOrange.copy(alpha = 0.3f)),
                        modifier = Modifier.afroSpringClickable(haptic = AfroHapticKind.SELECTION) {
                            monthNavDirection = if (YearMonth.from(today).isAfter(currentMonth)) 1 else -1
                            selectedDate = today
                            currentMonth = YearMonth.from(today)
                        }
                    ) {
                        Text(
                            text = tr("Aujourd'hui", "Today", "Hoy"),
                            color = afroReadableAccent(),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = if (showInfoPopover) AfroBurgundy else cardBg,
                    border = BorderStroke(1.dp, if (showInfoPopover) AfroBurgundy else afroReadableAccent().copy(alpha = 0.35f)),
                    modifier = Modifier
                        .size(40.dp)
                        .afroSpringClickable(haptic = AfroHapticKind.SELECTION) {
                            showInfoPopover = !showInfoPopover
                        }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_solar_info_circle_linear),
                            contentDescription = tr("Astuces", "Tips", "Consejos"),
                            tint = if (showInfoPopover) Color.White else afroReadableAccent(),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        val wide = rememberIsWideLayout()
        val calendarCard: @Composable () -> Unit = {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Month Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = subtleBg,
                                modifier = Modifier
                                    .size(34.dp)
                                    .afroSpringClickable(haptic = AfroHapticKind.SELECTION) {
                                        monthNavDirection = -1
                                        currentMonth = currentMonth.minusMonths(1)
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_solar_alt_arrow_left_linear),
                                        contentDescription = "Mois précédent",
                                        tint = titleColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            AnimatedContent(
                                targetState = monthTitle,
                                transitionSpec = {
                                    val dir = monthNavDirection
                                    (slideInHorizontally(tween(240)) { it * dir / 2 } + fadeIn(tween(240)))
                                        .togetherWith(slideOutHorizontally(tween(180)) { -it * dir / 2 } + fadeOut(tween(180)))
                                },
                                label = "calendarMonthTitle"
                            ) { title ->
                                Text(
                                    text = title,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = titleColor
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = subtleBg,
                                modifier = Modifier
                                    .size(34.dp)
                                    .afroSpringClickable(haptic = AfroHapticKind.SELECTION) {
                                        monthNavDirection = 1
                                        currentMonth = currentMonth.plusMonths(1)
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_solar_alt_arrow_right_linear),
                                        contentDescription = "Mois suivant",
                                        tint = titleColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Weekday names (Lun..Dim)
                        val weekdays = listOf("Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim")
                        Row(modifier = Modifier.fillMaxWidth()) {
                            weekdays.forEach { dayName ->
                                Text(
                                    text = dayName,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = mutedColor,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Animated Month Grid with Vertical Pill Cells
                        AnimatedContent(
                            targetState = currentMonth,
                            transitionSpec = {
                                val dir = monthNavDirection
                                (slideInHorizontally(tween(260)) { it * dir / 3 } + fadeIn(tween(260)))
                                    .togetherWith(slideOutHorizontally(tween(180)) { -it * dir / 3 } + fadeOut(tween(180)))
                            },
                            label = "calendarMonthGrid"
                        ) { month ->
                            val firstDayOfMonth = month.atDay(1)
                            val leadingEmptySlots = (firstDayOfMonth.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
                            val totalDays = month.lengthOfMonth()
                            val totalCells = leadingEmptySlots + totalDays
                            val rows = (totalCells + 6) / 7

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (row in 0 until rows) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        for (col in 0 until 7) {
                                            val cellIndex = row * 7 + col
                                            val dayNumber = cellIndex - leadingEmptySlots + 1
                                            if (dayNumber in 1..totalDays) {
                                                val date = month.atDay(dayNumber)
                                                val dateKey = date.toString()
                                                val isSelected = date == selectedDate
                                                val isToday = date == today
                                                val dayRecipes = mealsByDate[dateKey]
                                                    .orEmpty()
                                                    .mapNotNull { recipesById[it.recipeId] }

                                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                                CalendarVerticalPillDayCell(
                                                    dayNumber = dayNumber,
                                                    isSelected = isSelected,
                                                    isToday = isToday,
                                                    plannedRecipes = dayRecipes,
                                                    cardBg = cardBg,
                                                    subtleBg = subtleBg,
                                                    titleColor = titleColor,
                                                    modifier = Modifier.widthIn(max = 58.dp).fillMaxWidth(),
                                                    onClick = {
                                                        haptics.selectionTick()
                                                        selectedDate = date
                                                    }
                                                )
                                                }
                                            } else {
                                                Spacer(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(62.dp)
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
        // Landscape tablet: the calendar stays in sight next to the meals of the day.
        if (wide) {
            Box(
                modifier = Modifier
                    .weight(0.52f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, bottom = 24.dp)
            ) { calendarCard() }
        }
        LazyColumn(
            modifier = Modifier
                .weight(if (wide) 0.48f else 1f)
                .fillMaxHeight(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            flingBehavior = rememberSmoothFlingBehavior()
        ) {
            if (!wide) {
                item(key = "calendar_card") { calendarCard() }
            }

            // Selected Day Header + Action Buttons
            item(key = "selected_day_header") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AnimatedContent(
                        targetState = selectedDayTitle to selectedDayMeals.size,
                        transitionSpec = {
                            (slideInVertically(tween(220)) { it / 3 } + fadeIn(tween(220)))
                                .togetherWith(slideOutVertically(tween(150)) { -it / 3 } + fadeOut(tween(150)))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = "selectedDayHeaderAnim"
                    ) { (dayLabel, count) ->
                        Column {
                            Text(
                                text = dayLabel,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = titleColor
                            )
                            Text(
                                text = when (count) {
                                    0 -> tr("Aucune recette planifiée", "No recipes planned", "Sin recetas planificadas")
                                    1 -> tr("1 recette planifiée", "1 recipe planned", "1 receta planificada")
                                    else -> "$count recettes planifiées"
                                },
                                fontSize = 12.sp,
                                color = mutedColor
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(animationSpec = tween(220)),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectedDayMeals.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isDark) colorScheme.surfaceVariant else Color(0xFFEF4444).copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, if (isDark) colorScheme.outline else Color(0xFFEF4444).copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .afroSpringClickable(haptic = AfroHapticKind.SELECTION) {
                                        showClearDayConfirm = true
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_solar_trash_linear),
                                        contentDescription = null,
                                        tint = if (isDark) afroReadableAccent() else Color(0xFFEF4444),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = tr("Vider la liste", "Clear list", "Vaciar lista"),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) afroReadableAccent() else Color(0xFFEF4444),
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                haptics.selectionTick()
                                showAddRecipeSheet = true
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = AfroOrange),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_solar_add_linear),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            AutoFitButtonText(
                                text = tr("Ajouter", "Add", "Añadir"),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (selectedDayMeals.isEmpty()) {
                item(key = "empty_day_state") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(
                                fadeInSpec = tween(240),
                                fadeOutSpec = tween(180)
                            )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(AfroOrange.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_solar_calendar_linear),
                                    contentDescription = null,
                                    tint = afroReadableAccent(),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Text(
                                text = tr("Aucun plat prévu ce jour", "No meals planned for this day", "Sin platos para este día"),
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = titleColor
                            )
                            Text(
                                text = tr(
                                    "Ajoutez une ou plusieurs recettes à préparer pour cette journée.",
                                    "Add one or more recipes to cook on this day.",
                                    "Añade una o más recetas para este día."
                                ),
                                fontSize = 12.5.sp,
                                color = mutedColor,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(selectedDayMeals, key = { it.id }) { entry ->
                    val recipe = recipesById[entry.recipeId]
                    Box(
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(240),
                            placementSpec = spring(
                                dampingRatio = 0.78f,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            fadeOutSpec = tween(180)
                        )
                    ) {
                        PlannedMealCard(
                            entry = entry,
                            recipe = recipe,
                            onOpenRecipe = {
                                recipe?.let { onNavigateToRecipeDetail(it.id) }
                            },
                            onCycleSlot = {
                                haptics.selectionTick()
                                val currentIdx = MEAL_SLOT_SPECS.indexOfFirst {
                                    it.label.equals(entry.mealSlot, ignoreCase = true)
                                }
                                val nextSlot = MEAL_SLOT_SPECS[(currentIdx + 1) % MEAL_SLOT_SPECS.size].label
                                MealPlanRepository.updateMealSlot(selectedDateKey, entry.id, nextSlot)
                            },
                            onRemove = {
                                haptics.selectionTick()
                                pendingDeleteEntry = entry to recipe
                            }
                        )
                    }
                }
            }
        }
        }
        }

        // Animated Info Popover springing out from the top-right Info button
        AnimatedVisibility(
            visible = showInfoPopover,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(140)),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(20f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.20f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showInfoPopover = false }
                    .statusBarsPadding()
                    .padding(top = 60.dp, end = 20.dp, start = 20.dp),
                contentAlignment = Alignment.TopEnd
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, borderColor),
                    shadowElevation = 18.dp,
                    modifier = Modifier
                        .width(310.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                        .animateEnterExit(
                            enter = scaleIn(
                                initialScale = 0.25f,
                                transformOrigin = TransformOrigin(0.92f, 0f),
                                animationSpec = spring(
                                    dampingRatio = 0.68f,
                                    stiffness = Spring.StiffnessMedium
                                )
                            ) + fadeIn(tween(180)),
                            exit = scaleOut(
                                targetScale = 0.3f,
                                transformOrigin = TransformOrigin(0.92f, 0f),
                                animationSpec = tween(140)
                            ) + fadeOut(tween(140))
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(AfroOrange.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_solar_info_circle_linear),
                                        contentDescription = null,
                                        tint = afroReadableAccent(),
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Text(
                                    text = tr("Astuces du planning", "Planner Tips", "Consejos"),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = titleColor
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = subtleBg,
                                modifier = Modifier
                                    .size(26.dp)
                                    .afroSpringClickable(haptic = AfroHapticKind.SELECTION) {
                                        showInfoPopover = false
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_solar_close_linear),
                                        contentDescription = "Fermer",
                                        tint = mutedColor,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }

                        PlannerTipRow(
                            iconRes = R.drawable.ic_solar_calendar_linear,
                            title = tr("Choisir une journée", "Pick a day", "Elige un día"),
                            body = tr(
                                "Appuyez sur une date du calendrier pour voir ou modifier ses plats.",
                                "Tap any date to view or edit its planned meals.",
                                "Toca una fecha para ver o editar sus platos."
                            ),
                            titleColor = titleColor,
                            mutedColor = mutedColor
                        )
                        PlannerTipRow(
                            iconRes = R.drawable.ic_solar_add_linear,
                            title = tr("Ajouter plusieurs plats", "Add multiple dishes", "Añadir varios platos"),
                            body = tr(
                                "Touchez + Ajouter, sélectionnez vos recettes puis validez avec Terminer.",
                                "Tap + Add, pick your recipes and tap Done when finished.",
                                "Toca + Añadir, elige tus recetas y pulsa Listo."
                            ),
                            titleColor = titleColor,
                            mutedColor = mutedColor
                        )
                        PlannerTipRow(
                            iconRes = R.drawable.ic_solar_cat_fork_knife_outline,
                            title = tr("Changer le moment", "Switch meal time", "Cambiar momento"),
                            body = tr(
                                "Appuyez sur le badge (Déjeuner, Dîner…) d’une carte pour changer son créneau.",
                                "Tap the meal badge on any card to switch its slot.",
                                "Toca la insignia de una tarjeta para cambiar su momento."
                            ),
                            titleColor = titleColor,
                            mutedColor = mutedColor
                        )
                        PlannerTipRow(
                            iconRes = R.drawable.ic_solar_trash_linear,
                            title = tr("Ouvrir ou retirer", "Open or remove", "Abrir o quitar"),
                            body = tr(
                                "Touchez une carte pour ouvrir la recette, ou la corbeille pour la retirer.",
                                "Tap a card to open the recipe, or the trash icon to remove it.",
                                "Toca una tarjeta para abrirla o la papelera para quitarla."
                            ),
                            titleColor = titleColor,
                            mutedColor = mutedColor
                        )
                    }
                }
            }
        }
    }

    pendingDeleteEntry?.let { (entry, recipe) ->
        AlertDialog(
            onDismissRequest = { pendingDeleteEntry = null },
            containerColor = cardBg,
            shape = RoundedCornerShape(24.dp),
            icon = {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444).copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_solar_trash_linear),
                        contentDescription = null,
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(22.dp)
                    )
                }
            },
            title = {
                Text(
                    text = tr("Retirer du planning ?", "Remove from planner?", "¿Quitar del planificador?"),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = titleColor
                )
            },
            text = {
                val dishName = recipe?.name ?: "cette recette"
                Text(
                    text = tr(
                        "Voulez-vous vraiment retirer « $dishName » du $selectedDayTitle ?",
                        "Do you really want to remove \"$dishName\" from $selectedDayTitle?",
                        "¿Seguro que quieres quitar \"$dishName\"?"
                    ),
                    fontSize = 13.5.sp,
                    color = mutedColor,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.selectionTick()
                        MealPlanRepository.removeMeal(selectedDateKey, entry.id)
                        pendingDeleteEntry = null
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                ) {
                    AutoFitButtonText(
                        text = tr("Supprimer", "Remove", "Eliminar"),
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteEntry = null }) {
                    AutoFitButtonText(
                        text = tr("Annuler", "Cancel", "Cancelar"),
                        color = mutedColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }

    if (showClearDayConfirm) {
        AlertDialog(
            onDismissRequest = { showClearDayConfirm = false },
            containerColor = cardBg,
            shape = RoundedCornerShape(24.dp),
            icon = {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444).copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_solar_trash_linear),
                        contentDescription = null,
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(22.dp)
                    )
                }
            },
            title = {
                Text(
                    text = tr("Vider la liste ?", "Clear this day?", "¿Vaciar la lista?"),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = titleColor
                )
            },
            text = {
                Text(
                    text = tr(
                        "Toutes les recettes planifiées pour le $selectedDayTitle seront retirées.",
                        "All recipes planned for $selectedDayTitle will be removed.",
                        "Se eliminarán todas las recetas planificadas para este día."
                    ),
                    fontSize = 13.5.sp,
                    color = mutedColor,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.selectionTick()
                        MealPlanRepository.clearDay(selectedDateKey)
                        showClearDayConfirm = false
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                ) {
                    AutoFitButtonText(
                        text = tr("Vider", "Clear", "Vaciar"),
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDayConfirm = false }) {
                    AutoFitButtonText(
                        text = tr("Annuler", "Cancel", "Cancelar"),
                        color = mutedColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }

    if (showAddRecipeSheet) {
        AddMealRecipeBottomSheet(
            recipes = recipes,
            alreadyPlannedRecipeIds = plannedRecipeIdsForDay,
            selectedDayLabel = selectedDayTitle,
            isDark = isDark,
            onDismiss = { showAddRecipeSheet = false },
            onSelectRecipe = { recipe, slot ->
                val added = MealPlanRepository.addMeal(
                    dateKey = selectedDateKey,
                    recipeId = recipe.id,
                    mealSlot = slot
                )
                if (added) {
                    haptics.actionSuccess()
                }
            }
        )
    }
}

@Composable
private fun PlannerTipRow(
    @DrawableRes iconRes: Int,
    title: String,
    body: String,
    titleColor: Color,
    mutedColor: Color
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(AfroOrange.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = afroReadableAccent(),
                modifier = Modifier.size(15.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = titleColor
            )
            Text(
                text = body,
                fontSize = 12.5.sp,
                lineHeight = 15.5.sp,
                color = mutedColor
            )
        }
    }
}

@Composable
private fun CalendarVerticalPillDayCell(
    dayNumber: Int,
    isSelected: Boolean,
    isToday: Boolean,
    plannedRecipes: List<Recipe>,
    cardBg: Color,
    subtleBg: Color,
    titleColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "calendarDayScale"
    )

    val hasMeals = plannedRecipes.isNotEmpty()
    val bgColor by animateColorAsState(
        targetValue = when {
            isSelected -> AfroOrange
            hasMeals -> AfroBurgundy.copy(alpha = 0.12f)
            isToday -> subtleBg
            else -> Color.Transparent
        },
        animationSpec = tween(220),
        label = "calendarDayBg"
    )
    val textColor by animateColorAsState(
        targetValue = when {
            isSelected -> Color.White
            isToday || hasMeals -> afroReadableAccent()
            else -> titleColor
        },
        animationSpec = tween(220),
        label = "calendarDayText"
    )
    val ringColor = if (isSelected) Color.White else cardBg

    Column(
        modifier = modifier
            .height(62.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .then(
                when {
                    isSelected -> Modifier
                    isToday -> Modifier.border(1.2.dp, AfroOrange.copy(alpha = 0.6f), RoundedCornerShape(50))
                    hasMeals -> Modifier.border(1.dp, AfroOrange.copy(alpha = 0.25f), RoundedCornerShape(50))
                    else -> Modifier
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "$dayNumber",
            fontSize = 12.5.sp,
            fontWeight = if (isSelected || isToday || hasMeals) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = textColor
        )

        if (hasMeals) {
            val preview = plannedRecipes.take(2)
            Box(
                modifier = Modifier.height(24.dp),
                contentAlignment = Alignment.Center
            ) {
                if (preview.size == 1) {
                    RecipeImageOrSkeleton(
                        model = preview[0].image,
                        contentDescription = preview[0].name,
                        contentScale = ContentScale.Crop,
                        iconSize = 12.dp,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, ringColor, CircleShape)
                    )
                } else {
                    Box(modifier = Modifier.width(34.dp).height(22.dp)) {
                        RecipeImageOrSkeleton(
                            model = preview[0].image,
                            contentDescription = preview[0].name,
                            contentScale = ContentScale.Crop,
                            iconSize = 10.dp,
                            modifier = Modifier
                                .size(20.dp)
                                .align(Alignment.CenterStart)
                                .zIndex(2f)
                                .clip(CircleShape)
                                .border(1.5.dp, ringColor, CircleShape)
                        )
                        RecipeImageOrSkeleton(
                            model = preview[1].image,
                            contentDescription = preview[1].name,
                            contentScale = ContentScale.Crop,
                            iconSize = 10.dp,
                            modifier = Modifier
                                .size(20.dp)
                                .align(Alignment.CenterEnd)
                                .zIndex(1f)
                                .clip(CircleShape)
                                .border(1.5.dp, ringColor, CircleShape)
                        )
                    }
                }
            }
        } else {
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun PlannedMealCard(
    entry: PlannedMealEntry,
    recipe: Recipe?,
    onOpenRecipe: () -> Unit,
    onCycleSlot: () -> Unit,
    onRemove: () -> Unit
) {
    val slotSpec = remember(entry.mealSlot) {
        MEAL_SLOT_SPECS.firstOrNull {
            it.label.equals(entry.mealSlot, ignoreCase = true) ||
                entry.mealSlot.startsWith("Petit", ignoreCase = true) && it.label.startsWith("Petit")
        } ?: MEAL_SLOT_SPECS[1]
    }
    val dominantBg = rememberDominantDishColor(
        imageUrl = recipe?.image.orEmpty(),
        fallbackColor = Color(0xFF3A2A22)
    )
    val shortPrepTime = remember(recipe?.prepTime) {
        recipe?.prepTime.orEmpty()
            .substringBefore("(")
            .substringBefore("+")
            .substringBefore("·")
            .substringBefore("/")
            .trim()
            .ifBlank { recipe?.prepTime.orEmpty().trim() }
    }
    val cleanRegion = remember(recipe?.region) {
        recipe?.region.orEmpty().substringBefore(" (").substringBefore(" /").trim()
    }
    val metaHighlight = remember(shortPrepTime, cleanRegion) {
        listOfNotNull(
            shortPrepTime.takeIf { it.isNotBlank() },
            cleanRegion.takeIf { it.isNotBlank() }
        ).joinToString(" · ")
    }
    val subtitleText = remember(recipe?.description, recipe?.category) {
        recipe?.description?.takeIf { it.isNotBlank() }
            ?: recipe?.category?.takeIf { it.isNotBlank() }
            ?: ""
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = dominantBg,
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .afroSpringClickable(pressedScale = 0.97f, haptic = AfroHapticKind.SELECTION) {
                if (recipe != null) onOpenRecipe()
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RecipeImageOrSkeleton(
                model = recipe?.image,
                contentDescription = recipe?.name ?: "Recette",
                contentScale = ContentScale.Crop,
                iconSize = 26.dp,
                modifier = Modifier
                    .size(102.dp)
                    .clip(RoundedCornerShape(18.dp))
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(102.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = recipe?.name ?: "Recette",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.22f),
                        modifier = Modifier.afroSpringClickable(haptic = AfroHapticKind.SELECTION) {
                            onCycleSlot()
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = slotSpec.iconRes),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = entry.mealSlot,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (subtitleText.isNotBlank()) {
                    Text(
                        text = subtitleText,
                        fontSize = 12.5.sp,
                        lineHeight = 16.5.sp,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = metaHighlight.ifBlank { recipe?.category.orEmpty() },
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.24f),
                        modifier = Modifier
                            .size(34.dp)
                            .afroSpringClickable(haptic = AfroHapticKind.SELECTION) { onRemove() }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_solar_trash_linear),
                                contentDescription = "Retirer",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddMealRecipeBottomSheet(
    recipes: List<Recipe>,
    alreadyPlannedRecipeIds: Set<String>,
    selectedDayLabel: String,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onSelectRecipe: (Recipe, String) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val haptics = rememberAfroHaptics()
    val sheetBg = if (isDark) colorScheme.surface else Color.White
    val borderColor = if (isDark) colorScheme.outline else Color(0xFFE2E8F0)
    val titleColor = colorScheme.onSurface
    val mutedColor = colorScheme.onSurfaceVariant

    var query by remember { mutableStateOf("") }
    var searchOpen by remember { mutableStateOf(false) }
    var selectedSlot by remember { mutableStateOf(MEAL_SLOT_SPECS[1].label) }

    val filtered = remember(recipes, query) {
        val q = query.trim()
        if (q.isBlank()) recipes
        else recipes.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.category.contains(q, ignoreCase = true) ||
                it.region.contains(q, ignoreCase = true)
        }
    }

    val sheetMaxHeight = (LocalConfiguration.current.screenHeightDp * 0.72f).coerceAtLeast(380f).dp
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()

    val dismissWithAnimation: () -> Unit = {
        coroutineScope.launch {
            sheetState.hide()
        }.invokeOnCompletion {
            if (!sheetState.isVisible) {
                onDismiss()
            }
        }
    }

    AfroSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = sheetBg,
        scrimColor = afroScrim()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = sheetMaxHeight)
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = tr("Planifier une recette", "Plan a recipe", "Planificar receta"),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = titleColor,
                        modifier = Modifier.nexaTitleEmphasis()
                    )
                    Text(
                        text = selectedDayLabel,
                        fontSize = 12.5.sp,
                        color = mutedColor
                    )
                }
                EditorialSearchButton(open = searchOpen, onToggle = { searchOpen = !searchOpen; if (!searchOpen) query = "" })
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = tr("Moment du repas", "Meal time", "Momento del día"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = mutedColor
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MEAL_SLOT_SPECS) { spec ->
                            val active = spec.label == selectedSlot
                            val chipBg by animateColorAsState(
                                targetValue = if (active) AfroOrange else colorScheme.surfaceVariant,
                                animationSpec = tween(200),
                                label = "slotChipBg"
                            )
                            val chipTextColor by animateColorAsState(
                                targetValue = if (active) Color.White else titleColor,
                                animationSpec = tween(200),
                                label = "slotChipText"
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = chipBg,
                                border = if (active) null else BorderStroke(1.dp, borderColor),
                                modifier = Modifier.afroSpringClickable(haptic = AfroHapticKind.SELECTION) {
                                    haptics.selectionTick()
                                    selectedSlot = spec.label
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = spec.iconRes),
                                        contentDescription = null,
                                        tint = if (active) Color.White else afroReadableAccent(),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = spec.label,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = chipTextColor
                                    )
                                }
                            }
                        }
                    }
                }

                EditorialSearchReveal(
                    open = searchOpen,
                    onClose = { searchOpen = false },
                    topSpacing = 0.dp,
                    value = query,
                    onValueChange = { query = it },
                    placeholder = tr("Rechercher un plat...", "Search a dish...", "Buscar un plato...")
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = 82.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { recipe ->
                        val alreadyPlanned = alreadyPlannedRecipeIds.contains(recipe.id)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isDark) colorScheme.surfaceVariant else Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (alreadyPlanned) 0.58f else 1f)
                                .clickable(enabled = !alreadyPlanned) {
                                    onSelectRecipe(recipe, selectedSlot)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                RecipeImageOrSkeleton(
                                    model = recipe.image,
                                    contentDescription = recipe.name,
                                    contentScale = ContentScale.Crop,
                                    iconSize = 20.dp,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = recipe.name,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = titleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (alreadyPlanned) {
                                            tr("Déjà planifié ce jour", "Already planned today", "Ya planificado hoy")
                                        } else {
                                            "${recipe.category} • ${recipe.prepTime}"
                                        },
                                        fontSize = 12.5.sp,
                                        color = if (alreadyPlanned) afroReadableAccent() else mutedColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    painter = painterResource(
                                        id = if (alreadyPlanned) {
                                            R.drawable.ic_solar_check_circle_linear
                                        } else {
                                            R.drawable.ic_solar_add_linear
                                        }
                                    ),
                                    contentDescription = if (alreadyPlanned) "Déjà planifié" else "Ajouter",
                                    tint = if (alreadyPlanned) mutedColor else afroReadableAccent(),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            val doneInteractionSource = remember { MutableInteractionSource() }
            val isDonePressed by doneInteractionSource.collectIsPressedAsState()
            val doneScale by animateFloatAsState(
                targetValue = if (isDonePressed) 0.94f else 1f,
                animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                label = "doneBtnScale"
            )

            Button(
                onClick = {
                    haptics.selectionTick()
                    dismissWithAnimation()
                },
                interactionSource = doneInteractionSource,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = AfroOrange),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp, pressedElevation = 4.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
                    .height(46.dp)
                    .graphicsLayer {
                        scaleX = doneScale
                        scaleY = doneScale
                    }
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_solar_check_circle_linear),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
                AutoFitButtonText(
                    text = tr("Terminer", "Done", "Listo"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
        }
    }
}
