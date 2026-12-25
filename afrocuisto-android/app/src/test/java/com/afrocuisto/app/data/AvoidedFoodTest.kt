package com.afrocuisto.app.data

import com.afrocuisto.app.data.shopping.AvoidedFood
import com.afrocuisto.app.data.shopping.AvoidedHit
import com.afrocuisto.app.data.shopping.AvoidedList
import com.afrocuisto.app.data.shopping.ingredientOptions
import com.afrocuisto.app.data.shopping.avoidedIn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AvoidedFoodTest {
    private fun foods(ingredient: String) = AvoidedFood.entries.filter { it.isIn(ingredient) }.toSet()

    @Test fun findsTheFoodsOfTheCatalogue() {
        assertEquals(setOf(AvoidedFood.PEANUT), foods("Huile végétale (arachide ou tournesol)"))
        assertEquals(setOf(AvoidedFood.PEANUT), foods("Poudre de tourteau d'arachide (Koulikouli)"))
        assertEquals(setOf(AvoidedFood.NUTS), foods("Amandes effilées"))
        assertEquals(setOf(AvoidedFood.SHELLFISH), foods("Cube d'assaisonnement ou poudre de crevettes séchées"))
        assertEquals(setOf(AvoidedFood.FISH, AvoidedFood.MEAT), foods("Poisson fumé ou viande"))
        assertEquals(setOf(AvoidedFood.EGG), foods("Jaunes d'œufs"))
        assertEquals(setOf(AvoidedFood.MILK), foods("Crème liquide entière 30%"))
        assertEquals(setOf(AvoidedFood.GLUTEN), foods("Farine de blé T45 ou T55"))
        assertEquals(setOf(AvoidedFood.GLUTEN), foods("Biscuits cuillère ou boudoirs"))
        assertEquals(setOf(AvoidedFood.GLUTEN, AvoidedFood.SOY), foods("Sauce soja noire"))
        assertEquals(setOf(AvoidedFood.GLUTEN, AvoidedFood.MILK), foods("Pâte feuilletée pur beurre"))
        assertEquals(setOf(AvoidedFood.PORK, AvoidedFood.MEAT), foods("Échine ou poitrine de porc"))
        assertEquals(setOf(AvoidedFood.ALCOHOL), foods("Grand Marnier"))
    }

    @Test fun leavesTheOthersAlone() {
        listOf(
            "Noix de coco râpée ou copeaux", "Noix de muscade", "Noix de Pèbè (fausse muscade)", "Lait de coco", "Farine de maïs fine",
            "Gari (Farine de manioc)", "Semoule de wassa-wassa (igname séchée)", "Poudre de pain de singe (baobab)", "Eau", "Vinaigre",
            "Ananas bien mûrs (idéalement Pain de Sucre ou Cayenne)", "Farine de niébé (haricots œil noir finement moulus)", "Pâte de tomate concentrée"
        ).forEach { assertEquals(it, emptySet<AvoidedFood>(), foods(it)) }
    }

    @Test fun groupsTheIngredientsOfADish() {
        val dish = listOf("Pâte d'arachide pure", "Oignons rouges", "Huile d'arachide", "Ail en poudre", "Poisson fumé (silure ou mâchoiron)")
        assertEquals(
            listOf(
                AvoidedHit(AvoidedFood.PEANUT, "Arachide", listOf("Pâte d'arachide pure", "Huile d'arachide")),
                AvoidedHit(null, "Ail", listOf("Ail en poudre")),
                AvoidedHit(null, "Oignon", listOf("Oignons rouges"))
            ).map { it.food to it.found },
            avoidedIn(dish, AvoidedList(setOf(AvoidedFood.PEANUT, AvoidedFood.EGG), setOf("Oignon", "Ail", "Gombo"))).map { it.food to it.found }
        )
        assertTrue(avoidedIn(dish, AvoidedList()).isEmpty())
    }

    @Test fun theChefIsToldOnlyWhenNeeded() {
        assertEquals("", AvoidedList.chefRule(AvoidedList()))
        val rule = AvoidedList.chefRule(AvoidedList(setOf(AvoidedFood.PEANUT), setOf("Gombo")))
        assertTrue(rule.contains("arachide") && rule.contains("gombo"))
    }

    @Test fun whatIsStoredIsReadBack() {
        assertEquals(AvoidedList(setOf(AvoidedFood.FISH)), AvoidedList.fromIds(setOf("poisson", "Halal")))
        val list = AvoidedList().toggle("poisson").toggle(AvoidedList.idOf("Gombo"))
        assertEquals(list, AvoidedList.fromIds(list.ids))
        assertEquals(AvoidedList(setOf(AvoidedFood.FISH)), list.toggle(AvoidedList.idOf("Gombo")))
    }

    @Test fun eachIngredientIsListedOnce() {
        val names = listOf(
            "Oignon", "Oignons moyens", "Oignons rouges", "Gousses d'ail", "Ail", "Ail et Gingembre", "Eau tiède", "Œufs frais bio",
            "Jaunes d'œufs", "Huile végétale ou huile de palme rouge", "Piment vert ou rouge", "Piment frais (habanero ou piment vert)"
        )
        assertEquals(
            listOf("Ail", "Gingembre", "Huile de palme", "Huile végétale", "Œufs", "Oignon", "Piment"),
            ingredientOptions(names).map { it.label }
        )
        // Whatever is chosen in the list is found again in the recipe it comes from.
        ingredientOptions(names).forEach { option ->
            option.variants.forEach { assertEquals(it, 1, avoidedIn(listOf(it), AvoidedList(ingredients = setOf(option.label))).size) }
        }
    }
}
