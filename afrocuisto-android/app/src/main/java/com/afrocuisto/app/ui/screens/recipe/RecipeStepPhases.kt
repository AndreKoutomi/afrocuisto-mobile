package com.afrocuisto.app.ui.screens.recipe

internal data class IndexedRecipeStep(
    val originalIndex: Int,
    val text: String
)

internal data class SplitRecipeSteps(
    val prepSteps: List<IndexedRecipeStep>,
    val cookSteps: List<IndexedRecipeStep>
)

private val COOKING_STEP_KEYWORDS = listOf(
    "cuisson", "cuire", "ébullition", "bouillir", "friture", "frire",
    "mijot", "brais", "grill", "rôt", "vapeur", "étouffée",
    "chauff", "four", "dorer", "poêle"
)

private val COOK_PREFIX = Regex("^\\[Cuisson]\\s*", RegexOption.IGNORE_CASE)
private val PREP_PREFIX = Regex("^\\[Préparation]\\s*", RegexOption.IGNORE_CASE)

// "Préparation du four", "Préchauffage": setting up, even though the title names the oven.
private val SETUP_TITLE = Regex("^(préparation|préchauff)", RegexOption.IGNORE_CASE)

/**
 * Cuts the recipe in two at its first cooking step and never reorders it: many recipes go back and forth between
 * preparing and cooking, and serving comes last. Read one after the other, the two phases are the whole recipe.
 */
internal fun splitRecipeSteps(steps: List<String>): SplitRecipeSteps {
    val trimmed = steps.map { it.trim() }
    val firstCooking = trimmed.indexOfFirst(::isCookingStep).let { if (it < 0) steps.size else it }
    val indexed = trimmed.mapIndexed { index, step ->
        IndexedRecipeStep(index, step.replaceFirst(COOK_PREFIX, "").replaceFirst(PREP_PREFIX, "").trim())
    }
    return SplitRecipeSteps(prepSteps = indexed.take(firstCooking), cookSteps = indexed.drop(firstCooking))
}

private fun isCookingStep(step: String): Boolean {
    if (COOK_PREFIX.containsMatchIn(step)) return true
    if (PREP_PREFIX.containsMatchIn(step)) return false
    val title = step.substringBefore(":").lowercase()
    return !SETUP_TITLE.containsMatchIn(title) && COOKING_STEP_KEYWORDS.any { it in title }
}
