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
    val createdAtMillis: Long = System.currentTimeMillis()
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

    fun addMeal(dateKey: String, recipeId: String, mealSlot: String): Boolean {
        if (dateKey.isBlank() || recipeId.isBlank()) return false
        val current = _mealsByDate.value[dateKey].orEmpty()
        if (current.any { it.recipeId == recipeId }) return false
        val entry = PlannedMealEntry(
            recipeId = recipeId,
            mealSlot = mealSlot.ifBlank { "Déjeuner" }
        )
        _mealsByDate.value = _mealsByDate.value + (dateKey to (current + entry))
        persist()
        return true
    }

    fun updateMealSlot(dateKey: String, entryId: String, newMealSlot: String) {
        val current = _mealsByDate.value[dateKey].orEmpty()
        if (current.isEmpty()) return
        val updated = current.map { entry ->
            if (entry.id == entryId) entry.copy(mealSlot = newMealSlot) else entry
        }
        _mealsByDate.value = _mealsByDate.value + (dateKey to updated)
        persist()
    }

    fun removeMeal(dateKey: String, entryId: String) {
        val current = _mealsByDate.value[dateKey].orEmpty()
        val updated = current.filterNot { it.id == entryId }
        _mealsByDate.value = if (updated.isEmpty()) {
            _mealsByDate.value - dateKey
        } else {
            _mealsByDate.value + (dateKey to updated)
        }
        persist()
    }

    fun clearDay(dateKey: String) {
        if (!_mealsByDate.value.containsKey(dateKey)) return
        _mealsByDate.value = _mealsByDate.value - dateKey
        persist()
    }

    private fun persist() {
        val sp = prefs ?: return
        val encoded = runCatching { json.encodeToString(_mealsByDate.value) }.getOrNull() ?: return
        sp.edit().putString(KEY_MEAL_PLAN, encoded).apply()
    }
}
