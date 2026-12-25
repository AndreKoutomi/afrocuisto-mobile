package com.afrocuisto.app.data.repository

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
data class PlannedMealEntry(
    val id: String = UUID.randomUUID().toString(),
    val recipeId: String,
    val mealSlot: String = "Déjeuner",
    val createdAtMillis: Long = System.currentTimeMillis(),
    /** Null for meals planned without a choice: the user's usual number of people applies. */
    val servings: Int? = null
)

object MealPlanRepository {

    private const val PREFS_NAME = "afrocuisto_meal_plan_prefs"
    private const val KEY_MEAL_PLAN = "meal_plan_by_date_json"

    private val json = Json { ignoreUnknownKeys = true }
    private var prefs: SharedPreferences? = null

    private val _mealsByDate = MutableStateFlow<Map<String, List<PlannedMealEntry>>>(emptyMap())
    val mealsByDate: StateFlow<Map<String, List<PlannedMealEntry>>> = _mealsByDate.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        sp.getString(KEY_MEAL_PLAN, null)?.let { raw ->
            runCatching {
                json.decodeFromString<Map<String, List<PlannedMealEntry>>>(raw)
            }.getOrNull()?.let { decoded ->
                _mealsByDate.value = decoded
            }
        }
    }

    fun addMeal(dateKey: String, recipeId: String, mealSlot: String, servings: Int? = null): Boolean =
        update {
            it.adding(dateKey, PlannedMealEntry(recipeId = recipeId, mealSlot = mealSlot, servings = servings))
        }

    fun updateMealSlot(dateKey: String, entryId: String, newMealSlot: String): Boolean =
        update { it.changing(dateKey, entryId, slot = newMealSlot) }

    fun updateServings(dateKey: String, entryId: String, servings: Int): Boolean =
        update { it.changing(dateKey, entryId, servings = servings) }

    fun removeMeal(dateKey: String, entryId: String): Boolean = update { it.removing(dateKey, entryId) }

    fun moveMeal(fromKey: String, entryId: String, toKey: String): Boolean =
        update { it.moving(fromKey, entryId, toKey) }

    fun copyMeals(meals: List<PlannedMealEntry>, toKey: String): Boolean = update { it.copying(meals, toKey) }

    fun clearDay(dateKey: String): Boolean = update { it - dateKey }

    /** Puts back a plan taken from [mealsByDate] before a change ("Undo"). */
    fun restore(plan: MealPlan): Boolean = update { plan }

    // Number of people of the meal being opened, so that the recipe page shows the planned quantities.
    private var openedMeal: Pair<String, Int>? = null

    fun rememberOpenedMeal(recipeId: String, servings: Int) {
        openedMeal = recipeId to servings
    }

    fun takeOpenedServings(recipeId: String): Int? {
        val servings = openedMeal?.takeIf { it.first == recipeId }?.second
        openedMeal = null
        return servings
    }

    /** False when the change had no effect. */
    private fun update(change: (MealPlan) -> MealPlan): Boolean {
        val before = _mealsByDate.value
        val after = change(before)
        if (after == before) return false
        _mealsByDate.value = after
        persist()
        return true
    }

    private fun persist() {
        val sp = prefs ?: return
        val encoded = runCatching { json.encodeToString(_mealsByDate.value) }.getOrNull() ?: return
        sp.edit().putString(KEY_MEAL_PLAN, encoded).apply()
    }
}
