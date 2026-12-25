package com.afrocuisto.app.ui.screens.recipe

import org.junit.Assert.assertEquals
import org.junit.Test

class RecipeStepPhasesTest {
    private fun split(vararg steps: String) = splitRecipeSteps(steps.toList())
        .let { s -> s.prepSteps.map { it.originalIndex } to s.cookSteps.map { it.originalIndex } }

    @Test
    fun servingStaysAfterCooking() = assertEquals(
        listOf(0) to listOf(1, 2, 3),
        split("Préparation des bananes : a", "Chauffage de l'huile : b", "Cuisson des bananes : c", "Égouttage et service : d")
    )

    @Test
    fun recipeThatStartsByCookingHasNoPreparation() = assertEquals(
        emptyList<Int>() to listOf(0, 1, 2),
        split("Précuisson des viandes : a", "Ajout des produits marins : b", "Cuisson du gombo : c")
    )

    @Test
    fun gettingTheOvenReadyIsPreparation() = assertEquals(
        listOf(0, 1) to listOf(2, 3),
        split("Préparation du four et du moule : a", "Lavage des cerises : b", "Assemblage et cuisson : c", "Service : d")
    )

    @Test
    fun recipeWithoutCookingIsAllPreparation() = assertEquals(
        listOf(0, 1) to emptyList<Int>(),
        split("Lavage : a", "Mixage : b")
    )

    @Test
    fun adminTagsWinAndAreNotShown() {
        val result = splitRecipeSteps(listOf("[Préparation] Friture à part : a", "[Cuisson] Repos : b", "[Préparation] Service : c"))
        assertEquals(listOf("Friture à part : a"), result.prepSteps.map { it.text })
        assertEquals(listOf("Repos : b", "Service : c"), result.cookSteps.map { it.text })
    }
}
