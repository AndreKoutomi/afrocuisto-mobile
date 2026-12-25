package com.afrocuisto.app.data.repository

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Planned meals by day, the day being an ISO date ("2026-12-25"). */
typealias MealPlan = Map<String, List<PlannedMealEntry>>

const val MAX_PLANNED_SERVINGS = 20

fun mondayOf(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

private fun List<PlannedMealEntry>.has(recipeId: String, slot: String) =
    any { it.recipeId == recipeId && it.mealSlot == slot }

private fun MealPlan.withDay(day: String, meals: List<PlannedMealEntry>): MealPlan =
    if (meals.isEmpty()) this - day else this + (day to meals)

/** The same dish may come back at another meal of the day, but only once per meal. */
fun MealPlan.adding(day: String, entry: PlannedMealEntry): MealPlan {
    val meals = this[day].orEmpty()
    if (day.isBlank() || entry.recipeId.isBlank() || meals.has(entry.recipeId, entry.mealSlot)) return this
    return withDay(day, meals + entry)
}

fun MealPlan.removing(day: String, entryId: String): MealPlan {
    val meals = this[day] ?: return this
    return withDay(day, meals.filterNot { it.id == entryId })
}

fun MealPlan.changing(day: String, entryId: String, slot: String? = null, servings: Int? = null): MealPlan {
    val meals = this[day] ?: return this
    val entry = meals.firstOrNull { it.id == entryId } ?: return this
    if (slot != null && slot != entry.mealSlot && meals.has(entry.recipeId, slot)) return this
    val changed = entry.copy(
        mealSlot = slot ?: entry.mealSlot,
        servings = servings?.coerceIn(1, MAX_PLANNED_SERVINGS) ?: entry.servings
    )
    return withDay(day, meals.map { if (it.id == entryId) changed else it })
}

/** Unchanged when the dish is already planned at the same meal of the target day. */
fun MealPlan.moving(from: String, entryId: String, to: String): MealPlan {
    val entry = this[from]?.firstOrNull { it.id == entryId } ?: return this
    if (from == to || this[to].orEmpty().has(entry.recipeId, entry.mealSlot)) return this
    return removing(from, entryId).adding(to, entry)
}

/** Copies the given meals to another day, leaving out the ones it already has. */
fun MealPlan.copying(meals: List<PlannedMealEntry>, to: String): MealPlan =
    meals.fold(this) { plan, meal ->
        plan.adding(to, PlannedMealEntry(recipeId = meal.recipeId, mealSlot = meal.mealSlot, servings = meal.servings))
    }

/**
 * What is left to cook in the week of [date]: servings per recipe, added up when a dish comes back.
 * Days before [today] are left out, their shopping is over.
 */
fun MealPlan.servingsToShop(date: LocalDate, today: LocalDate, defaultServings: Int): Map<String, Int> {
    val monday = mondayOf(date)
    val totals = linkedMapOf<String, Int>()
    for (offset in 0L..6L) {
        val day = monday.plusDays(offset)
        if (day < today) continue
        this[day.toString()].orEmpty().forEach { meal ->
            totals[meal.recipeId] = (totals[meal.recipeId] ?: 0) + (meal.servings ?: defaultServings)
        }
    }
    return totals
}
