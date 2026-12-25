package com.afrocuisto.app.data.kids

import com.afrocuisto.app.data.model.Recipe

/** When a dish is eaten: the filters of the children's page. */
enum class KidsMoment { MEAL, SNACK, DRINK }

/** What to change in a dish before a child eats it. */
enum class KidsAdvice { CHILI, WHOLE_NUTS, HONEY }

/**
 * Dishes that suit children: no alcohol, no coffee, no raw egg.
 * The admin decides which ones are shown; this list only gives them an order, and stands in
 * while the server cannot say (before migration 19, or with recipes saved by an older version).
 */
private val CHOSEN = listOf(
    "rec_1797359047093", // Gâteau au yaourt
    "rec_1797183102053", // Igname pilée et bœuf
    "rec_1797179669502", // Jus de pastèque
    "rec_1797091109362", // Aloko
    "rec_1797444999040", // Bouillie de tapioca au lait
    "rec_1797085307720", // Sauce arachide
    "rec_1797360424252", // Gaufres de Liège
    "rec_1797086112574", // Poulet bicyclette braisé
    "rec_1797179815255", // Jus de goyave
    "rec_1797086790638", // Yovo Doko
    "rec_1795630113988", // Ablo
    "rec_1797356077212", // Fondant au chocolat
    "rec_1795599954381", // Amiwo
    "rec_1797180131806", // Jus de baobab
    "rec_1797443921597", // Haricots sautés
    "rec_1797091013378", // Akpan
    "rec_1797181125861", // Attassi
    "rec_1797356896565", // Flan pâtissier
    "rec_1795629950886", // Wô
    "rec_1795638437788", // Jus de bissap
    "rec_1797087001326", // Talé-talé
    "rec_1797444758838", // Gari classique
    "rec_1797355543911"  // Tarte Tatin
)

private val RANK = CHOSEN.withIndex().associate { (index, id) -> id to index }

/** The dishes of the children's page: those added in the admin since come first. */
fun kidsDishes(all: List<Recipe>): List<Recipe> =
    all.filter { it.isKids || (it.showInKids ?: (it.id in RANK)) }.sortedBy { RANK[it.id] ?: -1 }

private val DRINK = Regex("boisson|jus|smoothie|rafra[iî]chi")
private val SNACK = Regex("dessert|goûter|petit-déj|pâtisserie|douceur|snack|en-cas|street")

fun kidsMomentOf(recipe: Recipe): KidsMoment {
    KidsMoment.entries.find { it.name.equals(recipe.kidsMoment, ignoreCase = true) }?.let { return it }
    val category = recipe.category.lowercase()
    return when {
        DRINK.containsMatchIn(category) -> KidsMoment.DRINK
        SNACK.containsMatchIn(category) -> KidsMoment.SNACK
        else -> KidsMoment.MEAL
    }
}

private val NUT = Regex("arachides?|cacahu[eè]tes?|amandes?|cajou|noisettes?")
private val NOT_WHOLE = Regex("huile|pâte|poudre|beurre|farine|moulu")

fun kidsAdvice(recipe: Recipe): List<KidsAdvice> {
    val names = recipe.ingredients.map { it.name.lowercase() }
    return buildList {
        if (names.any { "piment" in it }) add(KidsAdvice.CHILI)
        if (names.any { NUT.containsMatchIn(it) && !NOT_WHOLE.containsMatchIn(it) }) add(KidsAdvice.WHOLE_NUTS)
        if (names.any { Regex("\\bmiel\\b").containsMatchIn(it) }) add(KidsAdvice.HONEY)
    }
}
