package com.afrocuisto.app.data.kids

import com.afrocuisto.app.data.model.Ingredient
import com.afrocuisto.app.data.model.Recipe
import org.junit.Assert.assertEquals
import org.junit.Test

class KidsDishesTest {
    private fun with(vararg names: String) = Recipe(ingredients = names.map { Ingredient(it) })

    private val cake = Recipe(id = "rec_1797359047093")

    @Test fun theAppChoosesWhileTheServerCannotSay() {
        val marked = Recipe(id = "x", isKids = true)
        assertEquals(listOf("x", cake.id), kidsDishes(listOf(Recipe(id = "other"), cake, marked)).map { it.id })
    }

    @Test fun theAdminDecides() {
        val added = Recipe(id = "new", showInKids = true)
        assertEquals(listOf("new"), kidsDishes(listOf(cake.copy(showInKids = false), added)).map { it.id })
        assertEquals(listOf("new", cake.id), kidsDishes(listOf(cake.copy(showInKids = true), added)).map { it.id })
    }

    @Test fun theMomentSetInTheAdminWins() {
        assertEquals(KidsMoment.SNACK, kidsMomentOf(Recipe(category = "Boissons", kidsMoment = "snack")))
        assertEquals(KidsMoment.DRINK, kidsMomentOf(Recipe(category = "Boissons", kidsMoment = "?")))
    }

    @Test fun momentsFollowTheCategoriesOfTheApp() {
        fun moment(category: String) = kidsMomentOf(Recipe(category = category))
        listOf("Boisson", "Boissons et Rafraîchissements").forEach { assertEquals(it, KidsMoment.DRINK, moment(it)) }
        listOf("Desserts et douceurs", "Pâtisserie", "Petit-déjeuner et Goûter", "Street Food").forEach { assertEquals(it, KidsMoment.SNACK, moment(it)) }
        listOf("Plat principal", "Accompagnement", "Plats mijotés", "").forEach { assertEquals(it, KidsMoment.MEAL, moment(it)) }
    }

    @Test fun adviceOnlyWhereItIsNeeded() {
        assertEquals(listOf(KidsAdvice.CHILI), kidsAdvice(with("Piment frais", "Huile d'arachide", "Pâte d'arachide pure")))
        assertEquals(listOf(KidsAdvice.WHOLE_NUTS), kidsAdvice(with("Arachides grillées non salées", "Sucre")))
        assertEquals(listOf(KidsAdvice.HONEY), kidsAdvice(with("Sucre ou miel")))
        assertEquals(emptyList<KidsAdvice>(), kidsAdvice(with("Farine de blé", "Lait")))
    }
}
