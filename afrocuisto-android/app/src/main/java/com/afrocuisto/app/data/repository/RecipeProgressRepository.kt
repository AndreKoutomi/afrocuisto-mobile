package com.afrocuisto.app.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.afrocuisto.app.service.RecipeProgressNotificationManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

const val RECIPE_PHASE_PREPARATION = "prep"
const val RECIPE_PHASE_COOKING = "cook"

@Serializable
data class RecipePreparationProgress(
    val recipeId: String,
    val recipeName: String,
    val recipeImage: String = "",
    val servings: Int = 4,
    val checkedIngredientIndices: Set<Int> = emptySet(),
    val totalIngredients: Int = 0,
    val activeStep: Int = 0,
    val completedStepIndices: Set<Int> = emptySet(),
    val totalSteps: Int = 0,
    val activePhase: String = "",
    val prepStepIndices: List<Int> = emptyList(),
    val cookStepIndices: List<Int> = emptyList(),
    /** Phases started with their « Commencer » button. Null for progress saved before this field existed. */
    val startedPhases: Set<String>? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    /**
     * Effective active phase ("prep", "cook", or "" for unpartitioned legacy recipes).
     * Explicit [activePhase] wins; when blank, infers from [activeStep] or available phase lists.
     */
    val resolvedPhase: String
        get() = when {
            activePhase == RECIPE_PHASE_COOKING -> RECIPE_PHASE_COOKING
            activePhase == RECIPE_PHASE_PREPARATION -> RECIPE_PHASE_PREPARATION
            cookStepIndices.isNotEmpty() && activeStep in cookStepIndices -> RECIPE_PHASE_COOKING
            prepStepIndices.isNotEmpty() -> RECIPE_PHASE_PREPARATION
            cookStepIndices.isNotEmpty() -> RECIPE_PHASE_COOKING
            else -> ""
        }

    val isCookingPhase: Boolean
        get() = resolvedPhase == RECIPE_PHASE_COOKING

    val isPrepPhase: Boolean
        get() = resolvedPhase == RECIPE_PHASE_PREPARATION

    val currentPhaseSteps: List<Int>
        get() = when (resolvedPhase) {
            RECIPE_PHASE_COOKING -> cookStepIndices
            RECIPE_PHASE_PREPARATION -> prepStepIndices
            else -> if (totalSteps > 0) (0 until totalSteps).toList() else emptyList()
        }

    val phaseTotalSteps: Int
        get() = currentPhaseSteps.size

    val phaseCompletedCount: Int
        get() = currentPhaseSteps.count { it in completedStepIndices }

    val phaseStepIndex: Int
        get() {
            val steps = currentPhaseSteps
            if (steps.isEmpty()) return 0
            val direct = steps.indexOf(activeStep)
            if (direct >= 0) return direct
            val firstIncomplete = steps.indexOfFirst { it !in completedStepIndices }
            return if (firstIncomplete >= 0) firstIncomplete else steps.lastIndex
        }

    val hasStarted: Boolean
        get() = activePhase == RECIPE_PHASE_PREPARATION ||
            activePhase == RECIPE_PHASE_COOKING ||
            checkedIngredientIndices.isNotEmpty() ||
            completedStepIndices.isNotEmpty() ||
            activeStep > 0

    /**
     * The current phase was really started, so it deserves a notification and the in-app card.
     * Ticked ingredients alone, or a phase cancelled with « Reprendre », do not count.
     */
    val isTracked: Boolean
        get() = phaseCompletedCount > 0 ||
            (startedPhases?.contains(resolvedPhase) ?: (activeStep > 0))

    val isFinished: Boolean
        get() = if (phaseTotalSteps > 0) {
            phaseCompletedCount >= phaseTotalSteps
        } else {
            totalSteps > 0 && completedStepIndices.size >= totalSteps
        }

    val progressFraction: Float
        get() {
            if (isFinished) return 1f
            val stepsCount = phaseTotalSteps.takeIf { it > 0 } ?: totalSteps
            val stepsDone = if (phaseTotalSteps > 0) phaseCompletedCount else completedStepIndices.size
            val includeIngredients = !isCookingPhase && totalIngredients > 0 && checkedIngredientIndices.isNotEmpty()
            val totalUnits = ((if (includeIngredients) totalIngredients else 0) + stepsCount).coerceAtLeast(1)
            val doneUnits = ((if (includeIngredients) checkedIngredientIndices.size else 0) + stepsDone)
                .coerceIn(0, totalUnits)
            return (doneUnits.toFloat() / totalUnits.toFloat()).coerceIn(0f, 1f)
        }

    val progressPercent: Int
        get() = (progressFraction * 100f).roundToInt().coerceIn(0, 100)

    fun phaseStatusLabel(uppercase: Boolean = false): String {
        val raw = when {
            isCookingPhase && isFinished -> "Cuisson terminée"
            isCookingPhase -> "Cuisson en cours"
            isFinished -> "Préparation terminée"
            else -> "Préparation en cours"
        }
        return if (uppercase) raw.uppercase() else raw
    }

    fun stepStatusLabel(): String = when {
        phaseTotalSteps > 0 && isFinished ->
            "${phaseStatusLabel()} • $phaseTotalSteps/$phaseTotalSteps étapes"
        phaseTotalSteps > 0 ->
            "Étape ${phaseStepIndex + 1}/$phaseTotalSteps"
        isCookingPhase -> "Cuisson en cours"
        else -> "Préparation en cours"
    }

    fun summaryLine(): String {
        val showIngredients = !isCookingPhase && totalIngredients > 0 && checkedIngredientIndices.isNotEmpty()
        return buildString {
            append(stepStatusLabel())
            if (showIngredients) {
                append(" • ${checkedIngredientIndices.size}/$totalIngredients ingr.")
            }
            if (phaseTotalSteps > 0 || showIngredients) {
                append(" • $progressPercent%")
            }
        }
    }
}

object RecipeProgressRepository {

    private const val PREFS_NAME = "afrocuisto_recipe_progress_prefs"
    private const val KEY_PROGRESS_MAP = "recipe_progress_map_json"
    private const val KEY_ACTIVE_RECIPE_ID = "active_recipe_id"

    private val json = Json { ignoreUnknownKeys = true }
    private var prefs: SharedPreferences? = null
    private var appContext: Context? = null

    private val _progressMap = MutableStateFlow<Map<String, RecipePreparationProgress>>(emptyMap())
    val progressMap: StateFlow<Map<String, RecipePreparationProgress>> = _progressMap.asStateFlow()

    private val _activeProgress = MutableStateFlow<RecipePreparationProgress?>(null)
    val activeProgress: StateFlow<RecipePreparationProgress?> = _activeProgress.asStateFlow()

    private var activeRecipeId: String? = null

    fun init(context: Context) {
        if (prefs != null) return
        val ctx = context.applicationContext
        appContext = ctx
        val sp = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp

        val loadedMap = sp.getString(KEY_PROGRESS_MAP, null)?.let { raw ->
            runCatching { json.decodeFromString<Map<String, RecipePreparationProgress>>(raw) }.getOrNull()
        }.orEmpty()

        activeRecipeId = sp.getString(KEY_ACTIVE_RECIPE_ID, null)
        _progressMap.value = loadedMap
        refreshActiveProgress(notifyNative = false)
    }

    fun getProgress(recipeId: String): RecipePreparationProgress? = _progressMap.value[recipeId]

    fun saveProgress(progress: RecipePreparationProgress, notifyNative: Boolean = true) {
        if (progress.recipeId.isBlank()) return
        if (!progress.hasStarted) {
            clearProgress(progress.recipeId)
            return
        }

        val updated = progress.copy(updatedAtMillis = System.currentTimeMillis())
        _progressMap.value = _progressMap.value + (updated.recipeId to updated)
        activeRecipeId = updated.recipeId
        persistState()
        refreshActiveProgress(notifyNative = notifyNative)
    }

    fun advanceStep(recipeId: String) {
        val current = _progressMap.value[recipeId] ?: return
        val phaseSteps = current.currentPhaseSteps
        if (phaseSteps.isEmpty()) return
        val pos = current.phaseStepIndex.coerceIn(0, phaseSteps.lastIndex)
        val currentOrig = phaseSteps[pos]
        val isMovingToNext = pos < phaseSteps.lastIndex
        val nextStep = if (isMovingToNext) phaseSteps[pos + 1] else currentOrig
        val newCompleted = (current.completedStepIndices + currentOrig).let { set ->
            if (isMovingToNext) set - nextStep else set
        }
        saveProgress(
            current.copy(
                activeStep = nextStep,
                completedStepIndices = newCompleted,
                activePhase = current.resolvedPhase
            ),
            notifyNative = true
        )
    }

    fun previousStep(recipeId: String) {
        val current = _progressMap.value[recipeId] ?: return
        val phaseSteps = current.currentPhaseSteps
        if (phaseSteps.isEmpty()) return
        val pos = current.phaseStepIndex.coerceIn(0, phaseSteps.lastIndex)
        val currentOrig = phaseSteps[pos]
        if (current.isFinished && currentOrig in current.completedStepIndices) {
            saveProgress(
                current.copy(
                    activeStep = currentOrig,
                    completedStepIndices = current.completedStepIndices - currentOrig,
                    activePhase = current.resolvedPhase
                ),
                notifyNative = true
            )
            return
        }
        val prevPos = (pos - 1).coerceAtLeast(0)
        val prevOrig = phaseSteps[prevPos]
        saveProgress(
            current.copy(
                activeStep = prevOrig,
                completedStepIndices = current.completedStepIndices - prevOrig - currentOrig,
                activePhase = current.resolvedPhase
            ),
            notifyNative = true
        )
    }

    fun clearProgress(recipeId: String) {
        if (!_progressMap.value.containsKey(recipeId)) return
        _progressMap.value = _progressMap.value - recipeId
        val wasActive = activeRecipeId == recipeId
        if (wasActive) {
            activeRecipeId = _progressMap.value.values
                .filter { it.isTracked && !it.isFinished }
                .maxByOrNull { it.updatedAtMillis }
                ?.recipeId
        }
        persistState()
        // The cleared recipe owned the system notification: remove it without announcing another recipe instead.
        refreshActiveProgress(notifyNative = !wasActive)
        if (wasActive) dismissActiveNotificationOnly()
    }

    fun dismissActiveNotificationOnly() {
        appContext?.let { RecipeProgressNotificationManager.cancel(it) }
    }

    private fun refreshActiveProgress(notifyNative: Boolean) {
        val currentMap = _progressMap.value
        val candidate = activeRecipeId?.let { currentMap[it] }?.takeIf { it.isTracked }
            ?: currentMap.values
                .filter { it.isTracked }
                .maxByOrNull { it.updatedAtMillis }

        _activeProgress.value = candidate
        if (notifyNative) {
            val ctx = appContext ?: return
            if (candidate != null && candidate.recipeId == activeRecipeId && !candidate.isFinished) {
                RecipeProgressNotificationManager.showOrUpdate(ctx, candidate)
            } else {
                RecipeProgressNotificationManager.cancel(ctx)
            }
        }
    }

    private fun persistState() {
        val sp = prefs ?: return
        val encoded = runCatching { json.encodeToString(_progressMap.value) }.getOrNull()
        sp.edit().apply {
            if (encoded != null) putString(KEY_PROGRESS_MAP, encoded)
            if (activeRecipeId != null) putString(KEY_ACTIVE_RECIPE_ID, activeRecipeId)
            else remove(KEY_ACTIVE_RECIPE_ID)
            apply()
        }
    }
}
