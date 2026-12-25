package com.afrocuisto.app.data

import com.afrocuisto.app.data.model.Ingredient
import com.afrocuisto.app.data.model.ShoppingItem
import com.afrocuisto.app.data.shopping.Aisles
import com.afrocuisto.app.data.shopping.Need
import com.afrocuisto.app.data.shopping.aisleOf
import com.afrocuisto.app.data.shopping.ingredientExactQuantity
import com.afrocuisto.app.data.shopping.ingredientKey
import com.afrocuisto.app.data.shopping.ingredientLabel
import com.afrocuisto.app.data.shopping.linesByAisle
import com.afrocuisto.app.data.shopping.linesByRecipe
import com.afrocuisto.app.data.shopping.linesToBuy
import com.afrocuisto.app.data.shopping.needOf
import com.afrocuisto.app.data.shopping.shoppingLines
import com.afrocuisto.app.data.shopping.totalToBuy
import com.afrocuisto.app.data.shopping.withoutWater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ShoppingTest {

    private fun label(name: String, amount: String, unit: String, servings: Int) =
        ingredientLabel(Ingredient(name, amount, unit), servings)

    @Test
    fun `tiny amounts become measures of a kitchen`() {
        assertEquals("1 pincée", label("Sel", "1", "pincée", 1))
        assertEquals("1 pincée", label("Sel fin", "2", "g", 1))
        assertEquals("1 pincée", label("Sel", "0.1", "mg", 4))
        assertEquals("2 pincées", label("Sel fin", "1", "c. à café", 1))
        assertEquals("1 pincée", label("Clous de girofle moulus", "0.5", "cuillère à café", 1))
        assertEquals("quelques gouttes", label("Extrait de vanille", "1", "cuillère à café", 1))
        assertEquals("au goût", label("Sel et Poivre", "QS", "pincées", 2))
        assertEquals("au goût", label("Sel et poivre noir", "1", "selon goût", 6))
        assertEquals("1 pincée", label("Sel", "1", "pinch", 4))
    }

    @Test
    fun `quantities use practical units and plurals`() {
        assertEquals("250 g", label("Poulet fermier", "1", "kg", 1))
        assertEquals("1,5 kg", label("Poulet fermier", "1", "kg", 6))
        assertEquals("125 ml", label("Huile de friture", "50", "cl", 1))
        assertEquals("375 ml", label("Eau", "1.5", "l", 1))
        assertEquals("1 pièce", label("Bananes plantains mûres", "4", "unités", 1))
        assertEquals("½ pièce", label("Oignons", "2", "pièces", 1))
        assertEquals("1 pièce", label("Œufs", "3", "pièces", 1))
        assertEquals("2 feuilles", label("Feuilles de bananier", "8", "grandes", 1))
        assertEquals("1½ c. à soupe", label("Concentré de tomate", "1", "cuillère à soupe", 6))
        assertEquals("1 sachet (11 g)", label("Levure chimique", "1", "sachet (11 g)", 4))
        assertEquals("6 g", label("Levure chimique", "1", "sachet (11 g)", 2))
        assertEquals("½ c. à café", label("Potasse alimentaire (kanwa)", "1/2", "c. à café", 4))
        assertEquals("un peu", label("Persil", "un peu", "", 2))
    }

    @Test
    fun `stored quantities can be read back and added exactly`() {
        val onion = Ingredient("Oignon", "1", "pièce")
        assertEquals("0.25 pièce", ingredientExactQuantity(onion, 1))
        // Three quarters of an onion still make one onion to buy, not three.
        assertEquals("1 pièce", totalToBuy("Oignon", List(3) { ingredientExactQuantity(onion, 1) }))
        assertEquals("1,25 kg", totalToBuy("Tomates", listOf("0.75 kg", "500 g")))
        assertEquals("2 pièces + 400 g", totalToBuy("Tomates", listOf("2 pièces", "400 g")))
        assertEquals("130 ml", totalToBuy("Huile d'arachide", listOf("100 ml", "2 c. à soupe")))
        assertEquals("1 sachet (11 g)", totalToBuy("Levure", listOf(ingredientExactQuantity(Ingredient("Levure", "1", "sachet (11 g)"), 2))))
    }

    @Test
    fun `water is never bought but orange blossom water is`() {
        listOf("Eau", "Eau tiède", "Eau minérale ou filtrée", "Eau ou bouillon de viande", "Glaçons").forEach {
            assertEquals(it, Need.ALWAYS_THERE, needOf(it))
        }
        listOf("Sel", "Sel fin", "Sel et poivre noir du moulin", "Poivre noir moulu").forEach {
            assertEquals(it, Need.USUALLY_THERE, needOf(it))
        }
        listOf("Eau de fleur d'oranger", "Eau de coco", "Sel et bouillon végétal", "Poivre de Selim moulu", "Beurre demi-sel", "Oignon").forEach {
            assertEquals(it, Need.TO_BUY, needOf(it))
        }
    }

    @Test
    fun `aisles look at whole words`() {
        assertEquals(Aisles.MEAT_FISH, aisleOf("Volaille ou poulet"))
        assertEquals(Aisles.DAIRY, aisleOf("Jaunes d'œufs"))
        assertEquals(Aisles.CEREALS, aisleOf("Farine de cossettes d'igname"))
        assertEquals(Aisles.SPICES, aisleOf("Piment rouge en poudre"))
        assertEquals(Aisles.SPICES, aisleOf("Feuilles de laurier"))
        assertEquals(Aisles.VEGETABLES, aisleOf("Gousses d'ail"))
        assertEquals(Aisles.PANTRY, aisleOf("Pâte d'arachide pure"))
    }

    @Test
    fun `same product under several names`() {
        assertEquals(ingredientKey("Oignon"), ingredientKey("Oignons moyens"))
        assertEquals(ingredientKey("Ail"), ingredientKey("Gousses d'ail"))
        assertNotEquals(ingredientKey("Lait entier"), ingredientKey("Lait demi-écrémé"))
        assertNotEquals(ingredientKey("Oignon"), ingredientKey("Oignon rouge"))
    }

    private fun item(id: String, name: String, quantity: String, recipe: String?, checked: Boolean = false) =
        ShoppingItem(id = id, name = name, quantity = quantity, category = "Plats", recipeName = recipe, isChecked = checked)

    @Test
    fun `one line per product with its recipes`() {
        val items = listOf(
            item("1", "Oignon", "0.5 pièce", "Aloko"),
            item("2", "Oignons", "2 pièces", "Amiwo"),
            item("3", "Oignon", "1 pièce", "Ablo", checked = true),
            item("5", "Eau tiède", "150 ml", "Ablo"),
            item("4", "Savon", "deux gros", null)
        )
        val lines = shoppingLines(withoutWater(items))
        assertEquals(3, lines.size)
        assertEquals("3 pièces", lines[0].quantity)
        assertEquals(listOf("Aloko", "Amiwo"), lines[0].recipes)
        assertEquals("deux gros", lines.last().quantity)
        assertEquals(2, linesToBuy(items))
        assertEquals(Aisles.VEGETABLES, linesByAisle(lines).first().first)
        assertEquals(listOf("Ablo", "Aloko", "Amiwo", null), linesByRecipe(withoutWater(items)).map { it.first })
    }
}
