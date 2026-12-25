package com.afrocuisto.app.ui.screens.recipe

import com.afrocuisto.app.data.shopping.avoidedIn
import com.afrocuisto.app.ui.tips.AppTip
import com.afrocuisto.app.ui.tips.tipAnchor
import com.afrocuisto.app.ui.tips.TipSurface
import com.afrocuisto.app.ui.tips.TipSurfaceCover
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.fillMaxHeight
import com.afrocuisto.app.ui.components.rememberIsWideLayout
import com.afrocuisto.app.ui.components.AfroSheet
import com.afrocuisto.app.ui.theme.findActivity
import com.afrocuisto.app.voice.RecipeVoiceGuide
import com.afrocuisto.app.voice.VoiceCommand
import com.afrocuisto.app.voice.GuideListening
import com.afrocuisto.app.ui.components.VoiceGuideBar
import com.afrocuisto.app.ui.components.VoiceGuideButton
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.core.app.ActivityCompat
import kotlin.math.roundToInt
import android.content.Intent
import com.afrocuisto.app.ui.screens.home.BLOCK_CHEF_NOTES
import com.afrocuisto.app.ui.screens.home.BLOCK_INGREDIENTS
import com.afrocuisto.app.ui.screens.home.BLOCK_STEPS
import com.afrocuisto.app.ui.screens.home.BLOCK_SUGGESTIONS
import com.afrocuisto.app.ui.screens.home.RecipePageSettings
import com.afrocuisto.app.ui.screens.home.SECTION_RECIPE_PAGE
import com.afrocuisto.app.ui.screens.home.pageSettings
import com.afrocuisto.app.ui.theme.AfroDarkBody
import com.afrocuisto.app.ui.theme.md_theme_dark_onSurfaceVariant
import com.afrocuisto.app.ui.theme.md_theme_dark_onSurface
import com.afrocuisto.app.ui.theme.md_theme_dark_outline
import com.afrocuisto.app.ui.theme.md_theme_dark_surface
import com.afrocuisto.app.ui.theme.md_theme_dark_background
import com.afrocuisto.app.ui.theme.afroReadableAccent

import com.afrocuisto.app.ui.components.AutoFitButtonText

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.afrocuisto.app.R
import com.afrocuisto.app.data.kids.KidsMoment
import com.afrocuisto.app.data.kids.kidsMomentOf
import com.afrocuisto.app.ui.screens.kids.CloudTopShape
import com.afrocuisto.app.ui.screens.kids.KidsAdviceCard
import com.afrocuisto.app.ui.screens.kids.KokotPeeking
import com.afrocuisto.app.ui.screens.kids.kidsTones
import com.afrocuisto.app.data.model.Ingredient
import com.afrocuisto.app.data.shopping.Need
import com.afrocuisto.app.data.shopping.ingredientExactQuantity
import com.afrocuisto.app.data.shopping.ingredientLabel
import com.afrocuisto.app.data.shopping.linesToBuy
import com.afrocuisto.app.data.shopping.needOf
import com.afrocuisto.app.data.repository.RECIPE_PHASE_COOKING
import com.afrocuisto.app.data.repository.RECIPE_PHASE_PREPARATION
import com.afrocuisto.app.data.repository.RecipePreparationProgress
import com.afrocuisto.app.data.repository.RecipeProgressRepository
import com.afrocuisto.app.data.repository.MealPlanRepository
import com.afrocuisto.app.data.repository.RecipeRepository
import com.afrocuisto.app.data.repository.ShoppingRepository
import com.afrocuisto.app.data.repository.UserPreferencesRepository
import com.afrocuisto.app.data.repository.UserPreferencesState
import com.afrocuisto.app.service.CookingTimerService
import com.afrocuisto.app.ui.components.AfroHapticKind
import com.afrocuisto.app.ui.components.CookingTimerDockCard
import com.afrocuisto.app.ui.components.CookingTimerSheet
import com.afrocuisto.app.ui.components.TimerGauge
import com.afrocuisto.app.ui.components.TimerRoundButton
import com.afrocuisto.app.ui.components.formatTimerDuration
import com.afrocuisto.app.ui.components.timerDialFraction
import com.afrocuisto.app.ui.components.HighResCongratulationsOverlay
import com.afrocuisto.app.ui.components.RecipeImageOrSkeleton
import com.afrocuisto.app.ui.components.afroSpringClickable
import com.afrocuisto.app.ui.components.rememberIsTablet
import com.afrocuisto.app.ui.components.rememberSmoothFlingBehavior
import com.afrocuisto.app.ui.i18n.LocalAppLanguage
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.i18n.trLang
import com.afrocuisto.app.ui.i18n.translateCategory
import com.afrocuisto.app.ui.i18n.translateDifficulty
import com.afrocuisto.app.ui.theme.AfroCrimson
import com.afrocuisto.app.ui.theme.AfroOrange
import com.afrocuisto.app.ui.theme.DifficultyEasy
import com.afrocuisto.app.ui.theme.DifficultyHard
import com.afrocuisto.app.ui.theme.DifficultyMedium
import com.afrocuisto.app.ui.theme.ExpressivePillShape
import com.afrocuisto.app.ui.theme.NexaFontFamily
import com.afrocuisto.app.ui.theme.StarGold
import com.afrocuisto.app.ui.theme.isAfroDarkTheme
import com.afrocuisto.app.ui.theme.nexaTitleEmphasis
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

/** Longest comfortable line of text for a step, whatever the width of the screen. */
private val StepsMaxWidth = 760.dp

private data class RecipeDetailPalette(
    val sheet: Color,
    val elevatedCard: Color,
    val warmSurface: Color,
    val warmBorder: Color,
    val border: Color,
    val ink: Color,
    val secondary: Color,
    val muted: Color,
    val emeraldSoft: Color,
    val emeraldBorder: Color
)

@Composable
private fun rememberRecipePalette(isDark: Boolean, kidsMoment: KidsMoment?): RecipeDetailPalette {
    return remember(isDark, kidsMoment) {
        if (kidsMoment != null) {
            val tones = kidsTones(kidsMoment, isDark)
            RecipeDetailPalette(
                sheet = tones.page, elevatedCard = tones.card, warmSurface = tones.card, warmBorder = tones.line,
                border = tones.line, ink = tones.ink, secondary = tones.text, muted = tones.quiet,
                emeraldSoft = tones.card, emeraldBorder = tones.line
            )
        } else if (isDark) {
            RecipeDetailPalette(
                sheet = md_theme_dark_background,
                elevatedCard = md_theme_dark_surface,
                warmSurface = md_theme_dark_surface,
                warmBorder = md_theme_dark_outline,
                border = md_theme_dark_outline,
                ink = md_theme_dark_onSurface,
                secondary = AfroDarkBody,
                muted = md_theme_dark_onSurfaceVariant,
                emeraldSoft = Color(0xFF2D1416),
                emeraldBorder = Color(0xFF5C2327)
            )
        } else {
            RecipeDetailPalette(
                sheet = Color(0xFFFFFFFF),
                elevatedCard = Color(0xFFFAF9F6),
                warmSurface = Color(0xFFFFF6EE),
                warmBorder = Color(0xFFF6E5D5),
                border = Color(0xFFEBE7E0),
                ink = Color(0xFF19221D),
                secondary = Color(0xFF4F5A53),
                muted = Color(0xFF7B847E),
                emeraldSoft = Color(0xFFFCECE8),
                emeraldBorder = Color(0xFFF5D5CE)
            )
        }
    }
}

private data class ParsedDuration(
    val seconds: Int,
    val label: String
)

private fun parseDurationFromText(text: String): ParsedDuration? {
    if (text.isBlank()) return null
    val regex = Regex("(\\d+)\\s*(?:à\\s*(\\d+)\\s*)?(h(?:eures?)?|min(?:utes?)?|sec(?:ondes?)?)", RegexOption.IGNORE_CASE)
    val match = regex.find(text) ?: return null
    val baseValue = match.groupValues[2].toIntOrNull() ?: match.groupValues[1].toIntOrNull() ?: return null
    val unitRaw = match.groupValues[3].lowercase()
    return when {
        unitRaw.startsWith("h") -> ParsedDuration(
            seconds = (baseValue * 3600).coerceAtLeast(60),
            label = "$baseValue h"
        )
        unitRaw.startsWith("sec") -> ParsedDuration(
            seconds = baseValue.coerceAtLeast(10),
            label = "$baseValue s"
        )
        else -> ParsedDuration(
            seconds = (baseValue * 60).coerceAtLeast(60),
            label = "$baseValue min"
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun RecipeDetailScreen(
    recipeId: String,
    onBack: () -> Unit,
    onNavigateToMarket: () -> Unit = {},
    onNavigateToRecipeDetail: (String) -> Unit = {},
    repository: RecipeRepository = remember { RecipeRepository() },
    shoppingRepository: ShoppingRepository = remember { ShoppingRepository() },
    userPreferencesRepository: UserPreferencesRepository? = null,
    initialUserPrefs: UserPreferencesState = UserPreferencesState(),
    /** Opened from the children's page: the same recipe, in its colours. */
    isForKids: Boolean = false
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val isDark = isAfroDarkTheme()
    val currentLang = LocalAppLanguage.current
    val prefsRepo = userPreferencesRepository ?: remember { UserPreferencesRepository(context.applicationContext) }
    val userPrefs by prefsRepo.preferencesFlow.collectAsState(initial = initialUserPrefs)

    val allRecipes by repository.recipes.collectAsState(initial = emptyList())
    val recipe = remember(recipeId, allRecipes) {
        allRecipes.find { it.id == recipeId } ?: repository.getRecipeById(recipeId)
    }
    val kidsMoment = if (isForKids) recipe?.let(::kidsMomentOf) else null
    val palette = rememberRecipePalette(isDark, kidsMoment)
    val favoriteIds by repository.favoriteIds.collectAsState(initial = emptySet())
    val homeSections by repository.homeSections.collectAsState(initial = emptyList())
    val pageSettings = remember(homeSections) {
        homeSections.pageSettings(SECTION_RECIPE_PAGE, RecipePageSettings())
    }
    val pageBlocks = remember(pageSettings) { pageSettings.orderedBlocks() }
    val shoppingItems by shoppingRepository.items.collectAsState()
    val timerState by CookingTimerService.timerState.collectAsState()

    LaunchedEffect(recipeId) {
        repository.refreshFromSupabase()
    }

    if (recipe == null) {
        Box(modifier = Modifier.fillMaxSize().background(palette.sheet), contentAlignment = Alignment.Center) {
            Text("Recette introuvable", color = palette.ink, fontWeight = FontWeight.Bold)
        }
        return
    }

    val scrollState = rememberScrollState()
    LaunchedEffect(recipe.id) {
        scrollState.scrollTo(0)
    }
    val savedProgressMap by RecipeProgressRepository.progressMap.collectAsState()
    val savedProgress = savedProgressMap[recipe.id]

    // Opened from the meal planner: the quantities follow the planned number of people.
    val plannedServings = remember(recipe.id) { MealPlanRepository.takeOpenedServings(recipe.id) }
    var servings by remember(recipe.id) { mutableIntStateOf(savedProgress?.servings ?: plannedServings ?: userPrefs.defaultServings) }
    var hasAppliedInitialPrefServings by remember(recipe.id) { mutableStateOf(savedProgress != null || plannedServings != null) }
    LaunchedEffect(userPrefs.defaultServings) {
        if (!hasAppliedInitialPrefServings && userPrefs.defaultServings != 4) {
            servings = userPrefs.defaultServings
            hasAppliedInitialPrefServings = true
        }
    }
    var checkedIngredients by remember(recipe.id) {
        mutableStateOf(savedProgress?.checkedIngredientIndices ?: emptySet())
    }
    var recentlyAddedNames by remember(recipe.id) { mutableStateOf(emptySet<String>()) }
    var addedToastCount by remember(recipe.id) { mutableIntStateOf(0) }
    var addedToastVersion by remember(recipe.id) { mutableIntStateOf(0) }
    var showRatingModal by remember(recipe.id) { mutableStateOf(false) }
    var isHeroVideoPlaying by remember(recipe.id) { mutableStateOf(false) }
    val heroPagerState = rememberPagerState(pageCount = { 2 })
    LaunchedEffect(heroPagerState.currentPage) {
        if (heroPagerState.currentPage == 0 && isHeroVideoPlaying) {
            isHeroVideoPlaying = false
        }
    }

    val maxStepIndex = (recipe.steps.size - 1).coerceAtLeast(0)
    val initialActiveStep = (savedProgress?.activeStep ?: 0).coerceIn(0, maxStepIndex)
    val initialCompletedSteps = savedProgress?.completedStepIndices ?: emptySet()
    var activeStep by remember(recipe.id) {
        mutableIntStateOf(initialActiveStep)
    }
    var expandedStep by remember(recipe.id) {
        mutableStateOf(
            if (savedProgress != null && !savedProgress.isFinished && recipe.steps.isNotEmpty()) {
                initialActiveStep
            } else {
                null
            }
        )
    }
    var completedSteps by remember(recipe.id) {
        mutableStateOf(initialCompletedSteps)
    }
    var showAllIngredients by remember(recipe.id) { mutableStateOf(false) }
    var activeStepsPhase by remember(recipe.id) { mutableStateOf<RecipeStepsPhase?>(null) }
    var lastOpenedStepsPhase by remember(recipe.id) {
        mutableStateOf(
            when (savedProgress?.activePhase) {
                RECIPE_PHASE_COOKING -> RecipeStepsPhase.COOKING
                RECIPE_PHASE_PREPARATION -> RecipeStepsPhase.PREPARATION
                else -> null
            }
        )
    }
    val splitSteps = remember(recipe.steps) { splitRecipeSteps(recipe.steps) }
    var startedPhases by remember(recipe.id) {
        mutableStateOf(
            buildSet {
                val savedPhases = savedProgress?.startedPhases
                if (savedPhases != null) {
                    if (RECIPE_PHASE_PREPARATION in savedPhases) add(RecipeStepsPhase.PREPARATION)
                    if (RECIPE_PHASE_COOKING in savedPhases) add(RecipeStepsPhase.COOKING)
                } else if (savedProgress != null && !savedProgress.isFinished) {
                    val prepIdx = splitSteps.prepSteps.map { s -> s.originalIndex }
                    val cookIdx = splitSteps.cookSteps.map { s -> s.originalIndex }
                    if (savedProgress.completedStepIndices.any { it in prepIdx } ||
                        (savedProgress.activePhase == RECIPE_PHASE_PREPARATION && savedProgress.activeStep > 0)
                    ) {
                        add(RecipeStepsPhase.PREPARATION)
                    }
                    if (savedProgress.completedStepIndices.any { it in cookIdx } ||
                        savedProgress.activePhase == RECIPE_PHASE_COOKING
                    ) {
                        add(RecipeStepsPhase.COOKING)
                    }
                }
            }
        )
    }

    fun isPhaseInProgress(phase: RecipeStepsPhase): Boolean {
        val steps = if (phase == RecipeStepsPhase.COOKING) splitSteps.cookSteps else splitSteps.prepSteps
        val done = steps.count { it.originalIndex in completedSteps }
        return done < steps.size && (phase in startedPhases || done > 0)
    }
    // Phase the running timer was started from. Unknown once the screen has been left.
    var timerPhase by remember(recipe.id) { mutableStateOf<RecipeStepsPhase?>(null) }

    val openStepsPhase: (RecipeStepsPhase) -> Unit = { targetPhase ->
        activeStepsPhase = targetPhase
        lastOpenedStepsPhase = targetPhase
        val targetSteps = if (targetPhase == RecipeStepsPhase.PREPARATION) {
            splitSteps.prepSteps
        } else {
            splitSteps.cookSteps
        }
        val isStarted = targetPhase in startedPhases || targetSteps.any { it.originalIndex in completedSteps }
        if (isStarted) {
            val nextInPhase = targetSteps.firstOrNull { it.originalIndex !in completedSteps }?.originalIndex
                ?: targetSteps.firstOrNull()?.originalIndex
            if (nextInPhase != null) {
                activeStep = nextInPhase
                expandedStep = nextInPhase
            }
        }
    }

    // Sync state if updated externally from the native notification or in-app notification card
    LaunchedEffect(savedProgress?.updatedAtMillis) {
        val ext = savedProgress ?: return@LaunchedEffect
        val clampedStep = ext.activeStep.coerceIn(0, maxStepIndex)
        if (activeStep != clampedStep) activeStep = clampedStep
        if (completedSteps != ext.completedStepIndices) completedSteps = ext.completedStepIndices
        if (checkedIngredients != ext.checkedIngredientIndices) checkedIngredients = ext.checkedIngredientIndices
        if (servings != ext.servings) servings = ext.servings
        when (ext.activePhase) {
            RECIPE_PHASE_COOKING -> lastOpenedStepsPhase = RecipeStepsPhase.COOKING
            RECIPE_PHASE_PREPARATION -> lastOpenedStepsPhase = RecipeStepsPhase.PREPARATION
        }
    }

    // Persist preparation/cooking progress whenever user checks ingredients, starts a phase, advances steps, or switches phase
    LaunchedEffect(
        recipe.id,
        servings,
        checkedIngredients,
        activeStep,
        completedSteps,
        startedPhases,
        activeStepsPhase,
        lastOpenedStepsPhase,
        splitSteps
    ) {
        val prepIndices = splitSteps.prepSteps.map { it.originalIndex }
        val cookIndices = splitSteps.cookSteps.map { it.originalIndex }
        // Looking at a phase that is not running must not hide the one that is.
        val viewedPhase = activeStepsPhase ?: lastOpenedStepsPhase
        val trackedPhase = viewedPhase?.takeIf { isPhaseInProgress(it) }
            ?: RecipeStepsPhase.entries.firstOrNull { isPhaseInProgress(it) }
            ?: viewedPhase
        val phaseToSave = when (trackedPhase) {
            RecipeStepsPhase.COOKING -> RECIPE_PHASE_COOKING
            RecipeStepsPhase.PREPARATION -> RECIPE_PHASE_PREPARATION
            null -> when {
                cookIndices.isNotEmpty() && activeStep in cookIndices ->
                    RECIPE_PHASE_COOKING
                prepIndices.isNotEmpty() -> RECIPE_PHASE_PREPARATION
                cookIndices.isNotEmpty() -> RECIPE_PHASE_COOKING
                else -> ""
            }
        }
        val startedPhaseKeys = startedPhases.map {
            if (it == RecipeStepsPhase.COOKING) RECIPE_PHASE_COOKING else RECIPE_PHASE_PREPARATION
        }.toSet()
        val hasStartedAnyPhase = startedPhases.isNotEmpty() || completedSteps.isNotEmpty()
        val hasProgress = hasStartedAnyPhase || checkedIngredients.isNotEmpty()
        val currentSaved = RecipeProgressRepository.getProgress(recipe.id)
        if (!hasProgress) {
            if (currentSaved != null) {
                RecipeProgressRepository.clearProgress(recipe.id)
            }
            return@LaunchedEffect
        }
        val matchesSaved = currentSaved != null &&
            currentSaved.servings == servings &&
            currentSaved.checkedIngredientIndices == checkedIngredients &&
            currentSaved.activeStep == activeStep &&
            currentSaved.completedStepIndices == completedSteps &&
            currentSaved.activePhase == phaseToSave &&
            currentSaved.prepStepIndices == prepIndices &&
            currentSaved.cookStepIndices == cookIndices &&
            currentSaved.startedPhases == startedPhaseKeys
        if (!matchesSaved) {
            RecipeProgressRepository.saveProgress(
                RecipePreparationProgress(
                    recipeId = recipe.id,
                    recipeName = recipe.name,
                    recipeImage = recipe.image,
                    servings = servings,
                    checkedIngredientIndices = checkedIngredients,
                    totalIngredients = recipe.ingredients.count { needOf(it.name) != Need.ALWAYS_THERE },
                    activeStep = activeStep,
                    completedStepIndices = completedSteps,
                    totalSteps = recipe.steps.size,
                    activePhase = phaseToSave,
                    prepStepIndices = prepIndices,
                    cookStepIndices = cookIndices,
                    startedPhases = startedPhaseKeys
                )
            )
        }
    }
    var isDescriptionExpanded by remember(recipe.id) { mutableStateOf(false) }
    var isChefSecretExpanded by remember(recipe.id) { mutableStateOf(false) }
    var isNoteInputFocused by remember(recipe.id) { mutableStateOf(false) }
    var showSuccessCelebration by remember(recipe.id) { mutableStateOf(false) }
    LaunchedEffect(showSuccessCelebration) {
        if (showSuccessCelebration) {
            delay(5000L)
            showSuccessCelebration = false
        }
    }
    var showBelowFold by remember(recipe.id) { mutableStateOf(false) }
    LaunchedEffect(recipe.id) {
        androidx.compose.runtime.withFrameNanos { }
        showBelowFold = true
    }

    val cartIconBounce = remember { Animatable(1f) }
    val likeBounce = remember { Animatable(1f) }

    // Auto-hide toast banner after 5s
    LaunchedEffect(addedToastVersion) {
        if (addedToastVersion > 0) {
            delay(5000L)
            addedToastCount = 0
        }
    }

    // Water is never a purchase; salt and pepper are only added when ticked one by one.
    val needs = remember(recipe.ingredients) { recipe.ingredients.map { needOf(it.name) } }
    val listableIndices = remember(needs) { needs.indices.filter { needs[it] != Need.ALWAYS_THERE }.toSet() }
    val toBuyIndices = remember(needs) { needs.indices.filter { needs[it] == Need.TO_BUY }.toSet() }
    val checkedCount = checkedIngredients.count { it in listableIndices }
    val allIngredientsChecked = toBuyIndices.isNotEmpty() && checkedIngredients.containsAll(toBuyIndices)
    val pendingCartCount = remember(shoppingItems) { linesToBuy(shoppingItems) }

    val inCartIngredientNames = remember(shoppingItems, recipe.name, recentlyAddedNames) {
        val fromRepo = shoppingItems
            .filter { it.recipeName == null || it.recipeName.equals(recipe.name, ignoreCase = true) }
            .map { it.name.lowercase() }
            .toSet()
        fromRepo + recentlyAddedNames.map { it.lowercase() }
    }

    val defaultCookDuration = remember(recipe.cookTime, recipe.prepTime) {
        parseDurationFromText(recipe.cookTime)
            ?: parseDurationFromText(recipe.prepTime)
            ?: ParsedDuration(1800, "30 min")
    }

    val defaultPrepDuration = remember(recipe.prepTime) {
        parseDurationFromText(recipe.prepTime)
            ?: ParsedDuration(900, "15 min")
    }

    var showTimerSheet by remember(recipe.id) { mutableStateOf(false) }
    var customTimerMinutes by remember(recipe.id) {
        mutableIntStateOf((defaultCookDuration.seconds / 60).coerceIn(1, 240))
    }

    var customPrepTimerMinutes by remember(recipe.id) {
        mutableIntStateOf((defaultPrepDuration.seconds / 60).coerceIn(1, 240))
    }

    var showLiveUpdatePermissionDialog by remember { mutableStateOf(false) }
    var promptedLiveUpdateThisSession by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && timerState.isActive) {
                CookingTimerService.refreshNotification(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            CookingTimerService.refreshNotification(context)
            if (Build.VERSION.SDK_INT >= 36 &&
                !promptedLiveUpdateThisSession &&
                !CookingTimerService.canPostPromotedNotifications(context)
            ) {
                promptedLiveUpdateThisSession = true
                showLiveUpdatePermissionDialog = true
            }
        }
    }

    fun startRecipeTimer(stepTitle: String, seconds: Int) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        CookingTimerService.start(
            context = context,
            recipeName = recipe.name,
            stepTitle = stepTitle,
            seconds = seconds,
            recipeId = recipe.id
        )
        val hasPostNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        if (!hasPostNotif && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (Build.VERSION.SDK_INT >= 36 &&
            !promptedLiveUpdateThisSession &&
            !CookingTimerService.canPostPromotedNotifications(context)
        ) {
            promptedLiveUpdateThisSession = true
            showLiveUpdatePermissionDialog = true
        }
    }

    if (showLiveUpdatePermissionDialog) {
        AlertDialog(
            onDismissRequest = { showLiveUpdatePermissionDialog = false },
            title = {
                Text(
                    text = tr(
                        "Chrono en direct sur l'écran de verrouillage",
                        "Live timer on lock screen",
                        "Temporizador en vivo en pantalla de bloqueo"
                    ),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = tr(
                        "Activez « Mises à jour en direct » dans les paramètres de l'application pour afficher le compte à rebours en temps réel sur l'écran de verrouillage et dans la barre d'état.",
                        "Enable \"Live updates\" in app settings to show the real-time countdown on your lock screen and status bar.",
                        "Activa \"Actualizaciones en vivo\" en los ajustes de la app para mostrar la cuenta regresiva en tiempo real en la pantalla de bloqueo."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLiveUpdatePermissionDialog = false
                        runCatching {
                            context.startActivity(
                                CookingTimerService.buildPromotedNotificationSettingsIntent(context)
                            )
                        }
                    }
                ) {
                    AutoFitButtonText(tr("Activer", "Enable", "Activar"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLiveUpdatePermissionDialog = false }) {
                    AutoFitButtonText(tr("Plus tard", "Later", "Más tarde"))
                }
            }
        )
    }

    val isTimerActive = timerState.isActive

    val missingIngredientIndices = remember(recipe.ingredients, toBuyIndices, inCartIngredientNames) {
        toBuyIndices.filter { idx ->
            recipe.ingredients[idx].name.lowercase() !in inCartIngredientNames
        }.toSet()
    }

    val collapseProgress by remember {
        derivedStateOf { ((scrollState.value - 210f) / 170f).coerceIn(0f, 1f) }
    }

    val view = LocalView.current
    // On a tablet the photo is a card on the page: the status bar always sits on the page colour.
    val useLightStatusBarIcons = isDark || (collapseProgress < 0.55f && !rememberIsTablet())
    DisposableEffect(view, useLightStatusBarIcons, isDark, userPrefs.keepScreenOnInRecipe) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevKeepScreenOn = view.keepScreenOn
        view.keepScreenOn = userPrefs.keepScreenOnInRecipe
        controller?.isAppearanceLightStatusBars = !useLightStatusBarIcons
        onDispose {
            view.keepScreenOn = prevKeepScreenOn
            controller?.isAppearanceLightStatusBars = !isDark
        }
    }

    LaunchedEffect(completedSteps.size, recipe.steps.size) {
        if (recipe.steps.isNotEmpty() && completedSteps.size == recipe.steps.size) {
            prefsRepo.markRecipeCooked(recipe.id)
        }
    }

    fun addSelectedIngredientsToCart(indicesToAdd: Set<Int>) {
        if (indicesToAdd.isEmpty()) return
        val entries: List<Pair<Ingredient, String>> = indicesToAdd.filter { it in listableIndices }.sorted().map { idx ->
            val ing = recipe.ingredients[idx]
            ing to ingredientExactQuantity(ing, servings)
        }
        if (entries.isEmpty()) return

        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        val count = shoppingRepository.addRecipeIngredients(
            recipeName = recipe.name,
            entries = entries
        )
        recentlyAddedNames = recentlyAddedNames + entries.map { it.first.name }
        checkedIngredients = emptySet()
        addedToastCount = count
        addedToastVersion += 1

        coroutineScope.launch {
            cartIconBounce.snapTo(0.82f)
            cartIconBounce.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    val difficultyColor = remember(recipe.difficulty) {
        when (recipe.difficulty.lowercase()) {
            "facile" -> DifficultyEasy
            "difficile", "expert" -> DifficultyHard
            else -> DifficultyMedium
        }
    }

    val hasChefNotes = !recipe.techniqueDescription.isNullOrBlank() ||
        !recipe.diasporaSubstitutes.isNullOrBlank() ||
        !recipe.benefits.isNullOrBlank() ||
        !recipe.suggestedSides.isNullOrEmpty()

    val isTablet = rememberIsTablet()
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val baseHeroHeight = 380.dp
    val expandedHeroHeight = (configuration.screenHeightDp.dp * 0.74f).coerceAtLeast(520.dp)
    val maxHeroExpandPx = with(density) { (expandedHeroHeight - baseHeroHeight).coerceAtLeast(160.dp).toPx() }
    var isPhotoExpanded by remember(recipe.id) { mutableStateOf(false) }
    var isDraggingPhoto by remember(recipe.id) { mutableStateOf(false) }
    var dragOffsetPx by remember(recipe.id) { mutableFloatStateOf(0f) }
    var crossedExpandThreshold by remember(recipe.id) { mutableStateOf(false) }

    val displayedExpandPx by animateFloatAsState(
        targetValue = if (isDraggingPhoto) dragOffsetPx else if (isPhotoExpanded) maxHeroExpandPx else 0f,
        animationSpec = if (isDraggingPhoto) snap() else spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "recipeHeroExpandPx"
    )
    val photoExpandProgress = (displayedExpandPx / maxHeroExpandPx.coerceAtLeast(1f)).coerceIn(0f, 1f)

    val snapPhotoTo: (Boolean) -> Unit = { expand ->
        isDraggingPhoto = false
        isPhotoExpanded = expand
        crossedExpandThreshold = expand
        dragOffsetPx = if (expand) maxHeroExpandPx else 0f
    }

    BackHandler(enabled = !isTablet && isPhotoExpanded) {
        snapPhotoTo(false)
    }

    val photoPullNestedScroll = remember(recipe.id, maxHeroExpandPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (isTablet || source != NestedScrollSource.UserInput) return Offset.Zero
                if ((isPhotoExpanded || dragOffsetPx > 0f) && available.y < 0f) {
                    isDraggingPhoto = true
                    val next = (dragOffsetPx + available.y).coerceIn(0f, maxHeroExpandPx)
                    val consumedY = next - dragOffsetPx
                    dragOffsetPx = next
                    if (next <= 0f) {
                        isPhotoExpanded = false
                        isDraggingPhoto = false
                        crossedExpandThreshold = false
                    }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (isTablet || source != NestedScrollSource.UserInput) return Offset.Zero
                if (scrollState.value == 0 && available.y > 0f) {
                    isDraggingPhoto = true
                    val next = (dragOffsetPx + available.y * 0.9f).coerceIn(0f, maxHeroExpandPx)
                    val threshold = maxHeroExpandPx * 0.35f
                    if (!crossedExpandThreshold && next >= threshold) {
                        crossedExpandThreshold = true
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    } else if (crossedExpandThreshold && next < threshold) {
                        crossedExpandThreshold = false
                    }
                    dragOffsetPx = next
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (isTablet) return Velocity.Zero
                if (isPhotoExpanded || dragOffsetPx > 0f) {
                    if (available.y < 0f) {
                        val shouldStayExpanded = isPhotoExpanded &&
                            dragOffsetPx >= maxHeroExpandPx * 0.85f &&
                            available.y > -450f
                        snapPhotoTo(shouldStayExpanded)
                        return available
                    }
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (isTablet) return Velocity.Zero
                if (isDraggingPhoto || (dragOffsetPx > 0f && dragOffsetPx < maxHeroExpandPx)) {
                    val shouldExpand = if (isPhotoExpanded) {
                        dragOffsetPx >= maxHeroExpandPx * 0.78f && available.y > -450f
                    } else {
                        dragOffsetPx >= maxHeroExpandPx * 0.35f ||
                            (dragOffsetPx >= maxHeroExpandPx * 0.15f && available.y > 700f)
                    }
                    snapPhotoTo(shouldExpand)
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    val heroMediaSection: @Composable (Modifier, Boolean) -> Unit = { heroModifier, parallax ->
        val hasVideoUrl = pageSettings.showVideo && !recipe.videoUrl.isNullOrBlank()
        Box(modifier = heroModifier) {
            HorizontalPager(
                state = heroPagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .systemGestureExclusion(),
                userScrollEnabled = true
            ) { page ->
                if (page == 0) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        RecipeImageOrSkeleton(
                            model = recipe.image,
                            contentDescription = recipe.name,
                            iconSize = 44.dp,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    if (parallax) {
                                        translationY = scrollState.value * 0.38f
                                    }
                                },
                            contentScale = ContentScale.Crop
                        )

                        // Top atmospheric scrim for status bar & floating buttons
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .align(Alignment.TopCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Black.copy(alpha = 0.52f), Color.Transparent)
                                    )
                                )
                        )

                        // Bottom editorial scrim for badges & smooth sheet transition
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(145.dp)
                                .align(Alignment.BottomCenter)
                                .graphicsLayer {
                                    alpha = if (parallax) (1f - photoExpandProgress * 1.4f).coerceIn(0f, 1f) else 1f
                                }
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.58f))
                                    )
                                )
                        )
                    }
                } else {
                    RecipeHeroVideoSlide(
                        recipe = recipe,
                        isPlaying = isHeroVideoPlaying,
                        onPlayingChange = { isHeroVideoPlaying = it },
                        bottomControlsPadding = if (parallax) 38.dp else 18.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            if (!(heroPagerState.currentPage == 1 && isHeroVideoPlaying)) {
                // Hero Floating Badges Row + Slide Indicator
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = if (parallax) (1f - photoExpandProgress * 1.6f).coerceIn(0f, 1f) else 1f
                        }
                        .padding(
                            start = 20.dp,
                            end = 20.dp,
                            bottom = if (parallax) 38.dp else 18.dp
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    ) {
                        Surface(
                            onClick = { showRatingModal = true },
                            shape = ExpressivePillShape,
                            color = palette.sheet.copy(alpha = 0.94f),
                            shadowElevation = 4.dp,
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = StarGold,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = String.format(Locale.FRENCH, "%.1f", recipe.rating),
                                    color = palette.ink,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "  ·  ${translateCategory(recipe.category, currentLang)}",
                                    color = palette.muted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            shape = ExpressivePillShape,
                            color = Color.Black.copy(alpha = 0.52f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(difficultyColor)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = translateDifficulty(recipe.difficulty, currentLang),
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Slide Indicator Dots (Image <-> Video). Kokot sits there on the children's recipes.
                    if (!isForKids || hasVideoUrl) Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.45f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(2) { idx ->
                                val active = heroPagerState.currentPage == idx
                                Box(
                                    modifier = Modifier
                                        .size(width = if (active) 14.dp else 6.dp, height = 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) Color.White
                                            else if (idx == 1 && hasVideoUrl) AfroOrange
                                            else Color.White.copy(alpha = 0.45f)
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val headerInfoAndMetricsSection: @Composable () -> Unit = {
        // Optional Dish Alias Tag
        if (!recipe.alias.isNullOrBlank()) {
            Text(
                text = recipe.alias.uppercase(Locale.FRENCH),
                color = afroReadableAccent(),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.1.sp
            )
            Spacer(Modifier.height(5.dp))
        }

        // Dish Title
        Text(
            text = recipe.name,
            color = palette.ink,
            fontSize = 27.sp,
            lineHeight = 33.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.5).sp,
            modifier = Modifier.nexaTitleEmphasis()
        )
        Spacer(Modifier.height(6.dp))

        Text(
            text = "${recipe.region.ifBlank { tr("Cuisine africaine", "African cuisine", "Cocina africana") }}  ·  ${tr("Préparation", "Prep", "Prep.")} ${recipe.prepTime}  ·  ${tr("Cuisson", "Cook", "Cocción")} ${recipe.cookTime}",
            color = palette.muted,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )

        // Expandable Story / Description
        if (pageSettings.showDescription && !recipe.description.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { isDescriptionExpanded = !isDescriptionExpanded }
            ) {
                Text(
                    text = recipe.description,
                    color = palette.secondary,
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    maxLines = if (isDescriptionExpanded || isTablet) 12 else 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!isTablet && recipe.description.length > 95) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = if (isDescriptionExpanded) {
                            tr("Voir moins", "See less", "Ver menos")
                        } else {
                            tr("Lire l'histoire du plat", "Read the dish story", "Leer la historia del plato")
                        },
                        color = afroReadableAccent(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        if (pageSettings.showMetrics) {
        // 3. DYNAMIC METRICS & ANIMATED PORTIONS SCALER
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = palette.warmSurface,
            border = BorderStroke(1.dp, palette.warmBorder)
        ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 15.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        RecipeFact(
                            icon = Icons.Default.Timer,
                            value = recipe.cookTime.ifBlank { recipe.prepTime },
                            label = tr("Cuisson", "Cook time", "Cocción"),
                            palette = palette
                        )

                        Box(modifier = Modifier.align(Alignment.CenterVertically)) {
                            FactDivider(palette.warmBorder)
                        }

                        // Interactive Animated Portions Stepper
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(
                                modifier = Modifier.tipAnchor(AppTip.RECIPE_SERVINGS),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StepperCircleButton(
                                    icon = Icons.Default.Remove,
                                    description = "Réduire les portions",
                                    enabled = servings > 1,
                                    palette = palette,
                                    onClick = {
                                        if (servings > 1) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            servings -= 1
                                        }
                                    }
                                )

                                AnimatedContent(
                                    targetState = servings,
                                    transitionSpec = {
                                        if (targetState > initialState) {
                                            (slideInVertically { h -> h } + fadeIn()).togetherWith(
                                                slideOutVertically { h -> -h } + fadeOut()
                                            )
                                        } else {
                                            (slideInVertically { h -> -h } + fadeIn()).togetherWith(
                                                slideOutVertically { h -> h } + fadeOut()
                                            )
                                        }.using(SizeTransform(clip = false))
                                    },
                                    label = "servingsCounter"
                                ) { count ->
                                    Text(
                                        text = "$count",
                                        color = palette.ink,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }

                                StepperCircleButton(
                                    icon = Icons.Default.Add,
                                    description = "Augmenter les portions",
                                    enabled = servings < 20,
                                    palette = palette,
                                    onClick = {
                                        if (servings < 20) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            servings += 1
                                        }
                                    }
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(tr("Personne(s)", "Person(s)", "Persona(s)"), color = palette.muted, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                        }

                        Box(modifier = Modifier.align(Alignment.CenterVertically)) {
                            FactDivider(palette.warmBorder)
                        }

                        RecipeFact(
                            icon = Icons.Default.LocalFireDepartment,
                            value = "380 kcal",
                            label = tr("Par portion", "Per serving", "Por porción"),
                            palette = palette
                        )
                    }
                }

                // Dynamic Portions Scaling Indicator Pill
                AnimatedVisibility(
                    visible = servings != 4,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = ExpressivePillShape,
                            color = AfroOrange.copy(alpha = 0.12f),
                            modifier = Modifier
                                .clip(ExpressivePillShape)
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    servings = 4
                                }
                        ) {
                            Text(
                                text = "Quantités ajustées pour $servings pers. · Réinitialiser (4)",
                                color = afroReadableAccent(),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
        }
        if (isForKids) KidsAdviceCard(recipe, Modifier.padding(top = 12.dp))
}

    val ingredientsSection: @Composable () -> Unit = {
                // 4. DYNAMIC INGREDIENTS CHECKLIST & CART INTEGRATION
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = pageSettings.ingredientsTitle.ifBlank { tr("Ingrédients", "Ingredients", "Ingredientes") },
                                color = palette.ink,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = ExpressivePillShape,
                                color = if (checkedCount > 0) AfroOrange.copy(alpha = 0.14f) else palette.elevatedCard
                            ) {
                                Text(
                                    text = if (checkedCount > 0) "$checkedCount/${listableIndices.size} ${tr("cochés", "checked", "marcados")}" else "${recipe.ingredients.size}",
                                    color = if (checkedCount > 0) afroReadableAccent() else palette.muted,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    if (toBuyIndices.isNotEmpty()) {
                        Surface(
                            shape = ExpressivePillShape,
                            color = if (allIngredientsChecked) AfroOrange else palette.warmSurface,
                            border = BorderStroke(1.dp, if (allIngredientsChecked) AfroOrange else palette.warmBorder),
                            modifier = Modifier
                                .clip(ExpressivePillShape)
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    checkedIngredients = if (allIngredientsChecked) {
                                        emptySet()
                                    } else {
                                        checkedIngredients + toBuyIndices
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DoneAll,
                                    contentDescription = null,
                                    tint = if (allIngredientsChecked) Color.White else afroReadableAccent(),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (allIngredientsChecked) "Décocher" else "Tout cocher",
                                    color = if (allIngredientsChecked) Color.White else afroReadableAccent(),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Selection progress bar
                if (recipe.ingredients.isNotEmpty()) {
                    val ingredientProgress by animateFloatAsState(
                        targetValue = checkedCount.toFloat() / listableIndices.size.coerceAtLeast(1),
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "ingredientSelectionProgress"
                    )
                    AnimatedVisibility(
                        visible = checkedCount > 0,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 10.dp)
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(palette.border)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(ingredientProgress)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(AfroOrange)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                val avoided = remember(recipe.ingredients, userPrefs.avoided) {
                    avoidedIn(recipe.ingredients.map { it.name }, userPrefs.avoided)
                }
                if (avoided.isNotEmpty()) {
                    val language = LocalAppLanguage.current
                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .padding(bottom = 12.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(AfroOrange)
                            .padding(horizontal = 16.dp, vertical = 13.dp)
                    ) {
                        Text(
                            text = tr("Contient ce que vous évitez", "Contains what you avoid", "Contiene lo que evitas"),
                            color = Color.White,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        avoided.forEach { hit ->
                            Text(
                                text = "${hit.food?.let { trLang(language, it.fr, it.en, it.es) } ?: hit.ingredient} : ${hit.found.joinToString(", ")}",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }

                // Substitutes, when asked for in the profile
                if (userPrefs.diasporaSubstitutesFirst && !recipe.diasporaSubstitutes.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        shape = RoundedCornerShape(28.dp),
                        color = palette.warmSurface,
                        border = BorderStroke(1.dp, AfroOrange.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.TipsAndUpdates,
                                contentDescription = null,
                                tint = afroReadableAccent(),
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(17.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = tr("Si vous ne trouvez pas tout", "If you cannot find everything", "Si no lo encuentras todo"),
                                    color = afroReadableAccent(),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = recipe.diasporaSubstitutes,
                                    color = palette.secondary,
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }

                // Interactive Ingredient Cards (max 3 by default + animated "Voir plus")
                // Folding away one or two lines would save nothing on a tall screen.
                val collapsedCount = if (!isTablet) 3 else if (recipe.ingredients.size <= 10) 10 else 8
                val hasMoreIngredients = recipe.ingredients.size > collapsedCount
                val visibleIngredients = if (showAllIngredients || !hasMoreIngredients) {
                    recipe.ingredients
                } else {
                    recipe.ingredients.take(collapsedCount)
                }

                Column(
                    modifier = Modifier.animateContentSize(
                        animationSpec = spring(
                            dampingRatio = 0.82f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    visibleIngredients.forEachIndexed { index, ingredient ->
                        val isChecked = index in checkedIngredients && index in listableIndices
                        val isInCart = index in listableIndices && ingredient.name.lowercase() in inCartIngredientNames
                        val scaledAmountText = remember(ingredient, servings) { ingredientLabel(ingredient, servings) }

                        IngredientSelectableRow(
                            ingredient = ingredient,
                            scaledQuantity = scaledAmountText,
                            isChecked = isChecked,
                            isInCart = isInCart,
                            need = needs[index],
                            palette = palette,
                            modifier = if (index == toBuyIndices.firstOrNull()) Modifier.tipAnchor(AppTip.RECIPE_INGREDIENTS) else Modifier,
                            onToggle = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                checkedIngredients = if (isChecked) {
                                    checkedIngredients - index
                                } else {
                                    checkedIngredients + index
                                }
                            }
                        )
                    }

                    if (hasMoreIngredients) {
                        val chevronRotation by animateFloatAsState(
                            targetValue = if (showAllIngredients) 180f else 0f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "ingredientsExpandChevron"
                        )
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = AfroOrange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp)
                                .afroSpringClickable(
                                    pressedScale = 0.97f,
                                    haptic = AfroHapticKind.SELECTION
                                ) {
                                    showAllIngredients = !showAllIngredients
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (showAllIngredients) {
                                        tr("Voir moins", "Show less", "Ver menos")
                                    } else {
                                        val extra = recipe.ingredients.size - collapsedCount
                                        tr("Voir plus ($extra autres)", "Show more ($extra more)", "Ver más ($extra más)")
                                    },
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .rotate(chevronRotation)
                                )
                            }
                        }
                    }
                }

                // Animated Confirmation Toast Banner when items are added to Cart
                AnimatedVisibility(
                    visible = addedToastCount > 0,
                    enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        shape = RoundedCornerShape(28.dp),
                        color = palette.emeraldSoft,
                        border = BorderStroke(1.dp, palette.emeraldBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(AfroCrimson),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = if (addedToastCount == 1) "1 ingrédient ajouté au panier" else "$addedToastCount ingrédients ajoutés au panier",
                                    color = palette.ink,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(Modifier.width(8.dp))

                            Surface(
                                shape = ExpressivePillShape,
                                color = AfroCrimson,
                                modifier = Modifier
                                    .clip(ExpressivePillShape)
                                    .clickable { onNavigateToMarket() }
                            ) {
                                Text(
                                    text = "Voir le panier",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Inline Dynamic Add-to-Cart Button under Ingredients
                if (pageSettings.showAddToCart && toBuyIndices.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    val inlineCartState = when {
                        checkedCount > 0 -> "checked:$checkedCount"
                        missingIngredientIndices.isEmpty() -> "all_in_cart"
                        missingIngredientIndices.size < toBuyIndices.size -> "missing:${missingIngredientIndices.size}"
                        else -> "all:${toBuyIndices.size}"
                    }
                    AnimatedContent(
                        targetState = inlineCartState,
                        transitionSpec = {
                            fadeIn(tween(200)).togetherWith(fadeOut(tween(150)))
                        },
                        label = "inlineCartActionButton"
                    ) { stateKey ->
                        when {
                            stateKey.startsWith("checked:") -> {
                                Button(
                                    onClick = { addSelectedIngredientsToCart(checkedIngredients) },
                                    shape = RoundedCornerShape(28.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AfroOrange,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_solar_bag_bold),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(Modifier.width(9.dp))
                                    AutoFitButtonText(
                                        text = if (checkedCount == 1) {
                                            "Ajouter l'ingrédient coché au panier"
                                        } else {
                                            "Ajouter les $checkedCount ingrédients cochés au panier"
                                        },
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                            stateKey == "all_in_cart" -> {
                                Surface(
                                    shape = RoundedCornerShape(28.dp),
                                    color = palette.emeraldSoft,
                                    border = BorderStroke(1.dp, palette.emeraldBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(28.dp))
                                        .clickable { onNavigateToMarket() }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 13.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_solar_bag_bold),
                                            contentDescription = null,
                                            tint = afroReadableAccent(),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Tous les ingrédients sont au panier · Ouvrir Mon marché",
                                            color = afroReadableAccent(),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                            stateKey.startsWith("missing:") -> {
                                Surface(
                                    shape = RoundedCornerShape(28.dp),
                                    color = palette.warmSurface,
                                    border = BorderStroke(1.dp, palette.warmBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(28.dp))
                                        .clickable {
                                            addSelectedIngredientsToCart(missingIngredientIndices)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 13.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_solar_bag_linear),
                                            contentDescription = null,
                                            tint = afroReadableAccent(),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Ajouter les ${missingIngredientIndices.size} ingrédients manquants au panier",
                                            color = afroReadableAccent(),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp
                                        )
                                    }
                                }
                            }
                            else -> {
                                Surface(
                                    shape = RoundedCornerShape(28.dp),
                                    color = palette.warmSurface,
                                    border = BorderStroke(1.dp, palette.warmBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(28.dp))
                                        .clickable {
                                            addSelectedIngredientsToCart(toBuyIndices)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 13.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_solar_bag_linear),
                                            contentDescription = null,
                                            tint = afroReadableAccent(),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Ajouter les ${toBuyIndices.size} ingrédients à acheter au panier",
                                            color = afroReadableAccent(),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
    }

    val preparationStepsSection: @Composable () -> Unit = {
                if (!showBelowFold) {
                    Spacer(Modifier.height(180.dp))
                } else {
                    val prepSteps = splitSteps.prepSteps
                    val cookSteps = splitSteps.cookSteps
                    val prepCompletedCount = prepSteps.count { it.originalIndex in completedSteps }
                    val cookCompletedCount = cookSteps.count { it.originalIndex in completedSteps }

                    Text(
                        text = pageSettings.stepsTitle.ifBlank { tr("Réalisation", "Preparation & Cooking", "Preparación") },
                        color = palette.ink,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth().tipAnchor(AppTip.RECIPE_STEPS),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (prepSteps.isNotEmpty()) {
                            RecipePhaseLauncherButton(
                                title = tr("Préparation", "Preparation", "Preparación"),
                                duration = recipe.prepTime,
                                isStarted = RecipeStepsPhase.PREPARATION in startedPhases,
                                completedCount = prepCompletedCount,
                                totalCount = prepSteps.size,
                                iconRes = R.drawable.ic_solar_cat_fork_knife_outline,
                                palette = palette,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    openStepsPhase(RecipeStepsPhase.PREPARATION)
                                }
                            )
                        }

                        if (cookSteps.isNotEmpty()) {
                            RecipePhaseLauncherButton(
                                title = tr("Cuisson", "Cooking", "Cocción"),
                                duration = recipe.cookTime,
                                isStarted = RecipeStepsPhase.COOKING in startedPhases,
                                completedCount = cookCompletedCount,
                                totalCount = cookSteps.size,
                                iconRes = R.drawable.ic_solar_cat_flame_outline,
                                palette = palette,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    openStepsPhase(RecipeStepsPhase.COOKING)
                                }
                            )
                        }
                    }
                }
    }

    val chefSecretsSection: @Composable () -> Unit = {
                // 6. CHEF SECRETS, SUBSTITUTES & SUGGESTED SIDES
                if (hasChefNotes) {
                    val chevronRotation by animateFloatAsState(
                        targetValue = if (isChefSecretExpanded) 180f else 0f,
                        animationSpec = tween(220),
                        label = "chefSecretChevron"
                    )

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ),
                        shape = RoundedCornerShape(28.dp),
                        color = palette.warmSurface,
                        border = BorderStroke(1.dp, palette.warmBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isChefSecretExpanded = !isChefSecretExpanded }
                                .padding(18.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(AfroOrange.copy(alpha = 0.15f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.TipsAndUpdates,
                                            contentDescription = null,
                                            tint = afroReadableAccent(),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(11.dp))
                                    Column {
                                        Text(
                                            text = recipe.techniqueTitle?.takeIf { it.isNotBlank() }
                                                ?: pageSettings.chefNotesTitle.ifBlank { "Astuces & Secrets du Chef" },
                                            color = palette.ink,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = pageSettings.chefNotesSubtitle.ifBlank { "Conseils techniques & accompagnements" },
                                            color = palette.muted,
                                            fontSize = 12.5.sp
                                        )
                                    }
                                }

                                Icon(
                                    imageVector = Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = palette.muted,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .rotate(chevronRotation)
                                )
                            }

                            if (isChefSecretExpanded) {
                                if (!recipe.techniqueDescription.isNullOrBlank()) {
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = recipe.techniqueDescription,
                                        color = palette.secondary,
                                        fontSize = 13.5.sp,
                                        lineHeight = 20.sp
                                    )
                                }

                                if (!recipe.diasporaSubstitutes.isNullOrBlank()) {
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = "Alternative Diaspora",
                                        color = afroReadableAccent(),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = recipe.diasporaSubstitutes,
                                        color = palette.secondary,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp
                                    )
                                }

                                if (!recipe.benefits.isNullOrBlank()) {
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = "Atouts nutritionnels",
                                        color = afroReadableAccent(),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = recipe.benefits,
                                        color = palette.secondary,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp
                                    )
                                }

                                if (!recipe.suggestedSides.isNullOrEmpty()) {
                                    Spacer(Modifier.height(14.dp))
                                    Text(
                                        text = "Accompagnements recommandés",
                                        color = palette.ink,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        recipe.suggestedSides.forEach { side ->
                                            Surface(
                                                shape = ExpressivePillShape,
                                                color = palette.sheet,
                                                border = BorderStroke(1.dp, palette.warmBorder)
                                            ) {
                                                Text(
                                                    text = side,
                                                    color = palette.ink,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.sheet)
            .then(if (!isTablet) Modifier.nestedScroll(photoPullNestedScroll) else Modifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(
                    state = scrollState,
                    flingBehavior = rememberSmoothFlingBehavior()
                )
        ) {
            if (isTablet) {
                // TABLET: 2-Column Editorial Split (Hero + Meta on top, Ingredients + Steps below)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 28.dp, end = 28.dp, top = 74.dp),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    heroMediaSection(
                        Modifier
                            .weight(0.45f)
                            .height(360.dp)
                            .clip(RoundedCornerShape(28.dp)),
                        false
                    )
                    Column(modifier = Modifier.weight(0.55f)) {
                        headerInfoAndMetricsSection()
                    }
                }

                Spacer(Modifier.height(28.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(0.45f)) {
                        if (BLOCK_INGREDIENTS in pageBlocks) ingredientsSection()
                    }
                    Column(modifier = Modifier.weight(0.55f)) {
                        val showSteps = BLOCK_STEPS in pageBlocks
                        if (showSteps) preparationStepsSection()
                        if (hasChefNotes && BLOCK_CHEF_NOTES in pageBlocks) {
                            if (showSteps) Spacer(Modifier.height(24.dp))
                            chefSecretsSection()
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
            } else {
                // PHONE: Parallax Hero + Overlapping Editorial Sheet (expands on long pull-down)
                val currentHeroHeight = baseHeroHeight + with(density) { displayedExpandPx.toDp() }
                heroMediaSection(
                    Modifier
                        .fillMaxWidth()
                        .height(currentHeroHeight),
                    true
                )

                if (isForKids && recipe.videoUrl.isNullOrBlank()) KokotPeeking()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = (-28).dp)
                        .clip(if (isForKids) CloudTopShape else RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                        .background(palette.sheet)
                        .padding(horizontal = 22.dp)
                ) {
                    Spacer(Modifier.height(if (isForKids) 24.dp else 12.dp))
                    Box(
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(if (isPhotoExpanded) 52.dp else 40.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(if (isPhotoExpanded) AfroOrange.copy(alpha = 0.7f) else palette.border)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                enabled = isPhotoExpanded
                            ) { snapPhotoTo(false) }
                    )
                    Spacer(Modifier.height(18.dp))

                    headerInfoAndMetricsSection()
                    pageBlocks.forEach { block ->
                        when (block) {
                            BLOCK_INGREDIENTS -> {
                                Spacer(Modifier.height(28.dp))
                                ingredientsSection()
                            }
                            BLOCK_STEPS -> {
                                Spacer(Modifier.height(30.dp))
                                preparationStepsSection()
                            }
                            BLOCK_CHEF_NOTES -> if (hasChefNotes) {
                                Spacer(Modifier.height(28.dp))
                                chefSecretsSection()
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.sheet)
            ) {
                if (BLOCK_SUGGESTIONS in pageBlocks) {
                    RecipeSuggestionsSection(
                        currentRecipe = recipe,
                        allRecipes = allRecipes,
                        isDark = isDark,
                        horizontalPadding = if (isTablet) 28.dp else 22.dp,
                        title = pageSettings.suggestionsTitle,
                        maxCount = pageSettings.suggestionsCount.coerceIn(1, 20),
                        onRecipeClick = onNavigateToRecipeDetail
                    )
                }

                // Dynamic bottom clearance: reserve dock height only when the floating dock is visible
                val showFloatingDock = !isNoteInputFocused && (checkedCount > 0 || isTimerActive)
                val bottomClearance by animateDpAsState(
                    targetValue = if (showFloatingDock) 128.dp else 24.dp,
                    animationSpec = tween(durationMillis = 200),
                    label = "recipeBottomClearance"
                )
                Spacer(Modifier.height(bottomClearance))
                Spacer(Modifier.navigationBarsPadding())
            }
        }

        // 7. ADAPTIVE STICKY TOP BAR (Morphs cleanly on scroll)
        // No photo behind the buttons on a tablet: they take their plain look from the start.
        val buttonProgress = if (isTablet) 1f else collapseProgress
        val topBarBg = palette.sheet.copy(alpha = collapseProgress)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(topBarBg)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AdaptiveTopIconButton(
                    collapseProgress = buttonProgress,
                    palette = palette,
                    onClick = onBack
                ) { tint ->
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Retour",
                        tint = tint,
                        modifier = Modifier.size(21.dp)
                    )
                }

                // Collapsed Sticky Title
                Text(
                    text = recipe.name,
                    color = palette.ink.copy(alpha = collapseProgress),
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                        .graphicsLayer {
                            alpha = collapseProgress
                            translationY = (1f - collapseProgress) * 10.dp.toPx()
                        }
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Live Cart Shortcut Pill with Animated Bounce & Count
                    Box(modifier = Modifier.scale(cartIconBounce.value)) {
                        AdaptiveCartTopButton(
                            pendingCount = pendingCartCount,
                            collapseProgress = buttonProgress,
                            palette = palette,
                            onClick = onNavigateToMarket
                        )
                    }

                    // Adaptive Favorite Heart Button with Spring Bounce
                    val isLiked = favoriteIds.contains(recipe.id)
                    Box(modifier = Modifier.scale(likeBounce.value)) {
                        AdaptiveTopIconButton(
                            collapseProgress = buttonProgress,
                            palette = palette,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                repository.toggleFavorite(recipe.id)
                                coroutineScope.launch {
                                    likeBounce.snapTo(0.80f)
                                    likeBounce.animateTo(
                                        targetValue = 1f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        )
                                    )
                                }
                            }
                        ) { tint ->
                            Icon(
                                painter = painterResource(
                                    id = if (isLiked) R.drawable.ic_solar_heart_liked else R.drawable.ic_solar_heart_linear
                                ),
                                contentDescription = "Favori",
                                tint = if (isLiked) Color.Unspecified else tint,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }

            if (collapseProgress > 0.08f) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = palette.border.copy(alpha = collapseProgress)
                )
            }
        }

        // 8. SMART CONTEXTUAL FLOATING BOTTOM DOCK (Cart selection or active timer)
        if (!isNoteInputFocused && (checkedCount > 0 || isTimerActive)) {
            Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.sheet.copy(alpha = 0f),
                            palette.sheet.copy(alpha = 0.92f),
                            palette.sheet
                        )
                    )
                )
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            val dockMode = if (checkedCount > 0) "cart_selection" else "live_timer"

            AnimatedContent(
                targetState = dockMode,
                modifier = if (isTablet) Modifier.widthIn(max = 520.dp) else Modifier.fillMaxWidth(),
                transitionSpec = {
                    (slideInVertically { it / 2 } + fadeIn(tween(220))).togetherWith(
                        slideOutVertically { it / 2 } + fadeOut(tween(160))
                    )
                },
                label = "floatingBottomDock"
            ) { mode ->
                when (mode) {
                    "cart_selection" -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(28.dp),
                            color = AfroOrange,
                            shadowElevation = 10.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { addSelectedIngredientsToCart(checkedIngredients) }
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(
                                    onClick = { checkedIngredients = emptySet() },
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(Color.White.copy(alpha = 0.20f), CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Annuler la sélection",
                                        tint = Color.White,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_solar_bag_bold),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Ajouter au panier ($checkedCount)",
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Surface(
                                    shape = ExpressivePillShape,
                                    color = Color.White.copy(alpha = 0.22f)
                                ) {
                                    Text(
                                        text = "$servings pers.",
                                        color = Color.White,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        CookingTimerDockCard(
                            timerState = timerState,
                            modifier = Modifier.fillMaxWidth(),
                            onCardClick = { showTimerSheet = true }
                        )
                    }
                }
            }
        }
        }

        if (showTimerSheet) {
            CookingTimerSheet(
                title = recipe.name,
                initialSeconds = timerState.totalSeconds,
                onDismiss = { showTimerSheet = false }
            )
        }

        if (showRatingModal) {
            val ratingSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            AfroSheet(
                tabletScroll = true,
                onDismissRequest = {
                    isNoteInputFocused = false
                    showRatingModal = false
                },
                sheetState = ratingSheetState,
                containerColor = palette.sheet,
                contentColor = palette.ink,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 22.dp)
                        .padding(bottom = 24.dp)
                ) {
                    RecipeRatingAndNoteSection(
                        recipe = recipe,
                        isDark = isDark,
                        onInputFocusChanged = { isNoteInputFocused = it }
                    )
                }
            }
        }

        TipSurfaceCover(
            base = TipSurface.RECIPE,
            surface = if (showSuccessCelebration) null else TipSurface.STEPS,
            active = activeStepsPhase != null || showSuccessCelebration
        )

        BackHandler(enabled = activeStepsPhase != null) {
            activeStepsPhase = null
        }

        AnimatedVisibility(
            visible = activeStepsPhase != null,
            enter = slideInHorizontally(
                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
                initialOffsetX = { it }
            ) + fadeIn(tween(220)),
            exit = slideOutHorizontally(
                animationSpec = tween(220),
                targetOffsetX = { it }
            ) + fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize()
        ) {
            val phase = activeStepsPhase ?: RecipeStepsPhase.PREPARATION
            val phaseSteps = if (phase == RecipeStepsPhase.PREPARATION) {
                splitSteps.prepSteps
            } else {
                splitSteps.cookSteps
            }
            val canSwitchToCooking = phase == RecipeStepsPhase.PREPARATION && splitSteps.cookSteps.isNotEmpty()
            val isPrep = phase == RecipeStepsPhase.PREPARATION
            val phaseTimerMinutes = if (isPrep) customPrepTimerMinutes else customTimerMinutes
            val isPhaseStarted = phase in startedPhases || phaseSteps.any { it.originalIndex in completedSteps }
            RecipeStepsPhasePage(
                isOpen = activeStepsPhase != null,
                phase = phase,
                recipeName = recipe.name,
                phaseTime = if (isPrep) recipe.prepTime else recipe.cookTime,
                steps = phaseSteps,
                completedSteps = completedSteps,
                isPhaseStarted = isPhaseStarted,
                hasCookingPhase = canSwitchToCooking,
                timerMinutes = phaseTimerMinutes,
                isTimerActive = isTimerActive,
                timerState = timerState,
                isTablet = isTablet,
                isDark = isDark,
                palette = palette,
                onBack = { activeStepsPhase = null },
                onStartPhase = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    startedPhases = startedPhases + phase
                    phaseSteps.firstOrNull()?.originalIndex?.let { first ->
                        activeStep = first
                        expandedStep = first
                    }
                },
                onSwitchToCooking = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    openStepsPhase(RecipeStepsPhase.COOKING)
                },
                onAdjustTimerMinutes = { nextMins ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (isPrep) {
                        customPrepTimerMinutes = nextMins
                    } else {
                        customTimerMinutes = nextMins
                    }
                },
                onStartPhaseTimer = { seconds ->
                    val prefix = if (isPrep) {
                        trLang(currentLang, "Préparation", "Preparation", "Preparación")
                    } else {
                        trLang(currentLang, "Cuisson", "Cooking", "Cocción")
                    }
                    timerPhase = phase
                    startRecipeTimer(
                        stepTitle = "$prefix · ${formatTimerDuration(seconds)}",
                        seconds = seconds
                    )
                },
                onPreviousStep = { posInPhase ->
                    if (posInPhase > 0) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val prevOrig = phaseSteps[posInPhase - 1].originalIndex
                        completedSteps = completedSteps - prevOrig
                        activeStep = prevOrig
                        expandedStep = prevOrig
                    }
                },
                onNextStep = { posInPhase ->
                    val origIdx = phaseSteps[posInPhase].originalIndex
                    val nextCompleted = completedSteps + origIdx
                    completedSteps = nextCompleted
                    val isLastInPhase = posInPhase == phaseSteps.lastIndex
                    if (isLastInPhase) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        activeStep = origIdx
                        expandedStep = null
                        if (nextCompleted.size >= recipe.steps.size && recipe.steps.isNotEmpty()) {
                            showSuccessCelebration = true
                        }
                    } else {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val nextOrig = phaseSteps[posInPhase + 1].originalIndex
                        activeStep = nextOrig
                        expandedStep = nextOrig
                    }
                },
                onStartStepTimer = { displayNum, duration ->
                    timerPhase = phase
                    startRecipeTimer(
                        stepTitle = "Étape $displayNum · ${duration.label}",
                        seconds = duration.seconds
                    )
                },
                onResetPhase = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val phaseIndices = phaseSteps.map { it.originalIndex }.toSet()
                    completedSteps = completedSteps - phaseIndices
                    startedPhases = startedPhases - phase
                    // The cancelled phase takes its timer with it, but never the other phase's one.
                    val otherPhase = if (isPrep) RecipeStepsPhase.COOKING else RecipeStepsPhase.PREPARATION
                    val ownsTimer = timerPhase == phase || (timerPhase == null && !isPhaseInProgress(otherPhase))
                    if (timerState.isActive && timerState.recipeId == recipe.id && ownsTimer) {
                        CookingTimerService.stop(context)
                    }
                    phaseSteps.firstOrNull()?.originalIndex?.let { first ->
                        activeStep = first
                        expandedStep = null
                    }
                }
            )
        }

        HighResCongratulationsOverlay(
            visible = showSuccessCelebration,
            durationMillis = 5000,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun IngredientSelectableRow(
    ingredient: Ingredient,
    scaledQuantity: String,
    isChecked: Boolean,
    isInCart: Boolean,
    need: Need,
    palette: RecipeDetailPalette,
    modifier: Modifier = Modifier,
    onToggle: () -> Unit
) {
    val selectable = need != Need.ALWAYS_THERE
    val bgColor = when {
        !selectable -> Color.Transparent
        isChecked -> AfroOrange.copy(alpha = 0.10f)
        isInCart -> palette.emeraldSoft.copy(alpha = 0.55f)
        else -> palette.elevatedCard
    }
    val borderColor = when {
        isChecked -> AfroOrange.copy(alpha = 0.55f)
        isInCart -> palette.emeraldBorder
        else -> palette.border
    }
    val checkCircleBg = if (isChecked) AfroOrange else palette.sheet

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .clickable(enabled = selectable, onClick = onToggle),
        shape = RoundedCornerShape(28.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectable) Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(checkCircleBg)
                    .then(
                        if (isChecked) Modifier else Modifier.border(1.5.dp, palette.muted.copy(alpha = 0.45f), CircleShape)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isChecked) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Sélectionné",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            // Without a circle, the name stays aligned with the others.
            Spacer(Modifier.width(if (selectable) 12.dp else 36.dp))

            // Ingredient Name & Optional Substitute
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ingredient.name,
                    color = palette.ink,
                    fontSize = 14.sp,
                    fontWeight = if (isChecked) FontWeight.Bold else FontWeight.SemiBold,
                    lineHeight = 19.sp
                )
                if (!ingredient.substitute.isNullOrBlank() || ingredient.isOptional) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = buildString {
                            if (ingredient.isOptional) append("Optionnel")
                            if (!ingredient.substitute.isNullOrBlank()) {
                                if (isNotEmpty()) append(" · ")
                                append("Alt : ${ingredient.substitute}")
                            }
                        },
                        color = palette.muted,
                        fontSize = 12.5.sp
                    )
                }
                if (need != Need.TO_BUY && !isInCart) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (selectable) {
                            tr("Souvent déjà en cuisine", "Often already at home", "A menudo ya en casa")
                        } else {
                            tr("Rien à acheter", "Nothing to buy", "Nada que comprar")
                        },
                        color = palette.muted,
                        fontSize = 12.5.sp
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            // Right Side: Quantity Pill + "Panier" Badge if already in cart
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isInCart && !isChecked) {
                    Surface(
                        shape = ExpressivePillShape,
                        color = AfroCrimson.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_solar_bag_bold),
                                contentDescription = "Déjà au panier",
                                tint = afroReadableAccent(),
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "Panier",
                                color = afroReadableAccent(),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                if (scaledQuantity.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isChecked) AfroOrange.copy(alpha = 0.16f) else palette.sheet,
                        border = BorderStroke(1.dp, if (isChecked) AfroOrange.copy(alpha = 0.35f) else palette.border)
                    ) {
                        Text(
                            text = scaledQuantity,
                            color = if (isChecked) afroReadableAccent() else palette.ink,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .widthIn(min = 44.dp)
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreparationStepCard(
    stepIndex: Int,
    isLastStep: Boolean,
    stepText: String,
    isActive: Boolean,
    isExpanded: Boolean,
    isCompleted: Boolean,
    stepDuration: ParsedDuration?,
    palette: RecipeDetailPalette,
    onToggleExpand: () -> Unit,
    onPreviousStep: () -> Unit,
    onNextStep: () -> Unit,
    onStartStepTimer: (ParsedDuration) -> Unit,
    onRestartPhase: (() -> Unit)? = null,
    readingRange: IntRange? = null
) {
    val isCardActive = isActive && !isCompleted
    val canGoPrevious = isCardActive && stepIndex > 0
    val canGoNext = isCardActive

    val cardBg = when {
        isCompleted -> palette.border.copy(alpha = 0.45f)
        isCardActive -> palette.warmSurface
        else -> palette.elevatedCard
    }
    val cardBorder = when {
        isCompleted -> palette.border.copy(alpha = 0.7f)
        isCardActive -> AfroOrange.copy(alpha = 0.55f)
        else -> palette.border
    }
    val badgeBg = when {
        isCompleted -> palette.muted.copy(alpha = 0.28f)
        isCardActive -> AfroOrange
        else -> palette.sheet
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .clickable(onClick = onToggleExpand),
        shape = RoundedCornerShape(28.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(badgeBg)
                        .then(
                            if (!isCardActive && !isCompleted) {
                                Modifier.border(1.dp, palette.border, CircleShape)
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Étape terminée",
                            tint = palette.muted,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Text(
                            text = "${stepIndex + 1}",
                            color = if (isCardActive) Color.White else afroReadableAccent(),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Spacer(Modifier.width(13.dp))

                Column(modifier = Modifier.weight(1f)) {
                    val highlight = afroReadableAccent().copy(alpha = 0.18f)
                    Text(
                        text = remember(stepText, readingRange, highlight) {
                            buildAnnotatedString {
                                append(stepText)
                                if (readingRange != null && readingRange.last < stepText.length) {
                                    addStyle(SpanStyle(background = highlight), readingRange.first, readingRange.last + 1)
                                }
                            }
                        },
                        color = when {
                            isCompleted -> palette.muted
                            isCardActive -> palette.ink
                            else -> palette.secondary
                        },
                        // Read from a distance while cooking.
                        fontSize = if (rememberIsTablet()) 16.sp else 14.sp,
                        lineHeight = if (rememberIsTablet()) 25.sp else 22.sp,
                        fontWeight = if (isCardActive) FontWeight.Bold else FontWeight.Normal,
                        textDecoration = TextDecoration.None,
                        maxLines = if (isExpanded) Int.MAX_VALUE else 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        FlowRow(
                            modifier = Modifier.padding(top = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (stepDuration != null) {
                                Surface(
                                    shape = ExpressivePillShape,
                                    color = if (isCardActive) AfroOrange else palette.muted.copy(alpha = 0.2f),
                                    modifier = Modifier
                                        .clip(ExpressivePillShape)
                                        .clickable(enabled = isCardActive) { onStartStepTimer(stepDuration) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Timer,
                                            contentDescription = null,
                                            tint = if (isCardActive) Color.White else palette.muted.copy(alpha = 0.6f),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "Minuteur · ${stepDuration.label}",
                                            color = if (isCardActive) Color.White else palette.muted.copy(alpha = 0.6f),
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            if (stepIndex > 0) {
                                Surface(
                                    shape = ExpressivePillShape,
                                    color = if (canGoPrevious) palette.sheet else palette.sheet.copy(alpha = 0.45f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (canGoPrevious) palette.border else palette.border.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier
                                        .clip(ExpressivePillShape)
                                        .clickable(enabled = canGoPrevious, onClick = onPreviousStep)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Précédent",
                                            color = if (canGoPrevious) palette.ink else palette.muted.copy(alpha = 0.55f),
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            } else if (onRestartPhase != null) {
                                Surface(
                                    shape = ExpressivePillShape,
                                    color = if (isCardActive) palette.sheet else palette.sheet.copy(alpha = 0.45f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isCardActive) palette.border else palette.border.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier
                                        .clip(ExpressivePillShape)
                                        .clickable(enabled = isCardActive, onClick = onRestartPhase)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = tr("Reprendre", "Restart", "Reiniciar"),
                                            color = if (isCardActive) palette.ink else palette.muted.copy(alpha = 0.55f),
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = ExpressivePillShape,
                                color = when {
                                    !canGoNext -> palette.muted.copy(alpha = 0.2f)
                                    isLastStep -> AfroCrimson
                                    else -> AfroOrange
                                },
                                modifier = Modifier
                                    .clip(ExpressivePillShape)
                                    .clickable(enabled = canGoNext, onClick = onNextStep)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isLastStep) "Terminé" else "Suivant",
                                        color = if (canGoNext) Color.White else palette.muted.copy(alpha = 0.55f),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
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
private fun StepperCircleButton(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    palette: RecipeDetailPalette,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        shape = CircleShape,
        color = if (enabled) palette.sheet else palette.sheet.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, palette.warmBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                tint = if (enabled) afroReadableAccent() else palette.muted,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun AdaptiveTopIconButton(
    collapseProgress: Float,
    palette: RecipeDetailPalette,
    onClick: () -> Unit,
    iconContent: @Composable (tint: Color) -> Unit
) {
    val bg = lerp(Color.Black.copy(alpha = 0.44f), palette.elevatedCard, collapseProgress)
    val iconTint = lerp(Color.White, palette.ink, collapseProgress)
    val borderAlpha = collapseProgress

    Surface(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = bg,
        border = if (borderAlpha > 0.1f) BorderStroke(1.dp, palette.border.copy(alpha = borderAlpha)) else null
    ) {
        Box(contentAlignment = Alignment.Center) {
            iconContent(iconTint)
        }
    }
}

@Composable
private fun AdaptiveCartTopButton(
    pendingCount: Int,
    collapseProgress: Float,
    palette: RecipeDetailPalette,
    onClick: () -> Unit
) {
    val bg = lerp(Color.Black.copy(alpha = 0.44f), palette.elevatedCard, collapseProgress)
    val iconTint = lerp(Color.White, palette.ink, collapseProgress)

    Surface(
        modifier = Modifier
            .height(42.dp)
            .clip(ExpressivePillShape)
            .clickable(onClick = onClick),
        shape = ExpressivePillShape,
        color = bg,
        border = if (collapseProgress > 0.1f) {
            BorderStroke(1.dp, palette.border.copy(alpha = collapseProgress))
        } else {
            null
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                painter = painterResource(
                    id = if (pendingCount > 0) R.drawable.ic_solar_bag_bold else R.drawable.ic_solar_bag_linear
                ),
                contentDescription = "Voir le panier",
                tint = if (pendingCount > 0 && collapseProgress > 0.5f) afroReadableAccent() else iconTint,
                modifier = Modifier.size(19.dp)
            )
            if (pendingCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = AfroOrange,
                    modifier = Modifier.height(20.dp)
                ) {
                    AnimatedContent(
                        targetState = pendingCount,
                        transitionSpec = {
                            (scaleIn() + fadeIn()).togetherWith(scaleOut() + fadeOut())
                        },
                        label = "topCartCountBadge"
                    ) { count ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(20.dp)
                                .widthIn(min = 20.dp)
                                .padding(horizontal = 5.dp)
                        ) {
                            Text(
                                text = "$count",
                                color = Color.White,
                                fontSize = 12.5.sp,
                                lineHeight = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecipeFact(
    icon: ImageVector,
    value: String,
    label: String,
    palette: RecipeDetailPalette
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = afroReadableAccent(),
            modifier = Modifier.size(19.dp)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = value,
            color = palette.ink,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = palette.muted,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun FactDivider(color: Color) {
    Box(
        Modifier
            .width(1.dp)
            .height(38.dp)
            .background(color)
    )
}

private enum class RecipeStepsPhase {
    PREPARATION,
    COOKING
}

@Composable
private fun RecipePhaseLauncherButton(
    title: String,
    duration: String,
    isStarted: Boolean,
    completedCount: Int,
    totalCount: Int,
    iconRes: Int,
    palette: RecipeDetailPalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val allDone = totalCount > 0 && completedCount >= totalCount
    val inProgress = totalCount > 0 && !allDone && (isStarted || completedCount > 0)
    val stepsLabel = "$totalCount ${if (totalCount > 1) "étapes" else "étape"}"
    val containerColor by animateColorAsState(
        targetValue = if (allDone) AfroCrimson else AfroOrange,
        animationSpec = tween(250),
        label = "phaseButtonBg"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        modifier = modifier
            .afroSpringClickable(
                pressedScale = 0.96f,
                haptic = AfroHapticKind.SELECTION,
                onClick = onClick
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = if (allDone) R.drawable.ic_solar_check_linear else iconRes),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }

                if (totalCount > 0 && completedCount > 0) {
                    Surface(
                        shape = ExpressivePillShape,
                        color = Color.White.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = "$completedCount/$totalCount",
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                } else {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_solar_alt_arrow_right_linear),
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Column {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                // Same minimum height with or without the pill, so both cards stay aligned.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            inProgress -> stepsLabel
                            totalCount == 0 -> "$duration · $stepsLabel"
                            else -> "$stepsLabel · $duration"
                        },
                        color = Color.White.copy(alpha = 0.84f),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (inProgress) {
                        Surface(shape = ExpressivePillShape, color = Color.White) {
                            Text(
                                text = tr("En cours", "In progress", "En curso"),
                                color = AfroOrange,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecipeStepsPhasePage(
    isOpen: Boolean,
    phase: RecipeStepsPhase,
    recipeName: String,
    phaseTime: String,
    steps: List<IndexedRecipeStep>,
    completedSteps: Set<Int>,
    isPhaseStarted: Boolean,
    hasCookingPhase: Boolean,
    timerMinutes: Int,
    isTimerActive: Boolean,
    timerState: com.afrocuisto.app.service.TimerState,
    isTablet: Boolean,
    isDark: Boolean,
    palette: RecipeDetailPalette,
    onBack: () -> Unit,
    onStartPhase: () -> Unit,
    onSwitchToCooking: () -> Unit,
    onAdjustTimerMinutes: (Int) -> Unit,
    onStartPhaseTimer: (Int) -> Unit,
    onPreviousStep: (Int) -> Unit,
    onNextStep: (Int) -> Unit,
    onStartStepTimer: (Int, ParsedDuration) -> Unit,
    onResetPhase: () -> Unit
) {
    val phaseTitle = if (phase == RecipeStepsPhase.PREPARATION) {
        tr("Préparation", "Preparation", "Preparación")
    } else {
        tr("Cuisson", "Cooking", "Cocción")
    }
    val phaseTimerLabel = if (phase == RecipeStepsPhase.PREPARATION) {
        tr("Minuteur préparation", "Preparation timer", "Temporizador")
    } else {
        tr("Minuteur cuisson", "Cooking timer", "Temporizador")
    }
    val completedInPhase = steps.count { it.originalIndex in completedSteps }
    val allDone = steps.isNotEmpty() && completedInPhase == steps.size
    val phaseActivePos = remember(steps, completedSteps, isPhaseStarted) {
        if (!isPhaseStarted) -1 else steps.indexOfFirst { it.originalIndex !in completedSteps }
    }
    var timerSheet by remember(phase, recipeName) { mutableStateOf<PhaseTimerSheet?>(null) }
    var localExpandedPos by remember(phase, recipeName) {
        mutableStateOf(phaseActivePos.takeIf { it >= 0 })
    }
    LaunchedEffect(phaseActivePos) {
        localExpandedPos = phaseActivePos.takeIf { it >= 0 }
    }

    // Voice guide: reads the current step and obeys « suivant », « précédent », « pause »…
    val context = LocalContext.current
    val view = LocalView.current
    val appLanguage = LocalAppLanguage.current
    val guide = remember(recipeName, appLanguage) { RecipeVoiceGuide(context, appLanguage.id) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(guide, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> guide.onHidden()
                Lifecycle.Event.ON_START -> guide.onVisible()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            guide.release()
        }
    }
    // The hands are busy: the screen stays on for as long as the guide speaks and listens.
    DisposableEffect(guide.isActive) {
        val before = view.keepScreenOn
        if (guide.isActive) view.keepScreenOn = true
        onDispose { view.keepScreenOn = before }
    }

    val runVoiceCommand: (VoiceCommand) -> Unit = { command ->
        when (command) {
            VoiceCommand.NEXT -> when {
                phaseActivePos >= 0 -> onNextStep(phaseActivePos)
                allDone && hasCookingPhase -> onSwitchToCooking()
                allDone -> guide.repeat()
                else -> onStartPhase()
            }
            VoiceCommand.PREVIOUS -> when {
                allDone -> onPreviousStep(steps.size)
                phaseActivePos > 0 -> onPreviousStep(phaseActivePos)
                else -> guide.repeat()
            }
            VoiceCommand.PAUSE -> guide.pause()
            VoiceCommand.RESUME -> guide.resume()
            VoiceCommand.REPEAT -> guide.repeat()
            VoiceCommand.STOP -> guide.stop()
        }
    }
    val currentVoiceCommand by rememberUpdatedState(runVoiceCommand)
    LaunchedEffect(guide) { guide.onCommand = { currentVoiceCommand(it) } }

    LaunchedEffect(guide, guide.isActive, isOpen, phase, phaseActivePos, allDone) {
        if (!isOpen) {
            guide.stop()
            return@LaunchedEffect
        }
        if (!guide.isActive || steps.isEmpty()) return@LaunchedEffect
        // Always in French, like the steps themselves.
        val spokenPhase = if (phase == RecipeStepsPhase.PREPARATION) "Préparation" else "Cuisson"
        fun introOf(position: Int) =
            if (position < steps.size) {
                (if (position == 0) "$spokenPhase. " else "") + "Étape ${position + 1} sur ${steps.size}."
            } else {
                "$spokenPhase terminée."
            }
        fun textOf(position: Int) = when {
            position < steps.size -> steps[position].text
            hasCookingPhase -> "On peut passer à la cuisson."
            else -> "Bon appétit !"
        }
        when {
            allDone -> guide.read(introOf(steps.size), textOf(steps.size))
            phaseActivePos < 0 -> onStartPhase()
            else -> guide.read(
                introOf(phaseActivePos),
                textOf(phaseActivePos),
                next = (phaseActivePos + 1..minOf(phaseActivePos + 2, steps.size)).map { introOf(it) to textOf(it) }
            )
        }
    }

    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            guide.setListeningEnabled(true)
        } else if (guide.isActive) {
            // Android no longer shows its question once it was refused twice: the settings are the only way.
            val canAskAgain = context.findActivity()?.let {
                ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.RECORD_AUDIO)
            } ?: true
            if (!canAskAgain) {
                runCatching {
                    context.startActivity(
                        Intent(
                            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.fromParts("package", context.packageName, null)
                        )
                    )
                }
            }
        }
        guide.start()
    }
    val startVoiceGuide: () -> Unit = {
        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (hasMic) guide.start() else micPermission.launch(Manifest.permission.RECORD_AUDIO)
    }

    // Cancelling a phase also silences the guide, which would otherwise start it again at once.
    val cancelPhase: () -> Unit = {
        guide.stop()
        onResetPhase()
    }

    val stepsScroll = rememberScrollState()
    val stepPositions = remember(phase, recipeName) { mutableStateMapOf<Int, Int>() }
    LaunchedEffect(guide.isActive, phase, phaseActivePos) {
        if (!guide.isActive || phaseActivePos < 0) return@LaunchedEffect
        // Once the cards have finished folding and unfolding.
        delay(380)
        stepPositions[phaseActivePos]?.let { stepsScroll.animateScrollTo((it - 24).coerceAtLeast(0)) }
    }

    val progressTarget = if (steps.isEmpty()) 0f else completedInPhase.toFloat() / steps.size
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "phaseStepProgress"
    )

    val wide = rememberIsWideLayout()
    val guideSection: @Composable () -> Unit = {
                AnimatedContent(
                    targetState = guide.isActive,
                    modifier = Modifier,
                    transitionSpec = { fadeIn(tween(220)).togetherWith(fadeOut(tween(140))) },
                    label = "voiceGuide"
                ) { active ->
                    if (active) {
                        VoiceGuideBar(
                            guide = guide,
                            canGoPrevious = allDone || phaseActivePos > 0,
                            onCommand = runVoiceCommand,
                            onMicClick = {
                                when (guide.listening) {
                                    GuideListening.NO_PERMISSION ->
                                        micPermission.launch(Manifest.permission.RECORD_AUDIO)
                                    GuideListening.ON, GuideListening.STARTING -> guide.setListeningEnabled(false)
                                    else -> guide.setListeningEnabled(true)
                                }
                            }
                        )
                    } else {
                        VoiceGuideButton(
                            ink = palette.ink,
                            muted = palette.muted,
                            surface = palette.elevatedCard,
                            border = palette.border,
                            onClick = startVoiceGuide,
                            modifier = Modifier.tipAnchor(AppTip.STEPS_VOICE)
                        )
                    }
                }
    }
    val timerDock: @Composable () -> Unit = {
            AnimatedContent(
                targetState = isTimerActive,
                modifier = if (isTablet && !wide) Modifier.widthIn(max = 520.dp) else Modifier.fillMaxWidth(),
                transitionSpec = {
                    (slideInVertically { it / 2 } + fadeIn(tween(220))).togetherWith(
                        slideOutVertically { it / 2 } + fadeOut(tween(160))
                    )
                },
                label = "phaseTimerDock"
            ) { running ->
                if (running) {
                    CookingTimerDockCard(
                        timerState = timerState,
                        modifier = Modifier.fillMaxWidth(),
                        onCardClick = { timerSheet = PhaseTimerSheet(timerMinutes * 60) }
                    )
                } else {
                    PhaseTimerSetupCard(
                        modifier = Modifier.tipAnchor(AppTip.STEPS_TIMER),
                        label = phaseTimerLabel,
                        minutes = timerMinutes,
                        palette = palette,
                        isDark = isDark,
                        onAdjust = { timerSheet = PhaseTimerSheet(timerMinutes * 60) },
                        onStart = { onStartPhaseTimer(timerMinutes * 60) }
                    )
                }
            }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.sheet)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Top Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = palette.elevatedCard,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier
                            .size(40.dp)
                            .afroSpringClickable(pressedScale = 0.92f, onClick = onBack)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_solar_arrow_left_linear),
                                contentDescription = "Retour",
                                tint = palette.ink,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = phaseTitle,
                            color = palette.ink,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "$recipeName · $phaseTime",
                            color = palette.muted,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (steps.isNotEmpty()) {
                    Surface(
                        shape = ExpressivePillShape,
                        color = if (allDone) AfroCrimson else AfroOrange
                    ) {
                        Text(
                            text = "$completedInPhase / ${steps.size}",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            if (steps.isNotEmpty()) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(palette.border)
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(animatedProgress)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(if (allDone) AfroCrimson else AfroOrange)
                    )
                }
                Spacer(Modifier.height(12.dp))
                if (!wide) {
                    Box(
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .widthIn(max = StepsMaxWidth)
                            .padding(horizontal = 20.dp)
                    ) { guideSection() }
                }
                Spacer(Modifier.height(6.dp))
            }

            Row(Modifier.fillMaxWidth().weight(1f)) {
            // Landscape tablet: voice guide and timer stand beside the steps, which keep the full height.
            if (wide) {
                Column(
                    modifier = Modifier
                        .width(388.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (steps.isNotEmpty()) guideSection()
                    timerDock()
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(stepsScroll)
                    .wrapContentWidth()
                    .widthIn(max = StepsMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (steps.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = palette.elevatedCard,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(
                                    id = if (phase == RecipeStepsPhase.COOKING) {
                                        R.drawable.ic_solar_cat_flame_outline
                                    } else {
                                        R.drawable.ic_solar_cat_fork_knife_outline
                                    }
                                ),
                                contentDescription = null,
                                tint = afroReadableAccent(),
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = if (phase == RecipeStepsPhase.COOKING) {
                                    tr(
                                        "Aucune étape de cuisson pour cette recette.",
                                        "No cooking steps for this recipe.",
                                        "Sin pasos de cocción para esta receta."
                                    )
                                } else {
                                    tr(
                                        "Aucune étape de préparation distincte.",
                                        "No separate preparation steps.",
                                        "Sin pasos de preparación."
                                    )
                                },
                                color = palette.ink,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    AnimatedVisibility(
                        visible = !isPhaseStarted && !allDone,
                        enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                        exit = shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
                    ) {
                        Button(
                            onClick = onStartPhase,
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AfroOrange,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp)
                                .height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            AutoFitButtonText(
                                text = tr("Démarrer", "Start", "Iniciar"),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }

                    steps.forEachIndexed { posInPhase, stepItem ->
                        val origIdx = stepItem.originalIndex
                        val isCompleted = origIdx in completedSteps
                        val isActive = posInPhase == phaseActivePos
                        val isExpanded = posInPhase == localExpandedPos
                        val isLastInPhase = posInPhase == steps.lastIndex
                        val stepDuration = remember(stepItem.text) { parseDurationFromText(stepItem.text) }

                        Box(Modifier.onPlaced { stepPositions[posInPhase] = it.positionInParent().y.roundToInt() }) {
                            PreparationStepCard(
                                stepIndex = posInPhase,
                                isLastStep = isLastInPhase,
                                stepText = stepItem.text,
                                isActive = isActive,
                                isExpanded = isExpanded,
                                isCompleted = isCompleted,
                                stepDuration = stepDuration,
                                palette = palette,
                                readingRange = if (isActive && guide.isActive) guide.readingRange else null,
                                onToggleExpand = {
                                    localExpandedPos = if (localExpandedPos == posInPhase) null else posInPhase
                                },
                                onPreviousStep = { onPreviousStep(posInPhase) },
                                onNextStep = { onNextStep(posInPhase) },
                                onStartStepTimer = { duration ->
                                    timerSheet = PhaseTimerSheet(duration.seconds, posInPhase + 1, startInSetup = true)
                                },
                                onRestartPhase = if (posInPhase == 0) cancelPhase else null
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = allDone,
                        enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (hasCookingPhase) {
                                Button(
                                    onClick = onSwitchToCooking,
                                    shape = RoundedCornerShape(20.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AfroOrange,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                ) {
                                    AutoFitButtonText(
                                        text = tr("Passer à la cuisson", "Proceed to cooking", "Pasar a la cocción"),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_solar_alt_arrow_right_linear),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                Button(
                                    onClick = onBack,
                                    shape = RoundedCornerShape(20.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AfroOrange,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_solar_check_linear),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    AutoFitButtonText(
                                        text = tr("Retour à la recette", "Back to recipe", "Volver a la receta"),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .afroSpringClickable(pressedScale = 0.97f, onClick = cancelPhase)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        tint = palette.ink,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(Modifier.width(7.dp))
                                    Text(
                                        text = tr("Recommencer cette phase", "Restart this phase", "Reiniciar esta fase"),
                                        color = palette.ink,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(if (wide) 24.dp else 120.dp))
                Spacer(Modifier.navigationBarsPadding())
            }
            }
        }

        if (!wide) {
        // Phase Floating Bottom Timer Dock (Preparation Timer on Preparation page, Cooking Timer on Cooking page)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.sheet.copy(alpha = 0f),
                            palette.sheet.copy(alpha = 0.92f),
                            palette.sheet
                        )
                    )
                )
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            timerDock()
        }
        }

        timerSheet?.let { sheet ->
            // The duration chosen for the whole phase is kept; the one of a single step is not.
            val keepDuration: (Int) -> Unit = { seconds ->
                val minutes = (seconds / 60).coerceAtLeast(1)
                if (sheet.stepNumber == null && minutes != timerMinutes) onAdjustTimerMinutes(minutes)
            }
            CookingTimerSheet(
                title = sheet.stepNumber?.let { number ->
                    tr("Étape $number", "Step $number", "Paso $number") + " · " + phaseTitle
                } ?: phaseTimerLabel,
                initialSeconds = sheet.seconds,
                startInSetup = sheet.startInSetup,
                onDismiss = { seconds ->
                    keepDuration(seconds)
                    timerSheet = null
                },
                onStart = { seconds ->
                    keepDuration(seconds)
                    if (sheet.stepNumber != null) {
                        onStartStepTimer(sheet.stepNumber, ParsedDuration(seconds, formatTimerDuration(seconds)))
                    } else {
                        onStartPhaseTimer(seconds)
                    }
                }
            )
        }
    }
}

/** What the timer sheet was opened for: the whole phase, or one step of it. */
private data class PhaseTimerSheet(
    val seconds: Int,
    val stepNumber: Int? = null,
    val startInSetup: Boolean = false
)

@Composable
private fun PhaseTimerSetupCard(
    label: String,
    minutes: Int,
    palette: RecipeDetailPalette,
    isDark: Boolean,
    onAdjust: () -> Unit,
    onStart: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Same height and shape as the running timer, so starting it does not move anything.
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = if (isDark) palette.elevatedCard else palette.sheet,
        border = BorderStroke(1.dp, palette.border),
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onAdjust)
                .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Small dark dial, the same object as in the timer sheet.
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2A0710)),
                contentAlignment = Alignment.Center
            ) {
                TimerGauge(
                    fraction = { timerDialFraction(minutes * 60) },
                    isLive = false,
                    strokeWidth = 4.dp,
                    modifier = Modifier.matchParentSize()
                )
                Icon(
                    painter = painterResource(id = R.drawable.ic_solar_stopwatch_linear),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formatTimerDuration(minutes * 60),
                    style = TextStyle(
                        fontFamily = NexaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 25.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = palette.ink,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = tr("Toucher pour régler", "Tap to adjust", "Toca para ajustar"),
                    color = palette.muted,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TimerRoundButton(
                description = tr("Lancer", "Start", "Iniciar") + " · " + label,
                color = AfroOrange,
                size = 56.dp,
                onClick = onStart
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_solar_play_bold),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
