package com.afrocuisto.app.data

import com.afrocuisto.app.data.model.Ingredient
import com.afrocuisto.app.data.model.MarketCurrency
import com.afrocuisto.app.data.repository.ShoppingRepository
import com.afrocuisto.app.data.shopping.Aisles
import com.afrocuisto.app.data.shopping.shoppingLines
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ShoppingRepositoryTest {

    private val repository = ShoppingRepository()
    private fun lines() = shoppingLines(repository.items.value)
    private fun add(recipe: String, vararg entries: Pair<String, String>) =
        repository.addRecipeIngredients(recipe, entries.map { (name, quantity) -> Ingredient(name, "", "") to quantity })

    @Before
    fun empty() = repository.replaceAllFromRemote(emptyList(), emptyList(), MarketCurrency.FCFA)

    @Test
    fun `adding a recipe twice replaces its share only`() {
        assertEquals(2, add("Aloko", "Oignon" to "1 pièce", "Eau" to "1 l", "Beurre" to "50 g"))
        add("Amiwo", "Oignons" to "2 pièces")
        assertEquals("3 pièces", lines().first { it.name.startsWith("Oignon") }.quantity)
        add("Aloko", "Oignon" to "3 pièces")
        assertEquals("5 pièces", lines().first { it.name.startsWith("Oignon") }.quantity)
        assertEquals(3, repository.items.value.size)
    }

    @Test
    fun `same ingredient twice in one recipe stays twice`() {
        repeat(2) { add("Gâteau", "Beurre" to "50 g", "Beurre" to "20 g") }
        assertEquals("70 g", lines().single().quantity)
    }

    @Test
    fun `editing keeps shares until the quantity changes`() {
        add("Aloko", "Oignon" to "1 pièce")
        add("Amiwo", "Oignon" to "2 pièces")
        repository.updateLine(lines().single(), "Oignon", "3 pièces", Aisles.VEGETABLES, 500.0)
        assertEquals(2, repository.items.value.size)
        assertEquals(500.0, lines().single().price!!, 0.0)
        repository.updateLine(lines().single(), "Oignon", "1 filet", Aisles.VEGETABLES, null)
        assertEquals("1 filet", repository.items.value.single().quantity)
        assertEquals(null, lines().single().price)
    }

    @Test
    fun `finish, undo and buy again`() {
        add("Aloko", "Oignon" to "1 pièce", "Beurre" to "50 g")
        repository.setChecked(lines().first { it.name == "Oignon" }.ids, true)
        val before = repository.snapshot()
        repository.archiveCheckedItems()
        assertEquals(listOf("Beurre"), repository.items.value.map { it.name })
        repository.restore(before)
        assertTrue(repository.archivedItems.value.isEmpty())
        assertEquals(2, repository.items.value.size)

        repository.archiveCheckedItems()
        val ids = repository.archivedItems.value.map { it.id }.toSet()
        assertEquals(1, repository.buyAgain(ids))
        assertEquals(0, repository.buyAgain(ids))
        assertEquals(1, repository.archivedItems.value.size)
        assertEquals(2, repository.items.value.count { !it.isChecked })
    }
}
