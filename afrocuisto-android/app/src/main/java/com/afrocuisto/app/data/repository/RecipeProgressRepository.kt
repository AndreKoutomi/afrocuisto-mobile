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
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val hasStarted: Boolean
        get() = checkedIngredientIndices.isNotEmpty() ||
            completedStepIndices.isNotEmpty() ||
            activeStep > 0

    val isFinished: Boolean
        get() = totalSteps > 0 && completedStepIndices.size >= totalSteps

    val progressFraction: Float
        get() {
            val totalUnits = (totalIngredients + totalSteps).coerceAtLeast(1)
            val doneUnits = (checkedIngredientIndices.size + completedStepIndices.size)
                .coerceIn(0, totalUnits)
            return (doneUnits.toFloat() / totalUnits.toFloat()).coerceIn(0f, 1f)
        }

    val progressPercent: Int
        get() = (progressFraction * 100f).roundToInt().coerceIn(0, 100)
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
        refreshActiveProgress(notifyNative = true)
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
        val maxStepIdx = (current.totalSteps - 1).coerceAtLeast(0)
        val isMovingToNext = current.activeStep < maxStepIdx
        val nextStep = if (isMovingToNext) current.activeStep + 1 else current.activeStep
        val newCompleted = if (isMovingToNext) {
            (current.completedStepIndices + current.activeStep) - nextStep
        } else {
            current.completedStepIndices + current.activeStep
        }
        saveProgress(
            current.copy(
                activeStep = nextStep,
                completedStepIndices = newCompleted
            ),
            notifyNative = true
        )
    }

    fun previousStep(recipeId: String) {
        val current = _progressMap.value[recipeId] ?: return
        val prevStep = (current.activeStep - 1).coerceAtLeast(0)
        saveProgress(
            current.copy(
                activeStep = prevStep,
                completedStepIndices = current.completedStepIndices - prevStep - current.activeStep
            ),
            notifyNative = true
        )
    }

    fun clearProgress(recipeId: String) {
        if (!_progressMap.value.containsKey(recipeId)) return
        _progressMap.value = _progressMap.value - recipeId
        if (activeRecipeId == recipeId) {
            activeRecipeId = _progressMap.value.values
                .filter { it.hasStarted && !it.isFinished }
                .maxByOrNull { it.updatedAtMillis }
                ?.recipeId
        }
        persistState()
        refreshActiveProgress(notifyNative = true)
    }

    fun dismissActiveNotificationOnly() {
        appContext?.let { RecipeProgressNotificationManager.cancel(it) }
    }

    private fun refreshActiveProgress(notifyNative: Boolean) {
        val currentMap = _progressMap.value
        val candidate = activeRecipeId?.let { currentMap[it] }?.takeIf { it.hasStarted }
            ?: currentMap.values
                .filter { it.hasStarted }
                .maxByOrNull { it.updatedAtMillis }

        _activeProgress.value = candidate
        if (notifyNative) {
            val ctx = appContext ?: return
            if (candidate != null && candidate.hasStarted) {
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
