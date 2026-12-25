package com.afrocuisto.app.data.shopping

import com.afrocuisto.app.data.model.Recipe
import com.afrocuisto.app.data.model.ShoppingItem

/**
 * One line of the list as the cook sees it: one product to pick up, even when several recipes ask for it.
 * The items stay separate underneath, so that adding a recipe again replaces its own share only.
 */
data class ShoppingLine(
    val key: String,
    val items: List<ShoppingItem>
) {
    val ids: Set<String> = items.map { it.id }.toSet()
    val isChecked: Boolean = items.first().isChecked
    val name: String = items.minBy { it.name.substringBefore("(").trim().length }.name
    val recipes: List<String> = items.mapNotNull { it.recipeName?.takeIf(String::isNotBlank) }.distinct()
    val price: Double? = items.mapNotNull { it.price }.takeIf { it.isNotEmpty() }?.sum()
    val aisle: String = items.firstOrNull { it.category in Aisles.all }?.category ?: aisleOf(name)

    // What someone typed is shown as typed.
    val quantity: String = items.singleOrNull()?.takeIf { it.recipeName == null }?.quantity
        ?: totalToBuy(name, items.map { it.quantity })
}

/** Without the water that earlier versions added along with a recipe. Water added by hand stays. */
fun withoutWater(items: List<ShoppingItem>): List<ShoppingItem> =
    items.filterNot { it.recipeName != null && needOf(it.name) == Need.ALWAYS_THERE }

fun shoppingLines(items: List<ShoppingItem>): List<ShoppingLine> =
    items.groupBy { ingredientKey(it.name) to it.isChecked }
        .map { (key, group) -> ShoppingLine("${key.first}|${key.second}", group) }

/** Lines left to buy, as counted on the market tab. */
fun linesToBuy(items: List<ShoppingItem>): Int =
    withoutWater(items).filterNot { it.isChecked }.distinctBy { ingredientKey(it.name) }.size

/** Different products to buy for these recipes together. */
fun productsToBuy(recipes: List<Recipe>): Int =
    recipes.flatMap { ingredientsToBuy(it.ingredients) }.distinctBy { ingredientKey(it.name) }.size

fun linesByAisle(lines: List<ShoppingLine>): List<Pair<String, List<ShoppingLine>>> {
    val groups = lines.groupBy { it.aisle }
    return Aisles.all.mapNotNull { aisle -> groups[aisle]?.let { aisle to it.sortedBy { line -> plain(line.name) } } }
}

/** Null for what was added by hand. */
fun linesByRecipe(items: List<ShoppingItem>): List<Pair<String?, List<ShoppingLine>>> =
    items.groupBy { it.recipeName?.takeIf(String::isNotBlank) }
        .toList()
        .sortedWith(compareBy({ it.first == null }, { plain(it.first.orEmpty()) }))
        .map { (recipe, group) -> recipe to shoppingLines(group).sortedBy { plain(it.name) }.map { it.copy(key = "${recipe.orEmpty()}|${it.key}") } }
